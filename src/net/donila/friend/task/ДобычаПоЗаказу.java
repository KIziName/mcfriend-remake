package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Breaking;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Выполняет заказ игрока «добыть N блоков этого типа». */
public final class ДобычаПоЗаказу implements Task {
    // Ближе этого от заказчика блоки не искали и раньше (лимит 32 блока
    // отбрасывал всё дальнее), поэтому сразу ограничиваем зону поиска: скан
    // обходит её от ближних клеток к дальним и не тратит минуту на дальний
    // угол куба, пока рядом лежит то, что просили (issue #21).
    private static final int РАДИУС = 32;
    private static final int ГЛУБИНА = 32;
    // Бюджет скана за один проход (проход раз в 4 тика). 20k позиций давали
    // заметный лаг-спайк, 8k — всё ещё тяжёлый тик. 1500 позиций укладываются
    // в доли миллисекунды, а нужные блоки обычно находятся в первых сотнях.
    private static final int СКАНИРОВАНИЕ_ЗА_ТИК = 1500;
    // Сколько тиков заказ может висеть без единого выкопанного блока, прежде
    // чем Боря честно сдастся. Раньше недостижимые цели гонялись по кругу и
    // «добывает по заказу» висело вечно (issue #5).
    private static final long ПРЕДЕЛ_БЕЗ_ДОБЫЧИ = 3600L;
    // К цели, к которой десять секунд не приближаемся, дороги нет — сразу
    // берём следующую, а не стоим над ней целую минуту (issue #21).
    private static final long БЕЗ_ПРОДВИЖЕНИЯ = 200L;
    // Дольше этого к одной цели не идём.
    private static final long ЖДАТЬ_ДОРОГИ = 600L;
    // Рука достаёт примерно на 4,5 блока от глаз.
    private static final double ДОТЯНУТЬСЯ = 20.25;

    private Iterator<BlockPos> сканер;
    private BlockPos центрСкана;
    private final List<BlockPos> цели = new ArrayList<BlockPos>();
    private long следующая = -1L;
    private long идтиДо = -1L;
    private long дойтиДо = -1L;
    private BlockPos цельПлан;
    private int trip = -1;
    private BlockPos бью;
    private double сделано;
    private int взмах;
    private long последнийДобыт;
    private double ближе = Double.MAX_VALUE;
    private long ближеС;
    private int нечем;
    private boolean сказалЦель;
    private Block отдаюБлок;
    private int отдаюСколько;
    /**
     * Брёвна дерева, которое Боря сейчас валит. Раньше после каждого бревна
     * он брал ближайший к себе блок из сканера — чаще всего низ соседнего
     * дерева, — и за заказ оставлял рощу висящих в воздухе стволов. Теперь
     * дерево валится целиком снизу вверх, потом следующее.
     */
    private final java.util.Set<BlockPos> дерево = new java.util.HashSet<BlockPos>();
    private static final int БРЁВЕН_В_ДЕРЕВЕ = 96;
    /**
     * Столб под высоким деревом. Верх высокой берёзы с земли не достать даже в
     * прыжке, и он оставался висеть. Теперь Боря, как игрок, строит под собой
     * столб из только что срубленных брёвен, а дорубив дерево — разбирает его
     * обратно в мешок. Снизу вверх; заказ эти брёвна не считает.
     */
    private final List<BlockPos> столб = new ArrayList<BlockPos>();
    /** Клетка под ногами в начале прыжка: сюда ставим блок, когда поднимемся. */
    private BlockPos ставлюНа;
    private long ставлюДо;
    private double разбираю;
    private long слезаюС = -1L;
    // Выше этого над глазами не дотянуться даже в прыжке — пора строить столб.
    private static final double ПРЫЖОК_ДОСТАЁТ = 6.0;
    private static final int СТОЛБ_НЕ_ВЫШЕ = 24;

    @Override
    public String name() {
        return "добывает по заказу";
    }

