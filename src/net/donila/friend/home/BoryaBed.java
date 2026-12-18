/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.perception.Weather;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.BedItem;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.Property;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestTypes;

public final class BoryaBed {
    public static final String МОЯ = "моя кровать";
    public static final String ЗАНЯЛ = "ты лёг в мою кровать";
    public static final String СЛОМАЛИ = "сломали мою кровать";
    private static final Object ГДЕ_БЫЛА = new Object();
    private static final Object НОВАЯ = new Object();
    public static final String ПЕРЕНЁС = "перенёс кровать";
    public static final String МОКНУ = "сплю под дождём";
    public static final int ПЕРЕНОСОВ = 2;
    private static final int РЯДОМ = 4;
    private static final int ИСКАТЬ = 48;
    private BlockPos где;
    private boolean назначена;
    private BlockPos недоступна;
    private long ночьНедоступна = -1L;
    private Block несу;
    private BlockPos взялОтсюда;
    private BlockPos несуВ;
    private Direction несуСмотрит;
    private double мимоСнял = -1.0;
    private double мимоПоставил = -1.0;
    private BlockPos уступил;
    private long уступилДо = -1L;
    private double мимоВорча = -1.0;
    private int трещины = -1;
    private int переносов;
    private long ночьПереносов = -1L;
    static final double ВИДИТ_МЕСТО = 16.0;
    private long целаВидел = -1L;
    static final int НА_ГЛАЗАХ = 40;
    static final double ВПЛОТНУЮ = 2.5;
    private boolean новуюСказать;
    private long новуюС;
    private static final long НОВУЮ_ПОМНИТ = 6000L;
    private static final double НОВУЮ_БЛИЖЕ = 6.0;
    private static final double НОВУЮ_ТЫ_БЛИЖЕ = 16.0;
    private BlockPos замена;
    private long ночьЗамены = -1L;
    private long ночьВорчал = -1L;

    public BlockPos где() {
        return this.где;
    }

    public void уступил(BlockPos где, long до) {
        this.уступил = где == null ? null : где.toImmutable();
        this.уступилДо = до;
    }

    public boolean уступлена(BlockPos где, long сейчас) {
        return this.уступил != null && this.уступил.equals(где) && сейчас < this.уступилДо;
    }

    public double мимоСнял() {
        return this.мимоСнял;
    }

    public double мимоПоставил() {
        return this.мимоПоставил;
    }

    public void мимоСнял(double градусов) {
        this.мимоСнял = градусов;
    }

    public void мимоПоставил(double градусов) {
        this.мимоПоставил = градусов;
    }

    public double мимоВорча() {
        return this.мимоВорча;
    }

    public void мимоВорча(double градусов) {
        this.мимоВорча = градусов;
    }

    public int трещины() {
        return this.трещины;
    }

    public void трещины(int стадия) {
        this.трещины = стадия;
    }

    public void недоступна(BlockPos кровать, ServerWorld мир) {
        this.недоступна = кровать.toImmutable();
        this.ночьНедоступна = мир.getTimeOfDay() / 24000L;
    }

    public boolean доступна(BlockPos кровать, ServerWorld мир) {
        return !кровать.equals(this.недоступна) || мир.getTimeOfDay() / 24000L != this.ночьНедоступна;
    }

    public boolean назначена() {
        return this.назначена;
    }

    public void назначить(BoryaEntity who, BlockPos изголовье) {
        this.где = изголовье.toImmutable();
        this.назначена = true;
        this.новуюСказать = false;
        McFriend.LOGGER.info("Боря: моя кровать — {} (назначили)", this.где.toShortString());
        BoryaBed.записать(who, МОЯ, "назначили");
    }

