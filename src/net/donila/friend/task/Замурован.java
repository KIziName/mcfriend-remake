/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Breaking;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;
import net.donila.friend.task.Уход;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public final class Замурован
implements Task {
    static final int RANK = 12;
    static final int ДАЛЬ = 32;
    static final int ОТКРЫТО_КЛЕТОК = 800;
    static final long ЖДЁТ = 200L;
    static final long ВОРЧИТ_РАЗ_В = 400L;
    static final double ДОСТАЁТ = 4.0;
    static final float НЕ_СЛОМАТЬ = 30.0f;
    static final int ИЩЕТ_ВЫХОД = 64;
    static final int ОТОЙТИ = 5;
    static final long ВЫХОДИТ_ТИКОВ = 400L;
    static final int КРЫША_ДО = 8;
    static final double ДОШЁЛ = 0.6;
    static final double ПОВЕРНУЛСЯ = 25.0;
    static final int ОБХОД_ДО = 4096;
    static final long ДЕРЖУ_ТИКОВ = 2400L;
    private static UUID держу;
    private static long держуС;
    private boolean история;
    private final LongOpenHashSet пробил = new LongOpenHashSet();
    private LongOpenHashSet карманНачала;
    private long закладСмотрелВ;
    private long предупредилВ = -1L;
    private final LongOpenHashSet заложено = new LongOpenHashSet();
    private boolean сломалЗаложенное;
    private long уходитС;
    private PlayerEntity уходитКому;
    private Lines.Фраза предупреждение;
    private long договорилВ = -1L;
    static final long ВТОРОЙ_НЕ_РАНЬШЕ = 100L;
    static final double ЗЛОЙ_БЛИЖЕ = 16.0;
    static final int ЛАВА_БЛИЖЕ = 2;
    static final long ПРОЩАЙ_ДОЛЬШЕ = 400L;
    private Фаза фаза = Фаза.ЖДЁТ;
    private long обидаБыла = -1L;
    private long с;
    private long ворчалВ;
    private BlockPos цель;
    private double сделано;
    private int взмах;
    private int шлюВ;
    private BlockPos сказалЗа;
    private long смотрелВ;
    // Обход клеток и перебор свежих блоков дорогой: не чаще раза в 10 тиков.
    private long проверялВ = -1L;
    private int поход = -1;
    private LongOpenHashSet карман;
    private BlockPos сломал;
    private BlockPos наружу;
    private boolean крышка;

    public static void держать(BoryaEntity who) {
        держу = who.getUuid();
        держуС = who.getWorld().getTime();
    }

    private static boolean держу(BoryaEntity who, ServerWorld мир) {
        if (!who.getUuid().equals(держу)) {
            return false;
        }
        if (who.враги().ближний(who, 16.0) != null || мир.getTime() - держуС > 2400L || Sleep.тыЛёг(мир, who) || !Placed.of(мир).свежие(who.getBlockPos(), 32, держуС + 1L).isEmpty()) {
            держу = null;
            return false;
        }
        return true;
    }

    @Override
    public String name() {
        return "замурован";
    }

    @Override
    public int rank() {
        return 12;
    }

    @Override
    public String doing() {
        return switch (this.фаза.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> "ждёт, что откроешь";
            case 1 -> "ломает выход";
            case 2 -> "не сломать, ворчит";
            case 3 -> "выходит наружу";
            case 4 -> "уходит навсегда";
        };
    }

    @Override
    public boolean claims(BoryaEntity who) {
        ServerWorld мир;
        block9: {
            block8: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block8;
                мир = (ServerWorld)world;
                if (!who.isSleeping() && !who.вОбмороке()) break block9;
            }
            return false;
        }
        if (who.замуровал() != null || Замурован.держу(who, мир)) {
            return true;
        }
        long сейчас = мир.getTime();
        if (сейчас - this.проверялВ < 10L) {
            // Результат «замурован» запоминается в самом Боре, поэтому здесь
            // достаточно не повторять тяжёлый обход каждые 50 мс.
            return false;
        }
        this.проверялВ = сейчас;
        List<BlockPos> свежие = Placed.of(мир).свежие(who.getBlockPos(), 32, this.смотрелВ);
        this.смотрелВ = сейчас;
        if (свежие.isEmpty()) {
            return false;
        }
        LongOpenHashSet клетки = Замурован.закрыт(мир, who.getBlockPos(), null);
        if (клетки == null) {
            return false;
        }
        for (int i = свежие.size() - 1; i >= 0; --i) {
            BlockPos блок = свежие.get(i);
            if (Замурован.пусто(мир, блок, null) || Замурован.закрыт(мир, who.getBlockPos(), блок) != null && !Замурован.закрылСверху(мир, клетки, блок)) continue;
            PlayerEntity ты = мир.getClosestPlayer((double)блок.getX() + 0.5, (double)блок.getY() + 0.5, (double)блок.getZ() + 0.5, 32.0, false);
            if (Замурован.внутри(клетки, ты)) {
                McFriend.LOGGER.info("Боря: блок {} закрыл выход, но ты внутри со мной — укрытие", блок.toShortString());
                continue;
            }
            who.замуровал(блок, ты == null ? null : ты.getUuid());
            McFriend.LOGGER.info("Боря: замуровал — блок {} закрыл последний выход, я в {}", блок.toShortString(), who.getBlockPos().toShortString());
            return true;
        }
        return false;
    }

    @Override
    public void begin(BoryaEntity who) {
        World world;
        long сейчас = who.getWorld().getTime();
        if (!this.история && who.замуровал() != null && (world = who.getWorld()) instanceof ServerWorld) {
            ServerWorld мирИстории = (ServerWorld)world;
            this.началоИстории(who, мирИстории, сейчас);
        }
        who.stop();
        this.фаза = Фаза.ЖДЁТ;
        this.с = сейчас;
        this.цель = null;
        this.сделано = 0.0;
        this.поход = -1;
        this.карман = null;
        this.крышка = false;
        if (who.замуровал() != null && (world = who.getWorld()) instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            this.карман = Замурован.закрыт(мир, who.getBlockPos(), null);
            this.крышка = this.карман != null && Замурован.закрыт(мир, who.getBlockPos(), who.замуровал()) != null;
        }
        this.сломал = null;
        this.наружу = null;
        if (who.замуровал() != null && !who.замуровал().equals(this.сказалЗа)) {
            this.сказалЗа = who.замуровал();
            this.обидаБыла = who.обиделсяДо();
            who.обиделсяЗаСтену(сейчас + 1200L);
            this.ворчать(who, Lines.ЗАМУРОВАН_ЗАЧЕМ);
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        if (this.фаза == Фаза.УХОДИТ) {
            this.уходит(who, мир);
            return;
        }
        if (this.история && this.закладЗаметил(who, мир)) {
            return;
        }
        if (this.фаза == Фаза.ВЫХОДИТ) {
            this.выходит(who, мир);
            return;
        }
        if (who.замуровал() == null) {
            return;
        }
        long сейчас = мир.getTime();
        PlayerEntity ты = Замурован.кто(мир, who);
        if (сейчас % 10L == 0L && ты != null && this.укрытие(who, мир, ты)) {
            return;
        }
        if (сейчас % 10L == 0L && Замурован.закрыт(мир, who.getBlockPos(), null) == null) {
            this.выходЕсть(who, мир);
            return;
        }
        if (this.крышка && this.сломал == null && Замурован.пусто(мир, who.замуровал(), null)) {
            this.простил(who);
            this.выкопаться(who, мир);
            return;
        }
        switch (this.фаза.ordinal()) {
            case 0: {
                if (ты != null) {
                    Gaze.глазами(who, (Entity)ты);
                }
                if (сейчас - this.с < 200L) break;
                who.обиделсяЗаСтену(сейчас + 1200L);
                if (Замурован.следующий(мир, who) == null && !Замурован.можноВыкопать(мир, who)) {
                    this.фаза = Фаза.ВОРЧИТ;
                    this.ворчалВ = сейчас;
                    McFriend.LOGGER.info("Боря: замуровал — сломать нечего, ворчу");
                    break;
                }
                this.фаза = Фаза.ЛОМАЕТ;
                who.ворчатьНеГлядя(Lines.ЗАМУРОВАН_ЛОМАЮ);
                McFriend.LOGGER.info("Боря: замуровал — не открыл, ломаю сам");
                break;
            }
            case 1: {
                this.ломает(who, мир);
                break;
            }
            case 2: {
                if (ты != null) {
                    Gaze.глазами(who, (Entity)ты);
                }
                if (сейчас - this.ворчалВ < 400L) break;
                this.ворчалВ = сейчас;
                who.обиделсяЗаСтену(сейчас + 1200L);
                this.ворчать(who, Lines.ЗАМУРОВАН_ЗАЧЕМ);
            }
        }
    }

    private void ворчать(BoryaEntity who, Identifier вид) {
        ServerWorld мир;
        World world = who.getWorld();
        if (world instanceof ServerWorld) {
            PlayerEntity ты = Замурован.кто(мир = (ServerWorld)world, who);
            if (ты != null) {
                who.ворчать(вид, Set.of(), ты);
            }
        }
    }

    private static PlayerEntity кто(ServerWorld мир, BoryaEntity who) {
        return who.замуровалКто() == null ? мир.getClosestPlayer((Entity)who, 64.0) : мир.getPlayerByUuid(who.замуровалКто());
    }

    private void простил(BoryaEntity who) {
        who.обиделсяДо(this.обидаБыла);
        McFriend.LOGGER.info("Боря: замуровал — ты сам откопал, не злюсь");
    }

    private void выходЕсть(BoryaEntity who, ServerWorld мир) {
        if (this.сломал == null) {
            this.простил(who);
        }
        BlockPos от = this.сломал != null ? this.сломал : who.замуровал();
        BlockPos куда = от == null || this.карман == null ? null : Замурован.наружу(мир, who.getBlockPos(), от, this.карман);
        McFriend.LOGGER.info("Боря: замуровал — выход есть{}", куда == null ? ", всё" : ", выхожу в " + куда.toShortString());
        this.уйти(who, мир, куда);
    }

    private void выкопаться(BoryaEntity who, ServerWorld мир) {
        BlockPos куда = Замурован.наверху(мир, who.getBlockPos());
        McFriend.LOGGER.info("Боря: замуровал — выкапываюсь{}", куда == null ? ", некуда" : " в " + куда.toShortString());
        this.уйти(who, мир, куда);
    }

    private void уйти(BoryaEntity who, ServerWorld мир, BlockPos куда) {
        who.замуровал(null, null);
        this.сказалЗа = null;
        who.eyes().отпустить();
        who.hurry(false);
        if (куда != null && who.WalkTo(куда)) {
            this.фаза = Фаза.ВЫХОДИТ;
            this.наружу = куда;
            this.с = мир.getTime();
            this.поход = who.trip();
        } else {
            this.конецИстории("выход есть, идти некуда");
        }
    }

    private void нечегоЛомать(BoryaEntity who, ServerWorld мир) {
        if (Замурован.можноВыкопать(мир, who)) {
            this.выкопаться(who, мир);
            return;
        }
        McFriend.LOGGER.info("Боря: замуровал — сломать нечего, ворчу");
        this.фаза = Фаза.ВОРЧИТ;
        this.ворчалВ = мир.getTime();
    }

    private void выходит(BoryaEntity who, ServerWorld мир) {
        double dz;
        boolean дошёл;
        double dx = (double)this.наружу.getX() + 0.5 - who.getX();
        boolean bl = дошёл = dx * dx + (dz = (double)this.наружу.getZ() + 0.5 - who.getZ()) * dz <= 0.36;
        if (!дошёл && мир.getTime() % 10L == 0L) {
            BlockPos твой;
            List<BlockPos> свежие = Placed.of(мир).свежие(who.getBlockPos(), 32, this.с - 20L);
            LongOpenHashSet клетки = свежие.isEmpty() ? null : Замурован.закрыт(мир, who.getBlockPos(), null);
            BlockPos blockPos = твой = клетки == null ? null : Замурован.закрывший(мир, who, свежие);
            if (твой != null) {
                McFriend.LOGGER.info("Боря: замуровал — выхожу, а ты закрыл проход блоком {}: ломаю его", твой.toShortString());
                this.снова(who, мир, клетки, твой);
                return;
            }
        }
        if (дошёл || who.trip() != this.поход || мир.getTime() - this.с > 400L) {
            LongOpenHashSet клетки;
            if (who.trip() == this.поход) {
                who.stop();
            }
            this.поход = -1;
            LongOpenHashSet longOpenHashSet = клетки = дошёл ? null : Замурован.закрыт(мир, who.getBlockPos(), null);
            if (клетки != null) {
                McFriend.LOGGER.info("Боря: замуровал — встал в {}, а выхода нет: не вышел, ломаю дальше", who.getBlockPos().toShortString());
                this.снова(who, мир, клетки, null);
                return;
            }
            McFriend.LOGGER.info("Боря: замуровал — вышел, я в {}", who.getBlockPos().toShortString());
            this.фаза = Фаза.ЖДЁТ;
            this.конецИстории("вышел");
        }
    }

    private void снова(BoryaEntity who, ServerWorld мир, LongOpenHashSet клетки, BlockPos твой) {
        if (who.trip() == this.поход) {
            who.stop();
        }
        this.поход = -1;
        PlayerEntity ты = мир.getClosestPlayer((Entity)who, 64.0);
        who.замуровал(твой != null ? твой : who.getBlockPos(), ты == null ? null : ты.getUuid());
        this.карман = клетки;
        this.крышка = false;
        this.цель = null;
        this.фаза = Фаза.ЛОМАЕТ;
    }

    private static BlockPos закрывший(ServerWorld мир, BoryaEntity who, List<BlockPos> свежие) {
        BlockPos блок;
        int i;
        BlockPos ноги = who.getBlockPos();
        for (i = свежие.size() - 1; i >= 0; --i) {
            блок = свежие.get(i);
            if (Замурован.пусто(мир, блок, null) || !Замурован.можноСломать(мир, блок) || Замурован.закрыт(мир, ноги, блок) != null) continue;
            return блок;
        }
        for (i = свежие.size() - 1; i >= 0; --i) {
            блок = свежие.get(i);
            if (Замурован.пусто(мир, блок, null) || !Замурован.можноСломать(мир, блок) || !(блок.getSquaredDistance((Vec3i)ноги) <= 36.0)) continue;
            return блок;
        }
        return null;
    }

    private void ломает(BoryaEntity who, ServerWorld мир) {
        if (this.цель == null || мир.getBlockState(this.цель).isAir()) {
            LongOpenHashSet клетки = Замурован.закрыт(мир, who.getBlockPos(), null);
            if (клетки == null) {
                this.выходЕсть(who, мир);
                return;
            }
            this.карман = клетки;
            this.цель = Замурован.следующий(мир, who);
            this.сделано = 0.0;
            if (this.цель == null) {
                this.нечегоЛомать(who, мир);
                return;
            }
            McFriend.LOGGER.info("Боря: замуровал — ломаю {}", this.цель.toShortString());
        }
        BlockPos где = this.цель;
        BlockState блок = мир.getBlockState(где);
        Vec3d середина = Vec3d.ofCenter((Vec3i)где);
        if (who.getEyePos().distanceTo(середина) > 4.0) {
            if (who.trip() != this.поход && who.age - this.шлюВ >= 40) {
                BlockPos ближе = Замурован.поближе(мир, who, где);
                if (ближе.equals(who.getBlockPos())) {
                    this.цель = null;
                    this.нечегоЛомать(who, мир);
                    return;
                }
                this.шлюВ = who.age;
                who.eyes().отпустить();
                who.hurry(true);
                who.WalkTo(ближе);
                this.поход = who.trip();
            }
            return;
        }
        if (who.trip() == this.поход) {
            who.stop();
        }
        this.поход = -1;
        Gaze.глазами(who, середина);
        double вбокX = середина.x - who.getX();
        double вбокZ = середина.z - who.getZ();
        if (вбокX * вбокX + вбокZ * вбокZ > 1.0 && Gaze.вбокДо((MobEntity)who, середина) > 25.0) {
            return;
        }
        if (this.взмах++ % 5 == 0) {
            who.swingHand(Hand.MAIN_HAND);
            BlockSoundGroup звук = блок.getSoundGroup();
            мир.playSound(null, где, звук.getHitSound(), SoundCategory.BLOCKS, (звук.getVolume() + 1.0f) / 8.0f, звук.getPitch() * 0.5f);
        }
        this.сделано += 1.0 / Math.max(1.0, Breaking.ticks((BlockView)мир, где, блок, (LivingEntity)who));
        мир.setBlockBreakingInfo(who.getId(), где, Math.min(9, (int)(this.сделано * 10.0)));
        if (this.сделано >= 1.0) {
            мир.setBlockBreakingInfo(who.getId(), где, -1);
            if (Compat.smartNpcОхраняемыйБлок(мир, где)) {
                this.цель = null;
                return;
            }
            мир.breakBlock(где, true, (Entity)who);
            this.сломал = где;
            this.цель = null;
            this.пробил.add(где.asLong());
            if (this.заложено.contains(где.asLong())) {
                this.сломалЗаложенное = true;
                McFriend.LOGGER.info("Боря: замуровал — снова сломал то, что ты заложил после предупреждения");
            }
        }
    }

    private static BlockPos следующий(ServerWorld мир, BoryaEntity who) {
        BlockPos ключ = who.замуровал();
        BlockPos ноги = who.getBlockPos();
        if (ключ != null && Замурован.можноСломать(мир, ключ)) {
            return ключ;
        }
        LongOpenHashSet клетки = Замурован.закрыт(мир, ноги, null);
        if (клетки == null) {
            return null;
        }
        Placed отметки = Placed.of(мир);
        LongOpenHashSet смотрел = new LongOpenHashSet();
        ArrayList<BlockPos> твои = new ArrayList<BlockPos>();
        LongIterator longIterator = клетки.iterator();
        while (longIterator.hasNext()) {
            long к = (Long)longIterator.next();
            BlockPos клетка = BlockPos.fromLong((long)к);
            List<BlockPos> вокруг = Замурован.стены(клетка);
            вокруг.add(клетка.down());
            for (BlockPos с2 : вокруг) {
                if (!смотрел.add(с2.asLong()) || !отметки.есть(с2) || !Замурован.можноСломать(мир, с2)) continue;
                твои.add(с2);
            }
        }
        if (твои.isEmpty()) {
            return null;
        }
        твои.sort(Comparator.comparingDouble(с -> с.getSquaredDistance((Vec3i)ноги)));
        for (BlockPos с3 : твои.subList(0, Math.min(64, твои.size()))) {
            if (Замурован.закрыт(мир, ноги, с3) != null) continue;
            return с3;
        }
        return (BlockPos)твои.get(0);
    }

    private static List<BlockPos> стены(BlockPos клетка) {
        ArrayList<BlockPos> вокруг = new ArrayList<BlockPos>(List.of(клетка.up(2)));
        for (Direction сторона : Direction.Type.HORIZONTAL) {
            вокруг.add(клетка.offset(сторона));
            вокруг.add(клетка.up().offset(сторона));
        }
        return вокруг;
    }

    private static boolean можноВыкопать(ServerWorld мир, BoryaEntity who) {
        LongOpenHashSet клетки = Замурован.закрыт(мир, who.getBlockPos(), null);
        if (клетки == null) {
            return false;
        }
        Placed отметки = Placed.of(мир);
        LongIterator longIterator = клетки.iterator();
        while (longIterator.hasNext()) {
            long к = (Long)longIterator.next();
            for (BlockPos с : Замурован.стены(BlockPos.fromLong((long)к))) {
                if (Замурован.пусто(мир, с, null) || отметки.есть(с) || !Замурован.можноСломать(мир, с)) continue;
                return true;
            }
        }
        return false;
    }

    private static BlockPos наверху(ServerWorld мир, BlockPos ноги) {
        BlockPos лучшая = null;
        int лучше = 9;
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                int z;
                int x;
                BlockPos место;
                int разница;
                if (dx == 0 && dz == 0 || (разница = Math.abs((место = new BlockPos(x = ноги.getX() + dx * 5, мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z = ноги.getZ() + dz * 5), z)).getY() - ноги.getY())) >= лучше || !мир.getFluidState(место).isEmpty() || !мир.getFluidState(место.down()).isEmpty()) continue;
                лучше = разница;
                лучшая = место;
            }
        }
        return лучшая;
    }

    private static BlockPos поближе(ServerWorld мир, BoryaEntity who, BlockPos блок) {
        LongOpenHashSet клетки = Замурован.закрыт(мир, who.getBlockPos(), null);
        BlockPos лучшая = who.getBlockPos();
        if (клетки != null) {
            double даль = Double.MAX_VALUE;
            LongIterator longIterator = клетки.iterator();
            while (longIterator.hasNext()) {
                long к = (Long)longIterator.next();
                BlockPos клетка = BlockPos.fromLong((long)к);
                if (!(клетка.getSquaredDistance((Vec3i)блок) < даль)) continue;
                даль = клетка.getSquaredDistance((Vec3i)блок);
                лучшая = клетка;
            }
        }
        return лучшая;
    }

    private static boolean можноСломать(ServerWorld мир, BlockPos где) {
        if (Compat.smartNpcОхраняемыйБлок(мир, где)) {
            return false;
        }
        BlockState блок = мир.getBlockState(где);
        float прочность = блок.getHardness((BlockView)мир, где);
        return !блок.isAir() && прочность >= 0.0f && прочность < 30.0f;
    }

    private void началоИстории(BoryaEntity who, ServerWorld мир, long сейчас) {
        this.история = true;
        this.пробил.clear();
        this.заложено.clear();
        this.предупредилВ = -1L;
        this.предупреждение = null;
        this.договорилВ = -1L;
        this.сломалЗаложенное = false;
        this.карманНачала = Замурован.закрыт(мир, who.getBlockPos(), null);
        this.закладСмотрелВ = сейчас;
        McFriend.LOGGER.info("Боря: замуровал — история со стеной началась");
    }

    private void конецИстории(String почему) {
        if (this.история) {
            McFriend.LOGGER.info("Боря: замуровал — история со стеной кончилась ({}), предупреждение забыто", почему);
        }
        this.история = false;
        this.пробил.clear();
        this.заложено.clear();
        this.предупредилВ = -1L;
        this.предупреждение = null;
        this.договорилВ = -1L;
        this.сломалЗаложенное = false;
        this.карманНачала = null;
    }

    private static boolean внутри(LongOpenHashSet клетки, PlayerEntity ты) {
        return клетки != null && ты != null && !ты.isSpectator() && (клетки.contains(ты.getBlockPos().asLong()) || клетки.contains(ты.getBlockPos().down().asLong()));
    }

    private boolean укрытие(BoryaEntity who, ServerWorld мир, PlayerEntity ты) {
        LongOpenHashSet клетки = Замурован.закрыт(мир, who.getBlockPos(), null);
        if (!Замурован.внутри(клетки, ты)) {
            return false;
        }
        McFriend.LOGGER.info("Боря: замуровал — ты запрыгнул ко мне: укрытие, не злюсь");
        if (this.цель != null) {
            мир.setBlockBreakingInfo(who.getId(), this.цель, -1);
            this.цель = null;
        }
        who.обиделсяДо(this.обидаБыла);
        who.замуровал(null, null);
        this.сказалЗа = null;
        this.фаза = Фаза.ЖДЁТ;
        this.конецИстории("укрытие");
        Remark.сказать(who, Lines.ЗАМУРОВАН_УКРЫТИЕ, null);
        Gaze.глазами(who, (Entity)ты);
        return true;
    }

    private boolean вПроходе(BlockPos где) {
        long к = где.asLong();
        if (this.пробил.contains(к)) {
            return true;
        }
        if (this.карманНачала != null && this.карманНачала.contains(к)) {
            return false;
        }
        for (Direction сторона : Direction.values()) {
            if (!this.пробил.contains(где.offset(сторона).asLong())) continue;
            return true;
        }
        return false;
    }

    private static boolean злойРядом(BoryaEntity who, PlayerEntity ты) {
        for (MobEntity м : who.враги().злые()) {
            if (!м.isAlive() || !((double)м.distanceTo((Entity)who) <= 16.0) && (ты == null || !((double)м.distanceTo((Entity)ты) <= 16.0))) continue;
            return true;
        }
        return false;
    }

    private static boolean лаваУ(ServerWorld мир, BlockPos где) {
        for (BlockPos с : BlockPos.iterate((BlockPos)где.add(-2, -2, -2), (BlockPos)где.add(2, 2, 2))) {
            BlockState б = мир.getBlockState(с);
            if (!б.getFluidState().isIn(FluidTags.LAVA) && !б.isIn(BlockTags.FIRE)) continue;
            return true;
        }
        return false;
    }

    private boolean закладЗаметил(BoryaEntity who, ServerWorld мир) {
        if (мир.getTime() % 5L != 0L) {
            return false;
        }
        long сейчас = мир.getTime();
        if (this.предупредилВ >= 0L && this.договорилВ < 0L && who.bubble().фразаСейчас() != this.предупреждение) {
            this.договорилВ = сейчас;
            McFriend.LOGGER.info("Боря: замуровал — договорил предупреждение: дальше заклад в счёт");
        }
        List<BlockPos> свежие = Placed.of(мир).свежие(who.getBlockPos(), 32, this.закладСмотрелВ);
        this.закладСмотрелВ = сейчас;
        for (BlockPos где : свежие) {
            if (Замурован.пусто(мир, где, null) || !this.вПроходе(где)) continue;
            PlayerEntity ты = мир.getClosestPlayer((double)где.getX() + 0.5, (double)где.getY() + 0.5, (double)где.getZ() + 0.5, 32.0, false);
            LongOpenHashSet клетки = Замурован.закрыт(мир, who.getBlockPos(), null);
            if (Замурован.внутри(клетки, ты)) {
                McFriend.LOGGER.info("Боря: заклад {} — ты внутри со мной, укрытие, не в счёт", где.toShortString());
                continue;
            }
            if (Замурован.злойРядом(who, ты)) {
                McFriend.LOGGER.info("Боря: заклад {} — рядом злой, ты мог закрывать от него, не в счёт", где.toShortString());
                continue;
            }
            if (Замурован.лаваУ(мир, где)) {
                McFriend.LOGGER.info("Боря: заклад {} — у прохода лава или огонь, не в счёт", где.toShortString());
                continue;
            }
            if (this.предупредилВ < 0L) {
                this.предупредилВ = сейчас;
                this.заложено.add(где.asLong());
                this.сломалЗаложенное = false;
                McFriend.LOGGER.info("Боря: заклад {} — ты заложил мой проход, предупреждаю", где.toShortString());
                Уход.предупредить(who, ты);
                this.предупреждение = who.bubble().фразаСейчас();
                this.договорилВ = this.предупреждение == null ? сейчас : -1L;
                continue;
            }
            if (this.договорилВ < 0L || сейчас - this.предупредилВ < 100L || !this.сломалЗаложенное) {
                this.заложено.add(где.asLong());
                McFriend.LOGGER.info("Боря: заклад {} — {}", где.toShortString(), (this.договорилВ < 0L ? "ещё говорю предупреждение, за тот же раз" : (сейчас - this.предупредилВ < 100L ? "одним махом с прошлым, одно предупреждение" : "заложенное ещё не сломал, не в счёт")));
                continue;
            }
            this.уходить(who, мир, ты);
            return true;
        }
        return false;
    }

    private void уходить(BoryaEntity who, ServerWorld мир, PlayerEntity ты) {
        McFriend.LOGGER.info("Боря: ты снова заложил мой проход после предупреждения — ухожу навсегда");
        if (this.цель != null) {
            мир.setBlockBreakingInfo(who.getId(), this.цель, -1);
            this.цель = null;
        }
        if (who.trip() == this.поход) {
            who.stop();
        }
        who.stop();
        this.поход = -1;
        this.фаза = Фаза.УХОДИТ;
        this.уходитС = мир.getTime();
        this.уходитКому = ты;
        Уход.сказатьПрощай(who, ты);
    }

    private void уходит(BoryaEntity who, ServerWorld мир) {
        long прошло;
        if (this.уходитКому != null && this.уходитКому.isAlive()) {
            Gaze.глазами(who, (Entity)this.уходитКому);
        }
        if ((прошло = мир.getTime() - this.уходитС) > 10L && !who.bubble().говорит() || прошло > 400L) {
            this.конецИстории("ушёл навсегда");
            Уход.уйти(who, мир);
        }
    }

    @Override
    public void end(BoryaEntity who) {
        World world;
        if (this.фаза == Фаза.УХОДИТ && (world = who.getWorld()) instanceof ServerWorld) {
            ServerWorld мирУхода = (ServerWorld)world;
            if (!who.isRemoved()) {
                this.конецИстории("ушёл навсегда");
                Уход.уйти(who, мирУхода);
            }
        }
        if ((world = who.getWorld()) instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            if (this.цель != null) {
                мир.setBlockBreakingInfo(who.getId(), this.цель, -1);
            }
        }
        this.цель = null;
        if (who.trip() == this.поход) {
            who.stop();
        }
        this.поход = -1;
        this.фаза = Фаза.ЖДЁТ;
        who.hurry(false);
        who.eyes().отпустить();
    }

    @Override
    public boolean done(BoryaEntity who) {
        ServerWorld мир;
        World world;
        return who.замуровал() == null && this.фаза != Фаза.ВЫХОДИТ && this.фаза != Фаза.УХОДИТ && (!((world = who.getWorld()) instanceof ServerWorld) || !Замурован.держу(who, мир = (ServerWorld)world));
    }

    public static LongOpenHashSet закрыт(ServerWorld мир, BlockPos ноги, BlockPos без) {
        LongOpenHashSet видел = new LongOpenHashSet();
        return Замурован.обойти(мир, ноги, без, видел, к -> видел.size() > 800) != null ? null : видел;
    }

    private static boolean закрылСверху(ServerWorld мир, LongOpenHashSet клетки, BlockPos блок) {
        for (int h = 1; h <= 8; ++h) {
            if (Замурован.пусто(мир, блок.up(h), null)) continue;
            return false;
        }
        boolean над = false;
        LongIterator longIterator = клетки.iterator();
        while (longIterator.hasNext()) {
            long к = (Long)longIterator.next();
            BlockPos крыша = Замурован.крыша(мир, BlockPos.fromLong((long)к));
            if (крыша == null) {
                return false;
            }
            над |= крыша.equals(блок);
        }
        return над;
    }

    private static BlockPos крыша(ServerWorld мир, BlockPos клетка) {
        for (int h = 1; h <= 8; ++h) {
            BlockPos над = клетка.up(h);
            if (Замурован.пусто(мир, над, null)) continue;
            return над;
        }
        return null;
    }

    private static BlockPos наружу(ServerWorld мир, BlockPos ноги, BlockPos дырка, LongOpenHashSet карман) {
        return Замурован.обойти(мир, ноги, null, new LongOpenHashSet(), к -> {
            double dx = к.getX() - дырка.getX();
            double dz = к.getZ() - дырка.getZ();
            return !карман.contains(к.asLong()) && dx * dx + dz * dz >= 25.0 && !Замурован.пусто(мир, к.down(), null) && мир.getFluidState(к).isEmpty();
        });
    }

    private static BlockPos обойти(ServerWorld мир, BlockPos ноги, BlockPos без, LongOpenHashSet видел, Predicate<BlockPos> хватит) {
        ArrayDeque<BlockPos> очередь = new ArrayDeque<BlockPos>();
        очередь.add(ноги.toImmutable());
        видел.add(ноги.asLong());
        while (!очередь.isEmpty() && видел.size() < 4096) {
            BlockPos к = (BlockPos)очередь.poll();
            if (хватит.test(к)) {
                return к;
            }
            for (Direction сторона : Direction.Type.HORIZONTAL) {
                BlockPos т = к.offset(сторона);
                if (Замурован.пусто(мир, т, без) && Замурован.пусто(мир, т.up(), без)) {
                    Замурован.добавить(т, видел, очередь);
                    continue;
                }
                if (!Замурован.пусто(мир, к.up(2), без) || !Замурован.пусто(мир, т.up(), без) || !Замурован.пусто(мир, т.up(2), без)) continue;
                Замурован.добавить(т.up(), видел, очередь);
            }
            if (Замурован.пусто(мир, к.down(), без)) {
                Замурован.добавить(к.down(), видел, очередь);
            }
            if (!мир.getFluidState(к).isOf((Fluid)Fluids.WATER) || !Замурован.пусто(мир, к.up(), без)) continue;
            Замурован.добавить(к.up(), видел, очередь);
        }
        return null;
    }

    private static void добавить(BlockPos где, LongOpenHashSet видел, ArrayDeque<BlockPos> очередь) {
        if (видел.add(где.asLong())) {
            очередь.add(где);
        }
    }

    private static boolean пусто(ServerWorld мир, BlockPos где, BlockPos без) {
        if (где.equals(без) || !мир.canSetBlock(где)) {
            return true;
        }
        BlockState блок = мир.getBlockState(где);
        return блок.getCollisionShape((BlockView)мир, где).isEmpty() || блок.isIn(BlockTags.WOODEN_DOORS) || блок.isIn(BlockTags.FENCE_GATES) || блок.isIn(BlockTags.WOODEN_TRAPDOORS);
    }

    private static enum Фаза {
        ЖДЁТ,
        ЛОМАЕТ,
        ВОРЧИТ,
        ВЫХОДИТ,
        УХОДИТ;

    }
}

