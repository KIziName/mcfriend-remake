/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Breaking;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Task;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.СамВШахту;
import net.donila.friend.task.УчитсяКопать;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.RedstoneOreBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.Property;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class Добывает
implements Task {
    static final int RANK = 11;
    static final double РУКА = 4.5;
    private BlockPos местоДля;
    public static volatile double стоялВ = -1.0;
    private boolean строя;
    static final int ПОМЕХ = 4;
    private int помех;
    private boolean копаетКРуде;
    static final int ДОЙТИ = 240;
    static final int ПЕРЕПОСЛАТЬ = 20;
    static final int ВЗМАХ = 6;
    static final double[] УДАЧА = new double[]{0.0, 0.25, 0.3333333333333333, 0.5, 0.65};

    /** Прокачка «Находки»: иногда Боря приносит из шахты не только руду. */
    public static void находка(BoryaEntity who, ServerWorld мир, BlockPos б) {
        if (!MineProgress.взят("находки") || who.getRandom().nextDouble() >= 0.06) {
            return;
        }
        ItemStack что = switch (who.getRandom().nextInt(3)) {
            case 0 -> new ItemStack((ItemConvertible)Items.ENCHANTED_BOOK);
            case 1 -> new ItemStack((ItemConvertible)Items.GOLDEN_APPLE);
            default -> new ItemStack((ItemConvertible)Items.MUSIC_DISC_CAT);
        };
        ItemEntity подарок = new ItemEntity((World)мир, (double)б.getX() + 0.5, (double)б.getY() + 0.5, (double)б.getZ() + 0.5, что);
        мир.spawnEntity((Entity)подарок);
        Remark.сказать(who, Lines.НАХОДКА, "находки");
        McFriend.LOGGER.info("Боря: находка — {} в {}", что.getName().getString(), б.toShortString());
    }
    public static volatile int двойных;
    private static final List<Первая> ПЕРВЫЕ;
    private Шаг шаг = Шаг.ИДЁТ;
    private boolean кончил;
    private BlockPos цель;
    private BlockPos место;
    private int кЦелиС;
    private int послалВ = -1073741824;
    private int trip = -1;
    private BlockPos послалКуда;
    private double ближе = Double.MAX_VALUE;
    private BlockPos заслон;
    private final Set<Long> былТут = new HashSet<Long>();
    private BlockPos кМесту;
    private BlockPos сРуки;
    private boolean пешкомПослан;
    private final Set<Long> пешкомНет = new HashSet<Long>();
    private BlockPos пешкомНетОткуда;
    private int смен;
    private Boolean шёлПешком;
    static final int СМЕН = 2;
    private BlockPos бью;
    private double сделано;
    private int взмах;
    private int бьюС;
    private Vec3d рука;

    static int вес(ПодЗемлёй.Руда какая) {
        return switch (какая) {
            default -> throw new MatchException(null, null);
            case ПодЗемлёй.Руда.УГОЛЬ, ПодЗемлёй.Руда.КРАСНАЯ -> 1;
            case ПодЗемлёй.Руда.ЖЕЛЕЗО, ПодЗемлёй.Руда.МЕДЬ, ПодЗемлёй.Руда.ДРУГАЯ -> 2;
            case ПодЗемлёй.Руда.ЛАЗУРИТ, ПодЗемлёй.Руда.ЗОЛОТО -> 3;
            case ПодЗемлёй.Руда.АЛМАЗ, ПодЗемлёй.Руда.ИЗУМРУД -> 6;
        };
    }

    static boolean показывает(ItemStack s) {
        for (Первая п : ПЕРВЫЕ) {
            if (!s.isOf(п.кусок())) continue;
            return true;
        }
        return false;
    }

    private static BlockState зажечь(ServerWorld мир, BlockPos б, BlockState s) {
        if (Compat.smartNpcОхраняемыйБлок(мир, б)) {
            return s;
        }
        if (s.getBlock() instanceof RedstoneOreBlock && !((Boolean)s.get((Property)RedstoneOreBlock.LIT)).booleanValue()) {
            s = (BlockState)s.with((Property)RedstoneOreBlock.LIT, (Comparable)Boolean.valueOf(true));
            мир.setBlockState(б, s, 3);
        }
        return s;
    }

    @Override
    public String name() {
        return "добывает руду";
    }

    @Override
    public String doing() {
        return switch (this.шаг.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> {
                if (this.бью != null) {
                    yield "копает руду";
                }
                if (this.строя) {
                    yield "строит к руде";
                }
                yield "идёт к руде";
            }
            case 1 -> "глядит на вещь в руке";
        };
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        ServerWorld мир;
        block10: {
            block9: {
                if (who.tasks().current() == this) {
                    return !this.кончил;
                }
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block9;
                мир = (ServerWorld)world;
                if (ПодЗемлёй.свободен(who) && !who.isTouchingWater() && !who.hasVehicle()) break block10;
            }
            return false;
        }
        if (who.свояШахта().вПоходе()) {
            return false;
        }
        // Явный заказ игрока важнее самостоятельной добычи руды.
        if (who.заказДобычи().активен()) {
            return false;
        }
        if (!who.кирка().сам() && who.домойПоКнопке()) {
            return false;
        }
        if (!MineProgress.первоеКопаниеМожно()) {
            if (who.age % 200 == 0) {
                McFriend.LOGGER.info("Боря: добыча — первый раз жду, пока ты не вернёшься в игру из окна шахты");
            }
            return false;
        }
        Кирка к = who.кирка();
        if (к.жила != null && !к.докопать(мир, who)) {
            к.бросить(мир, "докапывать нельзя");
        }
        if (к.жила != null) {
            return true;
        }
        return к.найти(мир, who) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.шаг = Шаг.ИДЁТ;
        this.цель = null;
        this.место = null;
        this.строя = false;
        this.бью = null;
        this.trip = -1;
        this.кМесту = null;
        this.сРуки = null;
        this.пешкомПослан = false;
        this.пешкомНет.clear();
        this.пешкомНетОткуда = null;
        this.смен = 0;
        this.шёлПешком = null;
        this.былТут.clear();
        this.заслон = null;
        this.послалВ = -1073741824;
        this.рука = null;
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            this.кончил = true;
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        Кирка к = who.кирка();
        who.строить(true);
        if (к.жила == null) {
            BlockPos начало = к.найти(мир, who);
            if (начало == null || !к.начать(мир, who, начало)) {
                this.кончил = true;
                return;
            }
            MineProgress.первоеКопаниеБыло();
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        World world;
        if (this.кончил || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        Кирка к = who.кирка();
        if (this.шаг == Шаг.ГОВОРИТ) {
            this.говорит(who);
            return;
        }
        Кирка.Жила жила = к.жила;
        if (жила == null) {
            this.кончил = true;
            return;
        }
        ++жила.тиков;
        boolean сам = к.сам();
        if (Tiredness.устал(who)) {
            if (!сам) {
                Remark.сказать(who, Lines.ШАХТА_УСТАЛ, null);
            }
            McFriend.LOGGER.info("Боря: добыча — устал посреди жилы, бросаю");
            к.бросить(мир, "устал");
            this.кончил = true;
            return;
        }
        int n = сам ? 0 : (жила.безТебя = Кирка.ты(мир, who, 24.0) == null ? жила.безТебя + 1 : 0);
        if (жила.безТебя > 600) {
            McFriend.LOGGER.info("Боря: добыча — ты дальше {} бл, без тебя копаю уже 30 с, хватит; осталось блоков {}", 24, к.осталось(мир));
            к.бросить(мир, "ты ушёл, 30 секунд");
            this.кончил = true;
            return;
        }
        if (жила.блоки.stream().anyMatch(б -> who.подЗемлёй().тыЛомалЖилу((BlockPos)б))) {
            McFriend.LOGGER.info("Боря: добыча — ты ломаешь эту жилу, ухожу");
            к.бросить(мир, "ты её ломаешь");
            this.кончил = true;
            return;
        }
        if (!Кирка.естьЧем(who, жила.руда())) {
            McFriend.LOGGER.info("Боря: добыча — кирки нет, жилу бросаю");
            к.бросить(мир, "кирки нет");
            this.кончил = true;
            return;
        }
        if (this.цель == null || !Кирка.рудаЛи(мир, this.цель, жила)) {
            this.цель = к.следующий(мир, who, this.цель);
            this.место = null;
            this.строя = false;
            this.помех = 0;
            this.кЦелиС = who.age;
            this.ближе = Double.MAX_VALUE;
            this.смен = 0;
            this.шёлПешком = null;
            this.былТут.clear();
            this.заслон = null;
            this.послалКуда = null;
            this.бью = null;
            if (this.цель == null) {
                McFriend.LOGGER.info("Боря: добыча — жила кончилась, добыл блоков {}", жила.добыто);
                к.докопал(мир);
                this.кончил = true;
                return;
            }
        }
        this.кЦели(who, мир, к);
    }

    private void кЦели(BoryaEntity who, ServerWorld мир, Кирка к) {
        boolean послал;
        BlockPos закрывает;
        BlockPos рядом;
        boolean отсюда;
        BlockPos помеха;
        boolean достаёт;
        BlockPos б = this.цель;
        BlockPos тут = Кирка.гдеСтоит(мир, who);
        boolean bl = достаёт = who.isOnGround() && Кирка.дотянется(мир, who, who.getEyePos(), б) && (!б.equals(who.getBlockPos().down()) || Кирка.можноПодСобой(мир, б));
        if (достаёт && !this.строя && !б.equals(this.сРуки) && !Кирка.дотянется(мир, who, who.getEyePos(), б, 2.5)) {
            if (!б.equals(this.местоДля)) {
                this.место = Кирка.гдеВстать(мир, who, б);
                this.местоДля = б.toImmutable();
            }
            if (this.место != null && who.getBlockPos().equals(this.пешкомНетОткуда) && this.пешкомНет.contains(this.место.asLong())) {
                McFriend.LOGGER.info("Боря: добыча — к месту поближе {} у {} пешком отсюда не дойти (уже искал), бью отсюда", this.место.toShortString(), б.toShortString());
                this.сРуки = б.toImmutable();
            } else {
                boolean bl2 = достаёт = this.место == null || !Кирка.близко(who, this.место, б) || тут.equals(this.место);
            }
        }
        if (достаёт) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
                this.trip = -1;
            }
            this.бить(who, мир, к, б);
            return;
        }
        this.бью = null;
        if (this.заслон != null) {
            if (who.isOnGround()) {
                Box box = new Box(this.заслон);
                if (box.squaredMagnitude(who.getEyePos()) <= 20.25) {
                    this.кЦелиС = who.age;
                    if (Burrow.выкопать(who, мир, this.заслон, this)) {
                        ++this.помех;
                        McFriend.LOGGER.info("Боря: добыча — руду {} с моей стороны закрывал блок {}: выбил его ({} из {})", new Object[]{б.toShortString(), this.заслон.toShortString(), this.помех, 4});
                        this.заслон = null;
                        this.место = null;
                        this.строя = false;
                        this.местоДля = null;
                    }
                    return;
                }
            }
            this.заслон = null;
        }
        if (who.isOnGround() && this.помех < 4 && !Кирка.дотянется(мир, who, who.getEyePos(), б) && (помеха = Кирка.помеха(мир, who, б)) != null) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
                this.trip = -1;
            }
            this.кЦелиС = who.age;
            if (Burrow.выкопать(who, мир, помеха, this)) {
                ++this.помех;
                this.место = null;
                this.строя = false;
                this.местоДля = null;
                McFriend.LOGGER.info("Боря: добыча — руду {} закрывал блок {}: выкопал его ({} из {})", new Object[]{б.toShortString(), помеха.toShortString(), this.помех, 4});
            }
            return;
        }
        double до = Math.sqrt(who.squaredDistanceTo(Vec3d.ofCenter((Vec3i)(this.место != null ? this.место : б))));
        if (до < this.ближе - 0.5) {
            this.ближе = до;
            this.кЦелиС = who.age;
        }
        if (this.trip >= 0 && who.trip() == this.trip && who.цельХода() != null && !who.ищетДорогу() && this.былТут.add(who.getBlockPos().asLong())) {
            this.кЦелиС = who.age;
        }
        if (who.age - this.кЦелиС > 240) {
            McFriend.LOGGER.info("Боря: добыча — до {} не добраться за {} с, этот блок пока не трогаю", б.toShortString(), 12);
            к.недостать(мир, б);
            this.цель = null;
            return;
        }
        Стоя стоя = Добывает.стоя(мир, who);
        boolean bl3 = отсюда = Кирка.дотянется(мир, who, стоя.глаза(), б) && (!б.equals(стоя.опора()) || Кирка.можноПодСобой(мир, б));
        if (this.место != null && this.место.equals(this.кМесту) && this.trip >= 0 && who.trip() == this.trip && Кирка.близко(who, this.место, б) && !тут.equals(this.место)) {
            if (отсюда && !this.пешкомПослан) {
                who.stop();
                this.trip = -1;
                this.послалВ = -1073741824;
            } else {
                if (who.ищетДорогу()) {
                    return;
                }
                if (!who.getRoute().reached() && who.isOnGround() && отсюда) {
                    McFriend.LOGGER.info("Боря: добыча — к месту вплотную {} у {} не пройти ({}), бью отсюда", new Object[]{this.место.toShortString(), б.toShortString(), who.getRoute().why()});
                    this.сРуки = б.toImmutable();
                    return;
                }
            }
        }
        if (!this.строя && this.пешкомПослан && this.место != null && this.место.equals(this.послалКуда) && this.trip >= 0 && who.trip() != this.trip && !who.ищетДорогу() && who.isOnGround() && отсюда && !тут.equals(this.место)) {
            McFriend.LOGGER.info("Боря: добыча — к месту поближе {} у {} пешком не дойти ({}), бью отсюда", new Object[]{this.место.toShortString(), б.toShortString(), who.getRoute().why()});
            if (!who.getBlockPos().equals(this.пешкомНетОткуда)) {
                this.пешкомНет.clear();
                this.пешкомНетОткуда = who.getBlockPos().toImmutable();
            }
            this.пешкомНет.add(this.место.asLong());
            this.сРуки = б.toImmutable();
            this.trip = -1;
            return;
        }
        if (!this.строя && this.смен >= 2 && отсюда && who.isOnGround()) {
            McFriend.LOGGER.info("Боря: добыча — к {} подходил то пешком, то с копанием ({} смены): не мечусь, бью отсюда; я в {}", new Object[]{б.toShortString(), this.смен, who.getBlockPos().toShortString()});
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            this.сРуки = б.toImmutable();
            this.trip = -1;
            return;
        }
        BlockPos куда = this.место;
        if (куда != null && куда.equals(this.послалКуда) && this.trip >= 0 && who.trip() == this.trip && who.цельХода() != null && (this.строя || this.пешкомПослан == отсюда)) {
            return;
        }
        if (this.строя && this.место != null && this.место.equals(this.послалКуда) && this.trip >= 0 && who.trip() != this.trip && !who.ищетДорогу() && who.isOnGround() && !тут.equals(this.место)) {
            McFriend.LOGGER.info("Боря: добыча — к точке {} у {} ходок не довёл ({}), беру другую", new Object[]{this.место.toShortString(), б.toShortString(), who.getRoute().why()});
            к.плохоеМесто(this.место);
            this.место = null;
            this.строя = false;
            this.послалКуда = null;
            this.trip = -1;
        }
        if (this.место == null && !who.isOnGround() && !who.isTouchingWater() && б.equals(стоя.опора()) && отсюда) {
            return;
        }
        if (who.age - this.послалВ < 20) {
            return;
        }
        this.послалВ = who.age;
        if (this.место == null) {
            this.место = Кирка.гдеВстать(мир, who, б);
            this.строя = false;
        }
        if (this.место == null) {
            this.место = Кирка.гдеСтроить(мир, who, б);
            boolean bl4 = this.строя = this.место != null;
            if (this.строя) {
                McFriend.LOGGER.info("Боря: добыча — готового места у {} нет: строю к точке {}, я в {}, блоков {}", new Object[]{б.toShortString(), this.место.toShortString(), who.getBlockPos().toShortString(), Burrow.блоков(who)});
            }
        }
        if (this.место == null && Кирка.местоУЛавы(мир, who, б)) {
            McFriend.LOGGER.info("Боря: добыча — у {} встать можно только ближе трёх клеток к лаве: не беру, мимо; я в {}", б.toShortString(), who.getBlockPos().toShortString());
            к.уЛавы(мир, б);
            this.цель = null;
            return;
        }
        if (this.место == null && this.помех < 4 && (рядом = Кирка.гдеВстатьБезЛуча(мир, who, б)) != null && !тут.equals(рядом)) {
            this.место = рядом;
            this.местоДля = б.toImmutable();
            return;
        }
        if (this.место == null && who.isOnGround() && this.помех < 4 && (закрывает = Кирка.заслон(мир, who, б)) != null) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
                this.trip = -1;
            }
            McFriend.LOGGER.info("Боря: добыча — к {} ни встать, ни построить, а с моей стороны её закрывает {}: выбиваю его, я в {}", new Object[]{б.toShortString(), закрывает.toShortString(), who.getBlockPos().toShortString()});
            this.заслон = закрывает;
            this.кЦелиС = who.age;
            return;
        }
        if (this.место == null) {
            McFriend.LOGGER.info("Боря: добыча — к {} ни встать, ни построить ({}): пока откладываю", б.toShortString(), (who.естьЧемСтроить() ? "точки рядом нет" : "строить нечем"));
            к.отложить(б);
            this.цель = null;
            return;
        }
        if (тут.equals(this.место) && who.isOnGround()) {
            к.плохоеМесто(this.место);
            this.место = null;
            this.строя = false;
            return;
        }
        if (this.строя) {
            who.пешком(false);
            this.пешкомПослан = false;
            if (к.сам()) {
                who.копатьЗаБлоками(true);
                this.копаетКРуде = true;
            }
            послал = who.sendToExact(this.место);
        } else {
            if (this.шёлПешком != null && this.шёлПешком != отсюда) {
                ++this.смен;
            }
            this.шёлПешком = отсюда;
            who.пешком(отсюда);
            this.пешкомПослан = отсюда;
            if (к.сам()) {
                who.копатьЗаБлоками(!отсюда);
                this.копаетКРуде = true;
            }
            послал = who.WalkTo(this.место);
        }
        if (послал) {
            this.trip = who.trip();
            this.кМесту = this.место;
            this.послалКуда = this.место;
        } else {
            к.плохоеМесто(this.место);
            this.место = null;
            this.строя = false;
            this.местоДля = null;
        }
    }

    private static Стоя стоя(ServerWorld мир, BoryaEntity who) {
        if (!who.isOnGround()) {
            BlockPos под = who.getBlockPos();
            int i = 0;
            while (i <= 4) {
                double верх;
                VoxelShape форма = мир.getBlockState(под).getCollisionShape((BlockView)мир, под);
                if (!форма.isEmpty() && (верх = (double)под.getY() + форма.getMax(Direction.Axis.Y)) <= who.getY() + 0.01) {
                    return new Стоя(new Vec3d(who.getX(), верх + (double)who.getStandingEyeHeight(), who.getZ()), под);
                }
                ++i;
                под = под.down();
            }
        }
        return new Стоя(who.getEyePos(), who.getBlockPos().down());
    }

    private void бить(BoryaEntity who, ServerWorld мир, Кирка к, BlockPos б) {
        ItemStack кирка;
        if (Compat.smartNpcНельзя(who, б)) {
            к.недостать(мир, б);
            this.цель = null;
            this.бью = null;
            return;
        }
        Кирка.Жила жила = к.жила;
        PlayerEntity ты = Кирка.ты(мир, who, 64.0);
        if (Кирка.подТобой(ты, б)) {
            к.недостать(мир, б);
            this.цель = null;
            return;
        }
        if (б.equals(who.getBlockPos().down())) {
            if (!Кирка.можноПодСобой(мир, б)) {
                McFriend.LOGGER.info("Боря: добыча — руда {} под ногами, а под ней лава или пусто: не бью, пока стою на ней", б.toShortString());
                к.отложить(б);
                this.цель = null;
                return;
            }
            if (!б.equals(this.бью)) {
                McFriend.LOGGER.info("Боря: добыча — руда {} под ногами: бью под собой, опущусь на её место; я в {}", б.toShortString(), who.getBlockPos().toShortString());
            }
        }
        BlockState s = Добывает.зажечь(мир, б, мир.getBlockState(б));
        if (!б.equals(this.бью)) {
            this.бью = б;
            this.сделано = 0.0;
            this.взмах = 0;
            this.бьюС = who.age;
            к.другойКиркой = Кирка.хозяйкинаНеБерёт(who, s);
            who.инструментДля(s);
            к.другойКиркой = false;
        }
        if (!(кирка = who.getMainHandStack()).isSuitableFor(s)) {
            this.бью = null;
            return;
        }
        Vec3d середина = Vec3d.ofCenter((Vec3i)б);
        Gaze.глазами(who, середина);
        who.копаетДелом();
        if (this.взмах++ % 6 == 0) {
            who.swingHand(Hand.MAIN_HAND);
            BlockSoundGroup звук = s.getSoundGroup();
            мир.playSound(null, б, звук.getHitSound(), SoundCategory.BLOCKS, (звук.getVolume() + 1.0f) / 8.0f, звук.getPitch() * 0.5f);
            мир.spawnParticles((ParticleEffect)new BlockStateParticleEffect(ParticleTypes.BLOCK, s), середина.x, середина.y, середина.z, 6, 0.3, 0.3, 0.3, 0.02);
            if (s.getBlock() instanceof RedstoneOreBlock) {
                мир.spawnParticles((ParticleEffect)DustParticleEffect.DEFAULT, середина.x, середина.y, середина.z, 8, 0.45, 0.45, 0.45, 0.0);
            }
        }
        double тиков = Math.max(1.0, Breaking.ticksКакНаЗемле((BlockView)мир, б, s, (LivingEntity)who));
        this.сделано += 1.0 / тиков;
        мир.setBlockBreakingInfo(who.getId(), б, Math.min(9, (int)(this.сделано * 10.0)));
        if (this.сделано < 1.0) {
            return;
        }
        мир.setBlockBreakingInfo(who.getId(), б, -1);
        this.бью = null;
        boolean хозяйкина = КиркаХозяйки.она(кирка);
        Map<Item, Integer> было = Кирка.рудноеУНего(who);
        int удача = MineProgress.удача();
        if (удача > 0 && who.getRandom().nextDouble() < УДАЧА[удача]) {
            for (ItemStack вещь : Block.getDroppedStacks((BlockState)s, (ServerWorld)мир, (BlockPos)б, null, (Entity)who, (ItemStack)ItemStack.EMPTY)) {
                Block.dropStack((World)мир, (BlockPos)б, (ItemStack)вещь);
            }
            мир.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, середина.x, середина.y, середина.z, 14, 0.45, 0.45, 0.45, 0.0);
            ++двойных;
            McFriend.LOGGER.info("Боря: удача {} — двойная добыча в {}", удача, б.toShortString());
        }
        мир.breakBlock(б, true, (Entity)who);
        Добывает.находка(who, мир, б);
        who.подобрать(б);
        ++жила.добыто;
        if (к.сам() && who.свояШахта().пол(б)) {
            к.полВыбит.add(б.toImmutable());
            McFriend.LOGGER.info("Боря: добыча — руда {} была полом моего хода: выбил, пол починю, когда кончу жилу", б.toShortString());
        }
        if (кирка.isDamageable()) {
            кирка.damage(1, (LivingEntity)who, EquipmentSlot.MAINHAND);
        }
        Map<Item, Integer> стало = Кирка.рудноеУНего(who);
        HashSet<Item> прибыло = new HashSet<Item>();
        for (Map.Entry<Item, Integer> е : стало.entrySet()) {
            int сколько = е.getValue() - было.getOrDefault(е.getKey(), 0);
            if (сколько <= 0) continue;
            к.добыл(е.getKey(), сколько);
            прибыло.add(е.getKey());
        }
        int уровень = MineProgress.добавитьОпыт(Добывает.вес(жила.какая));
        Object[] objectArray = new Object[11];
        objectArray[0] = жила.какая.метка;
        objectArray[1] = б.toShortString();
        objectArray[2] = who.age - this.бьюС;
        objectArray[3] = (int)Math.ceil(тиков);
        objectArray[4] = Добывает.вес(жила.какая);
        objectArray[5] = MineProgress.опыт();
        objectArray[6] = MineProgress.нужноОпыта();
        objectArray[7] = уровень > 0 ? ", уровень " + уровень : "";
        Object object = objectArray[8] = кирка.isEmpty() ? "сломалась" : кирка.getMaxDamage() - кирка.getDamage() + " осталось";
        objectArray[9] = КиркаХозяйки.она(кирка) ? "хозяйки" : (кирка.isEmpty() ? "-" : Registries.ITEM.getId(кирка.getItem()).getPath());
        Object[] objectArray2 = new Object[1];
        стоялВ = Math.sqrt(new Box(б).squaredMagnitude(who.getEyePos()));
        objectArray2[0] = стоялВ;
        objectArray[10] = String.format(Locale.ROOT, "%.1f", objectArray2);
        McFriend.LOGGER.info("Боря: добыча — выкопал {} в {} за {} тиков (как ты: {}), +{} опыта ({} из {}{}), кирка: {}, {}, стоял в {} бл", objectArray);
        if (к.сам()) {
            СамВШахту.вСчётПохода(who, б, жила.какая);
            return;
        }
        for (Первая п : ПЕРВЫЕ) {
            if (!прибыло.contains(п.кусок()) || п.была().getAsBoolean()) continue;
            п.сказана().run();
            this.показать(who, new ItemStack((ItemConvertible)п.кусок()), п.вид());
            return;
        }
        if (хозяйкина && !кирка.isEmpty() && КиркаХозяйки.осталось(кирка) <= 5 && !к.трещалаСказал) {
            к.трещалаСказал = true;
            this.показать(who, кирка, Lines.ШАХТА_КИРКА_ТРЕЩИТ);
        }
    }

    private void показать(BoryaEntity who, ItemStack вещь, Identifier вид) {
        Inventory inventory;
        ItemStack вПравой = who.getMainHandStack();
        if (!вПравой.isEmpty() && (inventory = who.bag()) instanceof SimpleInventory) {
            SimpleInventory мешок = (SimpleInventory)inventory;
            ItemStack не = мешок.addStack(вПравой.copy());
            // В руку кладём именно остаток: если мешок полон, кирка должна
            // остаться у Бори, а не исчезнуть (было ItemStack.EMPTY).
            who.setStackInHand(Hand.MAIN_HAND, не);
        }
        who.stop();
        ItemStack вЛевой = who.getOffHandStack();
        if (!вЛевой.isEmpty()) {
            who.equipStack(EquipmentSlot.OFFHAND, who.stow(вЛевой));
        }
        if (who.getOffHandStack().isEmpty()) {
            who.equipStack(EquipmentSlot.OFFHAND, вещь.copyWithCount(1));
            who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.0f);
            who.кирка().показано = вещь.getItem();
        }
        who.показывать(true);
        this.рука = УчитсяКопать.гдеРука(who);
        who.eyes().смотреть(this.рука, false);
        this.шаг = Шаг.ГОВОРИТ;
        if (!Remark.сказать(who, вид, this)) {
            this.убратьПоказ(who);
        }
    }

    private void говорит(BoryaEntity who) {
        if (this.рука != null) {
            who.eyes().смотреть(this.рука, false);
        }
        if (!who.bubble().моя(this)) {
            this.убратьПоказ(who);
        }
    }

    private void убратьПоказ(BoryaEntity who) {
        Кирка.убратьПоказ(who);
        if (who.кирка().жила != null) {
            who.инструментДля(who.кирка().жила.руда());
        }
        if (this.рука != null) {
            Gaze.отпустить(who, this.рука);
        }
        this.рука = null;
        this.шаг = Шаг.ИДЁТ;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || who.заказДобычи().активен() || !who.кирка().сам() && who.домойПоКнопке();
    }

    @Override
    public void end(BoryaEntity who) {
        World world;
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        if (this.бью != null && (world = who.getWorld()) instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            мир.setBlockBreakingInfo(who.getId(), this.бью, -1);
        }
        Кирка.убратьПоказ(who);
        if (this.рука != null) {
            Gaze.отпустить(who, this.рука);
        }
        who.строить(false);
        who.пешком(false);
        if (this.копаетКРуде) {
            who.копатьЗаБлоками(false);
            this.копаетКРуде = false;
        }
        this.цель = null;
        this.место = null;
        this.строя = false;
        this.бью = null;
        this.рука = null;
        this.trip = -1;
    }

    static {
        ПЕРВЫЕ = List.of(new Первая(Items.COAL, MineProgress::первыйУголь, MineProgress::первыйУгольСказан, Lines.ШАХТА_ПЕРВЫЙ_УГОЛЬ), new Первая(Items.RAW_IRON, MineProgress::первоеЖелезо, MineProgress::первоеЖелезоСказано, Lines.ШАХТА_ПЕРВОЕ_ЖЕЛЕЗО), new Первая(Items.LAPIS_LAZULI, MineProgress::первыйЛазурит, MineProgress::первыйЛазуритСказан, Lines.ШАХТА_ПЕРВЫЙ_ЛАЗУРИТ), new Первая(Items.RAW_GOLD, () -> MineProgress.перваяБыла("золото"), () -> MineProgress.перваяСказана("золото"), Lines.ШАХТА_ПЕРВОЕ_ЗОЛОТО), new Первая(Items.REDSTONE, () -> MineProgress.перваяБыла("красная"), () -> MineProgress.перваяСказана("красная"), Lines.ШАХТА_ПЕРВАЯ_КРАСНАЯ), new Первая(Items.DIAMOND, () -> MineProgress.перваяБыла("алмаз"), () -> MineProgress.перваяСказана("алмаз"), Lines.ШАХТА_ПЕРВЫЙ_АЛМАЗ), new Первая(Items.EMERALD, () -> MineProgress.перваяБыла("изумруд"), () -> MineProgress.перваяСказана("изумруд"), Lines.ШАХТА_ПЕРВЫЙ_ИЗУМРУД));
    }

    private static enum Шаг {
        ИДЁТ,
        ГОВОРИТ;

    }

    private record Первая(Item кусок, BooleanSupplier была, Runnable сказана, Identifier вид) {
    }

    private record Стоя(Vec3d глаза, BlockPos опора) {
    }
}

