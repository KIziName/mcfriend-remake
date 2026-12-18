/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.LongListIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.food.Food;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Moves;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.ДеревянныеВещи;
import net.donila.friend.task.ЗапасБлоков;
import net.donila.friend.task.Мастерская;
import net.donila.friend.task.Роща;
import net.donila.friend.wood.Axes;
import net.donila.friend.wood.Chops;
import net.donila.friend.wood.Request;
import net.donila.friend.wood.Trees;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ToolItem;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.event.GameEvent;

public final class Wood
implements Task {
    static final int RANK = 2;
    static final double РУКА = 4.5;
    static final double ПОДОЙТИ = 2.5;
    static final int ЖДАТЬ_ТОПОР = 600;
    static final int ЖДАТЬ_ОТВЕТ = 1200;
    static final int РАДИУС = 128;
    public static int радиус = 128;
    static final int ДАЛЬШЕ = 256;
    static final double ТЫ_ДАЛЕКО = 60.0;
    static final double ПОДОШЁЛ = 60.0;
    static final double ДОЖДЬ_ТЫ_РЯДОМ = 16.0;
    static final double ДОМ_ДАЛЕКО = 100.0;
    static final double К_УКРЫТИЮ = 6.0;
    static final int СТОЛБ_МАКС = 32;
    private static final int ВЗМАХ = 5;
    static final double ПЕРЕПОСЛАТЬ_ДАЛЬШЕ = 3.0;
    private Trees.Поиск поиск;
    private int trip = -1;
    private int наверхТрип = -1;
    private long наверхНеДо;
    static final long НАВЕРХ_СНОВА = 1200L;
    private BlockPos послан;
    private long идтиДо;
    private BlockPos стоять;
    private Trees.Дерево дерево;
    private BlockPos рублю;
    private BlockPos бьёт;
    private double сделано;
    private int взмах;
    private BlockPos прыгнулС;
    private boolean сидит;
    private long прыгнулВ;
    private int неНаЗемле;
    private long паузаДо;
    private Vec3d шагОт;
    private Vec3d шагКуда;
    private int шагТик;
    private int шагТиков;
    private final List<ItemEntity> брошено = new ArrayList<ItemEntity>();
    private long бросилВ = -1L;
    private long подбираюДо = -1L;
    private boolean отдатьСнова;
    private int снова;
    private BoryaEntity.Подобрал виделПодобранное;
    private boolean кончил;
    private boolean уступил;
    private Request просьба;
    static final double ДОСТАЁТ_ВЫСОТА = 2.0;
    static final double ДОСТАЁТ_РЯДОМ = 3.0;
    static final double ДОСТАЁТ_ПАУК = 4.0;
    public static int кубикСтенда = 0;
    private Мастерская мастерская;
    private BlockPos свойВерстак;
    private boolean крафтИдёт;
    private int брёвенДоКрафта;
    private int палокДоКрафта;
    private Request.Шаг послеКрафта;
    private long крафтНеРаньше;
    private int крафтНеВышло;
    static final int КРАФТ_ПОПЫТОК = 2;
    static final double ИДУ_ОТОШЁЛ = 1.5;
    static final double СЕБЕ_ТЫ_ДАЛЕКО = 48.0;
    static final int СЕБЕ_БЕЗ_ДОМА = 32;
    private Request переменДля;
    private int виделПеремен;
    private final LongOpenHashSet плохиеМеста = new LongOpenHashSet();
    private int неДошёл;
    private static final Vec3d[] МИМО = new Vec3d[]{new Vec3d(0.35, 0.0, 0.0), new Vec3d(-0.35, 0.0, 0.0), new Vec3d(0.0, 0.0, 0.35), new Vec3d(0.0, 0.0, -0.35), new Vec3d(0.0, 0.35, 0.0), new Vec3d(0.0, -0.35, 0.0)};
    private final Set<BlockPos> недостать = new HashSet<BlockPos>();
    private BlockPos недостатьОткуда;
    public static final String ЗА_МНОЙ = "за мной";
    static final int ПОМОЩЬ_БЕЗ_СЧЁТА = 100000;
    static final int РЯДОМ_С_ТОБОЙ = 16;
    static final double ВИДИТ_РУБКУ = 24.0;
    static final long РУБИШЬ_СЕЙЧАС = 100L;
    static final double УХОДИТ_ДАЛЕКО = 20.0;
    static final int ПОСЛЕ_ЗАГРУЗКИ = 200;
    static final int ДАЛЬШЕ_ОТ_ТЕБЯ = 64;
    private long отказалВСерии = -1L;
    static final double ЖДАТЬ_РЯДОМ = 3.0;
    static final int ПОИСКАТЬ_СНОВА = 40;
    private boolean поискДальше;
    private boolean подождуСказал;
    private long ждуИскатьВ;
    private final List<BlockPos> твоёБрёвна = new ArrayList<BlockPos>();
    static final int ТВОЁ_ВБОК = 2;
    static final int ТВОЁ_ВВЕРХ = 14;
    static final double ШАГ_СКОРОСТЬ = 0.216;
    static final int МОСТ_МАКС = 4;
    private long остатокДо = -1L;
    private BlockPos уОстатка;
    private Object взгляд;
    private Request.Шаг взглядШаг;
    static final double ГЛЯДИТ_НА_ПОДХОДЕ = 32.0;
    static final double СМОТРЕТЬ_НА_ДЕРЕВО = 5.0;
    static final double ДЕРЕВО_ВПЕРЕДИ = 60.0;
    static final int ЗАРАНЕЕ_ОСТАЛОСЬ = 3;
    static final double ВЫШЕ = 1.0;
    static final long ЖДАТЬ_СПУСКА = 1200L;
    static final long ПОПРОБОВАТЬ_СНОВА = 400L;
    private boolean вверхБросал;
    private boolean сказалОтдаю;
    private Vec3d тыГдеБросил;
    static final double ТЫ_НЕ_УБЕЖАЛ = 3.0;
    static final long БРОСИТЬ_НЕ_РАНЬШЕ = 20L;
    static final long БРОСИТЬ_НЕ_ПОЗЖЕ = 40L;
    private long броситьНеРаньше;
    private long броситьНеПозже;
    private long дойтиВ;
    static final double БРОСИТЬ_ОТСЮДА = 5.0;
    private long рядомС = -1L;
    static final int БРОСИТЬ_ЧЕРЕЗ = 20;
    static final int БРОСИТЬ_НА_ХОДУ = 100;
    static final int КТЕБЕ_МАКС = 16;
    static final int КТЕБЕ_ИСКАТЬ = 6;
    static final int ДАЛЕКО_СТОИТ = 40;
    static final int КВЕРХУ_ЖДАТЬ = 600;
    private BlockPos кТебеНиз;
    private int кТебеВерх;
    private long кВерхуС = -1L;
    private long стоитС = -1L;
    private Vec3d стоитГде;
    private long стоитТик = -1L;
    private boolean издали;
    private boolean мешокПолон;
    static final double МЕСТО_РЯДОМ = 16.0;
    private BlockPos сундукКуда;
    private int сундукШаг;
    private boolean домойНекуда;
    private int домойТрип = -1;
    private long домойНеРаньше;
    private int домойПослал;
    static final double ДОМА = 4.0;
    static final double ДОМА_У_СТЕНЫ = 16.0;
    static final int ДОМОЙ_ПОПЫТОК = 5;
    private int лежалоПриВопросе = -1;
    private int заглянуть;
    private static final int ЗАГЛЯНУТЬ_ИДЁТ = 1;
    private static final int ЗАГЛЯНУТЬ_СМОТРИТ = 2;
    private static final int ПУСТО_К_ТЕБЕ = 3;
    private static final double У_СУНДУКА = 5.0;
    private static final long ПУСТО_ИДТИ_ДОЛЬШЕ = 400L;
    private long пустоИдётС = -1L;
    private BlockPos укрытие;

    @Override
    public String name() {
        Request р = this.просьба;
        if (р != null && р.шаг == Request.Шаг.КРАФТ) {
            return "делает топор";
        }
        if (р != null && (р.себе || р.тебе >= 0 && Wood.топорВДеле(р.шаг))) {
            return "рубит себе дерево";
        }
        return "добыть дерево";
    }

    @Override
    public int rank() {
        return 2;
    }

    @Override
    public String doing() {
        Request р = this.просьба;
        if (р == null) {
            return "";
        }
        return switch (р.шаг) {
            default -> throw new MatchException(null, null);
            case Request.Шаг.ТОПОР -> {
                if (р.просилТопор) {
                    yield "ждёт топор";
                }
                yield "идёт просить топор";
            }
            case Request.Шаг.ИСКАТЬ -> {
                if (р.далеко) {
                    yield "ищет лес";
                }
                yield "ищет дерево";
            }
            case Request.Шаг.СПРОСИТЬ -> "спрашивает про твоё дерево";
            case Request.Шаг.ИДТИ -> "идёт к дереву";
            case Request.Шаг.РУБИТЬ -> (р.помощь ? "помогает, " + р.нарублено : "рубит " + р.нарублено + "/" + р.сколько) + (String)(р.столб.isEmpty() ? "" : ", на столбе " + р.столб.size());
            case Request.Шаг.СПУСК -> "слезает";
            case Request.Шаг.ОТДАТЬ -> "несёт тебе";
            case Request.Шаг.СУНДУК -> "несёт в сундук";
            case Request.Шаг.ПРЯТАТЬСЯ -> "прячется от дождя";
            case Request.Шаг.ДОЛОЖИТЬ -> "говорит про сундук";
            case Request.Шаг.ПРИ_ВСТРЕЧЕ -> "отдаёт при встрече";
            case Request.Шаг.МЕСТО -> "ждёт, когда у тебя будет место";
            case Request.Шаг.ЖДАТЬ -> "ждёт тебя";
            case Request.Шаг.КРАФТ -> "делает топор";
        };
    }

    @Override
    public boolean claims(BoryaEntity who) {
        ServerWorld мир;
        Request р;
        block8: {
            block7: {
                р = who.дрова();
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block7;
                мир = (ServerWorld)world;
                if (!who.isSleeping() && !who.вОбмороке()) break block8;
            }
            return false;
        }
        if (р == null) {
            return Wood.помочь(who, мир);
        }
        if (Tiredness.отдыхает(who)) {
            return false;
        }
        if (р.идёт()) {
            return !Sleep.тыЛёг(мир, who) || Wood.наВысоте(р);
        }
        ServerPlayerEntity ты = Wood.кому(who, мир, р);
        if (р.шаг == Request.Шаг.МЕСТО) {
            return ты != null && (double)ты.distanceTo((Entity)who) <= 16.0 && мир.getTime() >= р.ждётДо && Wood.влезетЧтоНесёт(who, ты);
        }
        return ты != null && (double)ты.distanceTo((Entity)who) <= 60.0 && мир.getTime() >= р.неРаньше;
    }

    static boolean отдастСейчас(BoryaEntity who) {
        ServerWorld мир;
        Request р;
        block5: {
            block4: {
                World world;
                р = who.дрова();
                if (р == null || р.идёт() || !((world = who.getWorld()) instanceof ServerWorld)) break block4;
                мир = (ServerWorld)world;
                if (!who.isSleeping() && !who.вОбмороке() && !Tiredness.отдыхает(who)) break block5;
            }
            return false;
        }
        ServerPlayerEntity ты = Wood.кому(who, мир, р);
        if (р.шаг == Request.Шаг.МЕСТО) {
            return ты != null && (double)ты.distanceTo((Entity)who) <= 16.0 && мир.getTime() >= р.ждётДо && Wood.влезетЧтоНесёт(who, ты);
        }
        return р.шаг == Request.Шаг.ПРИ_ВСТРЕЧЕ && ты != null && (double)ты.distanceTo((Entity)who) <= 60.0 && мир.getTime() >= р.неРаньше;
    }

    static boolean наВысоте(Request р) {
        return !р.столб.isEmpty() || !р.мост.isEmpty();
    }

    @Override
    public void begin(BoryaEntity who) {
        boolean таЖе = this.просьба != null && this.просьба == who.дрова();
        this.просьба = who.дрова();
        this.поиск = null;
        this.trip = -1;
        this.наверхТрип = -1;
        this.стоять = null;
        this.дерево = null;
        this.рублю = null;
        this.прыгнулС = null;
        this.шагКуда = null;
        this.сидит = false;
        this.паузаДо = 0L;
        this.брошено.clear();
        this.бросилВ = -1L;
        this.подбираюДо = -1L;
        this.отдатьСнова = false;
        this.снова = 0;
        this.рядомС = -1L;
        this.издали = false;
        this.мешокПолон = false;
        this.остатокДо = -1L;
        this.уОстатка = null;
        this.лежалоПриВопросе = -1;
        this.заглянуть = 0;
        this.пустоИдётС = -1L;
        this.взгляд = null;
        this.взглядШаг = null;
        this.недостать.clear();
        this.недостатьОткуда = null;
        this.поискДальше = false;
        this.подождуСказал = false;
        this.ждуИскатьВ = 0L;
        this.твоёБрёвна.clear();
        this.домойТрип = -1;
        this.стоитТик = -1L;
        this.кВерхуС = -1L;
        this.броситьНеПозже = 0L;
        if (!таЖе) {
            this.сказалОтдаю = false;
            this.виделПодобранное = who.подобрал();
            this.домойНекуда = false;
            this.домойПослал = 0;
            this.кТебеНиз = null;
            this.крафтИдёт = false;
            this.крафтНеВышло = 0;
            this.крафтНеРаньше = 0L;
            this.послеКрафта = null;
        }
        this.кончил = false;
        this.уступил = false;
        Request р = this.просьба;
        if (р != null && (р.шаг == Request.Шаг.МЕСТО || р.шаг == Request.Шаг.ПРИ_ВСТРЕЧЕ)) {
            this.сказалОтдаю = false;
        }
        if (р != null && р.спал && р.идёт()) {
            р.спал = false;
            Remark.сказать(who, Lines.ДРОВА_ДОРУБЛЮ, this);
        }
        if (!(р == null || р.шаг != Request.Шаг.ИДТИ && р.шаг != Request.Шаг.РУБИТЬ || Wood.наВысоте(р))) {
            р.шаг = Request.Шаг.ИДТИ;
        }
        McFriend.LOGGER.info("Боря: дрова — {} ({}/{})", new Object[]{р == null ? "?" : р.шаг, р == null ? 0 : р.нарублено, р == null ? 0 : р.сколько});
    }

    @Override
    public void end(BoryaEntity who) {
        World world = who.getWorld();
        if (world instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            if (this.рублю != null) {
                мир.setBlockBreakingInfo(who.getId(), this.рублю, -1);
            }
        }
        if ((world = who.getWorld()) instanceof ServerWorld) {
            ServerWorld мир2 = (ServerWorld)world;
            this.бросьКрафт(who, мир2);
        }
        this.рублю = null;
        this.прыгнулС = null;
        this.шагКуда = null;
        this.сидит = false;
        if (this.trip >= 0 && who.trip() == this.trip || this.наверхТрип >= 0 && who.trip() == this.наверхТрип) {
            who.stop();
        }
        who.вплавь(false);
        who.hurry(false);
        who.строить(false);
        this.trip = -1;
        this.наверхТрип = -1;
        this.послан = null;
        this.отпуститьВзгляд(who);
        this.взглядШаг = null;
        Wood.убратьТопор(who);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || this.уступил || who.дрова() == null;
    }

    @Override
    public boolean держит(BoryaEntity who) {
        Request р = who.дрова();
        if (р == null || !Wood.наВысоте(р)) {
            return false;
        }
        BlockPos под = who.getBlockPos().down();
        boolean наСтолбе = this.прыгнулС != null || р.столб.contains(под) || р.мост.contains(под);
        return наСтолбе && (this.прыгнулС != null || Wood.достаёт(who) == null);
    }

    static MobEntity достаёт(BoryaEntity who) {
        Enemies враги = who.враги();
        MobEntity крипер = враги.шипит(who, 8.0);
        if (крипер != null) {
            return крипер;
        }
        MobEntity стрелок = враги.стрелок(who);
        if (стрелок != null) {
            return стрелок;
        }
        MobEntity м = враги.нацелился(who);
        if (м == null) {
            return null;
        }
        double поЗемле = Math.hypot(who.getX() - м.getX(), who.getZ() - м.getZ());
        if (м instanceof SpiderEntity && поЗемле <= 4.0) {
            return м;
        }
        double рост = м.getHeight() > 0.0f ? (double)м.getHeight() : 2.0;
        return who.getY() - м.getY() >= рост || поЗемле > 3.0 ? null : м;
    }

    @Override
    public void tick(BoryaEntity who) {
        World world;
        Request р = who.дрова();
        if (р == null || !((world = who.getWorld()) instanceof ServerWorld)) {
            this.кончил = true;
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        this.просьба = р;
        if (who.age < 200 && (р.себе ? мир.getPlayers().isEmpty() : Wood.игрок(мир, р) == null)) {
            return;
        }
        this.подобранное(who, р);
        if (this.шагает(who)) {
            return;
        }
        if (this.держит(who) && this.прыгнулС == null) {
            MobEntity внизу = who.враги().нацелился(who);
            if (внизу != null) {
                if (!this.сидит) {
                    this.сидит = true;
                    McFriend.LOGGER.info("Боря: на столбе, внизу {} — сижу", внизу.getType().getName().getString());
                    Remark.сказать(who, Lines.БОЙ_НА_СТОЛБЕ, this, Enemies.про(внизу));
                }
                Gaze.глазами(who, (Entity)внизу);
                return;
            }
            if (this.сидит) {
                this.сидит = false;
                who.eyes().отпустить();
            }
        }
        if (мир.getTime() < this.паузаДо) {
            return;
        }
        if (р.идёт()) {
            this.бросить(who, мир, р);
            if (this.уступил) {
                return;
            }
        }
        if ((р.себе || р.тебе >= 0 || р.сменилась) && this.себе(who, мир, р)) {
            return;
        }
        this.идуСказать(who, р);
        if (р.шаг != Request.Шаг.КРАФТ && (this.мастерская != null || this.свойВерстак != null)) {
            this.бросьКрафт(who, мир);
        }
        if (р.шаг != this.взглядШаг) {
            this.отпуститьВзгляд(who);
            this.взглядШаг = р.шаг;
        }
        if (!Wood.топорВДеле(р.шаг)) {
            Wood.убратьТопор(who);
        }
        switch (р.шаг) {
            case ТОПОР: {
                this.топор(who, мир, р);
                break;
            }
            case ИСКАТЬ: {
                this.искать(who, мир, р);
                break;
            }
            case СПРОСИТЬ: {
                this.спросить(who, мир, р);
                break;
            }
            case ИДТИ: {
                this.идти(who, мир, р);
                break;
            }
            case РУБИТЬ: {
                this.рубить(who, мир, р);
                break;
            }
            case СПУСК: {
                this.спуск(who, мир, р);
                break;
            }
            case ОТДАТЬ: 
            case ПРИ_ВСТРЕЧЕ: 
            case МЕСТО: {
                this.отдать(who, мир, р);
                break;
            }
            case СУНДУК: {
                this.вСундук(who, мир, р);
                break;
            }
            case ПРЯТАТЬСЯ: {
                this.прятаться(who, мир, р);
                break;
            }
            case ДОЛОЖИТЬ: {
                this.доложить(who, мир, р);
                break;
            }
            case ЖДАТЬ: {
                this.ждать(who, мир, р);
                break;
            }
            case КРАФТ: {
                this.крафт(who, мир, р);
            }
        }
    }

    private void бросить(BoryaEntity who, ServerWorld мир, Request р) {
        if (р.шаг == Request.Шаг.ОТДАТЬ || р.шаг == Request.Шаг.СУНДУК || р.шаг == Request.Шаг.ПРЯТАТЬСЯ) {
            return;
        }
        if (Sleep.тыЛёг(мир, who)) {
            if (Wood.наВысоте(р)) {
                р.шаг = Request.Шаг.СПУСК;
                return;
            }
            р.спал = true;
            this.уступил = true;
            McFriend.LOGGER.info("Боря: дрова — ты лёг, иду спать; утром дорублю ({}/{})", р.нарублено, р.сколько);
            return;
        }
        if (р.помощь && р.заМной && р.бросил.isEmpty() && Wood.ушёлОтРубки(мир, р)) {
            р.бросил = ЗА_МНОЙ;
            р.ушёл = р.взялсяРядом;
            McFriend.LOGGER.info("Боря: дрова — кнопка нажата, ты ушёл: бросаю и догоняю ({})", р.нарублено);
        }
        String почему = "";
        if ("хватит".equals(р.бросил) || "не надо".equals(р.бросил) || ЗА_МНОЙ.equals(р.бросил)) {
            почему = р.бросил;
        } else if (Wood.дождь(мир, who)) {
            почему = "дождь";
        } else if (Tiredness.устал(who)) {
            почему = "устал";
        }
        if (почему.isEmpty() || почему.equals(р.бросил) && р.шаг == Request.Шаг.СПУСК) {
            return;
        }
        if (!почему.equals(р.бросил)) {
            р.бросил = почему;
            McFriend.LOGGER.info("Боря: дрова — бросаю: {} ({}/{})", new Object[]{почему, р.нарублено, р.сколько});
            if ("дождь".equals(почему)) {
                Remark.сказать(who, Lines.ДРОВА_ДОЖДЬ_ПОШЁЛ, this);
            }
        }
        this.отпуститьРубку(who, мир);
        р.шаг = Wood.наВысоте(р) ? Request.Шаг.СПУСК : this.кудаНести(who, мир, р);
    }

    private int вернутьНеУмею(BoryaEntity who, ServerPlayerEntity ты) {
        Inventory мешок = who.bag();
        int вернул = 0;
        for (int i = 0; i < мешок.size(); ++i) {
            ItemStack s = мешок.getStack(i);
            if (Axes.ступень(s) <= 0 || Axes.годится(s)) continue;
            мешок.setStack(i, ItemStack.EMPTY);
            Toss.подНоги((LivingEntity)who, s, ты.getPos());
            ++вернул;
        }
        ItemStack вРуке = who.getMainHandStack();
        if (Axes.ступень(вРуке) > 0 && !Axes.годится(вРуке)) {
            who.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            Toss.подНоги((LivingEntity)who, вРуке, ты.getPos());
            ++вернул;
        }
        return вернул;
    }

    private static boolean топорВДеле(Request.Шаг шаг) {
        return шаг == Request.Шаг.ТОПОР || шаг == Request.Шаг.ИСКАТЬ || шаг == Request.Шаг.СПРОСИТЬ || шаг == Request.Шаг.ИДТИ || шаг == Request.Шаг.РУБИТЬ || шаг == Request.Шаг.СПУСК;
    }

    private static void убратьТопор(BoryaEntity who) {
        ItemStack вРуке = who.getMainHandStack();
        if (Axes.ступень(вРуке) <= 0) {
            return;
        }
        who.setStackInHand(Hand.MAIN_HAND, who.stow(вРуке));
    }

    private void отпуститьРубку(BoryaEntity who, ServerWorld мир) {
        if (this.рублю != null) {
            мир.setBlockBreakingInfo(who.getId(), this.рублю, -1);
            this.рублю = null;
        }
    }

    public static boolean дождь(ServerWorld мир, BoryaEntity who) {
        BlockPos где = who.getBlockPos().up();
        return мир.isRaining() && ((Biome)мир.getBiome(где).value()).getPrecipitation(где) == Biome.Precipitation.RAIN;
    }

    public static boolean будетПроситьТопор(BoryaEntity who) {
        if (!Axes.лучший(who).isEmpty() || Axes.умеет() <= 0) {
            return false;
        }
        Request р = who.дрова();
        if (Wood.добычаТопор(who, р)) {
            Wood.бросьКубик(who, р);
            return р.кубик == 1;
        }
        return true;
    }

    static boolean добычаТопор(BoryaEntity who, Request р) {
        return р != null && !р.помощь && Axes.лучший(who).isEmpty() && Axes.умеет() > 0 && ДеревянныеВещи.добыча();
    }

    static void бросьКубик(BoryaEntity who, Request р) {
        ServerWorld мир;
        World world;
        if (р.кубик != 0) {
            return;
        }
        р.кубик = р.себе || !((world = who.getWorld()) instanceof ServerWorld) || Wood.игрок(мир = (ServerWorld)world, р) == null ? 2 : (кубикСтенда == 1 || кубикСтенда == 2 ? кубикСтенда : (who.getRandom().nextInt(6) == 0 ? 1 : 2));
        McFriend.LOGGER.info("Боря: дрова — топора нет, «Добыча»: {}", (р.кубик == 1 ? "попрошу (1 из 6)" : "сделаю сам в лесу"));
    }

    public static boolean отдастКогдаВылезешь(BoryaEntity who) {
        return who.дрова() != null && who.дом().дом() == null;
    }

    private void топор(BoryaEntity who, ServerWorld мир, Request р) {
        if (р.помощь && Axes.лучший(who).isEmpty()) {
            р.руками = true;
        }
        if (!р.руками && !р.делаетТопор && Wood.добычаТопор(who, р)) {
            Wood.бросьКубик(who, р);
            if (р.кубик == 2) {
                if (ДеревянныеВещи.топорСейчас(who, мир) != null) {
                    р.делаетТопор = true;
                    McFriend.LOGGER.info("Боря: дрова — топора нет: сделаю сам в лесу");
                } else {
                    р.руками = true;
                    McFriend.LOGGER.info("Боря: дрова — топора нет, а лучший здесь не сделать (камня при мне нет): рублю руками, топор потом сразу каменный");
                }
            }
        }
        if (!Axes.лучший(who).isEmpty() || р.руками || р.делаетТопор || Axes.умеет() <= 0) {
            this.решитьСколько(who, р);
            this.своиВМешке(who, р);
            р.шаг = Request.Шаг.ИСКАТЬ;
            this.кКрафту(who, мир, р, Request.Шаг.ИСКАТЬ);
            return;
        }
        ServerPlayerEntity ты = Wood.игрок(мир, р);
        if (ты == null) {
            р.руками = true;
            return;
        }
        if (!р.просилТопор) {
            if (!this.подойти(who, ты.getBlockPos(), 4.0) || !this.видитТебя(who, (PlayerEntity)ты)) {
                return;
            }
            р.просилТопор = true;
            р.вопрос = "топор";
            р.ждётДо = мир.getTime() + 600L;
            int вернул = this.вернутьНеУмею(who, ты);
            Remark.сказать(who, вернул > 0 ? Lines.ДРОВА_НЕ_УМЕЮ : Lines.ДРОВА_НЕТ_ТОПОРА, this);
            McFriend.LOGGER.info("Боря: дрова — топора нет{}, прошу", вернул > 0 ? " (таким не умею, вернул " + вернул + ")" : "");
            return;
        }
        this.смотреть(who, ты.getEyePos());
        if ("руками".equals(р.ответ) || мир.getTime() > р.ждётДо) {
            р.ответ = "";
            р.вопрос = "";
            if (Wood.добычаТопор(who, р) && ДеревянныеВещи.топорСейчас(who, мир) != null) {
                р.делаетТопор = true;
                Remark.сказать(who, Lines.ИНСТР_САМ_ТОПОР, this);
                McFriend.LOGGER.info("Боря: дрова — топора не дали: сделаю сам в лесу");
                return;
            }
            р.руками = true;
            Remark.сказать(who, Lines.ДРОВА_РУКАМИ, this);
            McFriend.LOGGER.info("Боря: дрова — топора не дали, руками");
        }
    }

    private static boolean полезное(ItemStack s) {
        return s.getItem() instanceof ToolItem || Food.edible(s);
    }

    private void решитьСколько(BoryaEntity who, Request р) {
        if (!р.себе) {
            int ступень = р.руками ? 0 : Axes.ступеньУ(who);
            р.сколько = р.помощь ? 100000 : Axes.сколько(ступень, р.выбрано);
        }
        р.вопрос = "";
    }

    private void своиВМешке(BoryaEntity who, Request р) {
        boolean добыча = ДеревянныеВещи.добыча();
        р.своих = добыча ? ДеревянныеВещи.брёвенВМешке(who) : 0;
        int n = р.своихПалок = добыча ? net.donila.friend.box.Box.count(who.bag(), ДеревянныеВещи::палка) : 0;
        if (р.своих > 0 || р.своихПалок > 0) {
            McFriend.LOGGER.info("Боря: дрова — своих в мешке: брёвен {}, палок {} (их не отдам)", р.своих, р.своихПалок);
        }
    }

    private boolean кКрафту(BoryaEntity who, ServerWorld мир, Request р, Request.Шаг после) {
        if (!р.делаетТопор || !Axes.лучший(who).isEmpty() || Wood.наВысоте(р) || this.прыгнулС != null || мир.getTime() < this.крафтНеРаньше || !ДеревянныеВещи.добыча()) {
            return false;
        }
        ДеревянныеВещи.Заказ какой = ДеревянныеВещи.топорСейчас(who, мир);
        if (какой == null) {
            return false;
        }
        List<ДеревянныеВещи.Заказ> топор = List.of(какой);
        ДеревянныеВещи.Дерево есть = ДеревянныеВещи.вМешке(who);
        if (!ДеревянныеВещи.хватит(есть, топор, false) || !ДеревянныеВещи.хватит(есть, топор, true) && ДеревянныеВещи.верстакРядом(мир, who.getBlockPos()) == null && !ДеревянныеВещи.верстакВМешке(who)) {
            return false;
        }
        this.отпуститьРубку(who, мир);
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        this.trip = -1;
        this.послеКрафта = после;
        р.шаг = Request.Шаг.КРАФТ;
        McFriend.LOGGER.info("Боря: дрова — дерева на топор хватает ({}): делаю топор", есть);
        return true;
    }

    private void крафт(BoryaEntity who, ServerWorld мир, Request р) {
        if (this.мастерская == null) {
            BlockPos верстак;
            if (!Axes.лучший(who).isEmpty()) {
                McFriend.LOGGER.info("Боря: дрова — топор уже есть");
                this.учестьКрафт(who, р);
                р.делаетТопор = false;
                this.послеКрафта(р);
                return;
            }
            ДеревянныеВещи.Заказ какой = ДеревянныеВещи.топорСейчас(who, мир);
            if (какой == null) {
                McFriend.LOGGER.info("Боря: дрова — лучший топор здесь уже не сделать: рублю руками");
                this.учестьКрафт(who, р);
                р.делаетТопор = false;
                р.руками = true;
                this.послеКрафта(р);
                return;
            }
            if (!this.крафтИдёт) {
                this.крафтИдёт = true;
                this.брёвенДоКрафта = ДеревянныеВещи.брёвенВМешке(who);
                this.палокДоКрафта = net.donila.friend.box.Box.count(who.bag(), ДеревянныеВещи::палка);
            }
            if ((верстак = ДеревянныеВещи.верстакРядом(мир, who.getBlockPos())) == null) {
                if (!ДеревянныеВещи.верстакВМешке(who) && !ДеревянныеВещи.сделатьВерстак(who, мир)) {
                    this.крафтНеВышел(who, мир, р, "на верстак не хватило досок");
                    return;
                }
                верстак = ДеревянныеВещи.гдеПоставить(мир, who, who.getBlockPos());
                if (верстак == null || !ДеревянныеВещи.поставитьВерстак(who, мир, верстак)) {
                    this.крафтНеВышел(who, мир, р, "верстак поставить негде");
                    return;
                }
                this.свойВерстак = верстак;
            }
            this.мастерская = new Мастерская(верстак, List.of(какой));
            this.мастерская.безФразы = true;
            if (ДеревянныеВещи.тыРядом(who) != null) {
                Remark.сказать(who, Lines.ИНСТР_ТОПОР_В_ЛЕСУ, this);
            }
            McFriend.LOGGER.info("Боря: дрова — делаю топор у верстака {}{}", верстак.toShortString(), (this.свойВерстак != null ? " (свой, поставил)" : ""));
        }
        if (!this.мастерская.тик(who, мир, this)) {
            return;
        }
        boolean сделал = !this.мастерская.сделал.isEmpty();
        String почему = this.мастерская.почему;
        this.мастерская = null;
        this.забратьСвойВерстак(who, мир);
        if (!сделал || Axes.лучший(who).isEmpty()) {
            this.крафтНеВышел(who, мир, р, почему.isEmpty() ? "топора нет" : почему);
            return;
        }
        this.учестьКрафт(who, р);
        р.делаетТопор = false;
        McFriend.LOGGER.info("Боря: дрова — сделал топор в лесу ({}/{})", р.нарублено, р.сколько);
        this.послеКрафта(р);
    }

    private void учестьКрафт(BoryaEntity who, Request р) {
        if (!this.крафтИдёт) {
            return;
        }
        this.крафтИдёт = false;
        int ушло = Math.max(0, this.брёвенДоКрафта - ДеревянныеВещи.брёвенВМешке(who));
        if (!р.себе) {
            int изСвоих = Math.min(р.своих, ушло);
            р.своих -= изСвоих;
            р.нарублено = Math.max(0, р.нарублено - (ушло - изСвоих));
        }
        р.своихПалок = Math.max(0, р.своихПалок + net.donila.friend.box.Box.count(who.bag(), ДеревянныеВещи::палка) - this.палокДоКрафта);
        McFriend.LOGGER.info("Боря: дрова — на топор и верстак ушло брёвен {}", ушло);
    }

    private void крафтНеВышел(BoryaEntity who, ServerWorld мир, Request р, String почему) {
        this.забратьСвойВерстак(who, мир);
        this.учестьКрафт(who, р);
        ++this.крафтНеВышло;
        this.крафтНеРаньше = мир.getTime() + 400L;
        if (this.крафтНеВышло >= 2) {
            р.делаетТопор = false;
            р.руками = true;
        }
        McFriend.LOGGER.info("Боря: дрова — топор в лесу не вышел ({}){}", почему, (р.руками ? ": рублю руками" : ": попробую у другого дерева"));
        this.послеКрафта(р);
    }

    private void послеКрафта(Request р) {
        р.шаг = this.послеКрафта != null ? this.послеКрафта : Request.Шаг.ИДТИ;
        this.послеКрафта = null;
        this.дерево = null;
        this.стоять = null;
    }

    private void забратьСвойВерстак(BoryaEntity who, ServerWorld мир) {
        BlockPos где = this.свойВерстак;
        this.свойВерстак = null;
        if (где == null || !мир.getBlockState(где).isOf(Blocks.CRAFTING_TABLE)) {
            return;
        }
        if (где.getSquaredDistance((Position)who.getPos()) <= 36.0 && ДеревянныеВещи.забратьВерстак(who, мир, где)) {
            McFriend.LOGGER.info("Боря: дрова — забрал свой верстак {}", где.toShortString());
            return;
        }
        who.запасДерева().уличныйВерстак(где);
        McFriend.LOGGER.info("Боря: дрова — свой верстак {} остался, заберу потом", где.toShortString());
    }

    private void бросьКрафт(BoryaEntity who, ServerWorld мир) {
        if (this.мастерская != null) {
            this.мастерская.бросить(who);
            this.мастерская = null;
        }
        this.забратьСвойВерстак(who, мир);
    }

    private void идуСказать(BoryaEntity who, Request р) {
        if (р.идуОткуда == null) {
            return;
        }
        if (!р.себе || Wood.бросил(р) || р.шаг == Request.Шаг.РУБИТЬ || !Wood.топорВДеле(р.шаг)) {
            р.идуОткуда = null;
            return;
        }
        if (р.шаг != Request.Шаг.ИДТИ || Math.hypot(who.getX() - р.идуОткуда.x, who.getZ() - р.идуОткуда.z) < 1.5) {
            return;
        }
        р.идуОткуда = null;
        if (ДеревянныеВещи.тыРядом(who) == null) {
            return;
        }
        Vec3d куда = this.дерево != null ? Vec3d.ofCenter((Vec3i)this.дерево.низ()).add(0.0, 1.0, 0.0) : who.getEyePos().add(Vec3d.fromPolar((float)0.0f, (float)who.getYaw()).multiply(8.0));
        Object знак = new Object();
        who.смотретьПокаГоворит(куда, знак);
        Remark.сказать(who, Lines.ИНСТР_ИДУ, знак);
    }

    private boolean себе(BoryaEntity who, ServerWorld мир, Request р) {
        if (р.сменилась) {
            р.сменилась = false;
            this.поиск = null;
            this.переменДля = null;
            return false;
        }
        if (р.себе && (р.шаг == Request.Шаг.ОТДАТЬ || р.шаг == Request.Шаг.ПРИ_ВСТРЕЧЕ || р.шаг == Request.Шаг.МЕСТО || р.шаг == Request.Шаг.ДОЛОЖИТЬ || р.шаг == Request.Шаг.ЖДАТЬ)) {
            р.шаг = Request.Шаг.СУНДУК;
        }
        if (р.себе && ЗА_МНОЙ.equals(р.бросил) && !Wood.наВысоте(р)) {
            McFriend.LOGGER.info("Боря: дрова себе — «Иди за мной»: бросил ({}/{}), брёвна при мне", р.нарублено, р.сколько);
            this.готово(who, р, true);
            return true;
        }
        if (!Wood.топорВДеле(р.шаг) || Wood.бросил(р)) {
            return false;
        }
        if (р.себе && who.дом().дом() == null && мир.getClosestPlayer((Entity)who, 48.0) == null) {
            McFriend.LOGGER.info("Боря: дрова себе — дома нет, а ты ушёл: бросаю ({}/{})", р.нарублено, р.сколько);
            р.бросил = "хватит";
            return false;
        }
        int перемен = who.запасДерева().перемен();
        if (this.переменДля != р) {
            this.переменДля = р;
            int n = this.виделПеремен = р.переменБыло >= 0 ? р.переменБыло : перемен;
        }
        if (перемен == this.виделПеремен) {
            return false;
        }
        this.виделПеремен = перемен;
        List<ДеревянныеВещи.Заказ> нужны = ДеревянныеВещи.наДерево(who, мир);
        if (р.себе && р.нарублено == 0 && !Wood.наВысоте(р) && ДеревянныеВещи.хватит(ДеревянныеВещи.своё(who, мир, 0), нужны, !ДеревянныеВещи.верстакЕсть(who, мир))) {
            McFriend.LOGGER.info("Боря: дрова себе — пересчёт в голове: на вещи уже хватает, а я ещё не рубил — в лес не иду");
            this.готово(who, р, true);
            return true;
        }
        int ещё = ДеревянныеВещи.брёвенСебе(who, мир, нужны, р.себе ? 0 : Math.max(0, р.тебе));
        if (ещё == 0) {
            McFriend.LOGGER.info("Боря: дрова себе — пересчёт в голове: запаса хватает ({}/{}){}", new Object[]{р.нарублено, р.сколько, р.себе ? ", бросаю" : ", дорублю это дерево и несу тебе"});
            if (р.себе) {
                р.бросил = "хватит";
            } else {
                р.сколько = р.нарублено;
            }
            return false;
        }
        int сколько = р.нарублено + ещё;
        if (сколько != р.сколько) {
            McFriend.LOGGER.info("Боря: дрова себе — пересчёт в голове: {} → {} брёвен ({} нарублено), иду дальше", new Object[]{р.сколько, сколько, р.нарублено});
            р.сколько = сколько;
            р.себеНадо = ещё;
        }
        return false;
    }

    private void себеПослеТвоих(BoryaEntity who, ServerWorld мир, Request р) {
        if (р.себе || р.помощь || р.тебе >= 0 || !ДеревянныеВещи.добыча() || !ЗапасБлоков.днём(мир)) {
            return;
        }
        List<ДеревянныеВещи.Заказ> нужны = ДеревянныеВещи.наДерево(who, мир);
        if (нужны.isEmpty()) {
            return;
        }
        int себе = ДеревянныеВещи.брёвенСебе(who, мир, нужны, р.нарублено);
        if (себе <= 0) {
            return;
        }
        р.тебе = р.нарублено;
        р.себеНадо = себе;
        р.сколько = р.нарублено + себе;
        р.переменБыло = who.запасДерева().перемен();
        McFriend.LOGGER.info("Боря: дрова — твоих {} набрал; рублю себе ещё {} (нужно {})", new Object[]{р.тебе, себе, нужны});
    }

    private void рубитьДальше(BoryaEntity who, ServerWorld мир, Request р) {
        if (р.нарублено >= р.сколько && !Wood.бросил(р)) {
            this.себеПослеТвоих(who, мир, р);
        }
        if (р.нарублено >= р.сколько || Wood.бросил(р)) {
            р.шаг = this.кудаНести(who, мир, р);
            return;
        }
        if (!this.кКрафту(who, мир, р, Request.Шаг.ИСКАТЬ)) {
            р.шаг = Request.Шаг.ИСКАТЬ;
        }
    }

    public static void себеВТвою(BoryaEntity who, Request р, ServerPlayerEntity ты, int выбрано) {
        boolean добыча = ДеревянныеВещи.добыча();
        р.себе = false;
        р.сменилась = true;
        р.чей = ты.getUuid();
        р.откуда = ты.getBlockPos();
        р.выбрано = выбрано;
        р.нарублено = 0;
        р.тебе = -1;
        р.себеНадо = 0;
        р.бросил = "";
        р.далеко = false;
        р.ужеГоворил = false;
        р.своих = добыча ? ДеревянныеВещи.брёвенВМешке(who) : 0;
        р.своихПалок = добыча ? net.donila.friend.box.Box.count(who.bag(), ДеревянныеВещи::палка) : 0;
        р.сколько = Axes.сколько(р.руками ? 0 : Axes.ступеньУ(who), выбрано);
        if (!Wood.топорВДеле(р.шаг) && р.шаг != Request.Шаг.КРАФТ) {
            р.шаг = Wood.наВысоте(р) ? Request.Шаг.СПУСК : Request.Шаг.ИСКАТЬ;
        }
        McFriend.LOGGER.info("Боря: дрова — рубил себе, ты попросил: теперь рублю тебе {} (своих брёвен {}, шаг {})", new Object[]{р.сколько, р.своих, р.шаг});
    }

    public static void себеБросить(BoryaEntity who) {
        Request р = who.дрова();
        if (р == null || !р.себе) {
            return;
        }
        if (!Wood.наВысоте(р)) {
            who.дрова(null);
            McFriend.LOGGER.info("Боря: дрова себе — «Иди за мной»: бросил ({}/{}), брёвна при мне", р.нарублено, р.сколько);
            return;
        }
        р.бросил = ЗА_МНОЙ;
        р.заМной = false;
        McFriend.LOGGER.info("Боря: дрова себе — «Иди за мной»: слезу со столба и брошу");
    }

    private void домойСебе(BoryaEntity who, ServerWorld мир, Request р) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && !this.дошёлДомой(who, мир, дом) && this.домойПослал <= 5) {
            return;
        }
        McFriend.LOGGER.info("Боря: дрова себе — {}: брёвен в мешке {}", (дом == null ? "дома нет, ношу с собой" : "дома"), ДеревянныеВещи.брёвенВМешке(who));
        this.готово(who, р, true);
    }

    static int своихБрёвен(Request р) {
        if (р == null || !ДеревянныеВещи.добыча()) {
            return 0;
        }
        return Math.max(0, р.своих) + (р.тебе >= 0 ? Math.max(0, р.нарублено - р.тебе) : 0);
    }

    static int своихПалок(Request р) {
        return р == null || !ДеревянныеВещи.добыча() ? 0 : Math.max(0, р.своихПалок);
    }

    private static List<ItemStack> отложитьСвои(BoryaEntity who, Request р) {
        ArrayList<ItemStack> отложено = new ArrayList<ItemStack>();
        Wood.отложить(who.bag(), ДеревянныеВещи::бревно, Wood.своихБрёвен(р), отложено);
        Wood.отложить(who.bag(), ДеревянныеВещи::палка, Wood.своихПалок(р), отложено);
        return отложено;
    }

    private static void отложить(Inventory мешок, Predicate<ItemStack> что, int сколько, List<ItemStack> куда) {
        int осталось = сколько;
        for (int i = мешок.size() - 1; i >= 0 && осталось > 0; --i) {
            ItemStack s = мешок.getStack(i);
            if (s.isEmpty() || !что.test(s)) continue;
            int взять = Math.min(осталось, s.getCount());
            куда.add(s.split(взять));
            осталось -= взять;
        }
        мешок.markDirty();
    }

    private static void вернутьСвои(BoryaEntity who, List<ItemStack> отложено) {
        for (ItemStack s : отложено) {
            ItemStack остаток = who.stow(s);
            if (остаток.isEmpty()) continue;
            who.dropStack(остаток);
        }
    }

    static int несётТвоего(BoryaEntity who, Request р) {
        int брёвен = 0;
        int палок = 0;
        int прочего = 0;
        Inventory мешок = who.bag();
        for (int i = 0; i < мешок.size(); ++i) {
            ItemStack s = мешок.getStack(i);
            if (s.isEmpty() || !Wood.упавшееСДерева(s)) continue;
            if (ДеревянныеВещи.бревно(s)) {
                брёвен += s.getCount();
                continue;
            }
            if (ДеревянныеВещи.палка(s)) {
                палок += s.getCount();
                continue;
            }
            прочего += s.getCount();
        }
        return Math.max(0, брёвен - Wood.своихБрёвен(р)) + Math.max(0, палок - Wood.своихПалок(р)) + прочего;
    }

    private void подобранное(BoryaEntity who, Request р) {
        BoryaEntity.Подобрал п = who.подобрал();
        if (п == null || п == this.виделПодобранное) {
            return;
        }
        this.виделПодобранное = п;
        if (п.что().isOf(Items.APPLE)) {
            Remark.сказать(who, Lines.ДРОВА_ЯБЛОКО, this);
            return;
        }
        if (р.шаг != Request.Шаг.ТОПОР || !"топор".equals(р.вопрос) || п.от() == null) {
            return;
        }
        if (Axes.годится(п.что())) {
            if (!who.снаряжение().показать(who, п.что(), п.от(), Lines.ДРОВА_ВЗЯЛ_ТОПОР, Set.of())) {
                Remark.сказать(who, Lines.ДРОВА_ВЗЯЛ_ТОПОР, this);
            }
            McFriend.LOGGER.info("Боря: дрова — ты дал топор: {}", п.что().getItem());
            return;
        }
        if (Axes.ступень(п.что()) > 0) {
            ServerWorld мир;
            boolean подержит = false;
            World world = who.getWorld();
            if (who.getWorld() instanceof ServerWorld) {
                ServerPlayerEntity игрок = Wood.игрок((ServerWorld)who.getWorld(), р);
                if (игрок != null) {
                    подержит = who.снаряжение().подержатьИВернуть(who, п.что(), (PlayerEntity)игрок);
                    if (!подержит) {
                        this.вернутьНеУмею(who, игрок);
                    }
                    игрок.sendMessage((Text)Text.translatable((String)"mcfriend.gear.no_axe").formatted(Formatting.GRAY), false);
                }
            }
            р.ждётДо = who.getWorld().getTime() + 600L;
            if (!подержит) {
                Remark.сказать(who, Lines.ДРОВА_НЕ_УМЕЮ, this);
            }
            McFriend.LOGGER.info("Боря: дрова — ты дал топор {}, таким не умею — {}", п.что().getItem(), (подержит ? "подержу, скажу и верну" : "вернул"));
            return;
        }
        if (!Wood.полезное(п.что())) {
            return;
        }
        р.ждётДо = who.getWorld().getTime() + 600L;
        Remark.сказать(who, Lines.ДРОВА_СПАСИБО_А_ТОПОР, this);
    }

    private void искать(BoryaEntity who, ServerWorld мир, Request р) {
        ServerPlayerEntity serverPlayerEntity;
        if (this.поиск == null && this.наверх(who, мир, р)) {
            return;
        }
        if (р.помощь && this.поиск == null) {
            if (this.сессияКончилась(who, мир, р)) {
                р.шаг = Request.Шаг.ОТДАТЬ;
                return;
            }
            Chops.Рубка ты = Chops.последняя(р.чей);
            this.твоёСейчас(мир, р, ты.где());
            this.поиск = new Trees.Поиск(ты.где(), this.поискДальше ? 64 : 16);
        }
        if (р.помощь && this.подождуСказал && (serverPlayerEntity = Wood.игрок(мир, р)) instanceof ServerPlayerEntity) {
            ServerPlayerEntity тыЖдал = serverPlayerEntity;
            this.смотретьНа(who, (Entity)тыЖдал);
        }
        if (this.поиск == null) {
            BlockPos где = р.далеко ? who.getBlockPos() : р.откуда;
            this.поиск = new Trees.Поиск(где, Wood.радиусПоиска(who, р));
        }
        if (!this.поиск.шаг(мир)) {
            return;
        }
        Trees.Дерево д = this.выбрать(who, мир, р, this.поиск.найдено());
        McFriend.LOGGER.info("Боря: дрова — найдено деревьев {}, негодных {} — выбрал {}", new Object[]{this.поиск.найдено().size(), this.поиск.негодные(), д == null ? "никакое" : String.valueOf(д.порода()) + " у " + д.низ().toShortString() + (д.гигант() ? " (гигант)" : "") + (д.твоё() ? " (твоё)" : "")});
        this.поиск = null;
        if (д == null && р.помощь) {
            if (!this.поискДальше) {
                this.поискДальше = true;
                return;
            }
            this.поискДальше = false;
            if (this.сессияКончилась(who, мир, р) || !this.твоёСтоит(мир)) {
                р.шаг = Request.Шаг.ОТДАТЬ;
                return;
            }
            р.шаг = Request.Шаг.ЖДАТЬ;
            this.ждуИскатьВ = мир.getTime() + 40L;
            return;
        }
        this.поискДальше = false;
        this.подождуСказал = false;
        if (д == null) {
            this.нетДеревьев(who, мир, р);
            return;
        }
        р.дерево = д.низ();
        this.дерево = д;
        this.запомнить(р, д);
        if (р.помощь) {
            this.сказатьПроДерево(who, мир, р, д);
        }
        if (д.твоё() && !р.можноТвоё) {
            р.шаг = Request.Шаг.СПРОСИТЬ;
            return;
        }
        р.шаг = Request.Шаг.ИДТИ;
    }

    private boolean наверх(BoryaEntity who, ServerWorld мир, Request р) {
        if (this.наверхТрип >= 0 && who.trip() == this.наверхТрип) {
            return true;
        }
        BlockPos ноги = who.getBlockPos();
        if (WalkerEntity.выбрался((World)мир, ноги)) {
            if (this.наверхТрип >= 0) {
                who.строить(false);
                this.наверхТрип = -1;
                р.откуда = who.getBlockPos();
                McFriend.LOGGER.info("Боря: дрова — выбрался наверх в {}, ищу дерево отсюда", р.откуда.toShortString());
            }
            return false;
        }
        if (this.наверхТрип >= 0) {
            who.строить(false);
            this.наверхТрип = -1;
            this.наверхНеДо = мир.getTime() + 1200L;
            McFriend.LOGGER.info("Боря: дрова — наверх не выбрался ({}), ищу дерево, как было", who.getBlockPos().toShortString());
            return false;
        }
        if (мир.getTime() < this.наверхНеДо) {
            return false;
        }
        who.вплавь(true);
        who.hurry(true);
        who.строить(true);
        if (!who.выбратьсяНаверх()) {
            who.строить(false);
            this.наверхНеДо = мир.getTime() + 1200L;
            return false;
        }
        this.наверхТрип = who.trip();
        McFriend.LOGGER.info("Боря: дрова — под землёй ({}), сперва наверх", who.getBlockPos().toShortString());
        return true;
    }

    private Trees.Дерево выбрать(BoryaEntity who, ServerWorld мир, Request р, List<Trees.Дерево> найдено) {
        List<Trees.Дерево> обычные;
        List<Trees.Дерево> выбор;
        ArrayList<Trees.Дерево> годные = new ArrayList<Trees.Дерево>();
        for (Trees.Дерево д2 : найдено) {
            if (р.нельзя.contains(д2.низ().asLong()) || !д2.брёвна().stream().noneMatch(б -> р.нельзя.contains(б.asLong()))) continue;
            годные.add(д2);
        }
        Роща роща = who.роща();
        if (!р.помощь && Роща.уДома(who)) {
            List<Trees.Дерево> изРощи = годные.stream().filter(роща::своё).toList();
            if (!изРощи.isEmpty()) {
                годные = new ArrayList<Trees.Дерево>(изРощи);
            }
        }
        выбор = (обычные = годные.stream().filter(д -> !роща.гигант((Trees.Дерево)д)).toList()).isEmpty() ? годные : обычные;
        if (выбор.isEmpty()) {
            return null;
        }
        Set<Block> твоя = Chops.породы(мир, р.чей);
        List<Trees.Дерево> твоейПороды = выбор.stream().filter(д -> твоя.contains(д.порода())).toList();
        if (!твоейПороды.isEmpty()) {
            выбор = твоейПороды;
        } else if (!твоя.isEmpty() && !р.другаяСказал) {
            р.другаяСказал = true;
            Remark.сказать(who, Lines.ДРОВА_ДРУГАЯ_ПОРОДА, this);
        }
        return выбор.stream().min(Comparator.comparingDouble(д -> д.низ().getSquaredDistance((Vec3i)who.getBlockPos()))).orElse(null);
    }

    private static int радиусПоиска(BoryaEntity who, Request р) {
        if (р.далеко) {
            return 64;
        }
        return р.себе && who.дом().дом() == null ? Math.min(радиус, 32) : радиус;
    }

    private void нетДеревьев(BoryaEntity who, ServerWorld мир, Request р) {
        BlockPos лес;
        boolean себеБезДома;
        boolean bl = себеБезДома = р.себе && who.дом().дом() == null;
        if (!р.далеко && !себеБезДома && (лес = Wood.лесПоКарте(мир, р.откуда)) != null) {
            р.далеко = true;
            Remark.сказать(who, Lines.ДРОВА_ИЩУ_ДАЛЬШЕ, this);
            McFriend.LOGGER.info("Боря: дрова — рядом нет, иду к лесу у {}", лес.toShortString());
            if (this.послать(who, лес)) {
                this.идтиДо = мир.getTime() + 2400L;
            }
            return;
        }
        if (р.далеко && this.trip >= 0 && who.trip() == this.trip && мир.getTime() < this.идтиДо) {
            this.паузаДо = мир.getTime() + 40L;
            return;
        }
        McFriend.LOGGER.info("Боря: дрова — деревьев нет и в {} блоках", (себеБезДома ? 32 : 256));
        р.бросил = "нет деревьев";
        if (р.себе) {
            who.запасДерева().нетДеревьев(мир);
            р.шаг = Request.Шаг.СУНДУК;
            return;
        }
        р.шаг = Request.Шаг.ОТДАТЬ;
    }

    static BlockPos лесПоКарте(ServerWorld мир, BlockPos откуда) {
        BlockPos лучший = null;
        double ближе = Double.MAX_VALUE;
        for (int dx = -256; dx <= 256; dx += 16) {
            for (int dz = -256; dz <= 256; dz += 16) {
                BlockPos где;
                RegistryEntry местность;
                double d = Math.hypot(dx, dz);
                if (d > 256.0 || d < 32.0 || d >= ближе || !(местность = мир.getBiome(где = new BlockPos(откуда.getX() + dx, откуда.getY(), откуда.getZ() + dz))).isIn(BiomeTags.IS_FOREST) && !местность.isIn(BiomeTags.IS_TAIGA) && !местность.isIn(BiomeTags.IS_JUNGLE) && !местность.isIn(BiomeTags.IS_SAVANNA)) continue;
                лучший = где;
                ближе = d;
            }
        }
        return лучший;
    }

    private void спросить(BoryaEntity who, ServerWorld мир, Request р) {
        ServerPlayerEntity ты = Wood.игрок(мир, р);
        if (ты == null) {
            this.нельзяЭто(р);
            return;
        }
        if (!"твоё".equals(р.вопрос)) {
            if (!this.подойти(who, ты.getBlockPos(), 4.0) || !this.видитТебя(who, (PlayerEntity)ты)) {
                return;
            }
            р.вопрос = "твоё";
            р.ответ = "";
            р.ждётДо = мир.getTime() + 1200L;
            Remark.сказать(who, Lines.ДРОВА_МОЖНО_ТВОЁ, this);
            McFriend.LOGGER.info("Боря: дрова — спрашиваю про твоё дерево у {}", (р.дерево == null ? "?" : р.дерево.toShortString()));
            return;
        }
        this.смотреть(who, ты.getEyePos());
        if ("можно".equals(р.ответ)) {
            р.можноТвоё = true;
            р.вопрос = "";
            р.ответ = "";
            Remark.сказать(who, Lines.ДРОВА_МОЖНО, this);
            р.шаг = Request.Шаг.ИДТИ;
            return;
        }
        if ("нельзя".equals(р.ответ) || мир.getTime() > р.ждётДо) {
            Remark.сказать(who, Lines.ДРОВА_НЕЛЬЗЯ, this);
            this.нельзяЭто(р);
        }
    }

    private void нельзяЭто(Request р) {
        if (р.дерево != null) {
            р.нельзя.add(р.дерево.asLong());
        }
        р.дерево = null;
        р.брёвнаДерева.clear();
        р.вопрос = "";
        р.ответ = "";
        this.дерево = null;
        р.шаг = Request.Шаг.ИСКАТЬ;
    }

    private void идти(BoryaEntity who, ServerWorld мир, Request р) {
        boolean дошёл;
        if (this.дерево == null) {
            this.дерево = this.изПамяти(мир, р);
            if (this.дерево == null || this.дерево.осталось(мир) == 0) {
                this.нельзяЭто(р);
                return;
            }
        }
        if (this.стоять == null) {
            if (who.отвечает()) {
                return;
            }
            this.стоять = Wood.гдеСтоять(мир, this.дерево, who, this.плохиеМеста);
            if (this.стоять == null) {
                McFriend.LOGGER.info("Боря: дрова — встать у дерева {} негде", this.дерево.низ().toShortString());
                this.нельзяЭто(р);
                return;
            }
            this.отпуститьВзгляд(who);
            if (!this.послать(who, this.стоять)) {
                this.нельзяЭто(р);
                return;
            }
            this.идтиДо = мир.getTime() + 400L + (long)(Math.sqrt(this.стоять.getSquaredDistance((Vec3i)who.getBlockPos())) * 10.0);
            return;
        }
        double доМеста = Math.hypot(who.getX() - ((double)this.стоять.getX() + 0.5), who.getZ() - ((double)this.стоять.getZ() + 0.5));
        boolean идёт = this.trip >= 0 && who.trip() == this.trip;
        boolean bl = дошёл = доМеста < 0.6 && Math.abs(who.getY() - (double)this.стоять.getY()) < 1.0 || !идёт && доМеста < 1.6 && who.isOnGround() && this.следующееБревно(who, мир) != null;
        if (дошёл) {
            who.stop();
            this.trip = -1;
            who.вплавь(false);
            р.шаг = Request.Шаг.РУБИТЬ;
            this.хочуУпавшее(who, мир);
            return;
        }
        if (this.trip >= 0 && who.trip() == this.trip && мир.getTime() < this.идтиДо) {
            Vec3d ствол = Vec3d.ofCenter((Vec3i)this.дерево.низ()).add(0.0, 1.0, 0.0);
            if (доМеста < 5.0 && Gaze.вбокДо((MobEntity)who, ствол) < 60.0) {
                this.смотреть(who, ствол);
            } else {
                this.отпуститьВзгляд(who);
            }
            return;
        }
        who.stop();
        this.trip = -1;
        this.плохиеМеста.add(this.стоять.asLong());
        this.стоять = null;
        if (++this.неДошёл >= 2) {
            McFriend.LOGGER.info("Боря: дрова — до дерева {} не дошёл", this.дерево.низ().toShortString());
            this.неДошёл = 0;
            this.плохиеМеста.clear();
            this.нельзяЭто(р);
        }
    }

    static BlockPos гдеСтоять(ServerWorld мир, Trees.Дерево д, BoryaEntity who, LongOpenHashSet плохие) {
        BlockPos низ = д.низ();
        while (низ.getY() > мир.getBottomY() && мир.getBlockState(низ.down()).getCollisionShape((BlockView)мир, низ.down()).isEmpty()) {
            низ = низ.down();
        }
        ArrayList<BlockPos> ствол = new ArrayList<BlockPos>();
        ствол.add(низ);
        if (д.гигант()) {
            ствол.add(низ.east());
            ствол.add(низ.south());
            ствол.add(низ.east().south());
        }
        int рост = (int)Math.ceil(who.getHeight());
        BlockPos лучшее = null;
        double лучше = Double.MAX_VALUE;
        for (BlockPos б : ствол) {
            for (int dx = -3; dx <= 3; ++dx) {
                for (int dz = -3; dz <= 3; ++dz) {
                    for (int dy = -1; dy <= 1; ++dy) {
                        BlockPos ноги = б.add(dx, dy, dz);
                        if (ствол.contains(ноги.withY(б.getY())) || плохие.contains(ноги.asLong()) || !Wood.можноСтоять(мир, ноги, рост)) continue;
                        double доСтвола = Double.MAX_VALUE;
                        for (BlockPos с : ствол) {
                            доСтвола = Math.min(доСтвола, Math.hypot(ноги.getX() - с.getX(), ноги.getZ() - с.getZ()));
                        }
                        double оценка = доСтвола * 100.0 + Math.sqrt(ноги.getSquaredDistance((Vec3i)who.getBlockPos()));
                        if (!(оценка < лучше)) continue;
                        лучшее = ноги;
                        лучше = оценка;
                    }
                }
            }
        }
        if (лучшее != null && лучше >= 150.0) {
            McFriend.LOGGER.info("Боря: дрова — встать вплотную нельзя ({}), встану в {} от ствола", Wood.почемуНеВплотную(мир, ствол, рост), String.format("%.1f", Math.floor(лучше / 100.0 * 10.0) / 10.0));
        }
        return лучшее;
    }

    static String почемуНеВплотную(ServerWorld мир, List<BlockPos> ствол, int рост) {
        BlockPos б = ствол.get(0);
        for (Direction к : Direction.Type.HORIZONTAL) {
            BlockPos ноги = б.offset(к);
            if (ствол.contains(ноги)) continue;
            return String.valueOf(к) + ": под ногами " + String.valueOf(мир.getBlockState(ноги.down()).getBlock()) + ", в ногах " + String.valueOf(мир.getBlockState(ноги).getBlock()) + ", выше " + String.valueOf(мир.getBlockState(ноги.up()).getBlock()) + ", рост " + рост;
        }
        return "?";
    }

    static boolean можноСтоять(ServerWorld мир, BlockPos ноги, int рост) {
        if (!мир.getBlockState(ноги.down()).isSideSolidFullSquare((BlockView)мир, ноги.down(), Direction.UP)) {
            return false;
        }
        for (int i = 0; i < рост; ++i) {
            BlockState s = мир.getBlockState(ноги.up(i));
            if (s.getCollisionShape((BlockView)мир, ноги.up(i)).isEmpty() && s.getFluidState().isEmpty()) continue;
            return false;
        }
        return true;
    }

    private void хочуУпавшее(BoryaEntity who, ServerWorld мир) {
        if (this.дерево == null) {
            return;
        }
        Box рамка = this.дерево.рамка();
        who.хочу("дерево", лежит -> рамка.contains(лежит.getPos()) && Wood.упавшееСДерева(лежит.getStack()), мир.getTime() + 6000L);
    }

    static boolean упавшееСДерева(ItemStack s) {
        return s.isIn(ItemTags.LOGS) || s.isIn(ItemTags.SAPLINGS) || s.isOf(Items.APPLE) || s.isOf(Items.STICK);
    }

    private void рубить(BoryaEntity who, ServerWorld мир, Request р) {
        if (who.age % 200 == 0 && this.дерево != null) {
            McFriend.LOGGER.info("Боря: дрова — рублю {}/{}: бревно {}, прыжок {}, на земле {}, столб {}, осталось {}, выше есть {}", new Object[]{р.нарублено, р.сколько, this.рублю == null ? "—" : this.рублю.toShortString(), this.прыгнулС != null, who.isOnGround(), р.столб.size(), this.дерево.осталось(мир), this.вышеЕсть(who, мир)});
        }
        if (this.дерево == null) {
            this.дерево = this.изПамяти(мир, р);
            if (this.дерево == null) {
                р.шаг = Wood.наВысоте(р) ? Request.Шаг.СПУСК : Request.Шаг.ИСКАТЬ;
                return;
            }
        }
        this.искатьЗаранее(who, мир, р);
        if (this.прыгнулС != null) {
            this.прыжок(who, мир, р);
            return;
        }
        if (р.делаетТопор && who.age % 10 == 0 && this.кКрафту(who, мир, р, Request.Шаг.ИДТИ)) {
            return;
        }
        if (who.отвечает()) {
            return;
        }
        if (who.роща().гигант(this.дерево) && р.нарублено >= р.сколько) {
            this.деревоКончилось(who, мир, р);
            return;
        }
        if (this.рублю == null) {
            this.рублю = this.следующееБревно(who, мир);
        }
        if (this.рублю == null) {
            if (р.мост.isEmpty() && this.вышеЕсть(who, мир) && р.столб.size() < 32 && this.начатьПрыжок(who, мир, р)) {
                return;
            }
            if (!р.столб.isEmpty() && this.мостик(who, мир, р)) {
                return;
            }
            if (!this.наСвоём(who, р) && this.дерево.осталось(мир) > 0 && this.неДошёл < 2) {
                ++this.неДошёл;
                this.плохиеМеста.add(who.getBlockPos().asLong());
                this.стоять = null;
                р.шаг = Request.Шаг.ИДТИ;
                return;
            }
            this.неДошёл = 0;
            this.плохиеМеста.clear();
            this.деревоКончилось(who, мир, р);
            return;
        }
        BlockState s = мир.getBlockState(this.рублю);
        if (!s.isOf(this.дерево.порода())) {
            мир.setBlockBreakingInfo(who.getId(), this.рублю, -1);
            this.рублю = null;
            return;
        }
        BlockPos мешает = this.наПути(who, мир, this.рублю);
        if (мешает != null) {
            BlockState м = мир.getBlockState(мешает);
            if (Wood.мягкое(мир, мешает, м)) {
                this.удар(who, мир, мешает, м);
                return;
            }
            мир.setBlockBreakingInfo(who.getId(), this.рублю, -1);
            if (м.isOf(this.дерево.порода()) && this.дерево.брёвна().contains(мешает) && !this.недостать.contains(мешает)) {
                this.рублю = мешает;
            } else {
                this.недостать.add(this.рублю);
                this.рублю = null;
            }
            return;
        }
        this.взятьТопор(who);
        if (this.удар(who, мир, this.рублю, s)) {
            this.срубил(who, мир, р);
        }
    }

    private BlockPos следующееБревно(BoryaEntity who, ServerWorld мир) {
        Vec3d глаза = who.getEyePos();
        BlockPos лучшее = null;
        double лучше = Double.MAX_VALUE;
        if (!who.getBlockPos().equals(this.недостатьОткуда)) {
            this.недостать.clear();
            this.недостатьОткуда = who.getBlockPos().toImmutable();
        }
        for (BlockPos б : this.дерево.брёвна()) {
            if (!мир.getBlockState(б).isOf(this.дерево.порода()) || this.недостать.contains(б)) continue;
            double d = глаза.distanceTo(Vec3d.ofCenter((Vec3i)б));
            double оценка = (double)б.getY() * 100.0 + d;
            if (!(d <= 4.5) || !(оценка < лучше) || !this.можноДостать(who, мир, б)) continue;
            лучшее = б;
            лучше = оценка;
        }
        return лучшее;
    }

    private BlockPos наПути(BoryaEntity who, ServerWorld мир, BlockPos цель) {
        boolean своё;
        BlockPos мешает = this.луч(who, мир, цель, Vec3d.ofCenter((Vec3i)цель));
        if (мешает == null) {
            return null;
        }
        BlockState м = мир.getBlockState(мешает);
        boolean bl = своё = this.дерево != null && м.isOf(this.дерево.порода()) && this.дерево.брёвна().contains(мешает);
        if (!Wood.мягкое(мир, мешает, м) && !своё) {
            for (Vec3d сдвиг : МИМО) {
                if (this.луч(who, мир, цель, Vec3d.ofCenter((Vec3i)цель).add(сдвиг)) != null) continue;
                return null;
            }
        }
        return мешает;
    }

    private BlockPos луч(BoryaEntity who, ServerWorld мир, BlockPos цель, Vec3d куда) {
        BlockHitResult луч = мир.raycast(new RaycastContext(who.getEyePos(), куда, RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, (Entity)who));
        if (луч.getType() == HitResult.Type.MISS || луч.getBlockPos().equals(цель)) {
            return null;
        }
        return луч.getBlockPos().toImmutable();
    }

    private boolean можноДостать(BoryaEntity who, ServerWorld мир, BlockPos бревно) {
        BlockPos мешает = this.наПути(who, мир, бревно);
        if (мешает == null) {
            return true;
        }
        BlockState s = мир.getBlockState(мешает);
        return Wood.мягкое(мир, мешает, s) || s.isOf(this.дерево.порода()) && this.дерево.брёвна().contains(мешает);
    }

    static boolean мягкое(ServerWorld мир, BlockPos где, BlockState s) {
        if (Placed.of(мир).есть(где)) {
            return false;
        }
        return s.getBlock() instanceof LeavesBlock || s.isReplaceable() || s.isOf(Blocks.COCOA) || s.isOf(Blocks.MANGROVE_PROPAGULE) || s.isOf(Blocks.MANGROVE_ROOTS) || s.isOf(Blocks.MUDDY_MANGROVE_ROOTS) || s.isOf(Blocks.MOSS_CARPET) || s.isOf(Blocks.SNOW);
    }

    private void запомнить(Request р, Trees.Дерево д) {
        р.брёвнаДерева.clear();
        for (BlockPos б : д.брёвна()) {
            р.брёвнаДерева.add(б.asLong());
        }
        р.деревоГигант = д.гигант();
        р.деревоТвоё = д.твоё();
    }

    private Trees.Дерево изПамяти(ServerWorld мир, Request р) {
        if (р.брёвнаДерева.isEmpty()) {
            Trees.Дерево д = р.дерево == null ? null : Trees.разглядеть(мир, р.дерево, null, р.нарублено > 0);
            if (д != null) {
                this.запомнить(р, д);
            }
            return д;
        }
        ArrayList<BlockPos> стоят = new ArrayList<BlockPos>();
        Block порода = null;
        LongListIterator longListIterator = р.брёвнаДерева.iterator();
        while (longListIterator.hasNext()) {
            long к = (Long)longListIterator.next();
            BlockPos б2 = BlockPos.fromLong((long)к);
            BlockState s = мир.getBlockState(б2);
            if (!Trees.бревно(s) || порода != null && !s.isOf(порода)) continue;
            порода = s.getBlock();
            стоят.add(б2);
        }
        if (стоят.isEmpty()) {
            return null;
        }
        стоят.sort(Comparator.comparingInt((BlockPos б) -> б.getY()).thenComparingInt(б -> б.getX()).thenComparingInt(б -> б.getZ()));
        return new Trees.Дерево((BlockPos)стоят.get(0), порода, List.copyOf(стоят), р.деревоГигант, р.деревоТвоё);
    }

    private boolean вышеЕсть(BoryaEntity who, ServerWorld мир) {
        double голова = who.getEyeY();
        for (BlockPos б : this.дерево.брёвна()) {
            if (!мир.getBlockState(б).isOf(this.дерево.порода()) || !((double)б.getY() + 0.5 > голова) || !(Math.hypot((double)б.getX() + 0.5 - who.getX(), (double)б.getZ() + 0.5 - who.getZ()) <= 4.5)) continue;
            return true;
        }
        return false;
    }

    private void взятьТопор(BoryaEntity who) {
        ItemStack лучший;
        ItemStack вРуке = who.getMainHandStack();
        if (Axes.ступень(вРуке) > 0 && !Axes.годится(вРуке)) {
            Inventory мешок = who.bag();
            for (int i = 0; i < мешок.size(); ++i) {
                if (!мешок.getStack(i).isEmpty()) continue;
                мешок.setStack(i, вРуке);
                who.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
                break;
            }
        }
        if ((лучший = Axes.лучший(who)).isEmpty() || лучший == who.getMainHandStack()) {
            return;
        }
        Inventory мешок = who.bag();
        for (int i = 0; i < мешок.size(); ++i) {
            if (мешок.getStack(i) != лучший) continue;
            ItemStack в_руке = who.getMainHandStack();
            who.setStackInHand(Hand.MAIN_HAND, лучший);
            мешок.setStack(i, в_руке);
            return;
        }
    }

    private boolean удар(BoryaEntity who, ServerWorld мир, BlockPos где, BlockState s) {
        Vec3d середина;
        if (Compat.smartNpcНельзя(who, где)) {
            this.бьёт = null;
            return false;
        }
        if (!где.equals(this.бьёт)) {
            this.бьёт = где.toImmutable();
            this.сделано = 0.0;
            this.взмах = 0;
        }
        Vec3d куда = середина = Vec3d.ofCenter((Vec3i)где);
        if (Math.hypot(середина.x - who.getX(), середина.z - who.getZ()) < 0.3) {
            double поворот = Math.toRadians(who.getHeadYaw());
            куда = new Vec3d(середина.x - Math.sin(поворот) * 0.35, (double)где.getY() + 1.0, середина.z + Math.cos(поворот) * 0.35);
        }
        this.смотреть(who, куда);
        who.eyes().ноги(куда, true);
        if (this.взмах++ % 5 == 0) {
            who.swingHand(Hand.MAIN_HAND);
            BlockSoundGroup звук = s.getSoundGroup();
            мир.playSound(null, где, звук.getHitSound(), SoundCategory.BLOCKS, (звук.getVolume() + 1.0f) / 8.0f, звук.getPitch() * 0.5f);
            мир.spawnParticles((ParticleEffect)new BlockStateParticleEffect(ParticleTypes.BLOCK, s), середина.x, середина.y, середина.z, 6, 0.3, 0.3, 0.3, 0.02);
        }
        double тиков = Math.max(1.0, Breaking.ticks((BlockView)мир, где, s, (LivingEntity)who));
        this.сделано += 1.0 / тиков;
        мир.setBlockBreakingInfo(who.getId(), где, Math.min(9, (int)(this.сделано * 10.0)));
        if (this.сделано < 1.0) {
            return false;
        }
        мир.setBlockBreakingInfo(who.getId(), где, -1);
        мир.breakBlock(где, true, (Entity)who);
        who.подобрать(где);
        this.бьёт = null;
        return true;
    }

    private void срубил(BoryaEntity who, ServerWorld мир, Request р) {
        ItemStack топор;
        this.рублю = null;
        ++р.нарублено;
        for (BlockPos б : this.дерево.брёвна()) {
            if (!мир.getBlockState(б).isOf(this.дерево.порода())) continue;
            р.дерево = б;
            break;
        }
        if (Axes.ступень(топор = who.getMainHandStack()) > 0) {
            топор.damage(1, (LivingEntity)who, EquipmentSlot.MAINHAND);
            if (who.getMainHandStack().isEmpty() && Axes.лучший(who).isEmpty()) {
                р.сколько = Math.min(р.сколько, 16);
                р.бросил = "топор";
                McFriend.LOGGER.info("Боря: дрова — топор сломался, запасного нет ({}/{})", р.нарублено, р.сколько);
            }
        }
    }

    private void деревоКончилось(BoryaEntity who, ServerWorld мир, Request р) {
        McFriend.LOGGER.info("Боря: дрова — дерево у {} всё ({}/{}), осталось брёвен {}{}", new Object[]{this.дерево.низ().toShortString(), р.нарублено, р.сколько, this.дерево.осталось(мир), this.дерево.осталось(мир) == 0 ? "" : " " + String.valueOf(this.дерево.брёвна().stream().filter(б -> мир.getBlockState(б).isOf(this.дерево.порода())).limit(4L).map(Vec3i::toShortString).toList()) + ", стою " + who.getBlockPos().toShortString()});
        who.роща().срубил(мир, this.дерево);
        р.нельзя.add(this.дерево.низ().asLong());
        LongListIterator longListIterator = р.брёвнаДерева.iterator();
        while (longListIterator.hasNext()) {
            long к = (Long)longListIterator.next();
            р.нельзя.add(к);
        }
        р.брёвнаДерева.clear();
        this.дерево = null;
        this.стоять = null;
        р.дерево = null;
        if (Wood.наВысоте(р)) {
            р.шаг = Request.Шаг.СПУСК;
            return;
        }
        if (р.помощь) {
            р.шаг = this.сессияКончилась(who, мир, р) || Wood.бросил(р) ? this.кудаНести(who, мир, р) : Request.Шаг.ИСКАТЬ;
            return;
        }
        this.рубитьДальше(who, мир, р);
    }

    private static boolean бросил(Request р) {
        return !р.бросил.isEmpty() && !"топор".equals(р.бросил);
    }

    private static boolean помочь(BoryaEntity who, ServerWorld мир) {
        if (who.age % 20 != 0) {
            return false;
        }
        Task сейчас = who.tasks().current();
        if (сейчас != null && !(сейчас instanceof NothingToDo) && !(сейчас instanceof Follow) || who.злится() || Tiredness.устал(who) || Wood.дождь(мир, who) || who.ordered()) {
            return false;
        }
        for (ServerPlayerEntity ты : мир.getPlayers()) {
            Chops.Рубка р = Chops.последняя(ты.getUuid());
            if (р == null || мир.getTime() - р.когда() > 100L || р.топор() > 2 || who.squaredDistanceTo(Vec3d.ofCenter((Vec3i)р.где())) > 576.0 || Chops.серия(ты.getUuid()) == who.помощьНеНадо()) continue;
            Request помощь = new Request(ты.getUuid(), р.где());
            помощь.помощь = true;
            помощь.сколько = 100000;
            помощь.заМной = who.switched("ходить за мной");
            if (помощь.заМной) {
                who.flip("ходить за мной", false);
            }
            who.дрова(помощь);
            McFriend.LOGGER.info("Боря: дрова — ты рубишь {} {}, ищу дерево рядом", р.порода(), р.топор() == 0 ? "руками" : "топором " + р.топор());
            return true;
        }
        return false;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static boolean помочьПоКнопке(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) return false;
        ServerWorld мир = (ServerWorld)world;
        if (who.дрова() != null) return false;
        if (who.шахта().заперта()) return false;
        if (!Wood.помочь(who, мир)) return false;
        return true;
    }

    private void сказатьПроДерево(BoryaEntity who, ServerWorld мир, Request р, Trees.Дерево д) {
        boolean далеко;
        ServerPlayerEntity ты = Wood.игрок(мир, р);
        boolean bl = далеко = ты != null && Math.hypot(ты.getX() - (double)д.низ().getX(), ты.getZ() - (double)д.низ().getZ()) > 20.0;
        if (далеко && !р.далекоСказал) {
            р.далекоСказал = true;
            р.взялсяРядом = true;
            who.ответить(Lines.ДРОВА_ДАЛЕКО, (PlayerEntity)ты);
            McFriend.LOGGER.info("Боря: дрова — дерево вдали, говорю и иду");
        } else if (!р.взялсяРядом) {
            р.взялсяРядом = true;
            if (ты != null) {
                who.ответить(Lines.ДРОВА_ПОМОГУ, (PlayerEntity)ты);
            }
        }
    }

    private boolean твоёСтоит(ServerWorld мир) {
        for (BlockPos б : this.твоёБрёвна) {
            if (!Trees.бревно(мир.getBlockState(б))) continue;
            return true;
        }
        return false;
    }

    private void ждать(BoryaEntity who, ServerWorld мир, Request р) {
        ServerPlayerEntity ты = Wood.игрок(мир, р);
        if (ты == null || this.сессияКончилась(who, мир, р) || !this.твоёСтоит(мир)) {
            р.шаг = this.кудаНести(who, мир, р);
            return;
        }
        if (!this.подождуСказал) {
            this.подождуСказал = true;
            long серия = Chops.серия(р.чей);
            if (р.нарублено > 0) {
                Remark.сказать(who, Lines.ДРОВА_ПОДОЖДУ, this);
            } else if (серия != this.отказалВСерии) {
                this.отказалВСерии = серия;
                Remark.сказать(who, Lines.ДРОВА_ДЕРЕВЬЕВ_НЕТ, this);
            }
            McFriend.LOGGER.info("Боря: дрова — помогаю, а деревьев и в {} блоках нет; жду тебя", 64);
        }
        this.смотретьНа(who, (Entity)ты);
        if (мир.getTime() >= this.ждуИскатьВ) {
            this.ждуИскатьВ = мир.getTime() + 40L;
            р.шаг = Request.Шаг.ИСКАТЬ;
            return;
        }
        if (this.подойти(who, ты.getBlockPos(), 3.0) && this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
            this.trip = -1;
        }
    }

    private boolean сессияКончилась(BoryaEntity who, ServerWorld мир, Request р) {
        Chops.Рубка ты = Chops.последняя(р.чей);
        ServerPlayerEntity игрок = Wood.игрок(мир, р);
        return ты == null || игрок == null || мир.getTime() - ты.когда() > 600L || игрок.squaredDistanceTo(Vec3d.ofCenter((Vec3i)ты.где())) > 1024.0;
    }

    private static boolean ушёлОтРубки(ServerWorld мир, Request р) {
        Chops.Рубка рубка = Chops.последняя(р.чей);
        ServerPlayerEntity игрок = Wood.игрок(мир, р);
        return рубка != null && игрок != null && игрок.squaredDistanceTo(Vec3d.ofCenter((Vec3i)рубка.где())) > 1024.0;
    }

    private void твоёСейчас(ServerWorld мир, Request р, BlockPos гдеРубишь) {
        this.твоёБрёвна.clear();
        for (BlockPos p : BlockPos.iterate((BlockPos)гдеРубишь.add(-2, -2, -2), (BlockPos)гдеРубишь.add(2, 14, 2))) {
            if (!Trees.бревно(мир.getBlockState(p)) || this.твоёБрёвна.contains(p)) continue;
            Trees.Дерево твоё = Trees.разглядеть(мир, p.toImmutable(), null, true);
            if (твоё == null) {
                р.нельзя.add(p.asLong());
                continue;
            }
            this.твоёБрёвна.addAll(твоё.брёвна());
            р.нельзя.add(твоё.низ().asLong());
            for (BlockPos б : твоё.брёвна()) {
                р.нельзя.add(б.asLong());
            }
        }
    }

    private boolean начатьПрыжок(BoryaEntity who, ServerWorld мир, Request р) {
        if (!who.isOnGround() && this.неНаЗемле++ < 20) {
            return true;
        }
        this.неНаЗемле = 0;
        BlockPos ноги = who.getBlockPos();
        int рост = (int)Math.ceil(who.getHeight());
        for (int i = 1; i <= рост; ++i) {
            BlockPos над = ноги.up(i);
            BlockState s = мир.getBlockState(над);
            if (s.getBlock() instanceof LeavesBlock) {
                this.удар(who, мир, над, s);
                return true;
            }
            if (s.getCollisionShape((BlockView)мир, над).isEmpty()) continue;
            return false;
        }
        if (Wood.чемСтавить(who, !р.столбКТебе).isEmpty()) {
            McFriend.LOGGER.info("Боря: дрова — столб ставить нечем");
            return false;
        }
        who.stop();
        Vec3d середина = new Vec3d((double)ноги.getX() + 0.5, who.getY(), (double)ноги.getZ() + 0.5);
        if (who.getPos().distanceTo(середина) > 0.05) {
            this.шагнуть(who, мир, середина, false);
            return true;
        }
        who.refreshPositionAndAngles(середина.x, середина.y, середина.z, who.getYaw(), who.getPitch());
        who.getJumpControl().setActive();
        this.прыгнулС = ноги.toImmutable();
        this.прыгнулВ = мир.getTime();
        return true;
    }

    private void прыжок(BoryaEntity who, ServerWorld мир, Request р) {
        boolean долго;
        BlockPos клетка = this.прыгнулС;
        Vec3d v = who.getVelocity();
        who.setVelocity(0.0, v.y, 0.0);
        who.refreshPositionAndAngles((double)клетка.getX() + 0.5, who.getY(), (double)клетка.getZ() + 0.5, who.getYaw(), who.getPitch());
        boolean выше = who.getY() >= (double)клетка.getY() + 1.0;
        boolean bl = долго = мир.getTime() - this.прыгнулВ > 12L;
        if (!выше && !долго) {
            return;
        }
        BlockState вНогах = мир.getBlockState(клетка);
        if (!вНогах.isAir() && вНогах.isReplaceable() && !Compat.smartNpcОхраняемыйБлок(мир, клетка)) {
            мир.breakBlock(клетка, false, (Entity)who);
        }
        if (!мир.getBlockState(клетка).isAir() || !this.поставить(who, мир, клетка, р.столб)) {
            McFriend.LOGGER.info("Боря: дрова — столб: не поставил в {} ({}), выше {}, тиков {}", new Object[]{клетка.toShortString(), мир.getBlockState(клетка).getBlock(), выше, мир.getTime() - this.прыгнулВ});
            this.прыгнулС = null;
            return;
        }
        McFriend.LOGGER.info("Боря: дрова — столб: блок {} в {} ({}, тиков {})", new Object[]{р.столб.size(), клетка.toShortString(), выше ? "в прыжке" : "подставил", мир.getTime() - this.прыгнулВ});
        if (!выше) {
            who.refreshPositionAndAngles((double)клетка.getX() + 0.5, (double)клетка.getY() + 1.0, (double)клетка.getZ() + 0.5, who.getYaw(), who.getPitch());
        }
        this.прыгнулС = null;
        this.паузаДо = мир.getTime() + 4L;
    }

    static ItemStack чемСтавить(BoryaEntity who) {
        return Wood.чемСтавить(who, true);
    }

    static ItemStack чемСтавить(BoryaEntity who, boolean брёвна) {
        int i;
        Inventory мешок = who.bag();
        if (брёвна) {
            for (i = 0; i < мешок.size(); ++i) {
                if (!мешок.getStack(i).isIn(ItemTags.LOGS)) continue;
                return мешок.getStack(i);
            }
        }
        for (i = 0; i < мешок.size(); ++i) {
            ItemStack s = мешок.getStack(i);
            if (!Moves.canLayWith(s) || !брёвна && s.isIn(ItemTags.LOGS)) continue;
            return s;
        }
        return ItemStack.EMPTY;
    }

    static int сколькоНеБрёвен(BoryaEntity who) {
        Inventory мешок = who.bag();
        int n = 0;
        for (int i = 0; i < мешок.size(); ++i) {
            ItemStack s = мешок.getStack(i);
            if (!Moves.canLayWith(s) || s.isIn(ItemTags.LOGS)) continue;
            n += s.getCount();
        }
        return n;
    }

    private boolean безБрёвен() {
        return this.просьба != null && this.просьба.столбКТебе;
    }

    private boolean наСвоём(BoryaEntity who, Request р) {
        BlockPos под = who.getBlockPos().down();
        return р.столб.contains(под) || р.мост.contains(под);
    }

    private void неДерево(Request р, BlockPos где) {
        if (this.дерево != null && this.дерево.брёвна().contains(где)) {
            ArrayList<BlockPos> без = new ArrayList<BlockPos>(this.дерево.брёвна());
            без.remove(где);
            this.дерево = new Trees.Дерево(this.дерево.низ(), this.дерево.порода(), List.copyOf(без), this.дерево.гигант(), this.дерево.твоё());
        }
        р.брёвнаДерева.rem(где.asLong());
    }

    private boolean поставить(BoryaEntity who, ServerWorld мир, BlockPos где, List<BlockPos> куда) {
        Item item;
        if (Compat.smartNpcНельзя(who, где)) {
            return false;
        }
        ItemStack чем = Wood.чемСтавить(who, !this.безБрёвен());
        if (чем.isEmpty() || !((item = чем.getItem()) instanceof BlockItem)) {
            return false;
        }
        BlockItem блок = (BlockItem)item;
        BlockState s = блок.getBlock().getDefaultState();
        мир.setBlockState(где, s, 3);
        мир.playSound(null, где, s.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0f, 0.8f);
        мир.emitGameEvent((RegistryEntry)GameEvent.BLOCK_PLACE, где, GameEvent.Emitter.of((Entity)who, (BlockState)s));
        who.swingHand(Hand.MAIN_HAND);
        чем.decrement(1);
        куда.add(где.toImmutable());
        if (this.просьба != null) {
            this.неДерево(this.просьба, где);
        }
        return true;
    }

    private void спуск(BoryaEntity who, ServerWorld мир, Request р) {
        BlockState s;
        if (this.поиск != null && !this.поиск.готов()) {
            this.поиск.шаг(мир);
        }
        if (!р.мост.isEmpty()) {
            this.назадПоМосту(who, мир, р);
            return;
        }
        if (р.столб.isEmpty()) {
            this.слез(who, мир, р);
            return;
        }
        if (!who.isOnGround()) {
            return;
        }
        BlockPos под = who.getBlockPos().down();
        int i = р.столб.indexOf(под);
        if (i < 0 && р.столбКТебе) {
            BlockPos наВерх = р.столб.get(р.столб.size() - 1).up();
            if (this.кВерхуС < 0L) {
                this.кВерхуС = мир.getTime();
            }
            if (Math.hypot(who.getX() - (double)наВерх.getX() - 0.5, who.getZ() - (double)наВерх.getZ() - 0.5) <= 1.5 && Math.abs(who.getY() - (double)наВерх.getY()) < 0.6) {
                this.шагнуть(who, мир, new Vec3d((double)наВерх.getX() + 0.5, (double)наВерх.getY(), (double)наВерх.getZ() + 0.5), true);
                return;
            }
            if (мир.getTime() - this.кВерхуС < 600L) {
                this.подойти(who, наВерх, 0.45);
                return;
            }
            if (мир.getTime() - this.кВерхуС == 600L) {
                McFriend.LOGGER.info("Боря: дрова — к верху столба не вернуться: разбираю, что достану");
            }
        } else if (i >= 0) {
            this.кВерхуС = -1L;
        }
        if (i < 0) {
            if (this.разобратьСЗемли(who, мир, р)) {
                this.слез(who, мир, р);
            }
            return;
        }
        if (this.рублю == null || !this.рублю.equals(под)) {
            this.рублю = под;
        }
        if ((s = мир.getBlockState(под)).isAir() || this.удар(who, мир, под, s)) {
            р.столб.remove(i);
            this.рублю = null;
        }
    }

    private void шагнуть(BoryaEntity who, ServerWorld мир, Vec3d куда, boolean лицом) {
        who.stop();
        this.trip = -1;
        Vec3d от = who.getPos();
        double вбок = Math.hypot(куда.x - от.x, куда.z - от.z);
        double даль = вбок + Math.abs(куда.y - от.y);
        this.шагОт = от;
        this.шагКуда = куда;
        this.шагТик = 0;
        this.шагТиков = Math.max(2, (int)Math.ceil(даль / 0.144));
        this.паузаДо = мир.getTime() + (long)this.шагТиков + 2L;
        if (лицом && вбок > 0.3) {
            float угол = (float)(Math.atan2(куда.z - от.z, куда.x - от.x) * 57.29577951308232) - 90.0f;
            who.setYaw(угол);
            who.setBodyYaw(угол);
            who.setHeadYaw(угол);
        }
    }

    private boolean шагает(BoryaEntity who) {
        if (this.шагКуда == null) {
            return false;
        }
        ++this.шагТик;
        double t = Math.min(1.0, (double)this.шагТик / (double)this.шагТиков);
        double вбок = Wood.плавно(t);
        double вверх = this.шагКуда.y >= this.шагОт.y ? Wood.плавно(Math.min(1.0, 2.0 * t)) : Wood.плавно(Math.max(0.0, 2.0 * t - 1.0));
        double x = this.шагОт.x + (this.шагКуда.x - this.шагОт.x) * вбок;
        double y = this.шагОт.y + (this.шагКуда.y - this.шагОт.y) * вверх;
        double z = this.шагОт.z + (this.шагКуда.z - this.шагОт.z) * вбок;
        who.setVelocity(Vec3d.ZERO);
        who.setPosition(x, y, z);
        if (t < 1.0) {
            return true;
        }
        this.шагКуда = null;
        this.шагОт = null;
        return false;
    }

    private static double плавно(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    private boolean мостик(BoryaEntity who, ServerWorld мир, Request р) {
        if (р.мост.size() >= 4 || this.дерево == null) {
            return false;
        }
        if (!who.isOnGround()) {
            if (this.неНаЗемле >= 20) {
                McFriend.LOGGER.info("Боря: дрова — мостик: секунду не на земле, стою в {}", who.getPos());
            }
            return this.неНаЗемле++ < 20;
        }
        this.неНаЗемле = 0;
        BlockPos ноги = who.getBlockPos();
        BlockPos цель = null;
        double ближе = Double.MAX_VALUE;
        for (BlockPos б : this.дерево.брёвна()) {
            double d;
            if (!мир.getBlockState(б).isOf(this.дерево.порода()) || Math.abs(б.getY() - ноги.getY()) > 3 || !((d = Math.hypot(б.getX() - ноги.getX(), б.getZ() - ноги.getZ())) < ближе)) continue;
            цель = б;
            ближе = d;
        }
        if (цель == null || ближе < 1.5) {
            if (цель == null && this.дерево.осталось(мир) > 0) {
                McFriend.LOGGER.info("Боря: дрова — мостик: веток на высоте ног ±3 нет (ноги {})", ноги.toShortString());
            } else if (цель != null) {
                McFriend.LOGGER.info("Боря: дрова — мостик: ветка у {} рядом, а не достать", цель.toShortString());
            }
            return false;
        }
        int dx = цель.getX() - ноги.getX();
        int dz = цель.getZ() - ноги.getZ();
        Direction к = Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
        BlockPos куда = ноги.offset(к);
        int рост = (int)Math.ceil(who.getHeight());
        for (int k = 0; k < рост; ++k) {
            BlockPos c = куда.up(k);
            BlockState s = мир.getBlockState(c);
            if (s.getBlock() instanceof LeavesBlock) {
                this.удар(who, мир, c, s);
                return true;
            }
            if (s.getCollisionShape((BlockView)мир, c).isEmpty()) continue;
            McFriend.LOGGER.info("Боря: дрова — мостик: дальше {} ({})", c.toShortString(), s.getBlock());
            return false;
        }
        BlockPos опора = куда.down();
        BlockState под = мир.getBlockState(опора);
        if (под.getBlock() instanceof LeavesBlock) {
            this.удар(who, мир, опора, под);
            return true;
        }
        if (под.isAir() || под.isReplaceable()) {
            if (Compat.smartNpcОхраняемыйБлок(мир, опора)) {
                McFriend.LOGGER.info("Боря: дрова — мостик: {} у соседа SmartNpc, не трогаю", опора.toShortString());
                return false;
            }
            if (!под.isAir()) {
                мир.breakBlock(опора, false, (Entity)who);
            }
            if (!this.поставить(who, мир, опора, р.мост)) {
                return false;
            }
        } else if (!под.isSideSolidFullSquare((BlockView)мир, опора, Direction.UP)) {
            McFriend.LOGGER.info("Боря: дрова — мостик: не на что встать у {} ({})", опора.toShortString(), под.getBlock());
            return false;
        }
        this.шагнуть(who, мир, new Vec3d((double)куда.getX() + 0.5, (double)куда.getY(), (double)куда.getZ() + 0.5), true);
        McFriend.LOGGER.info("Боря: дрова — мостик: блок {} к ветке у {}, шагаю {} тиков", new Object[]{р.мост.size(), цель.toShortString(), this.шагТиков});
        return true;
    }

    private void назадПоМосту(BoryaEntity who, ServerWorld мир, Request р) {
        if (!who.isOnGround()) {
            return;
        }
        BlockPos под = who.getBlockPos().down();
        BlockPos последний = р.мост.get(р.мост.size() - 1);
        if (!р.мост.contains(под) && !р.столб.contains(под)) {
            р.столб.addAll(р.мост);
            р.мост.clear();
            return;
        }
        if (под.equals(последний)) {
            BlockPos назад = р.мост.size() >= 2 ? р.мост.get(р.мост.size() - 2) : (р.столб.isEmpty() ? null : р.столб.get(р.столб.size() - 1));
            if (назад == null) {
                р.столб.addAll(р.мост);
                р.мост.clear();
                return;
            }
            this.шагнуть(who, мир, new Vec3d((double)назад.getX() + 0.5, (double)назад.getY() + 1.0, (double)назад.getZ() + 0.5), true);
            return;
        }
        BlockState s = мир.getBlockState(последний);
        if (s.isAir() || this.удар(who, мир, последний, s)) {
            р.мост.remove(р.мост.size() - 1);
            this.рублю = null;
        }
    }

    private boolean разобратьСЗемли(BoryaEntity who, ServerWorld мир, Request р) {
        boolean дошёл;
        BlockPos цель;
        р.столб.removeIf(б -> мир.getBlockState(б).isAir());
        if (р.столб.isEmpty()) {
            this.остатокДо = -1L;
            this.уОстатка = null;
            return true;
        }
        if (this.остатокДо < 0L) {
            this.остатокДо = мир.getTime() + 400L;
            McFriend.LOGGER.info("Боря: дрова — сбили со столба, разберу остаток с земли ({} бл)", р.столб.size());
        }
        if ((цель = this.достать(who, р.столб)) != null) {
            BlockState s;
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
                this.trip = -1;
            }
            if (this.удар(who, мир, цель, s = мир.getBlockState(цель))) {
                р.столб.remove(цель);
            }
            return false;
        }
        if (this.уОстатка == null) {
            BlockPos низ = р.столб.stream().min(Comparator.comparingInt(Vec3i::getY)).orElseThrow();
            this.уОстатка = Wood.рядомСНизом(мир, низ, who);
        }
        boolean bl = дошёл = this.уОстатка != null && this.подойти(who, this.уОстатка, 0.6);
        if (this.уОстатка == null || мир.getTime() > this.остатокДо || дошёл) {
            McFriend.LOGGER.info("Боря: дрова — остаток столба не достать, оставляю {} бл", р.столб.size());
            р.столб.clear();
            this.остатокДо = -1L;
            this.уОстатка = null;
            return true;
        }
        return false;
    }

    private BlockPos достать(BoryaEntity who, List<BlockPos> что) {
        Vec3d глаза = who.getEyePos();
        return что.stream().filter(б -> глаза.distanceTo(Vec3d.ofCenter((Vec3i)б)) <= 4.5).min(Comparator.comparingInt(Vec3i::getY)).orElse(null);
    }

    private static BlockPos рядомСНизом(ServerWorld мир, BlockPos низ, BoryaEntity who) {
        int рост = (int)Math.ceil(who.getHeight());
        BlockPos лучшее = null;
        double ближе = Double.MAX_VALUE;
        for (Direction к : Direction.Type.HORIZONTAL) {
            for (int dy = -1; dy <= 1; ++dy) {
                double d;
                BlockPos ноги = низ.offset(к).up(dy);
                if (!Wood.можноСтоять(мир, ноги, рост) || !((d = ноги.getSquaredDistance((Vec3i)who.getBlockPos())) < ближе)) continue;
                лучшее = ноги.toImmutable();
                ближе = d;
            }
        }
        return лучшее;
    }

    private void смотреть(BoryaEntity who, Vec3d куда) {
        Gaze.глазами(who, куда);
        this.взгляд = куда;
    }

    private void смотретьНа(BoryaEntity who, Entity кто) {
        Gaze.глазами(who, кто);
        this.взгляд = кто;
    }

    private void отпуститьВзгляд(BoryaEntity who) {
        if (this.взгляд != null) {
            Gaze.отпустить(who, this.взгляд);
            this.взгляд = null;
        }
    }

    private void глядетьНаПодходе(BoryaEntity who, ServerPlayerEntity ты) {
        if ((double)ты.distanceTo((Entity)who) <= 32.0 && who.canSee((Entity)ты) && Gaze.вбокДо((MobEntity)who, ты.getEyePos()) < 60.0) {
            this.смотретьНа(who, (Entity)ты);
        } else {
            this.отпуститьВзгляд(who);
        }
    }

    private void искатьЗаранее(BoryaEntity who, ServerWorld мир, Request р) {
        if (р.помощь || this.дерево == null || who.роща().гигант(this.дерево)) {
            return;
        }
        if (this.поиск == null) {
            int осталось = this.дерево.осталось(мир);
            if (осталось > 3 || р.нарублено + осталось >= р.сколько || !р.бросил.isEmpty() && !"топор".equals(р.бросил)) {
                return;
            }
            BlockPos где = р.далеко ? who.getBlockPos() : р.откуда;
            this.поиск = new Trees.Поиск(где, Wood.радиусПоиска(who, р));
        }
        if (!this.поиск.готов()) {
            this.поиск.шаг(мир);
        }
    }

    private void слез(BoryaEntity who, ServerWorld мир, Request р) {
        if (р.столбКТебе) {
            р.столбКТебе = false;
            this.кВерхуС = -1L;
            if (!this.несётДрова(who)) {
                McFriend.LOGGER.info("Боря: дрова — столб к тебе разобрал, всё");
                this.готово(who, р, true);
                return;
            }
            McFriend.LOGGER.info("Боря: дрова — столб к тебе разобрал, брёвна при мне: {}", (who.дом().дом() != null ? "несу в сундук" : "ношу с собой"));
            р.мимоТебя = true;
            this.вСундукИлиССобой(who, мир, р);
            return;
        }
        if (Sleep.тыЛёг(мир, who)) {
            р.спал = true;
            р.шаг = Request.Шаг.ИДТИ;
            this.уступил = true;
            return;
        }
        this.рубитьДальше(who, мир, р);
    }

    private Request.Шаг кудаНести(BoryaEntity who, ServerWorld мир, Request р) {
        ServerPlayerEntity ты = Wood.кому(who, мир, р);
        HomeMemory.Дом дом = who.дом().дом();
        if (р.себе) {
            return "дождь".equals(р.бросил) && дом != null && Math.hypot(дом.x() - who.getX(), дом.z() - who.getZ()) > 100.0 ? Request.Шаг.ПРЯТАТЬСЯ : Request.Шаг.СУНДУК;
        }
        if ("дождь".equals(р.бросил)) {
            if (ты != null && (double)ты.distanceTo((Entity)who) <= 16.0) {
                return Request.Шаг.ОТДАТЬ;
            }
            if (дом != null && Math.hypot(дом.x() - who.getX(), дом.z() - who.getZ()) <= 100.0) {
                return ты != null && BoryaBed.вДоме(дом, ты.getBlockPos()) ? Request.Шаг.ОТДАТЬ : Request.Шаг.СУНДУК;
            }
            return Request.Шаг.ПРЯТАТЬСЯ;
        }
        if (ты != null && (р.помощь || (double)ты.distanceTo((Entity)who) <= 60.0)) {
            return Request.Шаг.ОТДАТЬ;
        }
        return дом != null ? Request.Шаг.СУНДУК : Request.Шаг.ПРИ_ВСТРЕЧЕ;
    }

    private void отдать(BoryaEntity who, ServerWorld мир, Request р) {
        boolean вверх;
        ServerPlayerEntity ты = Wood.кому(who, мир, р);
        if (р.шаг == Request.Шаг.ОТДАТЬ && who.isTouchingWater() && !Tiredness.устал(who)) {
            who.вплавьДо(мир.getTime() + 40L);
        }
        if (this.бросилВ >= 0L) {
            boolean подбирал;
            if (мир.getTime() - this.бросилВ < 60L) {
                if (ты != null) {
                    this.смотреть(who, ты.getEyePos());
                }
                return;
            }
            if (this.подбираюДо < 0L) {
                McFriend.LOGGER.info("Боря: дрова — брошено {}: {}", this.брошено.size(), this.брошено.stream().map(e -> String.valueOf(e.getStack()) + (String)(e.isAlive() ? " лежит у " + e.getBlockPos().toShortString() : " поднято")).toList());
            }
            this.брошено.removeIf(e -> !e.isAlive());
            boolean bl = подбирал = this.подбираюДо >= 0L;
            if (!(this.брошено.isEmpty() || подбирал && мир.getTime() >= this.подбираюДо)) {
                if (!подбирал) {
                    ArrayList<ItemEntity> лежат = new ArrayList<ItemEntity>(this.брошено);
                    who.хочу("обратно", лежит -> лежат.contains(лежит), мир.getTime() + 600L);
                    this.подбираюДо = мир.getTime() + 200L;
                    this.отдатьСнова = ты != null && this.снова < 2 && лежат.stream().anyMatch(e -> Wood.влезет(ты, e.getStack()));
                    boolean bl2 = this.мешокПолон = ты != null && лежат.stream().noneMatch(e -> Wood.влезет(ты, e.getStack()));
                    if (this.вверхБросал && ты != null) {
                        this.отдатьСнова = false;
                        this.мешокПолон = false;
                        this.спускайся(who, мир, р, ты);
                    } else if (this.отдатьСнова) {
                        ++this.снова;
                        if (this.тыГдеБросил == null || ты.getPos().distanceTo(this.тыГдеБросил) < 3.0) {
                            Remark.сказать(who, Lines.ДРОВА_ОТДАМ_СНОВА, this);
                        }
                        McFriend.LOGGER.info("Боря: дрова — не дотянулся до {} — подберу и отдам ещё раз", лежат.size());
                    } else {
                        Remark.сказать(who, Lines.ДРОВА_НЕ_ПОДНЯЛ, this);
                        McFriend.LOGGER.info("Боря: дрова — ты не поднял {} — подберу", лежат.size());
                    }
                }
                this.подойти(who, this.брошено.get(0).getBlockPos(), 0.6);
                return;
            }
            boolean снова = this.отдатьСнова;
            this.брошено.clear();
            this.бросилВ = -1L;
            this.подбираюДо = -1L;
            this.отдатьСнова = false;
            this.вверхБросал = false;
            if (р.ждуСпускаДо >= 0L) {
                return;
            }
            if (снова) {
                return;
            }
            if (р.столбКТебе && !р.столб.isEmpty()) {
                this.мешокПолон = false;
                р.шаг = Request.Шаг.СПУСК;
                return;
            }
            if (подбирал && this.мешокПолон && this.несётДрова(who)) {
                if (р.заМной) {
                    who.flip("ходить за мной", true);
                    р.заМной = false;
                }
                this.мешокПолон = false;
                р.шаг = Request.Шаг.МЕСТО;
                р.ждётДо = мир.getTime() + 200L;
                this.кончил = true;
                McFriend.LOGGER.info("Боря: дрова — держу у себя, отдам, когда у тебя будет место");
                return;
            }
            this.готово(who, р, !подбирал);
            return;
        }
        if (р.шаг == Request.Шаг.МЕСТО && (ты == null || (double)ты.distanceTo((Entity)who) > 16.0 || !Wood.влезетЧтоНесёт(who, ты))) {
            this.кончил = true;
            return;
        }
        if (р.шаг == Request.Шаг.ПРИ_ВСТРЕЧЕ && (ты == null || (double)ты.distanceTo((Entity)who) > 60.0)) {
            this.кончил = true;
            return;
        }
        if (р.помощь && ты != null && р.шаг == Request.Шаг.ОТДАТЬ && (double)ты.distanceTo((Entity)who) > 60.0 && who.age % 20 == 0 && Teleport.поближе(who, (PlayerEntity)ты)) {
            this.trip = -1;
            this.послан = null;
            р.убежал = true;
        }
        if (ты == null || !р.помощь && (double)ты.distanceTo((Entity)who) > 60.0 && р.шаг == Request.Шаг.ОТДАТЬ) {
            this.кТебеНиз = null;
            if (р.столбКТебе && !р.столб.isEmpty()) {
                р.шаг = Request.Шаг.СПУСК;
                return;
            }
            р.столбКТебе = false;
            р.шаг = who.дом().дом() != null ? Request.Шаг.СУНДУК : Request.Шаг.ПРИ_ВСТРЕЧЕ;
            р.ждуСпускаДо = -1L;
            return;
        }
        if (this.кТебеНиз != null && !this.столбКТебе(who, мир, р, ты)) {
            return;
        }
        if (р.ждуСпускаДо >= 0L) {
            if (мир.getTime() > р.ждуСпускаДо) {
                р.ждуСпускаДо = -1L;
                р.шаг = who.дом().дом() != null ? Request.Шаг.СУНДУК : Request.Шаг.ПРИ_ВСТРЕЧЕ;
                this.отпуститьВзгляд(who);
                McFriend.LOGGER.info("Боря: дрова — не спустился за минуту: {}", (р.шаг == Request.Шаг.СУНДУК ? "несу в сундук" : "ношу с собой, отдам, когда до тебя можно будет дойти"));
                return;
            }
            this.смотретьНа(who, (Entity)ты);
            if (!this.подойтиРаз(who, мир, ты.getBlockPos(), 2.5)) {
                return;
            }
            р.ждуСпускаДо = -1L;
        } else if (!this.подойти(who, ты.getBlockPos(), 2.5)) {
            this.глядетьНаПодходе(who, ты);
            if (р.ждалСпуска) {
                if (this.неПодойти(who, мир, ты)) {
                    this.рядомС = -1L;
                    р.шаг = Request.Шаг.ПРИ_ВСТРЕЧЕ;
                    р.неРаньше = мир.getTime() + 400L;
                    this.кончил = true;
                    McFriend.LOGGER.info("Боря: дрова — до тебя не дойти, ношу с собой, попробую позже");
                }
                return;
            }
            if (!this.неПодойти(who, мир, ты)) {
                if (Math.hypot(ты.getX() - who.getX(), ты.getZ() - who.getZ()) > 5.0 && this.стоитНаМесте(who, мир, 40) && Wood.тупик(who)) {
                    this.кТебеИлиСундук(who, мир, р, ты);
                }
                return;
            }
            this.издали = true;
        }
        this.рядомС = -1L;
        if (this.trip >= 0) {
            who.stop();
            this.trip = -1;
        }
        this.смотреть(who, ты.getEyePos());
        long сейчас = мир.getTime();
        if (this.броситьНеПозже > 0L) {
            if (сейчас < this.броситьНеРаньше || сейчас < this.броситьНеПозже && who.bubble().говорит()) {
                return;
            }
            this.броситьНеПозже = 0L;
        } else if (who.bubble().говорит()) {
            return;
        }
        boolean bl = вверх = ты.getY() - who.getY() > 1.0;
        if (вверх && this.несётДрова(who) && !Toss.можноВверх((LivingEntity)who, ты.getPos())) {
            this.издали = false;
            this.спускайся(who, мир, р, ты);
            return;
        }
        if (!this.сказалОтдаю) {
            this.сказалОтдаю = true;
            Identifier что = this.чтоСказать(who, р, вверх);
            this.издали = false;
            if (что != null && Remark.сказать(who, что, this)) {
                this.броситьНеРаньше = сейчас + 20L;
                this.броситьНеПозже = сейчас + 40L;
                return;
            }
        }
        List<ItemStack> свои = Wood.отложитьСвои(who, р);
        int бросил = вверх ? this.бросьВверх(who, ты) : this.бросьТебе(who, ты);
        Wood.вернутьСвои(who, свои);
        if (вверх && бросил == 0 && this.несётДрова(who)) {
            this.спускайся(who, мир, р, ты);
            return;
        }
        this.вверхБросал = вверх && бросил > 0;
        McFriend.LOGGER.info("Боря: дрова — отдал тебе {} шт. ({}/{}, {})", new Object[]{бросил, р.нарублено, р.сколько, р.бросил.isEmpty() ? "всё" : р.бросил});
        if (бросил == 0) {
            if (р.столбКТебе && !р.столб.isEmpty()) {
                р.шаг = Request.Шаг.СПУСК;
                return;
            }
            this.готово(who, р, true);
            return;
        }
        this.бросилВ = мир.getTime();
        this.тыГдеБросил = ты.getPos();
    }

    private Identifier чтоСказать(BoryaEntity who, Request р, boolean тыВыше) {
        if (р.шаг == Request.Шаг.МЕСТО) {
            return Lines.ДРОВА_МЕСТО_ЕСТЬ;
        }
        if (р.ушёл) {
            р.ушёл = false;
            return this.несётДрова(who) ? Lines.ДРОВА_ТЫ_УШЁЛ : (р.нарублено == 0 ? Lines.ДРОВА_НЕ_УСПЕЛ : null);
        }
        if (р.убежал && this.несётДрова(who)) {
            р.убежал = false;
            return Lines.ДРОВА_ТЫ_УБЕЖАЛ;
        }
        if (р.помощь && !this.несётДрова(who)) {
            return null;
        }
        if ("топор".equals(р.бросил)) {
            return Lines.ДРОВА_ТОПОР_СЛОМАЛСЯ;
        }
        if (this.издали) {
            return тыВыше ? Lines.ДРОВА_БРОСАЮ_СНИЗУ : Lines.ДРОВА_БРОСАЮ_ОТСЮДА;
        }
        if ("нет деревьев".equals(р.бросил) && р.нарублено == 0) {
            return Lines.ДРОВА_НЕ_НАШЁЛ;
        }
        if (р.шаг == Request.Шаг.ПРИ_ВСТРЕЧЕ) {
            return Lines.ДРОВА_ПРИ_ВСТРЕЧЕ;
        }
        if (ЗА_МНОЙ.equals(р.бросил)) {
            return this.несётДрова(who) ? Lines.ДРОВА_ДЕРЖИ : null;
        }
        if ("нет деревьев".equals(р.бросил)) {
            return Lines.ДРОВА_БОЛЬШЕ_НЕТ;
        }
        return switch (р.бросил) {
            case "хватит", "не надо" -> Lines.ДРОВА_ХВАТИТ;
            case "устал" -> {
                if (Tiredness.устал(who)) {
                    yield Lines.ДРОВА_УСТАЛ;
                }
                yield Lines.ДРОВА_ВЫСПАЛСЯ;
            }
            case "дождь" -> Lines.ДРОВА_ДОЖДЬ_ДЕРЖИ;
            case "укрытие" -> Lines.ДРОВА_УКРЫТИЕ_ДЕРЖИ;
            case "из сундука" -> Lines.ДРОВА_ИЗ_СУНДУКА;
            default -> р.помощь ? Lines.ДРОВА_ПОМОГ_ДЕРЖИ : Lines.ДРОВА_ДЕРЖИ;
        };
    }

    private int бросьВверх(BoryaEntity who, ServerPlayerEntity ты) {
        Inventory мешок = who.bag();
        int всего = 0;
        for (int i = 0; i < мешок.size(); ++i) {
            ItemStack s = мешок.getStack(i);
            if (s.isEmpty() || !Wood.упавшееСДерева(s)) continue;
            ItemEntity e = Toss.вверх((LivingEntity)who, s, ты.getPos());
            if (e == null) break;
            мешок.setStack(i, ItemStack.EMPTY);
            всего += s.getCount();
            this.брошено.add(e);
        }
        return всего;
    }

    private void спускайся(BoryaEntity who, ServerWorld мир, Request р, ServerPlayerEntity ты) {
        р.ждалСпуска = true;
        р.ждуСпускаДо = мир.getTime() + 1200L;
        this.дойтиВ = мир.getTime() + 40L;
        this.смотретьНа(who, (Entity)ты);
        Remark.сказать(who, Lines.ДРОВА_СПУСКАЙСЯ, this);
        McFriend.LOGGER.info("Боря: дрова — тебе наверх не докинуть: «спускайся», жду минуту");
    }

    private boolean подойтиРаз(BoryaEntity who, ServerWorld мир, BlockPos куда, double близко) {
        boolean идёт;
        double dz;
        double dx = who.getX() - ((double)куда.getX() + 0.5);
        if (Math.hypot(dx, dz = who.getZ() - ((double)куда.getZ() + 0.5)) <= близко && Math.abs(who.getY() - (double)куда.getY()) < 2.5) {
            return true;
        }
        boolean bl = идёт = this.trip >= 0 && who.trip() == this.trip;
        if (!идёт && мир.getTime() >= this.дойтиВ) {
            this.дойтиВ = мир.getTime() + 40L;
            this.послать(who, куда);
        }
        return false;
    }

    private boolean неПодойти(BoryaEntity who, ServerWorld мир, ServerPlayerEntity ты) {
        double даль = Math.hypot(ты.getX() - who.getX(), ты.getZ() - who.getZ());
        if (даль > 5.0 || !who.isOnGround() || who.вода().мнётся() || !"НЕТ".equals(who.вода().наБерегу())) {
            this.рядомС = -1L;
            return false;
        }
        if (this.рядомС < 0L) {
            this.рядомС = мир.getTime();
        }
        long рядом = мир.getTime() - this.рядомС;
        boolean стоит = this.стоитНаМесте(who, мир, 20);
        if (рядом < 20L || !стоит && рядом < 100L) {
            return false;
        }
        McFriend.LOGGER.info("Боря: дрова — ближе к тебе не подойти, бросаю отсюда ({} бл)", String.format("%.1f", даль));
        return true;
    }

    private boolean стоитНаМесте(BoryaEntity who, ServerWorld мир, int тиков) {
        long сейчас = мир.getTime();
        boolean подряд = this.стоитТик == сейчас - 1L;
        this.стоитТик = сейчас;
        if (who.вода().мнётся() || !подряд || !who.isOnGround() || this.стоитГде == null || who.getPos().distanceTo(this.стоитГде) > 0.5) {
            this.стоитС = сейчас;
            this.стоитГде = who.getPos();
            return false;
        }
        return сейчас - this.стоитС >= (long)тиков;
    }

    private static boolean тупик(BoryaEntity who) {
        return true;
    }

    private void кТебеИлиСундук(BoryaEntity who, ServerWorld мир, Request р, ServerPlayerEntity ты) {
        this.стоитТик = -1L;
        if (р.мимоТебя) {
            McFriend.LOGGER.info("Боря: дрова — до тебя всё ещё не дойти: ношу с собой, попробую позже");
            this.ношуССобой(мир, р);
            return;
        }
        if (р.столбКТебе) {
            this.неВышлоСтолбом(who, мир, р, "с крыши к тебе не дойти");
            return;
        }
        BlockPos низ = Wood.местоДляСтолба(мир, who, ты);
        int высота = низ == null ? 0 : ты.getBlockPos().getY() - низ.getY();
        int блоков = Wood.сколькоНеБрёвен(who);
        if (низ != null && блоков >= высота) {
            McFriend.LOGGER.info("Боря: дрова — до тебя не дойти ({} бл): ставлю столб к тебе у {}, высота {}, блоков {}", new Object[]{Math.round(ты.distanceTo((Entity)who)), низ.toShortString(), высота, блоков});
            р.столбКТебе = true;
            this.кТебеНиз = низ;
            this.кТебеВерх = ты.getBlockPos().getY();
            return;
        }
        McFriend.LOGGER.info("Боря: дрова — до тебя не дойти ({} бл), столб не поставить ({}): {}", new Object[]{Math.round(ты.distanceTo((Entity)who)), низ == null ? "негде" : "блоков " + блоков + " из " + высота, who.дом().дом() != null ? "несу в сундук" : "ношу с собой"});
        р.мимоТебя = true;
        this.вСундукИлиССобой(who, мир, р);
    }

    private boolean столбКТебе(BoryaEntity who, ServerWorld мир, Request р, ServerPlayerEntity ты) {
        if (ты.getBlockPos().getY() < this.кТебеВерх) {
            McFriend.LOGGER.info("Боря: дрова — ты спустился: столб к тебе не нужен");
            this.кТебеНиз = null;
            if (р.столб.isEmpty()) {
                р.столбКТебе = false;
            } else {
                р.шаг = Request.Шаг.СПУСК;
            }
            return false;
        }
        if (this.прыгнулС != null) {
            this.прыжок(who, мир, р);
            return false;
        }
        BlockPos ноги = who.getBlockPos();
        boolean наСтолбе = р.столб.contains(ноги.down());
        if (наСтолбе && ноги.getY() >= this.кТебеВерх) {
            McFriend.LOGGER.info("Боря: дрова — столб к тебе: поднялся ({} бл), иду к тебе", р.столб.size());
            this.кТебеНиз = null;
            this.стоитТик = -1L;
            return true;
        }
        if (!(наСтолбе || ноги.getX() == this.кТебеНиз.getX() && ноги.getZ() == this.кТебеНиз.getZ())) {
            if (this.стоитНаМесте(who, мир, 80) && Wood.тупик(who)) {
                this.неВышлоСтолбом(who, мир, р, "до подножия не дойти");
                return false;
            }
            this.подойти(who, this.кТебеНиз, 0.3);
            return false;
        }
        who.stop();
        this.trip = -1;
        if (!this.начатьПрыжок(who, мир, р)) {
            this.неВышлоСтолбом(who, мир, р, Wood.чемСтавить(who, false).isEmpty() ? "блоки кончились" : "выше не подняться");
        }
        return false;
    }

    private void неВышлоСтолбом(BoryaEntity who, ServerWorld мир, Request р, String почему) {
        McFriend.LOGGER.info("Боря: дрова — столб к тебе не вышел ({}): {}", почему, (р.столб.isEmpty() ? (who.дом().дом() != null ? "несу в сундук" : "ношу с собой") : "разбираю"));
        this.кТебеНиз = null;
        р.мимоТебя = true;
        if (!р.столб.isEmpty()) {
            р.шаг = Request.Шаг.СПУСК;
            return;
        }
        р.столбКТебе = false;
        this.вСундукИлиССобой(who, мир, р);
    }

    private void вСундукИлиССобой(BoryaEntity who, ServerWorld мир, Request р) {
        if (who.дом().дом() != null) {
            р.шаг = Request.Шаг.СУНДУК;
            return;
        }
        this.ношуССобой(мир, р);
    }

    private void ношуССобой(ServerWorld мир, Request р) {
        р.шаг = Request.Шаг.ПРИ_ВСТРЕЧЕ;
        р.неРаньше = мир.getTime() + 400L;
        this.кончил = true;
    }

    static BlockPos местоДляСтолба(ServerWorld мир, BoryaEntity who, ServerPlayerEntity ты) {
        BlockPos б = who.getBlockPos();
        int верх = ты.getBlockPos().getY();
        BlockPos лучшее = null;
        double дешевле = Double.MAX_VALUE;
        for (int dx = -6; dx <= 6; ++dx) {
            block1: for (int dz = -6; dz <= 6; ++dz) {
                for (int dy = 2; dy >= -2; --dy) {
                    double цена;
                    BlockPos низ = б.add(dx, dy, dz);
                    if (!Wood.встать(мир, низ)) continue;
                    int высота = верх - низ.getY();
                    if (высота < 1 || высота > 16 || !Wood.пусто(мир, низ, верх + 1) || !Wood.естьКрыша(мир, низ.withY(верх)) || !((цена = (double)высота * 2.0 + Math.hypot(dx, dz) + 0.5 * Math.hypot(ты.getX() - (double)низ.getX() - 0.5, ты.getZ() - (double)низ.getZ() - 0.5)) < дешевле)) continue block1;
                    дешевле = цена;
                    лучшее = низ.toImmutable();
                    continue block1;
                }
            }
        }
        return лучшее;
    }

    private static boolean встать(ServerWorld мир, BlockPos ноги) {
        BlockPos под = ноги.down();
        return мир.getBlockState(под).isSideSolidFullSquare((BlockView)мир, под, Direction.UP) && Wood.проходимо(мир, ноги) && Wood.проходимо(мир, ноги.up());
    }

    private static boolean проходимо(ServerWorld мир, BlockPos p) {
        BlockState s = мир.getBlockState(p);
        return s.getCollisionShape((BlockView)мир, p).isEmpty() && s.getFluidState().isEmpty();
    }

    private static boolean пусто(ServerWorld мир, BlockPos низ, int доY) {
        for (int y = низ.getY(); y <= доY; ++y) {
            if (Wood.проходимо(мир, низ.withY(y))) continue;
            return false;
        }
        return true;
    }

    private static boolean естьКрыша(ServerWorld мир, BlockPos верх) {
        for (Direction к : Direction.Type.HORIZONTAL) {
            if (!Wood.встать(мир, верх.offset(к))) continue;
            return true;
        }
        return false;
    }

    private boolean несётДрова(BoryaEntity who) {
        return Wood.несётТвоего(who, who.дрова()) > 0;
    }

    private static boolean влезетЧтоНесёт(BoryaEntity who, ServerPlayerEntity ты) {
        if (Wood.несётТвоего(who, who.дрова()) <= 0) {
            return false;
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack s = who.bag().getStack(i);
            if (s.isEmpty() || !Wood.упавшееСДерева(s) || !Wood.влезет(ты, s)) continue;
            return true;
        }
        return false;
    }

    private static boolean влезет(ServerPlayerEntity ты, ItemStack s) {
        return ты.getInventory().getEmptySlot() >= 0 || ты.getInventory().getOccupiedSlotWithRoomForStack(s) >= 0;
    }

    private int бросьТебе(BoryaEntity who, ServerPlayerEntity ты) {
        Inventory мешок = who.bag();
        int всего = 0;
        for (int i = 0; i < мешок.size(); ++i) {
            ItemStack s = мешок.getStack(i);
            if (s.isEmpty() || !Wood.упавшееСДерева(s)) continue;
            ItemStack вРуку = s.copy();
            мешок.setStack(i, ItemStack.EMPTY);
            всего += вРуку.getCount();
            ItemEntity e = Toss.подНоги((LivingEntity)who, вРуку, ты.getPos());
            if (e == null) continue;
            this.брошено.add(e);
        }
        return всего;
    }

    private void готово(BoryaEntity who, Request р, boolean чисто) {
        if (р.заМной) {
            who.flip("ходить за мной", true);
        }
        who.дрова(null);
        this.кончил = true;
        McFriend.LOGGER.info("Боря: дрова — просьба кончилась{}", (чисто ? "" : " (не всё ты поднял)"));
    }

    private boolean дошёлДомой(BoryaEntity who, ServerWorld мир, HomeMemory.Дом дом) {
        double отДома = Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z());
        if (отДома <= 4.0 || BoryaBed.вДоме(дом, who.getBlockPos())) {
            this.домойТрип = -1;
            return true;
        }
        if (this.домойТрип >= 0 && who.trip() == this.домойТрип) {
            return false;
        }
        if (this.домойТрип >= 0 && отДома <= 16.0) {
            this.домойТрип = -1;
            return true;
        }
        if (мир.getTime() >= this.домойНеРаньше) {
            ++this.домойПослал;
            this.домойНеРаньше = мир.getTime() + 40L;
            this.домойТрип = this.послать(who, BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z())) ? who.trip() : -1;
        }
        return false;
    }

    private void вСундук(BoryaEntity who, ServerWorld мир, Request р) {
        HomeMemory.Дом дом = who.дом().дом();
        if (р.себе) {
            this.домойСебе(who, мир, р);
            return;
        }
        if (дом == null) {
            р.шаг = Request.Шаг.ПРИ_ВСТРЕЧЕ;
            return;
        }
        ServerPlayerEntity ты = Wood.кому(who, мир, р);
        if (!(р.мимоТебя || "дождь".equals(р.бросил) || this.сундукКуда != null && this.сундукШаг != 0 || ты == null || !((double)ты.distanceTo((Entity)who) <= 60.0))) {
            McFriend.LOGGER.info("Боря: дрова — нёс в сундук, а ты в {} бл: несу тебе", Math.round(ты.distanceTo((Entity)who)));
            this.сундукКуда = null;
            р.шаг = Request.Шаг.ОТДАТЬ;
            return;
        }
        if (!р.мимоТебя && ты != null && BoryaBed.вДоме(дом, ты.getBlockPos()) && (double)ты.distanceTo((Entity)who) <= 60.0) {
            р.шаг = Request.Шаг.ОТДАТЬ;
            return;
        }
        if (this.сундукКуда == null) {
            if (this.домойНекуда) {
                if (this.домойПослал > 5) {
                    McFriend.LOGGER.info("Боря: дрова — домой не дойти: ношу с собой");
                    this.домойНекуда = false;
                    this.домойПослал = 0;
                    р.шаг = Request.Шаг.ПРИ_ВСТРЕЧЕ;
                    return;
                }
                if (!this.дошёлДомой(who, мир, дом)) {
                    return;
                }
                this.домойНекуда = false;
                this.домойПослал = 0;
            }
            this.сундукКуда = Wood.сундукВДоме(мир, дом, who);
            if (this.сундукКуда == null) {
                if (!this.дошёлДомой(who, мир, дом)) {
                    this.домойНекуда = true;
                    McFriend.LOGGER.info("Боря: дрова — в доме нет сундука с местом: несу домой, там решу");
                    return;
                }
                McFriend.LOGGER.info("Боря: дрова — дома, сундука с местом нет, тебя нет: ношу с собой, жду у дома");
                р.шаг = Request.Шаг.ПРИ_ВСТРЕЧЕ;
                return;
            }
            this.сундукШаг = 0;
        }
        if (this.сундукШаг == 0) {
            if (!this.подойти(who, this.сундукКуда, 1.8)) {
                if (this.стоитНаМесте(who, мир, 80) && Wood.тупик(who)) {
                    McFriend.LOGGER.info("Боря: дрова — до сундука у {} не дойти: ношу с собой", this.сундукКуда.toShortString());
                    this.сундукКуда = null;
                    this.ношуССобой(мир, р);
                }
                return;
            }
            who.stop();
            this.смотреть(who, Vec3d.ofCenter((Vec3i)this.сундукКуда));
            net.donila.friend.box.Box.open((World)мир, this.сундукКуда);
            this.сундукШаг = 1;
            this.паузаДо = мир.getTime() + 10L;
            return;
        }
        if (this.сундукШаг == 1) {
            int брёвен;
            Inventory ящик = net.donila.friend.box.Box.at((World)мир, this.сундукКуда);
            List<ItemStack> свои = Wood.отложитьСвои(who, р);
            int n = брёвен = ящик == null ? 0 : net.donila.friend.box.Box.move(who.bag(), ящик, s -> s.isIn(ItemTags.LOGS), Integer.MAX_VALUE);
            if (ящик != null) {
                net.donila.friend.box.Box.move(who.bag(), ящик, Wood::упавшееСДерева, Integer.MAX_VALUE);
            }
            Wood.вернутьСвои(who, свои);
            who.swingHand(Hand.MAIN_HAND);
            р.сундук = this.сундукКуда;
            р.вСундуке += брёвен;
            this.сундукШаг = 2;
            this.паузаДо = мир.getTime() + 10L;
            McFriend.LOGGER.info("Боря: дрова — положил в сундук {} брёвен у {}", брёвен, this.сундукКуда.toShortString());
            return;
        }
        net.donila.friend.box.Box.close((World)мир, this.сундукКуда);
        this.сундукКуда = null;
        if (р.заМной) {
            who.flip("ходить за мной", true);
            р.заМной = false;
        }
        р.шаг = р.вСундуке > 0 ? Request.Шаг.ДОЛОЖИТЬ : Request.Шаг.ПРИ_ВСТРЕЧЕ;
        р.вопрос = "";
        this.кончил = true;
    }

    static BlockPos сундукВДоме(ServerWorld мир, HomeMemory.Дом дом, BoryaEntity who) {
        BlockPos лучший = null;
        double ближе = Double.MAX_VALUE;
        int cx = (int)Math.floor(дом.x());
        int cz = (int)Math.floor(дом.z());
        int видел = 0;
        int вне = 0;
        for (BlockPos p : net.donila.friend.box.Сундуки.вРядом(мир, cx, cz, 24, дом.низ() - 1, дом.верх() + 1)) {
            double d;
            if (net.donila.friend.box.Box.trapped((World)мир, p)) {
                continue;
            }
            ++видел;
            if (!BoryaBed.вДоме(дом, p)) {
                ++вне;
                continue;
            }
            Inventory ящик = net.donila.friend.box.Box.at((World)мир, p);
            if (ящик == null || !Wood.естьМесто(ящик, who.bag()) || !((d = p.getSquaredDistance((Vec3i)who.getBlockPos())) < ближе)) {
                continue;
            }
            лучший = p.toImmutable();
            ближе = d;
        }
        if (лучший == null) {
            McFriend.LOGGER.info("Боря: дрова — сундуков у дома {}, вне дома {}; дом {}–{} по высоте, середина {}, {}", new Object[]{видел, вне, дом.низ(), дом.верх(), String.format("%.1f", дом.x()), String.format("%.1f", дом.z())});
        }
        return лучший;
    }

    static boolean естьМесто(Inventory ящик, Inventory мешок) {
        for (int j = 0; j < мешок.size(); ++j) {
            ItemStack бревно = мешок.getStack(j);
            if (бревно.isEmpty() || !бревно.isIn(ItemTags.LOGS)) continue;
            for (int i = 0; i < ящик.size(); ++i) {
                ItemStack s = ящик.getStack(i);
                if (!s.isEmpty() && (!ItemStack.areItemsAndComponentsEqual((ItemStack)s, (ItemStack)бревно) || s.getCount() >= s.getMaxCount())) continue;
                return true;
            }
        }
        return false;
    }

    private void доложить(BoryaEntity who, ServerWorld мир, Request р) {
        ServerPlayerEntity ты = Wood.кому(who, мир, р);
        if (ты == null) {
            this.кончил = true;
            return;
        }
        if ("отдай".equals(р.ответ)) {
            this.изСундука(who, мир, р);
            return;
        }
        if ("пусть".equals(р.ответ)) {
            if (this.заглянуть == 2 && р.сундук != null) {
                net.donila.friend.box.Box.close((World)мир, р.сундук);
            }
            McFriend.LOGGER.info("Боря: дрова — пусть лежит в сундуке");
            who.дрова(null);
            this.кончил = true;
            return;
        }
        if (!"сундук".equals(р.вопрос)) {
            if ((double)ты.distanceTo((Entity)who) > 60.0) {
                this.кончил = true;
                return;
            }
            if (!this.подойти(who, ты.getBlockPos(), 3.5)) {
                if (this.стоитНаМесте(who, мир, 40) && Wood.тупик(who)) {
                    McFriend.LOGGER.info("Боря: дрова — сказать про сундук: до тебя не дойти, скажу позже");
                    р.неРаньше = мир.getTime() + 400L;
                    this.кончил = true;
                }
                return;
            }
            if (!this.видитТебя(who, (PlayerEntity)ты)) {
                return;
            }
            who.stop();
            this.лежалоПриВопросе = Wood.брёвенВСундуке(мир, р);
            р.вопрос = "сундук";
            р.ждётДо = мир.getTime() + 1200L;
            Remark.сказать(who, Lines.ДРОВА_В_СУНДУКЕ, this);
            return;
        }
        if (this.заглянуть != 0) {
            this.заглянуть(who, мир, р, ты);
            return;
        }
        this.смотреть(who, ты.getEyePos());
        if (мир.getTime() % 10L == 0L && this.тыБрал(мир, р, ты)) {
            McFriend.LOGGER.info("Боря: дрова — ты брал из сундука, пока я спрашивал: загляну");
            this.отпуститьВзгляд(who);
            this.заглянуть = 1;
            return;
        }
        if (мир.getTime() > р.ждётДо) {
            who.дрова(null);
            this.кончил = true;
        }
    }

    private static int брёвенВСундуке(ServerWorld мир, Request р) {
        Inventory ящик;
        Inventory inventory = ящик = р.сундук == null ? null : net.donila.friend.box.Box.at((World)мир, р.сундук);
        if (ящик == null) {
            return -1;
        }
        int всего = 0;
        for (int i = 0; i < ящик.size(); ++i) {
            if (!ящик.getStack(i).isIn(ItemTags.LOGS)) continue;
            всего += ящик.getStack(i).getCount();
        }
        return всего;
    }

    private boolean тыБрал(ServerWorld мир, Request р, ServerPlayerEntity ты) {
        if (р.сундук == null || this.лежалоПриВопросе < 0 || ты.squaredDistanceTo(Vec3d.ofCenter((Vec3i)р.сундук)) > 25.0) {
            return false;
        }
        int сейчас = Wood.брёвенВСундуке(мир, р);
        return сейчас >= 0 && сейчас < this.лежалоПриВопросе;
    }

    private void заглянуть(BoryaEntity who, ServerWorld мир, Request р, ServerPlayerEntity ты) {
        switch (this.заглянуть) {
            case 1: {
                if (р.сундук == null || net.donila.friend.box.Box.at((World)мир, р.сундук) == null) {
                    this.заглянуть = 0;
                    return;
                }
                if (!this.подойти(who, р.сундук, 1.8)) {
                    return;
                }
                who.stop();
                net.donila.friend.box.Box.open((World)мир, р.сундук);
                this.смотреть(who, Vec3d.ofCenter((Vec3i)р.сундук));
                this.заглянуть = 2;
                this.паузаДо = мир.getTime() + 10L;
                break;
            }
            case 2: {
                net.donila.friend.box.Box.close((World)мир, р.сундук);
                int осталось = Wood.брёвенВСундуке(мир, р);
                if (осталось == 0) {
                    McFriend.LOGGER.info("Боря: дрова — заглянул в сундук: пусто, ты уже забрал");
                    this.заглянуть = 3;
                    return;
                }
                McFriend.LOGGER.info("Боря: дрова — заглянул в сундук: осталось {}", осталось);
                р.вСундуке = Math.min(р.вСундуке, Math.max(осталось, 0));
                this.лежалоПриВопросе = осталось;
                this.заглянуть = 0;
                break;
            }
            case 3: {
                this.пустоКТебе(who, мир, ты);
                break;
            }
            default: {
                this.заглянуть = 0;
            }
        }
    }

    private void пустоКТебе(BoryaEntity who, ServerWorld мир, ServerPlayerEntity ты) {
        long сейчас = мир.getTime();
        if (this.пустоИдётС < 0L) {
            this.пустоИдётС = сейчас;
        }
        if (ты != null && (double)ты.distanceTo((Entity)who) > 3.5 && сейчас - this.пустоИдётС < 400L && !this.подойти(who, ты.getBlockPos(), 3.5)) {
            return;
        }
        who.stop();
        if (ты != null) {
            this.смотреть(who, ты.getEyePos());
        }
        McFriend.LOGGER.info("Боря: дрова — сундук пуст, сказал тебе");
        Remark.сказать(who, Lines.ДРОВА_ТЫ_ЗАБРАЛ, this);
        who.дрова(null);
        this.кончил = true;
        this.пустоИдётС = -1L;
        this.заглянуть = 0;
    }

    private void изСундука(BoryaEntity who, ServerWorld мир, Request р) {
        if (this.сундукШаг == 13) {
            this.пустоКТебе(who, мир, Wood.кому(who, мир, р));
            if (this.кончил) {
                this.сундукШаг = 0;
            }
            return;
        }
        if (р.сундук == null) {
            р.шаг = Request.Шаг.ОТДАТЬ;
            return;
        }
        if (this.сундукШаг < 10) {
            this.сундукШаг = 10;
            this.отпуститьВзгляд(who);
        }
        if (this.сундукШаг == 10) {
            if (!this.подойти(who, р.сундук, 1.8)) {
                return;
            }
            who.stop();
            net.donila.friend.box.Box.open((World)мир, р.сундук);
            this.смотреть(who, Vec3d.ofCenter((Vec3i)р.сундук));
            this.сундукШаг = 11;
            this.паузаДо = мир.getTime() + 10L;
            return;
        }
        if (this.сундукШаг == 11) {
            Inventory ящик = net.donila.friend.box.Box.at((World)мир, р.сундук);
            int взял = ящик == null ? 0 : net.donila.friend.box.Box.move(ящик, who.bag(), s -> s.isIn(ItemTags.LOGS), р.вСундуке);
            who.swingHand(Hand.MAIN_HAND);
            McFriend.LOGGER.info("Боря: дрова — взял из сундука {} брёвен", взял);
            if (взял == 0) {
                net.donila.friend.box.Box.close((World)мир, р.сундук);
                this.сундукШаг = 13;
                this.пустоИдётС = -1L;
                McFriend.LOGGER.info("Боря: дрова — пришёл к сундуку, а там пусто: иду сказать тебе");
                return;
            }
            this.сундукШаг = 12;
            this.паузаДо = мир.getTime() + 10L;
            return;
        }
        net.donila.friend.box.Box.close((World)мир, р.сундук);
        р.сундук = null;
        р.вСундуке = 0;
        р.ответ = "";
        р.вопрос = "";
        р.бросил = "из сундука";
        р.шаг = Request.Шаг.ОТДАТЬ;
        this.сундукШаг = 0;
    }

    private void прятаться(BoryaEntity who, ServerWorld мир, Request р) {
        ServerPlayerEntity ты = Wood.кому(who, мир, р);
        if (ты != null && (double)ты.distanceTo((Entity)who) <= 6.0) {
            р.бросил = "укрытие";
            р.шаг = Request.Шаг.ОТДАТЬ;
            return;
        }
        if (!Wood.дождь(мир, who) && !мир.isRaining()) {
            р.бросил = "дождь";
            р.шаг = this.кудаНести(who, мир, р) == Request.Шаг.ПРЯТАТЬСЯ ? Request.Шаг.ОТДАТЬ : this.кудаНести(who, мир, р);
            this.укрытие = null;
            return;
        }
        if (this.укрытие == null) {
            this.укрытие = Wood.гдеСухо(мир, who);
            if (this.укрытие == null) {
                return;
            }
            Remark.сказать(who, Lines.ДРОВА_ПРЯЧУСЬ, this);
        }
        this.подойти(who, this.укрытие, 0.8);
    }

    static BlockPos гдеСухо(ServerWorld мир, BoryaEntity who) {
        BlockPos лучший = null;
        double ближе = Double.MAX_VALUE;
        int рост = (int)Math.ceil(who.getHeight());
        for (BlockPos p : BlockPos.iterate((BlockPos)who.getBlockPos().add(-12, -3, -12), (BlockPos)who.getBlockPos().add(12, 3, 12))) {
            double d;
            if (мир.hasRain(p.up(рост)) || мир.isSkyVisible(p.up(рост)) || !Wood.можноСтоять(мир, p, рост) || !((d = p.getSquaredDistance((Vec3i)who.getBlockPos())) < ближе)) continue;
            лучший = p.toImmutable();
            ближе = d;
        }
        return лучший;
    }

    private boolean видитТебя(BoryaEntity who, PlayerEntity ты) {
        if (Sights.видитТебя((Entity)who, (Entity)ты)) {
            return true;
        }
        BlockPos откуда = Sights.откудаВидно(who, (Entity)ты);
        if (откуда != null) {
            this.подойти(who, откуда, 1.0);
        }
        return false;
    }

    private boolean подойти(BoryaEntity who, BlockPos куда, double близко) {
        boolean ушла;
        double dz;
        double dx = who.getX() - ((double)куда.getX() + 0.5);
        if (Math.hypot(dx, dz = who.getZ() - ((double)куда.getZ() + 0.5)) <= близко && Math.abs(who.getY() - (double)куда.getY()) < 2.5) {
            return true;
        }
        boolean идёт = this.trip >= 0 && who.trip() == this.trip;
        boolean bl = ушла = this.послан == null || this.послан.getSquaredDistance((Vec3i)куда) > 9.0;
        if (!идёт || ушла) {
            this.послать(who, куда);
        }
        return false;
    }

    private boolean послать(BoryaEntity who, BlockPos куда) {
        who.вплавь(true);
        who.hurry(true);
        if (!who.WalkTo(куда)) {
            return false;
        }
        this.trip = who.trip();
        this.послан = куда.toImmutable();
        return true;
    }

    static ServerPlayerEntity игрок(ServerWorld мир, Request р) {
        ServerPlayerEntity п;
        PlayerEntity playerEntity;
        return р.чей != null && (playerEntity = мир.getPlayerByUuid(р.чей)) instanceof ServerPlayerEntity && (п = (ServerPlayerEntity)playerEntity).isAlive() ? п : null;
    }

    private static ServerPlayerEntity кому(BoryaEntity who, ServerWorld мир, Request р) {
        return who.шахта().тыНедоступен() ? null : Wood.игрок(мир, р);
    }
}