    public void проверить(BoryaEntity who) {
        BlockPos новая;
        ServerWorld мир;
        block13: {
            block12: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block12;
                мир = (ServerWorld)world;
                if (this.несу == null) break block13;
            }
            return;
        }
        Set<BlockPos> игроков = BoryaBed.кроватиИгроков(мир);
        HomeMemory.Дом дом = who.дом().дом();
        if (this.где != null) {
            if (!BoryaBed.изголовье(мир, this.где)) {
                if (BoryaBed.заметилПропажу(who, this.где, this.целаВидел)) {
                    this.потерял(who, СЛОМАЛИ, "сломали");
                }
            } else if (this.уступитьДругому(мир, who)) {
                this.потерял(who, null, "это кровать другого Бори");
            } else if (Compat.smartNpcОхраняемыйБлок(мир, this.где)) {
                this.потерял(who, null, "кровать у соседа SmartNpc");
            } else if (!(this.назначена || дом != null && BoryaBed.вДоме(дом, this.где))) {
                this.потерял(who, null, "она не в главном доме");
            } else if (!this.назначена && BoryaBed.кроватейВДоме(мир, дом) < 2) {
                this.потерял(who, null, "кровать в доме одна — твоя");
            }
        }
        // Чужие кровати — и игроков, и других Борь. Раньше двое Борь в одном
        // доме выбирали одну и ту же кровать (ближнюю к твоей), и второй,
        // найдя её занятой первым, оставался без места на ночь.
        Set<BlockPos> занятые = new java.util.HashSet<BlockPos>(игроков);
        занятые.addAll(BoryaBed.кроватиДругихБорь(мир, who));
        if (this.где == null && дом != null && (новая = BoryaBed.выбрать(мир, дом, занятые)) != null) {
            this.где = новая;
            this.назначена = false;
            this.новуюСказать = true;
            this.новуюС = мир.getTime();
            McFriend.LOGGER.info("Боря: моя кровать — {} (твоя вторая в доме)", новая.toShortString());
            BoryaBed.записать(who, МОЯ, "вторая в доме");
        }
    }

    /** Кровати остальных Борь в этом мире (у каждого Бори своя). */
    public static Set<BlockPos> кроватиДругихБорь(ServerWorld мир, BoryaEntity who) {
        Set<BlockPos> чужие = new java.util.HashSet<BlockPos>();
        for (BoryaEntity другой : мир.getEntitiesByType(net.donila.friend.entity.ModEntities.BORYA, LivingEntity::isAlive)) {
            if (другой == who || другой.кровать().где() == null) {
                continue;
            }
            чужие.add(другой.кровать().где());
        }
        return чужие;
    }

    /**
     * Эту же кровать считает своей другой Боря — кому-то из двоих надо уйти.
     * Остаётся тот, кому её назначили, при равенстве — с меньшим UUID
     * (чтобы оба Бори решили одинаково и не уступали друг другу по кругу).
     */
    private boolean уступитьДругому(ServerWorld мир, BoryaEntity who) {
        for (BoryaEntity другой : мир.getEntitiesByType(net.donila.friend.entity.ModEntities.BORYA, LivingEntity::isAlive)) {
            if (другой == who || !this.где.equals(другой.кровать().где())) {
                continue;
            }
            boolean егоНазначена = другой.кровать().назначена();
            if (this.назначена != егоНазначена) {
                return егоНазначена;
            }
            if (who.getUuid().compareTo(другой.getUuid()) > 0) {
                return true;
            }
        }
        return false;
    }

    public static boolean заметилПропажу(BoryaEntity who, BlockPos где, long целаВидел) {
        double даль = who.getEyePos().distanceTo(Vec3d.ofCenter((Vec3i)где));
        if (даль <= 2.5) {
            return true;
        }
        return целаВидел >= 0L && who.getWorld().getTime() - целаВидел <= 40L && BoryaBed.видитМесто(who, где);
    }

    public void глядеть(BoryaEntity who) {
        ServerWorld мир;
        block7: {
            block6: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block6;
                мир = (ServerWorld)world;
                if (this.где != null && this.несу == null) break block7;
            }
            return;
        }
        if (BoryaBed.изголовье(мир, this.где)) {
            if (BoryaBed.видитМесто(who, this.где)) {
                this.целаВидел = мир.getTime();
            }
            return;
        }
        if (BoryaBed.заметилПропажу(who, this.где, this.целаВидел)) {
            this.потерял(who, СЛОМАЛИ, "сломали");
        }
    }

    public static boolean видитМесто(BoryaEntity who, BlockPos где) {
        Vec3d середина = Vec3d.ofCenter((Vec3i)где);
        double даль = who.getEyePos().distanceTo(середина);
        if (даль <= 2.5) {
            return true;
        }
        return даль <= 16.0 && Sights.передГлазами((Entity)who, середина) && Sights.видноВКлетке((Entity)who, где);
    }

    public void нетНаМесте(BoryaEntity who) {
        ServerWorld мир;
        World world;
        if (this.где != null && (world = who.getWorld()) instanceof ServerWorld && !BoryaBed.изголовье(мир = (ServerWorld)world, this.где)) {
            this.потерял(who, СЛОМАЛИ, "сломали — пришёл, а её нет");
        }
    }

    private void потерял(BoryaEntity who, String событие, String почему) {
        McFriend.LOGGER.info("Боря: кровать {} больше не моя — {}", this.где.toShortString(), почему);
        if (событие != null) {
            BoryaBed.записать(who, событие, почему);
        }
        if (СЛОМАЛИ.equals(событие) && !who.isSleeping() && Remark.сказать(who, Lines.КРОВАТЬ_СЛОМАЛИ, ГДЕ_БЫЛА)) {
            who.смотретьПокаГоворит(new Vec3d((double)this.где.getX() + 0.5, (double)this.где.getY() + 0.3, (double)this.где.getZ() + 0.5), ГДЕ_БЫЛА);
        }
        this.где = null;
        this.назначена = false;
        this.новуюСказать = false;
    }

    public void сказатьПроНовую(BoryaEntity who) {
        if (!this.новуюСказать || this.где == null) {
            return;
        }
        if (this.где.equals(who.getSleepingPosition().orElse(null)) || who.getWorld().getTime() - this.новуюС > 6000L) {
            this.новуюСказать = false;
            return;
        }
        if (who.isSleeping() || who.вОбмороке() || who.bubble().говорит()) {
            return;
        }
        Task дело = who.tasks().current();
        if (who.злится() || who.fleeing() || дело != null && !(дело instanceof NothingToDo) && !(дело instanceof Sleep) && !"ходить за мной".equals(дело.name())) {
            return;
        }
        if (this.где.getSquaredDistance((Position)who.getPos()) > 36.0 || who.getWorld().getClosestPlayer((Entity)who, 16.0) == null) {
            return;
        }
        if (Remark.сказать(who, Lines.НОВАЯ_КРОВАТЬ, НОВАЯ, Set.of("сам"))) {
            this.новуюСказать = false;
            who.смотретьПокаГоворит(new Vec3d((double)this.где.getX() + 0.5, (double)this.где.getY() + 0.3, (double)this.где.getZ() + 0.5), НОВАЯ);
        }
    }

    private static void записать(BoryaEntity who, String событие, String как) {
        who.diary().write(who.getWorld().getTime(), событие, как, "кровать", 1, "кровать");
    }

    static int кроватейВДоме(ServerWorld мир, HomeMemory.Дом дом) {
        Placed поставил = Placed.of(мир);
        return (int)мир.getPointOfInterestStorage().getSortedTypesAndPositions(тип -> тип.matchesKey(PointOfInterestTypes.HOME), где -> поставил.есть((BlockPos)где) && BoryaBed.изголовье(мир, где) && BoryaBed.вДоме(дом, где) && !Compat.smartNpcОхраняемыйБлок(мир, где), BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z()), 48, PointOfInterestStorage.OccupationStatus.ANY).count();
    }

    public static Set<BlockPos> кроватиТвои(ServerWorld мир, BoryaEntity who) {
        HashSet<BlockPos> твои = new HashSet<BlockPos>(BoryaBed.кроватиИгроков(мир));
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null) {
            return твои;
        }
        BlockPos своя = who.кровать().где();
        Placed поставил = Placed.of(мир);
        мир.getPointOfInterestStorage().getSortedTypesAndPositions(тип -> тип.matchesKey(PointOfInterestTypes.HOME), где -> поставил.есть((BlockPos)где) && BoryaBed.изголовье(мир, где) && BoryaBed.вДоме(дом, где) && !где.equals(своя) && !Compat.smartNpcОхраняемыйБлок(мир, где), BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z()), 48, PointOfInterestStorage.OccupationStatus.ANY).forEach(пара -> твои.add((BlockPos)пара.getSecond()));
        return твои;
    }

    static BlockPos выбрать(ServerWorld мир, HomeMemory.Дом дом, Set<BlockPos> игроков) {
        if (BoryaBed.кроватейВДоме(мир, дом) < 2) {
            return null;
        }
        BlockPos от = null;
        for (BlockPos к : игроков) {
            if (!BoryaBed.вДоме(дом, к)) continue;
            от = к;
            break;
        }
        if (от == null) {
            от = BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z());
        }
        Placed поставил = Placed.of(мир);
        return мир.getPointOfInterestStorage().getSortedTypesAndPositions(тип -> тип.matchesKey(PointOfInterestTypes.HOME), где -> !игроков.contains(где) && поставил.есть((BlockPos)где) && BoryaBed.изголовье(мир, где) && BoryaBed.вДоме(дом, где) && !Compat.smartNpcОхраняемыйБлок(мир, где), от, 48, PointOfInterestStorage.OccupationStatus.ANY).map(пара -> (BlockPos)пара.getSecond()).findFirst().orElse(null);
    }

    public BlockPos замена(ServerWorld мир) {
        return мир.getTimeOfDay() / 24000L == this.ночьЗамены ? this.замена : null;
    }

    public void замена(ServerWorld мир, BlockPos где) {
        this.замена = где.toImmutable();
        this.ночьЗамены = мир.getTimeOfDay() / 24000L;
    }

    public void ворчит(BoryaEntity who, ServerWorld мир, String кто) {
        long ночь = мир.getTimeOfDay() / 24000L;
        if (ночь == this.ночьВорчал) {
            return;
        }
        this.ночьВорчал = ночь;
        McFriend.LOGGER.info("Боря: в моей кровати {} — ворчу, лягу в другую", кто);
        BoryaBed.записать(who, ЗАНЯЛ, кто);
    }

    public static String ктоВней(ServerWorld мир, BlockPos где) {
        for (ServerPlayerEntity игрок : мир.getPlayers()) {
            if (!игрок.isSleeping() || !где.equals(игрок.getSleepingPosition().orElse(null))) continue;
            return "ты";
        }
        return мир.getEntitiesByClass(LivingEntity.class, new Box(где).expand(1.0), е -> е.isSleeping() && где.equals(е.getSleepingPosition().orElse(null))).stream().map(е -> е.getName().getString()).findFirst().orElse(null);
    }

    public static Set<BlockPos> кроватиИгроков(ServerWorld мир) {
        HashSet<BlockPos> все = new HashSet<BlockPos>();
        for (ServerPlayerEntity игрок : мир.getServer().getPlayerManager().getPlayerList()) {
            if (игрок.getSpawnPointPosition() == null || игрок.getSpawnPointDimension() != мир.getRegistryKey()) continue;
            все.add(игрок.getSpawnPointPosition());
        }
        return все;
    }

    public static boolean изголовье(ServerWorld мир, BlockPos где) {
        BlockState s = мир.getBlockState(где);
        return s.getBlock() instanceof BedBlock && s.get((Property)BedBlock.PART) == BedPart.HEAD;
    }

    public static boolean вДоме(HomeMemory.Дом дом, BlockPos p) {
        if (p.getY() < дом.низ() - 1 || p.getY() > дом.верх()) {
            return false;
        }
        float[] x = дом.углыX();
        float[] z = дом.углыZ();
        int n = x.length;
        double px = (double)p.getX() + 0.5;
        double pz = (double)p.getZ() + 0.5;
        if (n < 3) {
            return false;
        }
        for (int i = 0; i < n; ++i) {
            int j = (i + 1) % n;
            if (!((double)(x[j] - x[i]) * (pz - (double)z[i]) - (double)(z[j] - z[i]) * (px - (double)x[i]) < -1.0E-9)) continue;
            return false;
        }
        return true;
    }

    public static boolean подДождём(ServerWorld мир, BlockPos голова) {
        BlockState s = мир.getBlockState(голова);
        if (!(s.getBlock() instanceof BedBlock)) {
            return false;
        }
        BlockPos ноги = голова.offset(((Direction)s.get((Property)BedBlock.FACING)).getOpposite());
        return Weather.падает((World)мир, голова.up()) == Biome.Precipitation.RAIN || Weather.падает((World)мир, ноги.up()) == Biome.Precipitation.RAIN;
    }

    public boolean несёт() {
        return this.несу != null;
    }

    public Block несу() {
        return this.несу;
    }

    public BlockPos взялОтсюда() {
        return this.взялОтсюда;
    }

    public BlockPos несуВ() {
        return this.несуВ;
    }

    public Direction несуСмотрит() {
        return this.несуСмотрит;
    }

    public void несуВ(BlockPos голова, Direction смотрит) {
        this.несуВ = голова.toImmutable();
        this.несуСмотрит = смотрит;
    }

    public boolean можноПеренести(ServerWorld мир) {
        return мир.getTimeOfDay() / 24000L != this.ночьПереносов || this.переносов < 2;
    }

    public void взял(BoryaEntity who, ServerWorld мир, BlockPos куда, Direction смотрит) {
        if (this.где == null || !BoryaBed.изголовье(мир, this.где)) {
            return;
        }
        BlockPos голова = this.где;
        BlockState s = мир.getBlockState(голова);
        BlockPos ноги = голова.offset(((Direction)s.get((Property)BedBlock.FACING)).getOpposite());
        if (Compat.smartNpcОхраняемыйБлок(мир, голова) || Compat.smartNpcОхраняемыйБлок(мир, ноги)) {
            McFriend.LOGGER.info("Боря: кровать {} у соседа SmartNpc — не беру", голова.toShortString());
            return;
        }
        BlockState н = мир.getBlockState(ноги);
        long ночь = мир.getTimeOfDay() / 24000L;
        if (ночь != this.ночьПереносов) {
            this.ночьПереносов = ночь;
            this.переносов = 0;
        }
        ++this.переносов;
        this.несу = s.getBlock();
        this.взялОтсюда = голова.toImmutable();
        this.несуВ(куда, смотрит);
        this.где = null;
        this.назначена = false;
        who.equipStack(EquipmentSlot.OFFHAND, new ItemStack((ItemConvertible)this.несу));
        who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 2.0f);
        who.swingHand(Hand.MAIN_HAND);
        мир.breakBlock(голова, false, (Entity)who);
        if (н.getBlock() instanceof BedBlock) {
            мир.syncWorldEvent(2001, ноги, Block.getRawIdFromState((BlockState)н));
            if (мир.getBlockState(ноги).getBlock() instanceof BedBlock) {
                мир.removeBlock(ноги, false);
            }
        }
        McFriend.LOGGER.info("Боря: снял кровать {} — несу под навес в {}", голова.toShortString(), куда.toShortString());
    }

    public void поставил(BoryaEntity who, BlockPos голова, String как) {
        this.где = голова.toImmutable();
        this.назначена = true;
        this.несу = null;
        this.взялОтсюда = null;
        this.несуВ = null;
        this.несуСмотрит = null;
        BoryaBed.изРук(who);
        McFriend.LOGGER.info("Боря: поставил кровать {} — {}", голова.toShortString(), как);
        BoryaBed.записать(who, ПЕРЕНЁС, как);
    }

    public void мокну(BoryaEntity who, String почему) {
        McFriend.LOGGER.info("Боря: сплю под дождём — {}", почему);
        BoryaBed.записать(who, МОКНУ, почему);
    }

    public static void поставить(ServerWorld мир, BoryaEntity who, Block кровать, BlockPos голова, Direction смотрит) {
        BlockState s = (BlockState)кровать.getDefaultState().with((Property)BedBlock.FACING, (Comparable)смотрит);
        BlockPos ноги = голова.offset(смотрит.getOpposite());
        if (Compat.smartNpcОхраняемыйБлок(мир, голова) || Compat.smartNpcОхраняемыйБлок(мир, ноги)) {
            McFriend.LOGGER.info("Боря: место {} у соседа SmartNpc — кровать не ставлю", голова.toShortString());
            return;
        }
        мир.setBlockState(ноги, (BlockState)s.with((Property)BedBlock.PART, (Comparable)BedPart.FOOT), 3);
        мир.setBlockState(голова, (BlockState)s.with((Property)BedBlock.PART, (Comparable)BedPart.HEAD), 3);
        BlockSoundGroup звук = s.getSoundGroup();
        мир.playSound(null, голова, звук.getPlaceSound(), SoundCategory.BLOCKS, (звук.getVolume() + 1.0f) / 2.0f, звук.getPitch() * 0.8f);
        мир.emitGameEvent((RegistryEntry)GameEvent.BLOCK_PLACE, голова, GameEvent.Emitter.of((Entity)who, (BlockState)s));
    }

    public static Vec3d середина(BlockPos голова, Direction смотрит) {
        return Vec3d.of((Vec3i)голова).add(0.5 - (double)смотрит.getOffsetX() * 0.5, 0.5625, 0.5 - (double)смотрит.getOffsetZ() * 0.5);
    }

    public static boolean никого(ServerWorld мир, BoryaEntity who, BlockPos голова, BlockPos ноги) {
        Box где = new Box(голова).union(new Box(ноги));
        return мир.getEntitiesByClass(LivingEntity.class, где, е -> е != who).isEmpty();
    }

    public void положитьРядом(BoryaEntity who, ServerWorld мир, String почему) {
        if (this.несу == null) {
            return;
        }
        Место место = BoryaBed.местоРядом(who, мир);
        if (место != null) {
            who.swingHand(Hand.OFF_HAND);
            BoryaBed.поставить(мир, who, this.несу, место.голова(), место.смотрит());
            this.поставил(who, место.голова(), "рядом с собой — " + почему);
            return;
        }
        BoryaBed.изРук(who);
        ItemStack осталось = who.stow(new ItemStack((ItemConvertible)this.несу));
        if (осталось.isEmpty()) {
            McFriend.LOGGER.info("Боря: кровать поставить негде — убрал в мешок, поставлю, как найду место ({})", почему);
        } else {
            who.dropStack(осталось);
            McFriend.LOGGER.info("Боря: кровать поставить негде, мешок полон — бросил под ноги ({})", почему);
        }
        this.несу = null;
        this.взялОтсюда = null;
        this.несуВ = null;
        this.несуСмотрит = null;
    }

    public boolean изМешка(BoryaEntity who, ServerWorld мир) {
        if (this.где != null || this.несу != null || мир.isDay()) {
            return false;
        }
        int слот = -1;
        for (int i = 0; i < who.bag().size(); ++i) {
            if (!(who.bag().getStack(i).getItem() instanceof BedItem)) continue;
            слот = i;
            break;
        }
        if (слот < 0) {
            return false;
        }
        Место место = BoryaBed.местоРядом(who, мир);
        if (место == null) {
            return false;
        }
        ItemStack кровать = who.bag().getStack(слот);
        Block какая = ((BedItem)кровать.getItem()).getBlock();
        who.swingHand(Hand.MAIN_HAND);
        BoryaBed.поставить(мир, who, какая, место.голова(), место.смотрит());
        кровать.decrement(1);
        who.bag().setStack(слот, кровать.isEmpty() ? ItemStack.EMPTY : кровать);
        this.поставил(who, место.голова(), "из мешка");
        return true;
    }

    private static Место местоРядом(BoryaEntity who, ServerWorld мир) {
        BlockPos у = who.getBlockPos();
        BlockPos лучшая = null;
        Direction лучшаяСмотрит = null;
        double лучше = Double.MAX_VALUE;
        for (int dy = -1; dy <= 1; ++dy) {
            for (int dx = -4; dx <= 4; ++dx) {
                for (int dz = -4; dz <= 4; ++dz) {
                    BlockPos голова = у.add(dx, dy, dz);
                    for (Direction смотрит : Direction.Type.HORIZONTAL) {
                        BlockPos ноги = голова.offset(смотрит.getOpposite());
                        if (!BoryaBed.влезет(мир, голова) || !BoryaBed.влезет(мир, ноги) || !BoryaBed.никого(мир, who, голова, ноги)) continue;
                        boolean сухо = !BoryaBed.подДождёмКлетка(мир, голова) && !BoryaBed.подДождёмКлетка(мир, ноги);
                        double d = голова.getSquaredDistance((Vec3i)у);
                        double d2 = сухо ? 10000.0 : 0.0;
                        double даль = d - d2;
                        if (!(даль < лучше)) continue;
                        лучше = даль;
                        лучшая = голова;
                        лучшаяСмотрит = смотрит;
                    }
                }
            }
        }
        return лучшая == null ? null : new Место(лучшая.toImmutable(), лучшаяСмотрит);
    }

    private static void изРук(BoryaEntity who) {
        if (who.getOffHandStack().getItem() instanceof BedItem) {
            who.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
    }

    private static boolean влезет(ServerWorld мир, BlockPos к) {
        if (Compat.smartNpcОхраняемыйБлок(мир, к)) {
            return false;
        }
        BlockState s = мир.getBlockState(к);
        BlockPos под = к.down();
        return s.getFluidState().isEmpty() && (s.isAir() || s.isReplaceable()) && мир.getBlockState(под).isSideSolidFullSquare((BlockView)мир, под, Direction.UP);
    }

    private static boolean подДождёмКлетка(ServerWorld мир, BlockPos к) {
        return Weather.падает((World)мир, к) == Biome.Precipitation.RAIN;
    }

    public void save(NbtCompound tag) {
        if (this.где == null && this.несу == null) {
            return;
        }
        NbtCompound к = new NbtCompound();
        if (this.где != null) {
            к.putLong("где", this.где.asLong());
            к.putBoolean("назначена", this.назначена);
        }
        if (this.несу != null) {
            к.putString("несу", Registries.BLOCK.getId(this.несу).toString());
            if (this.взялОтсюда != null) {
                к.putLong("откуда", this.взялОтсюда.asLong());
            }
            if (this.несуВ != null && this.несуСмотрит != null) {
                к.putLong("куда", this.несуВ.asLong());
                к.putInt("смотрит", this.несуСмотрит.getHorizontal());
            }
        }
        tag.put("Кровать", (NbtElement)к);
    }

    public void load(NbtCompound tag) {
        if (!tag.contains("Кровать")) {
            return;
        }
        NbtCompound к = tag.getCompound("Кровать");
        this.где = к.contains("где") ? BlockPos.fromLong((long)к.getLong("где")) : null;
        this.назначена = к.getBoolean("назначена");
        if (к.contains("несу")) {
            Block какая = (Block)Registries.BLOCK.get(Identifier.of((String)к.getString("несу")));
            this.несу = какая instanceof BedBlock ? какая : Blocks.RED_BED;
            BlockPos blockPos = this.взялОтсюда = к.contains("откуда") ? BlockPos.fromLong((long)к.getLong("откуда")) : null;
            if (к.contains("куда")) {
                this.несуВ = BlockPos.fromLong((long)к.getLong("куда"));
                this.несуСмотрит = Direction.fromHorizontal((int)к.getInt("смотрит"));
            }
        }
    }

    static {
        Diary.класс(МОЯ, Diary.Класс.ВПЕЧАТЛЕНИЯ);
        Diary.класс(ЗАНЯЛ, Diary.Класс.ВПЕЧАТЛЕНИЯ);
        Diary.класс(СЛОМАЛИ, Diary.Класс.ВПЕЧАТЛЕНИЯ);
        Diary.класс(ПЕРЕНЁС, Diary.Класс.ВПЕЧАТЛЕНИЯ);
        Diary.класс(МОКНУ, Diary.Класс.ВПЕЧАТЛЕНИЯ);
    }

    private record Место(BlockPos голова, Direction смотрит) {
    }
}