    @Override
    public int rank() {
        // Выше Follow (10): иначе «иди за мной» перебивал заказ, и Боря
        // стоял с надписью «добывает по заказу», ничего не делая.
        return 12;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.заказДобычи().активен() && who.getWorld() instanceof ServerWorld
            && !who.isSleeping() && !who.вОбмороке() && !who.ordered();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.отдаюБлок = ДобычаПоЗаказу.блок(who.заказДобычи().блок());
        this.отдаюСколько = who.заказДобычи().надо();
        this.начатьПоиск(who);
        this.цели.clear();
        this.дерево.clear();
        this.столб.clear();
        this.ставлюНа = null;
        this.разбираю = 0.0;
        this.слезаюС = -1L;
        this.цельПлан = null;
        this.дойтиДо = -1L;
        this.trip = -1;
        this.бью = null;
        this.сделано = 0.0;
        this.взмах = 0;
        this.следующая = -1L;
        this.нечем = 0;
        this.сказалЦель = false;
        this.ближе = Double.MAX_VALUE;
        this.последнийДобыт = who.getWorld().getTime();
        this.ближеС = this.последнийДобыт;
        McFriend.LOGGER.info("Боря: заказ — {} × {}, ищу рядом", who.заказДобычи().блок(), this.отдаюСколько);
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.getWorld() instanceof ServerWorld мир && this.бью != null) {
            мир.setBlockBreakingInfo(who.getId(), this.бью, -1);
        }
        // Заказ отменён или выполнен — отдаём добытое заказчику, а не держим
        // в мешке. Раньше при прерывании блоки оставались у Бори.
        // Прервали на столбе (опасность, приказ) — не оставляем его в мире.
        if (who.getWorld() instanceof ServerWorld мир && !this.столб.isEmpty()) {
            for (int i = this.столб.size() - 1; i >= 0; --i) {
                this.разобрать(who, мир, this.столб.get(i));
            }
            this.столб.clear();
        }
        if (!who.заказДобычи().активен()) {
            this.отдатьДобытое(who);
        }
        this.бью = null;
        who.stop();
        this.цельПлан = null;
        this.дойтиДо = -1L;
        this.trip = -1;
    }

    @Override
    public boolean done(BoryaEntity who) {
        // Заказ выполнен, но Боря ещё на столбе — сначала слезает.
        return !who.заказДобычи().активен() && this.столб.isEmpty();
    }

    @Override
    public boolean держит(BoryaEntity who) {
        return !this.столб.isEmpty();
    }

    @Override
    public void tick(BoryaEntity who) {
        ЗаказДобычи заказ = who.заказДобычи();
        if (!(who.getWorld() instanceof ServerWorld мир)) {
            return;
        }
        // Дерево дорублено (или заказ кончился) — разбираем столб под собой.
        if (!this.столб.isEmpty() && (!заказ.активен() || this.дерево.isEmpty())) {
            this.слезать(who, мир);
            return;
        }
        if (!заказ.активен()) {
            return;
        }
        long сейчас = мир.getTime();
        // Заказ не может длиться бесконечно: если за отведённое время Боря так
        // и не выкопал ни одного блока — сдаёмся, а не стоим афк (issue #5).
        if (сейчас - this.последнийДобыт > ПРЕДЕЛ_БЕЗ_ДОБЫЧИ) {
            Remark.сказать(who, Lines.ЗАКАЗ_НЕТ, null);
            заказ.сбросить();
            return;
        }
        Block нужный = ДобычаПоЗаказу.блок(заказ.блок());
        if (нужный == null || нужный == Blocks.AIR) {
            Remark.сказать(who, Lines.ЗАКАЗ_НЕ_ЗНАЮ, null);
            заказ.сбросить();
            return;
        }
        if (this.цели.isEmpty()) {
            // Скан держим раз в 4 тика, а копание идёт каждый тик — иначе
            // прогресс разрушения растягивается вчетверо.
            if (сейчас < this.следующая) {
                return;
            }
            this.следующая = сейчас + 4L;
            this.искать(who, мир, нужный);
            if (this.цели.isEmpty()) {
                if (this.сканер == null || !this.сканер.hasNext()) {
                    McFriend.LOGGER.info("Боря: заказ — {} рядом не нашёл, сдаюсь", заказ.блок());
                    Remark.сказать(who, Lines.ЗАКАЗ_НЕТ, null);
                    заказ.сбросить();
                }
                return;
            }
        }
        BlockPos цель = this.цели.get(0);
        if (Compat.smartNpcОхраняемыйБлок(мир, цель)) {
            Compat.smartNpcНельзя(who, цель);
            this.убратьЦель(who);
            this.сброситьУдар();
            return;
        }
        if (мир.getBlockState(цель).getBlock() != нужный) {
            this.убратьЦель(who);
            this.сброситьУдар();
            return;
        }
        double дотянуться = who.getEyePos().squaredDistanceTo(Vec3d.ofCenter(цель));
        // Верхнее бревно ствола из-под самого ствола не достать на полблока —
        // подпрыгиваем и рубим в прыжке, как игрок, а не бросаем его висеть.
        if (дотянуться > ДОТЯНУТЬСЯ && this.дерево.contains(цель)) {
            double dx = who.getX() - (цель.getX() + 0.5);
            double dz = who.getZ() - (цель.getZ() + 0.5);
            double вверх = цель.getY() + 0.5 - who.getEyeY();
            if (dx * dx + dz * dz <= 2.25 && вверх > 0.0 && вверх <= ПРЫЖОК_ДОСТАЁТ) {
                if (who.isOnGround()) {
                    who.getJumpControl().setActive();
                }
                дотянуться = ДОТЯНУТЬСЯ;
            }
        }
        if (дотянуться > ДОТЯНУТЬСЯ && this.дерево.contains(цель) && this.строитьСтолб(who, мир, цель)) {
            // Подъём — тоже движение к цели: таймеры «не подойти» не тикают.
            this.ближеС = сейчас;
            this.дойтиДо = сейчас + ЖДАТЬ_ДОРОГИ;
            this.цельПлан = цель;
            return;
        }
        if (дотянуться > ДОТЯНУТЬСЯ) {
            if (!цель.equals(this.цельПлан)) {
                this.цельПлан = цель;
                this.дойтиДо = сейчас + ЖДАТЬ_ДОРОГИ;
                this.ближе = дотянуться;
                this.ближеС = сейчас;
            }
            // Десять секунд без приближения и без движения — дороги к блоку
            // нет. Раньше Боря стоял над такой целью целую минуту (issue #21).
            boolean шевелится = who.getVelocity().lengthSquared() > 0.01;
            if (дотянуться < this.ближе - 1.0 || шевелится) {
                this.ближе = Math.min(this.ближе, дотянуться);
                this.ближеС = сейчас;
            } else if (сейчас - this.ближеС > БЕЗ_ПРОДВИЖЕНИЯ) {
                McFriend.LOGGER.info("Боря: заказ — к {} не подойти, беру следующую цель", цель.toShortString());
                who.stop();
                this.убратьЦель(who);
                this.сброситьУдар();
                this.цельПлан = null;
                this.дойтиДо = -1L;
                return;
            }
            if (сейчас > this.дойтиДо) {
                McFriend.LOGGER.info("Боря: заказ — до {} не дошёл за полминуты, беру следующую цель", цель.toShortString());
                who.stop();
                this.убратьЦель(who);
                this.сброситьУдар();
                this.цельПлан = null;
                this.дойтиДо = -1L;
                return;
            }
            if (this.trip < 0 || who.trip() != this.trip || сейчас > this.идтиДо) {
                // WalkTo вернул false — дороги нет. Не ждём таймаут, сразу
                // пробуем следующий блок.
                // Верх ствола после нижних брёвен висит над пустым столбом:
                // идём не «в бревно», а встаём в этот столб на землю.
                BlockPos куда = this.дерево.contains(цель) ? ДобычаПоЗаказу.подСтволом(мир, цель) : цель;
                if (!who.WalkTo(куда)) {
                    this.убратьЦель(who);
                    this.сброситьУдар();
                    this.цельПлан = null;
                    this.дойтиДо = -1L;
                    return;
                }
                this.trip = who.trip();
                this.идтиДо = сейчас + 600L;
            }
            return;
        }
        this.цельПлан = null;
        this.дойтиДо = -1L;
        BlockState состояние = мир.getBlockState(цель);
        if (!Breaking.breakable(мир, цель, состояние)) {
            this.убратьЦель(who);
            this.сброситьУдар();
            return;
        }
        if (!цель.equals(this.бью)) {
            this.бью = цель;
            this.сделано = 0.0;
            this.взмах = 0;
            who.инструментДля(состояние);
        }
        ItemStack инструмент = who.getMainHandStack();
        // Без подходящего инструмента блок не даст дропа — не гробим его зря.
        if (!Breaking.сДобычей(состояние, инструмент)) {
            this.убратьЦель(who);
            this.сброситьУдар();
            if (++this.нечем >= 3) {
                McFriend.LOGGER.info("Боря: заказ — {} нечем добыть, прошу инструмент", заказ.блок());
                Remark.сказать(who, Lines.ШАХТА_ДАЙ_КИРКУ, null);
                заказ.сбросить();
            }
            return;
        }
        this.нечем = 0;
        Gaze.глазами(who, Vec3d.ofCenter(цель));
        who.копаетДелом();
        if (this.взмах++ % 6 == 0) {
            who.swingHand(Hand.MAIN_HAND);
        }
        double тиков = Math.max(1.0, Breaking.ticksКакНаЗемле(мир, цель, состояние, who));
        this.сделано += 1.0 / тиков;
        мир.setBlockBreakingInfo(who.getId(), цель, Math.min(9, (int)(this.сделано * 10.0)));
        if (this.сделано < 1.0) {
            return;
        }
        мир.setBlockBreakingInfo(who.getId(), цель, -1);
        this.сброситьУдар();
        for (ItemStack дроп : Block.getDroppedStacks(состояние, мир, цель, null, who, инструмент)) {
            if (!(who.bag() instanceof SimpleInventory мешок) || !мешок.addStack(дроп).isEmpty()) {
                net.donila.friend.drop.Toss.подНоги(who, дроп, Vec3d.ofCenter(цель));
            }
        }
        мир.breakBlock(цель, false, (net.minecraft.entity.Entity)who);
        if (состояние.isIn(net.minecraft.registry.tag.BlockTags.LOGS)) {
            this.запомнитьДерево(мир, цель, состояние.getBlock());
            this.дерево.remove(цель);
            // Заказ кончается на середине ствола — дорубаем дерево, а не
            // оставляем висящий в воздухе верх.
            if (заказ.добыто() + 1 >= заказ.надо() && !this.дерево.isEmpty()) {
                McFriend.LOGGER.info("Боря: заказ — дорубаю дерево: ещё {} бревна сверх заказа", this.дерево.size());
                заказ.дорубить(this.дерево.size());
                this.отдаюСколько += this.дерево.size();
            }
        }
        this.убратьЦель(who);
        заказ.добыл(1);
        // Добыча по заказу раньше не давала опыта шахты вовсе: опыт шёл
        // только с «своих» жил (Добывает/СамВШахту). Руда по заказу — тот же
        // вес, что и у Добывает; камень и прочие блоки опыта не дают.
        ПодЗемлёй.Руда руда = ПодЗемлёй.руда(состояние);
        if (руда != null) {
            int уровень = net.donila.friend.skills.MineProgress.добавитьОпыт(Добывает.вес(руда));
            McFriend.LOGGER.info("Боря: заказ — выкопал {}, +{} опыта шахты ({} из {}{})", new Object[]{руда.метка, Добывает.вес(руда), net.donila.friend.skills.MineProgress.опыт(), net.donila.friend.skills.MineProgress.нужноОпыта(), уровень > 0 ? ", уровень " + уровень : ""});
        }
        this.последнийДобыт = сейчас;
        if (!заказ.активен()) {
            Remark.сказать(who, Lines.ЗАКАЗ_ГОТОВО, null);
            who.stop();
        }
    }

    /**
     * Ещё один блок столба под деревом. Возвращает false, если строить нельзя
     * (далеко от ствола, нечем, некуда) — тогда идём как обычно.
     */
    private boolean строитьСтолб(BoryaEntity who, ServerWorld мир, BlockPos цель) {
        double dx = who.getX() - (цель.getX() + 0.5);
        double dz = who.getZ() - (цель.getZ() + 0.5);
        double вверх = цель.getY() + 0.5 - who.getEyeY();
        if (вверх <= ПРЫЖОК_ДОСТАЁТ || dx * dx + dz * dz > 2.25 || this.столб.size() >= СТОЛБ_НЕ_ВЫШЕ) {
            this.ставлюНа = null;
            return false;
        }
        long сейчас = мир.getTime();
        if (this.ставлюНа != null) {
            // В прыжке: поднялись на блок — ставим его под ноги.
            if (who.getY() >= this.ставлюНа.getY() + 1.0) {
                ItemStack блок = this.блокДляСтолба(who);
                if (блок.isEmpty() || !мир.getBlockState(this.ставлюНа).isReplaceable()) {
                    this.ставлюНа = null;
                    return false;
                }
                if (Compat.smartNpcОхраняемыйБлок(мир, this.ставлюНа)) {
                    this.ставлюНа = null;
                    return false;
                }
                Block какой = ((net.minecraft.item.BlockItem)блок.getItem()).getBlock();
                BlockState поставить = какой.getDefaultState();
                мир.setBlockState(this.ставлюНа, поставить);
                net.minecraft.sound.BlockSoundGroup звук = поставить.getSoundGroup();
                мир.playSound(null, this.ставлюНа, звук.getPlaceSound(), net.minecraft.sound.SoundCategory.BLOCKS, (звук.getVolume() + 1.0f) / 2.0f, звук.getPitch() * 0.8f);
                блок.decrement(1);
                who.swingHand(Hand.MAIN_HAND);
                this.столб.add(this.ставлюНа);
                if (this.столб.size() == 1) {
                    McFriend.LOGGER.info("Боря: заказ — до {} не достать, строю столб из {}", цель.toShortString(), какой.getName().getString());
                }
                this.ставлюНа = null;
                return true;
            }
            if (who.isOnGround() && сейчас > this.ставлюДо) {
                // Прыжок не удался — пробуем заново.
                this.ставлюНа = null;
            }
            return true;
        }
        if (!who.isOnGround()) {
            return true;
        }
        BlockPos ноги = who.getBlockPos();
        if (!мир.getBlockState(ноги).isReplaceable() || !мир.getBlockState(ноги.up(2)).isReplaceable()
            || Compat.smartNpcОхраняемыйБлок(мир, ноги)
            || this.блокДляСтолба(who).isEmpty()) {
            return false;
        }
        // Встаём точно в центр клетки: со столба 1×1 легко соскользнуть.
        who.stop();
        who.setVelocity(0.0, who.getVelocity().y, 0.0);
        who.setPosition(ноги.getX() + 0.5, who.getY(), ноги.getZ() + 0.5);
        Gaze.глазами(who, Vec3d.ofCenter(цель));
        who.getJumpControl().setActive();
        this.ставлюНа = ноги;
        this.ставлюДо = сейчас + 20L;
        return true;
    }

    /** Чем строить: сперва брёвна заказа (они вернутся в мешок), потом любой полный блок. */
    private ItemStack блокДляСтолба(BoryaEntity who) {
        if (!(who.bag() instanceof Inventory мешок)) {
            return ItemStack.EMPTY;
        }
        ItemStack запас = ItemStack.EMPTY;
        for (int i = 0; i < мешок.size(); ++i) {
            ItemStack с = мешок.getStack(i);
            if (с.isEmpty() || !(с.getItem() instanceof net.minecraft.item.BlockItem bi)) {
                continue;
            }
            Block б = bi.getBlock();
            if (б == this.отдаюБлок) {
                return с;
            }
            if (запас.isEmpty() && б.getDefaultState().isFullCube(who.getWorld(), BlockPos.ORIGIN)
                && !(б instanceof net.minecraft.block.FallingBlock) && !б.getDefaultState().hasBlockEntity()) {
                запас = с;
            }
        }
        return запас;
    }

    /** Разбираем столб сверху: Боря стоит на верхнем блоке и спускается по одному. */
    private void слезать(BoryaEntity who, ServerWorld мир) {
        long сейчас = мир.getTime();
        if (this.слезаюС < 0L) {
            this.слезаюС = сейчас;
            this.разбираю = 0.0;
            McFriend.LOGGER.info("Боря: заказ — дерево готово, разбираю столб ({} бл.)", this.столб.size());
        }
        BlockPos верх = this.столб.get(this.столб.size() - 1);
        if (мир.getBlockState(верх).isAir()) {
            this.столб.remove(this.столб.size() - 1);
            return;
        }
        // Сорвался со столба или застрял — не оставляем его стоять.
        boolean рядом = who.getEyePos().squaredDistanceTo(Vec3d.ofCenter(верх)) <= ДОТЯНУТЬСЯ;
        if (!рядом || сейчас - this.слезаюС > 20L * (this.столб.size() + 10L)) {
            for (int i = this.столб.size() - 1; i >= 0; --i) {
                this.разобрать(who, мир, this.столб.get(i));
            }
            this.столб.clear();
            this.слезаюС = -1L;
            return;
        }
        if (!who.isOnGround()) {
            return;
        }
        BlockState состояние = мир.getBlockState(верх);
        who.инструментДля(состояние);
        Gaze.глазами(who, Vec3d.ofCenter(верх));
        if (this.взмах++ % 6 == 0) {
            who.swingHand(Hand.MAIN_HAND);
        }
        double тиков = Math.max(1.0, Breaking.ticksКакНаЗемле(мир, верх, состояние, who));
        this.разбираю += 1.0 / тиков;
        мир.setBlockBreakingInfo(who.getId(), верх, Math.min(9, (int)(this.разбираю * 10.0)));
        if (this.разбираю < 1.0) {
            return;
        }
        мир.setBlockBreakingInfo(who.getId(), верх, -1);
        this.разобрать(who, мир, верх);
        this.столб.remove(this.столб.size() - 1);
        this.разбираю = 0.0;
        if (this.столб.isEmpty()) {
            this.слезаюС = -1L;
            McFriend.LOGGER.info("Боря: заказ — столб разобран");
        }
    }

    /** Блок столба — обратно в мешок (или под ноги, если мешок полон). */
    private void разобрать(BoryaEntity who, ServerWorld мир, BlockPos где) {
        BlockState состояние = мир.getBlockState(где);
        if (состояние.isAir()) {
            return;
        }
        if (Compat.smartNpcОхраняемыйБлок(мир, где)) {
            return;
        }
        ItemStack вернуть = new ItemStack(состояние.getBlock().asItem());
        мир.breakBlock(где, false, (net.minecraft.entity.Entity)who);
        if (вернуть.isEmpty()) {
            return;
        }
        if (!(who.bag() instanceof SimpleInventory мешок) || !мешок.addStack(вернуть).isEmpty()) {
            net.donila.friend.drop.Toss.подНоги(who, вернуть, Vec3d.ofCenter(где));
        }
    }

    private void сброситьУдар() {
        this.бью = null;
        this.сделано = 0.0;
        this.взмах = 0;
    }

    /**
     * Убирает отработанную цель и выбирает следующую: сперва оставшиеся
     * брёвна текущего дерева (снизу вверх), потом ближайшее к Боре.
     */
    private void убратьЦель(BoryaEntity who) {
        if (!this.цели.isEmpty()) {
            BlockPos была = this.цели.remove(0);
            this.дерево.remove(была);
        }
        this.упорядочить(who);
    }

    private void упорядочить(BoryaEntity who) {
        this.дерево.retainAll(this.цели);
        this.цели.sort(java.util.Comparator
            .comparingInt((BlockPos п) -> this.дерево.contains(п) ? 0 : 1)
            .thenComparingDouble(п -> this.дерево.contains(п) ? п.getY() : п.getSquaredDistance(who.getBlockPos())));
    }

    /** Клетка на земле под бревном (столб уже срубленного ствола). */
    private static BlockPos подСтволом(ServerWorld мир, BlockPos бревно) {
        BlockPos.Mutable б = бревно.down().mutableCopy();
        for (int i = 0; i < 12 && б.getY() > мир.getBottomY(); ++i) {
            if (!мир.getBlockState(б.down()).getCollisionShape(мир, б.down()).isEmpty()) {
                return б.toImmutable();
            }
            б.move(net.minecraft.util.math.Direction.DOWN);
        }
        return бревно;
    }

    /** Все брёвна того же дерева, связанные с только что срубленным. */
    private void запомнитьДерево(ServerWorld мир, BlockPos срублен, Block порода) {
        java.util.ArrayDeque<BlockPos> очередь = new java.util.ArrayDeque<BlockPos>();
        java.util.HashSet<BlockPos> видел = new java.util.HashSet<BlockPos>();
        очередь.add(срублен);
        видел.add(срублен);
        int нашёл = 0;
        while (!очередь.isEmpty() && нашёл < БРЁВЕН_В_ДЕРЕВЕ) {
            BlockPos б = очередь.poll();
            for (int dx = -1; dx <= 1; ++dx) {
                for (int dy = -1; dy <= 1; ++dy) {
                    for (int dz = -1; dz <= 1; ++dz) {
                        BlockPos с = б.add(dx, dy, dz);
                        if (!видел.add(с) || this.столб.contains(с) || Compat.smartNpcОхраняемыйБлок(мир, с) || мир.getBlockState(с).getBlock() != порода) {
                            continue;
                        }
                        очередь.add(с);
                        ++нашёл;
                        if (!this.цели.contains(с)) {
                            this.цели.add(с);
                        }
                        this.дерево.add(с);
                    }
                }
            }
        }
    }

    private void начатьПоиск(BoryaEntity who) {
        BlockPos центр = who.getBlockPos();
        // Ищем блоки рядом с заказчиком, а не вокруг Бори: иначе он уходил
        // на 40–50 блоков от игрока и бегал туда-сюда (issue #5).
        ServerPlayerEntity владелец = ДобычаПоЗаказу.владелец(who);
        if (владелец != null && владелец.getServerWorld() == who.getWorld()) {
            центр = владелец.getBlockPos();
        }
        // Обход идёт от ближних клеток к дальним: первый же найденный блок
        // можно добывать сразу, а не после полного перебора куба (issue #21).
        this.центрСкана = центр;
        this.сканер = BlockPos.iterateOutwards(центр, РАДИУС, ГЛУБИНА, РАДИУС).iterator();
    }

    private void отдатьДобытое(BoryaEntity who) {
        if (this.отдаюБлок == null || this.отдаюБлок == Blocks.AIR || this.отдаюСколько <= 0) {
            return;
        }
        ServerPlayerEntity владелец = ДобычаПоЗаказу.владелец(who);
        int осталось = this.отдаюСколько;
        Inventory мешок = who.bag();
        for (int i = 0; i < мешок.size() && осталось > 0; ++i) {
            ItemStack стек = мешок.getStack(i);
            if (стек.isEmpty() || стек.getItem() != this.отдаюБлок.asItem()) {
                continue;
            }
            int взять = Math.min(стек.getCount(), осталось);
            ItemStack дать = стек.split(взять);
            осталось -= взять;
            if (дать.isEmpty()) {
                continue;
            }
            if (владелец != null && владелец.getServerWorld() == who.getWorld()) {
                владелец.getInventory().offerOrDrop(дать);
            } else {
                who.dropStack(дать);
            }
        }
        this.отдаюБлок = null;
        this.отдаюСколько = 0;
    }

    private static ServerPlayerEntity владелец(BoryaEntity who) {
        UUID ид = who.заказДобычи().хозяин();
        if (ид == null) {
            return null;
        }
        MinecraftServer сервер = who.getServer();
        return сервер == null ? null : сервер.getPlayerManager().getPlayer(ид);
    }

    private void искать(BoryaEntity who, ServerWorld мир, Block нужный) {
        Placed отметки = Placed.of(мир);
        ServerPlayerEntity владелец = ДобычаПоЗаказу.владелец(who);
        BlockPos рядом = владелец != null && владелец.getServerWorld() == who.getWorld() ? владелец.getBlockPos() : null;
        int низМира = мир.getBottomY();
        int верхМира = мир.getTopY();
        int просканировано = 0;
        while (this.сканер != null && this.сканер.hasNext() && просканировано++ < СКАНИРОВАНИЕ_ЗА_ТИК) {
            BlockPos где = this.сканер.next();
            if (где.getY() < низМира || где.getY() >= верхМира) {
                continue;
            }
            if (отметки.есть(где) || this.столб.contains(где) || Compat.smartNpcОхраняемыйБлок(мир, где) || !мир.isChunkLoaded(где.getX() >> 4, где.getZ() >> 4)) {
                continue;
            }
            if (рядом != null && где.getSquaredDistance(рядом) > 1024.0) {
                continue;
            }
            if (мир.getBlockState(где).getBlock() == нужный) {
                BlockPos найден = где.toImmutable();
                // Дерево начинаем снизу: сканер мог задеть ствол посередине.
                if (мир.getBlockState(найден).isIn(net.minecraft.registry.tag.BlockTags.LOGS)) {
                    while (мир.getBlockState(найден.down()).getBlock() == нужный && !this.столб.contains(найден.down())) {
                        найден = найден.down();
                    }
                }
                if (this.цели.contains(найден)) {
                    continue;
                }
                this.цели.add(найден);
                if (!this.сказалЦель) {
                    this.сказалЦель = true;
                    McFriend.LOGGER.info("Боря: заказ — нашёл {} в {}, иду", who.заказДобычи().блок(), где.toShortString());
                }
                // Хватает одной цели: пока идём к ней, сканер запомнил, где
                // остановился, и следующий блок возьмём уже на ходу (issue #21).
                break;
            }
        }
        if (!this.цели.isEmpty()) {
            this.упорядочить(who);
        }
    }

    private static Block блок(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        String полное = id.indexOf(':') < 0 ? "minecraft:" + id : id;
        Identifier и = Identifier.tryParse(полное);
        return и == null ? null : Registries.BLOCK.get(и);
    }
}
