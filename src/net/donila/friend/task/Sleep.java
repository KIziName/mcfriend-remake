/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.Sounds;
import net.donila.friend.task.BedCarry;
import net.donila.friend.task.BedShelter;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Hide;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Task;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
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
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraft.world.poi.PointOfInterestStorage;
import net.minecraft.world.poi.PointOfInterestTypes;

public final class Sleep
implements Task {
    static final int RANK = 3;
    static final int ДАЛЬ = 48;
    static final double ЛЕЧЬ = 2.0;
    static final double ЛЕЧЬ_ПО_ВЫСОТЕ = 1.5;
    static final long НОЧЬ_С = 12542L;
    static final long НОЧЬ_ДО = 23460L;
    public static final int ПРОВЕРЯТЬ = 20;
    static final int ИДТИ = 1200;
    private int идтиТиков = 1200;
    static final int ИСКАТЬ = 300;
    private final BedShelter навес = new BedShelter();
    private boolean ищет;
    private int искал;
    private int смотрел;
    static final int ПРИЦЕЛ = 8;
    static final int ЛОМАТЬ = 30;
    static final int ВЗМАХ = 6;
    private int ломал = -1;
    private boolean чужая;
    private long чужаяЦелаВидел = -1L;
    private int ворчал = -1;
    static final int ВОРЧАТЬ = 40;
    private Object взгляд;
    private long лёгВ = -1L;
    private boolean заТобойЛёг;
    private boolean лёгСТобой;
    public static final int ДОМ_ОЧЕНЬ_ДАЛЕКО = 300;
    private boolean лёгДнём;
    private boolean лёгВПути;
    private boolean вШахте;
    private boolean тыПоставил;
    static final double ВШАХТЕ_ДО = 7.0;
    private static final Object ИДУ_СПАТЬ_ЧЬЯ = new Object();
    private boolean лёгСухим;
    private boolean промок;
    public static final double ЖДАТЬ_У_КРОВАТИ = 16.0;
    public static final long РАЗБУДИЛИ = 1200L;
    static final long РАЗБУДИЛИ_БЕЗ_СИЛ = 200L;
    static final double ВЫСПАЛСЯ = 9.0;
    private boolean желает;
    private boolean пожелал;
    private boolean мокнет;
    private boolean мокнетБезСил;
    static final double СИЛ_НЕСТИ = 1.0;
    private boolean уступает;
    private PlayerEntity уступаетКому;
    private long уступилДо = -1L;
    private boolean уступилСказал;
    private PlayerEntity уступилКому;
    private BlockPos уступил;
    static final int УСТУПИЛ_ЖДАТЬ = 160;
    private int гонит = -1;
    static final int ГНАТЬ = 30;
    static final long УСТУПИТЬ = 200L;
    private BedShelter.Место куда;
    private BlockPos кровать;
    private BlockPos найдена;
    private boolean лёг;
    private boolean кончил;
    private int trip = -1;
    private int шёл;
    private final Set<BlockPos> плохие = new HashSet<BlockPos>();
    private long ночьПлохих = -1L;
    static final int РЯДОМ_НИЧЬЯ = 24;
    static final int СПИТ_ДОЛГО = 100;
    private boolean немогуЛечь;
    static final double МОНСТРЫ_ВБОК = 8.0;
    static final double МОНСТРЫ_ВЫСОТА = 5.0;
    static final double ПОЖЕЛАТЬ_РЯДОМ = 16.0;
    static final double УШЁЛ = 6.0;
    private PlayerEntity ворчалСтоя;

    static boolean неЛожится(ServerWorld мир, BoryaEntity who) {
        long в = who.разбудилиВ();
        if (в < 0L) {
            return false;
        }
        double сил = who.meters().value("энергия");
        long прошло = мир.getTime() - в;
        if (сил < 3.0 || who.разбудилиБезСил()) {
            return прошло < 200L;
        }
        if (сил < 9.0 || !who.разбудилиДоУтра()) {
            return прошло < 1200L;
        }
        if (мир.isDay()) {
            who.разбудилиЗабыть();
            return false;
        }
        return true;
    }

    @Override
    public String name() {
        return "спать";
    }

    @Override
    public int rank() {
        return this.лёг ? 50 : (this.занятКроватью() ? 15 : 3);
    }

    @Override
    public String doing() {
        if (this.лёг) {
            return "спит";
        }
        if (this.ворчал >= 0) {
            return "ворчит: в его кровати лежат";
        }
        if (this.гонит >= 0) {
            return "прогоняет жителя из своей кровати";
        }
        return this.кровать == null ? "" : (this.чужая ? "идёт в другую кровать " : "идёт к кровати ") + this.кровать.toShortString();
    }

    boolean занятКроватью() {
        return this.ищет || this.ломал >= 0 || this.ворчал >= 0 || this.гонит >= 0 || this.уступилДо >= 0L;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        World world;
        if (who.isSleeping()) {
            return true;
        }
        if (who.ordered() || who.age % 20 != 0 || !((world = who.getWorld()) instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        if (who.вПутиДомой() && !Tiredness.устал(who) && !Sleep.тыЛёг(мир, who)) {
            return false;
        }
        if (who.hurtTime > 0) {
            return false;
        }
        BlockPos ждал = who.ждётНочиУ();
        if (!(ждал == null || Tiredness.устал(who) && мир.getBlockState(ждал).getBlock() instanceof BedBlock)) {
            who.ждётНочиУ(null);
        }
        if (!Sleep.пораПоВремени(мир, who)) {
            return false;
        }
        if (who.ждётНочиУ() != null && !Sleep.пораЛечь(мир, who) && (Sleep.ждётРядом(who) || who.tasks().current() instanceof Hide)) {
            return false;
        }
        if (мир.getTime() < who.обиделсяДо()) {
            return false;
        }
        if (Sleep.неЛожится(мир, who) && !Sleep.тыЛёг(мир, who)) {
            return false;
        }
        Task сейчас = who.tasks().current();
        if (!(сейчас == null || сейчас instanceof NothingToDo || сейчас instanceof HomeIdle || Tiredness.устал(who))) {
            return false;
        }
        who.кровать().проверить(who);
        who.кровать().изМешка(who, мир);
        BlockPos куда = Sleep.кудаЛечь(мир, who);
        // пораПоВремени and order state were checked above. Reuse this bed
        // instead of repeating the same potentially expensive POI search.
        if (куда == null || this.плохие(мир).contains(куда) || who.ordered()) {
            return false;
        }
        this.найдена = куда;
        return true;
    }

    static boolean можноСпать(ServerWorld мир) {
        return !мир.isDay();
    }

    public static boolean ждётРядом(BoryaEntity who) {
        double dz;
        BlockPos кровать = who.ждётНочиУ();
        if (кровать == null) {
            return false;
        }
        Vec3d к = Vec3d.ofBottomCenter((Vec3i)кровать);
        double dx = who.getX() - к.x;
        return dx * dx + (dz = who.getZ() - к.z) * dz <= 256.0;
    }

    static boolean тыЛёг(ServerWorld мир, BoryaEntity who) {
        for (ServerPlayerEntity игрок : мир.getPlayers()) {
            if (!игрок.isSleeping() || !(игрок.squaredDistanceTo((Entity)who) <= 2304.0)) continue;
            return true;
        }
        return false;
    }

    static boolean пораПоВремени(ServerWorld мир, BoryaEntity who) {
        if (who.свояШахта().вПоходе()) {
            return Tiredness.отдыхает(who);
        }
        // Actual nearby owner sleep is stronger evidence than cached sky darkness.
        if (Sleep.тыЛёг(мир, who)) return true;
        if (who.шахта().заперта() || who.заМнойДалеко()) {
            return Sleep.кроватьВШахте(мир, who) != null || Sleep.можноСпать(мир) && Sleep.тыЛёг(мир, who);
        }
        boolean заМной = who.switched("ходить за мной");
        if (Tiredness.отдыхает(who) || Tiredness.устал(who)) {
            return true;
        }
        if (!Sleep.можноСпать(мир)) {
            return false;
        }
        return Sleep.ночь(мир) && !заМной && !who.шахта().сам().тренировочнаяНочь(who) || Sleep.тыЛёг(мир, who);
    }

    static boolean вПутиДалеко(BoryaEntity who) {
        HomeMemory.Дом д = who.дом().дом();
        return who.вПутиДомой() && д != null && Math.hypot(who.getX() - д.x(), who.getZ() - д.z()) > 32.0;
    }

    static boolean пораЛечь(ServerWorld мир, BoryaEntity who) {
        if (Sleep.тыЛёг(мир, who)) return true;
        if (who.шахта().заперта() || who.заМнойДалеко()) {
            return Sleep.кроватьВШахте(мир, who) != null || Sleep.можноСпать(мир) && Sleep.тыЛёг(мир, who);
        }
        if (Sleep.вПутиДалеко(who) && Tiredness.устал(who)) {
            return true;
        }
        if (Tiredness.отдыхает(who)) {
            return true;
        }
        if (!Sleep.можноСпать(мир)) {
            return false;
        }
        boolean заМной = who.switched("ходить за мной");
        return Sleep.ночь(мир) && !заМной && (!who.шахта().сам().тренировочнаяНочь(who) || Tiredness.устал(who)) || Sleep.тыЛёг(мир, who);
    }

    public static boolean естьГдеЛечь(BoryaEntity who) {
        ServerWorld мир;
        World world = who.getWorld();
        return world instanceof ServerWorld && Sleep.кудаЛечь(мир = (ServerWorld)world, who) != null;
    }

    public static boolean домОченьДалеко(BoryaEntity who) {
        BlockPos своя = who.кровать().где();
        return своя != null && своя.getSquaredDistance((Vec3i)who.getBlockPos()) > 90000.0;
    }

    static String случайСна(BoryaEntity who, boolean сТобой) {
        double сил = who.meters().value("энергия");
        return сТобой ? "лёг с тобой" : (сил <= 1.0 ? "без сил" : (сил < 5.0 ? "уставший" : "бодрый"));
    }

    static BlockPos кудаЛечь(ServerWorld мир, BoryaEntity who) {
        boolean своейНет;
        BlockPos своя = who.кровать().где();
        long сейчас = мир.getTime();
        if (who.шахта().заперта()) {
            BlockPos вШахте = Sleep.кроватьВШахте(мир, who);
            if (вШахте != null) {
                return вШахте;
            }
            if (!Sleep.тыЛёг(мир, who)) {
                return null;
            }
            BlockPos ничья = Sleep.ничьяРядом(мир, who, сейчас, 24, false, true);
            return ничья != null ? ничья : Sleep.сЖителемРядом(мир, who, сейчас, 24);
        }
        if (своя != null && who.кровать().доступна(своя, мир) && !who.кровать().уступлена(своя, сейчас) && своя.getSquaredDistance((Vec3i)who.getBlockPos()) <= 2304.0 && (Sleep.свободна(мир, своя) || Sleep.занятаЖителем(мир, своя) || !BoryaBed.изголовье(мир, своя) || Sleep.занятаИгроком(мир, своя) && Sleep.кудаВместо(мир, who, своя) != null)) {
            return своя;
        }
        boolean bl = своейНет = своя == null || !who.кровать().доступна(своя, мир) || своя.getSquaredDistance((Vec3i)who.getBlockPos()) > 2304.0;
        if (Tiredness.устал(who)) {
            BlockPos рядом = Sleep.ничьяРядом(мир, who, сейчас, 48, Tiredness.безСил(who), true);
            if (рядом != null) {
                return рядом;
            }
            BlockPos сЖителем = Sleep.сЖителемРядом(мир, who, сейчас, 48);
            if (сЖителем != null) {
                return сЖителем;
            }
            if (Sleep.вПутиДалеко(who)) {
                return null;
            }
            if (своя != null && who.кровать().доступна(своя, мир) && !who.кровать().уступлена(своя, сейчас) && своя.getSquaredDistance((Vec3i)who.getBlockPos()) <= 90000.0 && (Sleep.свободна(мир, своя) || Sleep.занятаЖителем(мир, своя) || !BoryaBed.изголовье(мир, своя))) {
                return своя;
            }
            return null;
        }
        if (своейНет || who.switched("ходить за мной") && Sleep.тыЛёг(мир, who)) {
            BlockPos ничья = Sleep.ничьяРядом(мир, who, сейчас);
            if (ничья == null) {
                ничья = Sleep.ничьяРядом(мир, who, сейчас, 24, false, true);
            }
            return ничья != null ? ничья : Sleep.сЖителемРядом(мир, who, сейчас, 24);
        }
        return null;
    }

    public static BlockPos кроватьВШахте(ServerWorld мир, BoryaEntity who) {
        if (!who.шахта().заперта() || !Tiredness.устал(who)) {
            return null;
        }
        BlockPos твоя = who.кирка().тыПоставилКровать(who);
        if (твоя != null && Sleep.свободна(мир, твоя) && who.кровать().доступна(твоя, мир)) {
            return твоя;
        }
        return Tiredness.безСил(who) ? Sleep.ничьяРядом(мир, who, мир.getTime(), 24, false, false) : null;
    }

    static BlockPos ничьяРядом(ServerWorld мир, BoryaEntity who, long сейчас) {
        return Sleep.ничьяРядом(мир, who, сейчас, 24, false, false);
    }

    static BlockPos ничьяРядом(ServerWorld мир, BoryaEntity who, long сейчас, int даль, boolean твоюМожно, boolean жителяМожно) {
        Set игроков = твоюМожно ? Set.of() : BoryaBed.кроватиТвои(мир, who);
        return мир.getPointOfInterestStorage().getNearestPosition(тип -> тип.matchesKey(PointOfInterestTypes.HOME), где -> Sleep.свободна(мир, где) && !игроков.contains(где) && who.кровать().доступна((BlockPos)где, мир) && !who.кровать().уступлена((BlockPos)где, сейчас), who.getBlockPos(), даль, жителяМожно ? PointOfInterestStorage.OccupationStatus.ANY : PointOfInterestStorage.OccupationStatus.HAS_SPACE).orElse(null);
    }

    static BlockPos сЖителемРядом(ServerWorld мир, BoryaEntity who, long сейчас, int даль) {
        Set<BlockPos> игроков = BoryaBed.кроватиТвои(мир, who);
        return мир.getPointOfInterestStorage().getNearestPosition(тип -> тип.matchesKey(PointOfInterestTypes.HOME), где -> Sleep.занятаЖителем(мир, где) && !игроков.contains(где) && who.кровать().доступна((BlockPos)где, мир) && !who.кровать().уступлена((BlockPos)где, сейчас), who.getBlockPos(), даль, PointOfInterestStorage.OccupationStatus.ANY).orElse(null);
    }

    static boolean занятаЖителем(ServerWorld мир, BlockPos где) {
        return Sleep.занявший(мир, где) instanceof VillagerEntity;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static boolean спитДолго(BoryaEntity who) {
        if (!who.isSleeping()) return false;
        Task task = who.tasks().current();
        if (!(task instanceof Sleep)) return false;
        Sleep сон = (Sleep)task;
        if (!сон.лёг) return false;
        if (сон.лёгВ < 0L) return false;
        if (who.getWorld().getTime() - сон.лёгВ < 100L) return false;
        return true;
    }

    public static boolean идётСпать(BoryaEntity who) {
        Task сейчас = who.tasks().current();
        return who.isSleeping() || сейчас instanceof Sleep || сейчас instanceof BedCarry || Sleep.пораСпать(who);
    }

    public static boolean пораСпать(BoryaEntity who) {
        ServerWorld мир;
        block3: {
            block2: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block2;
                мир = (ServerWorld)world;
                if (!who.ordered() && !who.isSleeping() && Sleep.пораПоВремени(мир, who)) break block3;
            }
            return false;
        }
        return Sleep.кудаЛечь(мир, who) != null;
    }

    static BlockPos кудаВместо(ServerWorld мир, BoryaEntity who, BlockPos своя) {
        BlockPos пара = Sleep.парная(мир, своя);
        if (пара != null && Sleep.свободна(мир, пара)) {
            return пара;
        }
        long сейчас = мир.getTime();
        BlockPos свободная = мир.getPointOfInterestStorage().getNearestPosition(тип -> тип.matchesKey(PointOfInterestTypes.HOME), где -> !где.equals(своя) && Sleep.свободна(мир, где) && who.кровать().доступна((BlockPos)где, мир) && !who.кровать().уступлена((BlockPos)где, сейчас), своя, 48, PointOfInterestStorage.OccupationStatus.HAS_SPACE).orElse(null);
        if (свободная != null) {
            return свободная;
        }
        if (пара != null && Sleep.занятаЖителем(мир, пара)) {
            return пара;
        }
        return мир.getPointOfInterestStorage().getNearestPosition(тип -> тип.matchesKey(PointOfInterestTypes.HOME), где -> !где.equals(своя) && Sleep.занятаЖителем(мир, где) && who.кровать().доступна((BlockPos)где, мир) && !who.кровать().уступлена((BlockPos)где, сейчас), своя, 48, PointOfInterestStorage.OccupationStatus.ANY).orElse(null);
    }

    static BlockPos парная(ServerWorld мир, BlockPos голова) {
        BlockState s = мир.getBlockState(голова);
        if (!(s.getBlock() instanceof BedBlock)) {
            return null;
        }
        Direction смотрит = (Direction)s.get((Property)BedBlock.FACING);
        for (Direction бок : new Direction[]{смотрит.rotateYClockwise(), смотрит.rotateYCounterclockwise()}) {
            BlockPos рядом = голова.offset(бок);
            BlockState т = мир.getBlockState(рядом);
            if (!(т.getBlock() instanceof BedBlock) || т.get((Property)BedBlock.PART) != BedPart.HEAD || т.get((Property)BedBlock.FACING) != смотрит) continue;
            return рядом;
        }
        return null;
    }

    static LivingEntity занявший(ServerWorld мир, BlockPos где) {
        for (ServerPlayerEntity игрок : мир.getPlayers()) {
            if (!игрок.isSleeping() || !где.equals(игрок.getSleepingPosition().orElse(null))) continue;
            return игрок;
        }
        return мир.getEntitiesByClass(LivingEntity.class, new Box(где).expand(1.0), е -> е.isSleeping() && где.equals(е.getSleepingPosition().orElse(null))).stream().findFirst().orElse(null);
    }

    @Override
    public void begin(BoryaEntity who) {
        BlockPos blockPos;
        this.кончил = false;
        this.немогуЛечь = false;
        this.шёл = 0;
        this.trip = -1;
        this.ищет = false;
        this.ломал = -1;
        this.гонит = -1;
        this.желает = false;
        this.пожелал = false;
        this.мокнет = false;
        this.мокнетБезСил = false;
        this.уступает = false;
        this.уступаетКому = null;
        this.уступилДо = -1L;
        this.уступилКому = null;
        this.уступил = null;
        this.заТобойЛёг = false;
        this.лёгСТобой = false;
        if (Tiredness.отдыхает(who) && who.switched("ходить за мной") && Sleep.естьГдеЛечь(who) && !who.шахта().заперта() && !who.заМнойДалеко()) {
            who.flip("ходить за мной", false);
            McFriend.LOGGER.info("Боря: сил нет — иду спать, «ходи за мной» снял");
        }
        this.лёг = who.isSleeping();
        if (this.лёг) {
            this.кровать = who.getSleepingPosition().orElse(null);
            this.лёгВ = who.getWorld().getTime();
            this.лёгДнём = who.getWorld().isDay();
            this.лёгВПути = Sleep.вПутиДалеко(who);
            this.заТобойЛёг = who.switched("ходить за мной") && !Tiredness.отдыхает(who);
            this.лёгСТобой = this.заТобойЛёг || Sleep.мирГроза(who) && Sleep.тыЛёгРядом(who);
            boolean bl = this.вШахте = who.шахта().заперта() && Tiredness.устал(who) && !Sleep.тыЛёгРядом(who);
            if (this.вШахте) {
                this.заТобойЛёг = false;
                this.лёгСТобой = false;
            }
            this.тыПоставил = false;
            this.лёгСухим = this.кровать != null && who.getWorld() instanceof ServerWorld мир
                    && !BoryaBed.подДождём(мир, this.кровать);
            this.промок = false;
            who.bubble().спит(true);
            McFriend.LOGGER.info("Боря: сплю дальше");
            return;
        }
        this.кровать = this.найдена;
        this.лёгВ = -1L;
        World world = who.getWorld();
        if (world instanceof ServerWorld) {
            ServerWorld мирШ = (ServerWorld)world;
            blockPos = Sleep.кроватьВШахте(мирШ, who);
        } else {
            blockPos = null;
        }
        BlockPos вШахте = blockPos;
        this.вШахте = вШахте != null && вШахте.equals(this.кровать) && !Sleep.тыЛёгРядом(who);
        this.тыПоставил = this.вШахте && who.кирка().тыПоставилКровать(who) != null && this.кровать.equals(who.кирка().тыПоставилКровать(who));
        this.чужая = this.кровать != null && !this.кровать.equals(who.кровать().где());
        this.ворчал = -1;
        if (this.кровать == null || !((world = who.getWorld()) instanceof ServerWorld)) {
            this.кончил = true;
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        if (BoryaBed.изголовье(мир, this.кровать) && !Sleep.свободна(мир, this.кровать)) {
            BlockPos пара = Sleep.парная(мир, this.кровать);
            if (пара != null && Sleep.свободна(мир, пара) && !Sleep.занятаЖителем(мир, this.кровать)) {
                McFriend.LOGGER.info("Боря: на моей половине двойной лежат — лягу на другую {}", пара.toShortString());
                this.кровать = пара;
                this.чужая = true;
                who.кровать().замена(мир, пара);
            } else if (!Sleep.занятаИгроком(мир, this.кровать) && !Sleep.занятаЖителем(мир, this.кровать)) {
                this.кончил = true;
                return;
            }
        } else if (this.чужая) {
            who.кровать().замена(мир, this.кровать);
        }
        who.безЛопаты(true);
        who.вплавь(true);
        if (!who.WalkTo(this.кровать)) {
            this.неПройти(who, "ноги не взяли цель");
            return;
        }
        this.trip = who.trip();
        this.идтиТиков = 1200 + (int)(Math.sqrt(this.кровать.getSquaredDistance((Vec3i)who.getBlockPos())) / 3.0 * 20.0);
        if (Tiredness.безСил(who)) {
            this.пожелал |= Remark.сказать(who, Lines.БЕЗ_СИЛ, null);
        } else if (Tiredness.устал(who) && мир.hasRain(who.getBlockPos().up())) {
            this.пожелал |= Remark.сказать(who, Lines.СПАТЬ_ПОД_ДОЖДЁМ, null);
        } else if (Sleep.ночь(мир) && Sleep.кому(мир, who) == null) {
            this.пожелал |= Remark.сказать(who, Lines.ИДУ_СПАТЬ, ИДУ_СПАТЬ_ЧЬЯ);
        }
        McFriend.LOGGER.info("Боря: иду спать — кровать {}", this.кровать.toShortString());
    }

    @Override
    public void tick(BoryaEntity who) {
        World world;
        if (this.кончил || this.кровать == null || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        if (this.лёг) {
            if (!who.isSleeping()) {
                this.встал(who, "разбудили");
                if (who.hurtTime > 0) {
                    Remark.сказать(who, Lines.УДАРИЛИ_СОННОГО, null, Set.of(Sleep.случайСна(who, this.лёгСТобой)));
                }
                return;
            }
            if (this.уступает) {
                this.уступить(who, мир);
                return;
            }
            if (this.заТобойЛёг && who.switched("ходить за мной") && Sleep.тыУшёл(мир, who)) {
                who.wakeUp();
                this.встал(who, "ты встал и ушёл — иду за тобой");
                this.сказатьВставая(who, мир);
                return;
            }
            if (this.вШахте) {
                if (who.meters().value("энергия") >= 7.0) {
                    who.wakeUp();
                    this.встал(who, "в шахте выспался до 7");
                    who.кирка().проснулсяВШахте(who, мир, this.кровать);
                }
                return;
            }
            if (this.лёгДнём && Sleep.ночь(мир)) {
                this.лёгДнём = false;
            }
            if (!this.промок && this.лёгСухим && who.age % 20 == 0 && BoryaBed.подДождём(мир, this.кровать)) {
                this.промок = true;
            }
            if (мир.isDay() && !Sleep.тыЛёг(мир, who)) {
                if (this.лёгДнём && (Tiredness.отдыхает(who) || this.лёгВПути && who.meters().value("энергия") < 5.0)) {
                    return;
                }
                who.wakeUp();
                this.встал(who, this.лёгДнём ? "отдохнул до 5" : "утро");
                if (!this.лёгДнём) {
                    boolean невыспался = !this.промок && who.meters().value("энергия") < 5.0;
                    who.обУсталости().утром(who, невыспался ? Lines.НЕ_ВЫСПАЛСЯ : (this.промок ? Lines.ПРОМОК_ВО_СНЕ : Lines.УТРО));
                }
            }
            return;
        }
        if (this.уступилДо >= 0L) {
            this.уступилИдти(who, мир);
            return;
        }
        if (!Sleep.пораПоВремени(мир, who)) {
            if (this.идёт(who)) {
                who.stop();
            }
            this.навес.бросить();
            this.кончил = true;
            McFriend.LOGGER.info("Боря: не пора спать — не иду (утро, или ты встал)");
            return;
        }
        if (this.желает) {
            if (who.bubble().моя(this)) {
                return;
            }
            this.желает = false;
        }
        if (this.гонит >= 0) {
            this.гнать(who, мир);
            return;
        }
        if (this.ломал >= 0) {
            this.ломать(who, мир);
            return;
        }
        if (this.ищет) {
            this.искатьНавес(who, мир);
            return;
        }
        if (this.ворчал >= 0) {
            this.ворчать(who, мир);
            return;
        }
        if (this.ворчитСтоя(who)) {
            return;
        }
        if (!this.чужая && who.age % 20 == 0) {
            who.кровать().проверить(who);
            if (!this.кровать.equals(who.кровать().где())) {
                if (this.идёт(who)) {
                    who.stop();
                }
                this.кончил = true;
                if (who.кровать().где() != null) {
                    Remark.сказать(who, Lines.КРОВАТЬ_СМЕНИЛАСЬ_В_ПУТИ, null);
                }
                McFriend.LOGGER.info("Боря: кровать {} больше не моя — иду к своей", this.кровать.toShortString());
                return;
            }
        }
        if (BoryaBed.изголовье(мир, this.кровать) && this.чужая && BoryaBed.видитМесто(who, this.кровать)) {
            this.чужаяЦелаВидел = мир.getTime();
        }
        if (!BoryaBed.изголовье(мир, this.кровать)) {
            if (this.чужая && BoryaBed.заметилПропажу(who, this.кровать, this.чужаяЦелаВидел)) {
                if (this.идёт(who)) {
                    who.stop();
                }
                if (!this.вместо(who, мир)) {
                    this.неДошёл(who, "кровать на ночь сломали, другой нет");
                }
                return;
            }
        } else if (!Sleep.свободна(мир, this.кровать)) {
            if (this.чужая && !Sleep.занятаЖителем(мир, this.кровать)) {
                if (this.идёт(who)) {
                    who.stop();
                }
                if (!this.вместо(who, мир)) {
                    this.неДошёл(who, "и эту кровать заняли, другой нет");
                }
                return;
            }
            if (!Sleep.занятаИгроком(мир, this.кровать) && !Sleep.занятаЖителем(мир, this.кровать)) {
                if (this.идёт(who)) {
                    who.stop();
                }
                this.неДошёл(who, "кровать занята или её нет");
                return;
            }
        }
        if (Sleep.рядом(who, this.кровать)) {
            if (this.идёт(who)) {
                who.stop();
            }
            if (!BoryaBed.изголовье(мир, this.кровать)) {
                if (this.чужая) {
                    if (!this.вместо(who, мир)) {
                        this.неДошёл(who, "кровать на ночь сломали, другой нет");
                    }
                } else {
                    who.кровать().нетНаМесте(who);
                    this.кончил = true;
                }
                return;
            }
            if (!Sleep.пораЛечь(мир, who)) {
                this.ждать(who);
                return;
            }
            if (!this.чужая && Sleep.занятаИгроком(мир, this.кровать)) {
                this.ворчал = 0;
                return;
            }
            if (Sleep.занятаЖителем(мир, this.кровать)) {
                this.гонит = 0;
                return;
            }
            if (!this.чужая && !this.мокнет && BoryaBed.подДождём(мир, this.кровать)) {
                if (who.meters().value("энергия") < 1.0) {
                    who.кровать().мокну(who, "сил нет переносить");
                    this.мокнет = true;
                    this.мокнетБезСил = true;
                } else if (who.кровать().можноПеренести(мир)) {
                    this.ищет = true;
                    this.искал = 0;
                    this.смотрел = 0;
                    this.навес.искать(who, this.кровать, Set.of());
                    McFriend.LOGGER.info("Боря: на кровать {} льёт — ищу навес", this.кровать.toShortString());
                    return;
                }
            }
            this.лечь(who);
            return;
        }
        if (!this.идёт(who)) {
            this.неПройти(who, String.format(Locale.ROOT, "ноги встали в %.1f бл от кровати", who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)this.кровать))));
            return;
        }
        if (++this.шёл > this.идтиТиков) {
            who.stop();
            this.неПройти(who, "за " + this.идтиТиков / 20 + " с не дошёл");
        }
    }

    private void искатьНавес(BoryaEntity who, ServerWorld мир) {
        if (!Sleep.свободна(мир, this.кровать)) {
            this.ищет = false;
            this.навес.бросить();
            this.неДошёл(who, "кровать занята или её нет");
            return;
        }
        if (!BoryaBed.подДождём(мир, this.кровать)) {
            this.ищет = false;
            this.навес.бросить();
            McFriend.LOGGER.info("Боря: дождь над кроватью кончился — ложусь");
            this.лечь(who);
            return;
        }
        BlockState s = мир.getBlockState(this.кровать);
        Vec3d середина = BoryaBed.середина(this.кровать, (Direction)s.get((Property)BedBlock.FACING));
        this.глядеть(who, середина);
        ++this.смотрел;
        this.навес.tick(who);
        BedShelter.Место место = this.навес.место();
        if (место != null && (this.смотрел < 8 || Gaze.вбокДо((MobEntity)who, середина) > 15.0) && this.смотрел < 30) {
            return;
        }
        if (место != null) {
            this.ищет = false;
            this.куда = место;
            this.ломал = 0;
            Remark.сказать(who, Lines.НЕСУ_КРОВАТЬ, null);
            return;
        }
        if (this.навес.нет() || ++this.искал > 300) {
            String почему = this.навес.нет() ? this.навес.итог() : "искал 15 с";
            this.ищет = false;
            this.навес.бросить();
            who.кровать().мокну(who, почему);
            this.мокнет = true;
            this.лечь(who);
        }
    }

    private void ломать(BoryaEntity who, ServerWorld мир) {
        if (!Sleep.свободна(мир, this.кровать)) {
            this.трещиныПрочь(who, мир);
            this.ломал = -1;
            this.неДошёл(who, "кровать занята или её нет");
            return;
        }
        BlockState s = мир.getBlockState(this.кровать);
        Direction смотрит = (Direction)s.get((Property)BedBlock.FACING);
        BlockPos ноги = this.кровать.offset(смотрит.getOpposite());
        this.глядеть(who, BoryaBed.середина(this.кровать, смотрит));
        if (this.ломал % 6 == 0) {
            who.swingHand(Hand.MAIN_HAND);
            BlockSoundGroup звук = s.getSoundGroup();
            мир.playSound(null, this.кровать, звук.getHitSound(), SoundCategory.BLOCKS, (звук.getVolume() + 1.0f) / 8.0f, звук.getPitch() * 0.5f);
            Vec3d середина = BoryaBed.середина(this.кровать, смотрит);
            мир.spawnParticles((ParticleEffect)new BlockStateParticleEffect(ParticleTypes.BLOCK, s), середина.x, середина.y + 0.1, середина.z, 6, 0.3, 0.05, 0.3, 0.02);
        }
        ++this.ломал;
        int стадия = Math.min(9, this.ломал * 10 / 30);
        мир.setBlockBreakingInfo(who.getId(), this.кровать, стадия);
        мир.setBlockBreakingInfo(-1 - who.getId(), ноги, стадия);
        who.кровать().трещины(стадия);
        if (this.ломал < 30) {
            return;
        }
        this.трещиныПрочь(who, мир);
        this.ломал = -1;
        who.кровать().проверить(who);
        if (!this.кровать.equals(who.кровать().где())) {
            this.ужеНеМоя(who);
            return;
        }
        who.кровать().мимоСнял(Gaze.вбокДо((MobEntity)who, BoryaBed.середина(this.кровать, смотрит)));
        who.кровать().взял(who, мир, this.куда.голова(), this.куда.смотрит());
        this.неГлядеть(who);
        this.кровать = null;
        this.кончил = true;
    }

    private void трещиныПрочь(BoryaEntity who, ServerWorld мир) {
        мир.setBlockBreakingInfo(who.getId(), this.кровать, -1);
        BlockState s = мир.getBlockState(this.кровать);
        if (s.getBlock() instanceof BedBlock) {
            мир.setBlockBreakingInfo(-1 - who.getId(), this.кровать.offset(((Direction)s.get((Property)BedBlock.FACING)).getOpposite()), -1);
        }
        who.кровать().трещины(-1);
    }

    private void ворчать(BoryaEntity who, ServerWorld мир) {
        LivingEntity кто = Sleep.занявший(мир, this.кровать);
        BlockState s = мир.getBlockState(this.кровать);
        Vec3d смотреть = s.getBlock() instanceof BedBlock ? BoryaBed.середина(this.кровать, (Direction)s.get((Property)BedBlock.FACING)) : Vec3d.ofCenter((Vec3i)this.кровать);
        if (кто != null) {
            this.глядеть(who, (Entity)кто);
        } else {
            this.глядеть(who, смотреть);
        }
        if (this.ворчал == 0) {
            who.кровать().ворчит(who, мир, кто == null ? "кто-то" : (кто instanceof ServerPlayerEntity ? "ты" : кто.getName().getString()));
            if (!Remark.сказать(who, Lines.КРОВАТЬ_ЗАНЯЛ, this)) {
                Sounds.голосом((Entity)who, "ворчит");
            }
        }
        if (++this.ворчал < 40) {
            return;
        }
        this.ворчал = -1;
        who.кровать().мимоВорча(Gaze.вбокДо((MobEntity)who, смотреть));
        this.неГлядеть(who);
        if (Sleep.свободна(мир, this.кровать)) {
            return;
        }
        if (!this.вместо(who, мир)) {
            this.кончил = true;
            McFriend.LOGGER.info("Боря: в моей кровати лежат, а другой свободной нет — не сплю");
        }
    }

    private boolean вместо(BoryaEntity who, ServerWorld мир) {
        BlockPos куда;
        BlockPos своя = who.кровать().где();
        BlockPos blockPos = куда = своя == null ? null : Sleep.кудаВместо(мир, who, своя);
        if (куда == null || this.плохие(мир).contains(куда)) {
            return false;
        }
        this.кровать = куда;
        this.чужая = true;
        this.шёл = 0;
        who.кровать().замена(мир, куда);
        if (!who.WalkTo(куда)) {
            return false;
        }
        this.trip = who.trip();
        McFriend.LOGGER.info("Боря: иду спать в другую — {}", куда.toShortString());
        return true;
    }

    /** Sleep is blocked by exposed threats, not by an enemy's distance through a wall.
     * Use collision shapes (including glass, doors and ceilings), not visual transparency.
     * The ordinary combat and hearing tasks still handle danger outside the bedroom. */
    private static boolean validBed(ServerWorld world, BlockPos head) {
        BlockState h = world.getBlockState(head);
        if (!(h.getBlock() instanceof BedBlock) || h.get(BedBlock.PART) != net.minecraft.block.enums.BedPart.HEAD) return false;
        BlockState f = world.getBlockState(head.offset(h.get(BedBlock.FACING).getOpposite()));
        return f.isOf(h.getBlock()) && f.get(BedBlock.PART) == net.minecraft.block.enums.BedPart.FOOT && f.get(BedBlock.FACING) == h.get(BedBlock.FACING);
    }

    static MobEntity bedThreat(BoryaEntity who, BlockPos head) {
        if (!(who.getWorld() instanceof ServerWorld world) || !validBed(world,head)) return null;
        BlockPos foot=head.offset(world.getBlockState(head).get(BedBlock.FACING).getOpposite());
        return world.getEntitiesByClass(MobEntity.class, new Box(head).union(new Box(foot))
                .expand(МОНСТРЫ_ВБОК,МОНСТРЫ_ВЫСОТА,МОНСТРЫ_ВБОК),
                mob -> Enemies.злой(mob) && exposedToBed(world,who,head,foot,mob))
                .stream().min(Comparator.comparingDouble(who::squaredDistanceTo)).orElse(null);
    }

    private static boolean exposedToBed(ServerWorld world, BoryaEntity who, BlockPos head, BlockPos foot, MobEntity mob) {
        Vec3d center=mob.getBoundingBox().getCenter();
        for (BlockPos half : java.util.List.of(head,foot)) {
            Vec3d from=Vec3d.ofBottomCenter(half).add(0,0.85,0);
            for (Vec3d to : java.util.List.of(center,mob.getEyePos())) {
                var hit=world.raycast(new net.minecraft.world.RaycastContext(from,to,
                        net.minecraft.world.RaycastContext.ShapeType.COLLIDER,
                        net.minecraft.world.RaycastContext.FluidHandling.NONE,who));
                if (hit.getType()==net.minecraft.util.hit.HitResult.Type.MISS) return true;
            }
        }
        return false;
    }

    private MobEntity монстрУКровати(BoryaEntity who) {
        return bedThreat(who,this.кровать);
    }

    private void лечь(BoryaEntity who) {
        ServerWorld м;
        boolean спасибо;
        MobEntity монстр = this.монстрУКровати(who);
        if (монстр != null) {
            if (!this.немогуЛечь) {
                this.немогуЛечь = true;
                McFriend.LOGGER.info("Боря: у кровати {} — не могу лечь", монстр.getType().getName().getString());
                Remark.сказать(who, Lines.БОЙ_НЕ_ЛЕЧЬ, this);
            }
            if (who.age % 60 < 20) {
                this.глядеть(who, монстр.getEyePos());
            } else {
                this.неГлядеть(who);
            }
            return;
        }
        if (this.немогуЛечь) {
            this.немогуЛечь = false;
            this.неГлядеть(who);
            McFriend.LOGGER.info("Боря: монстры ушли — ложусь");
        }
        if (!this.чужая) {
            who.кровать().проверить(who);
            if (!this.кровать.equals(who.кровать().где())) {
                this.ужеНеМоя(who);
                return;
            }
        }
        if (!this.пожелал && this.мокнет && Remark.сказать(who, this.мокнетБезСил ? Lines.МОКНУ_БЕЗ_СИЛ : Lines.МОКНУ, this)) {
            this.пожелал = true;
            this.желает = true;
            return;
        }
        if (!this.пожелал && who.getWorld().isDay() && Tiredness.отдыхает(who) && Remark.сказать(who, Lines.СПЛЮ_ДНЁМ, this)) {
            this.пожелал = true;
            this.желает = true;
            return;
        }
        boolean своё = who.bubble().моя(this);
        if (who.bubble().говорит() && !своё) {
            return;
        }
        boolean bl = спасибо = this.тыПоставил && !своё && !this.пожелал && !this.кровать.equals(who.кирка().поблагодарилЗа) && Remark.сказать(who, Lines.СОН_ТЫ_ПОСТАВИЛ, this);
        if (спасибо) {
            who.кирка().поблагодарилЗа = this.кровать.toImmutable();
        }
        this.пожелал |= спасибо;
        boolean желаю = !спасибо && !своё && !this.пожелал && this.пожелать(who);
        this.пожелал |= желаю;
        this.неГлядеть(who);
        who.sleep(this.кровать);
        who.разбудилиЗабыть();
        who.bubble().спит(true, желаю || своё || спасибо);
        this.лёг = true;
        this.лёгСТобой = !this.вШахте && who.switched("ходить за мной") && !Tiredness.отдыхает(who) || Sleep.мирГроза(who) && Sleep.тыЛёгРядом(who);
        this.лёгВ = who.getWorld().getTime();
        this.заТобойЛёг = !this.вШахте && who.switched("ходить за мной") && !Tiredness.отдыхает(who);
        this.лёгДнём = who.getWorld().isDay();
        this.лёгВПути = Sleep.вПутиДалеко(who);
        World world = who.getWorld();
        this.лёгСухим = !(world instanceof ServerWorld && BoryaBed.подДождём(м = (ServerWorld)world, this.кровать));
        this.промок = false;
        who.ждётНочиУ(null);
        McFriend.LOGGER.info("Боря: лёг спать — кровать {}", this.кровать.toShortString());
    }

    private boolean пожелать(BoryaEntity who) {
        Identifier вид;
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        ServerPlayerEntity ты = Sleep.кому(мир, who);
        long сейчас = мир.getTime();
        BlockPos пара = Sleep.парная(мир, this.кровать);
        boolean рядомНаДвойной = false;
        for (ServerPlayerEntity игрок : мир.getPlayers()) {
            if (пара == null || !игрок.isSleeping() || !пара.equals(игрок.getSleepingPosition().orElse(null))) continue;
            ты = игрок;
            рядомНаДвойной = true;
            break;
        }
        вид = рядомНаДвойной ? Lines.ДВОЙНАЯ : (мир.isThundering() && !Sleep.ночь(мир) ? Lines.ГРОЗА_ДНЁМ : Lines.СПОКОЙНОЙ_НОЧИ);
        if (who.шахта().сам().хотелДраться(who)) {
            вид = Lines.БОЙ_ХОТЕЛ_ДРАТЬСЯ;
        }
        if (ты == null || !Lines.знаем(вид) || !who.said().можно(вид, сейчас)) {
            return false;
        }
        Lines.Фраза фраза = Lines.про(вид, (Entity)who, who.met(), who.getRandom());
        if (фраза.пусто()) {
            return false;
        }
        who.said().сказал(вид, сейчас);
        who.met().встретил(вид);
        who.bubble().сказатьСЛицом(фраза, this);
        who.diary().write(сейчас, "сказал игроку", "«" + фраза.текст() + "»", "", 1, this.name(), "ты уже лёг спать, и я лёг");
        McFriend.LOGGER.info("Боря: «{}» — ты уже лежишь", фраза.текст());
        return true;
    }

    private static ServerPlayerEntity кому(ServerWorld мир, BoryaEntity who) {
        for (ServerPlayerEntity игрок : мир.getPlayers()) {
            if (!игрок.isSleeping() || !((double)игрок.distanceTo((Entity)who) <= 16.0)) continue;
            return игрок;
        }
        return null;
    }

    private void гнать(BoryaEntity who, ServerWorld мир) {
        LivingEntity кто = Sleep.занявший(мир, this.кровать);
        if (!(кто instanceof VillagerEntity)) {
            this.гонит = -1;
            this.неГлядеть(who);
            return;
        }
        VillagerEntity житель = (VillagerEntity)кто;
        this.глядеть(who, (Entity)житель);
        if (this.гонит == 0) {
            this.сказатьЖителю(who, мир);
        }
        if (++this.гонит < 30) {
            return;
        }
        житель.wakeUp();
        житель.getBrain().getOptionalRegisteredMemory(MemoryModuleType.HOME).filter(дом -> дом.pos().equals(this.кровать) && дом.dimension() == мир.getRegistryKey()).ifPresent(дом -> {
            житель.getBrain().forget(MemoryModuleType.HOME);
            мир.getPointOfInterestStorage().releaseTicket(this.кровать);
        });
        this.гонит = -1;
        this.неГлядеть(who);
        McFriend.LOGGER.info("Боря: прогнал жителя из {} кровати {}", (this.чужая ? "чужой" : "своей"), this.кровать.toShortString());
    }

    private void ждать(BoryaEntity who) {
        boolean уже = this.кровать.equals(who.ждётНочиУ());
        who.ждётНочиУ(this.кровать);
        this.неГлядеть(who);
        this.кончил = true;
        McFriend.LOGGER.info("Боря: устал — жду ночи у кровати {}, брожу рядом", this.кровать.toShortString());
        if (!уже) {
            Remark.сказать(who, Lines.ЖДУ_НОЧИ, null);
        }
    }

    public static boolean разбудить(BoryaEntity who, PlayerEntity ты) {
        Task task;
        if (!who.isSleeping() || !((task = who.tasks().current()) instanceof Sleep)) {
            return false;
        }
        Sleep сон = (Sleep)task;
        double сил = who.meters().value("энергия");
        who.разбудили(who.getWorld().getTime(), сил >= 9.0, сил < 3.0);
        who.wakeUp();
        сон.встал(who, "разбудил ты — колесом");
        who.ворчать(Lines.РАЗБУДИЛ, Set.of(Lines.меткаЭнергии(сил)), ты);
        return true;
    }

    static boolean тыУшёл(ServerWorld мир, BoryaEntity who) {
        ServerPlayerEntity ближний = null;
        double ближе = Double.MAX_VALUE;
        for (ServerPlayerEntity игрок : мир.getPlayers()) {
            double даль = игрок.squaredDistanceTo((Entity)who);
            if (игрок.isSpectator() || !(даль < ближе)) continue;
            ближе = даль;
            ближний = игрок;
        }
        return ближний != null && !ближний.isSleeping() && ближе > 36.0;
    }

    private void сказатьВставая(BoryaEntity who, ServerWorld мир) {
        long сейчас = мир.getTime();
        if (!Lines.знаем(Lines.ВСТАЛ_ЗА_ТОБОЙ) || !who.said().можно(Lines.ВСТАЛ_ЗА_ТОБОЙ, сейчас)) {
            return;
        }
        Lines.Фраза фраза = Lines.про(Lines.ВСТАЛ_ЗА_ТОБОЙ, (Entity)who, who.met(), who.getRandom());
        if (!фраза.пусто()) {
            who.said().сказал(Lines.ВСТАЛ_ЗА_ТОБОЙ, сейчас);
            who.met().встретил(Lines.ВСТАЛ_ЗА_ТОБОЙ);
            who.bubble().сказатьСЛицом(фраза, this);
        }
    }

    private void сказатьЖителю(BoryaEntity who, ServerWorld мир) {
        Lines.Фраза фраза;
        Identifier вид;
        long сейчас = мир.getTime();
        Identifier identifier = вид = this.чужая ? Lines.ЖИТЕЛЬ_В_ЧУЖОЙ : Lines.ЖИТЕЛЬ_В_КРОВАТИ;
        if (Lines.знаем(вид) && who.said().можно(вид, сейчас) && !(фраза = Lines.про(вид, (Entity)who, who.met(), who.getRandom())).пусто()) {
            who.said().сказал(вид, сейчас);
            who.met().встретил(вид);
            who.bubble().сказатьСЛицом(фраза, this);
            return;
        }
        Sounds.голосом((Entity)who, "ворчит");
    }

    public static boolean уступить(BoryaEntity who, BlockPos кровать, PlayerEntity ты) {
        Task task = who.tasks().current();
        if (!who.isSleeping() || !кровать.equals(who.getSleepingPosition().orElse(null)) || !(task instanceof Sleep)) {
            return false;
        }
        Sleep сон = (Sleep)task;
        if (!сон.лёг) {
            return false;
        }
        сон.уступает = true;
        сон.уступаетКому = ты;
        return true;
    }

    private void уступить(BoryaEntity who, ServerWorld мир) {
        boolean сказал;
        this.уступает = false;
        this.желает = false;
        BlockPos была = this.кровать;
        who.wakeUp();
        who.bubble().спит(false);
        this.лёг = false;
        this.лёгВ = -1L;
        String чья = была.equals(who.кровать().где()) ? "своя" : (BoryaBed.кроватиИгроков(мир).contains(была) ? "твоя" : "ничья");
        PlayerEntity ты = this.уступаетКому;
        this.уступаетКому = null;
        boolean bl = сказал = ты != null ? who.ворчать(Lines.УСТУПИЛ, Set.of(чья), ты) : Remark.сказать(who, Lines.УСТУПИЛ, this, Set.of(чья));
        if (!сказал) {
            Sounds.голосом((Entity)who, "ворчит");
        }
        long сейчас = мир.getTime();
        who.кровать().уступил(была, сейчас + 200L);
        this.уступилДо = сейчас + (long)(сказал ? 160 : 20);
        this.уступилСказал = сказал;
        this.уступилКому = ты;
        this.уступил = была;
        if (ты != null) {
            this.глядеть(who, (Entity)ты);
        }
    }

    private void уступилИдти(BoryaEntity who, ServerWorld мир) {
        long сейчас = мир.getTime();
        if (!(сейчас >= this.уступилДо || this.уступилСказал && who.ворчитНа() == null)) {
            if (this.уступилКому != null && this.уступилКому.isAlive()) {
                this.глядеть(who, (Entity)this.уступилКому);
            }
            return;
        }
        BlockPos была = this.уступил;
        this.уступилДо = -1L;
        this.уступилКому = null;
        this.уступил = null;
        this.неГлядеть(who);
        BlockPos другая = мир.getPointOfInterestStorage().getNearestPosition(тип -> тип.matchesKey(PointOfInterestTypes.HOME), где -> !где.equals(была) && Sleep.свободна(мир, где) && who.кровать().доступна((BlockPos)где, мир) && !who.кровать().уступлена((BlockPos)где, сейчас) && !this.плохие(мир).contains(где), была, 48, PointOfInterestStorage.OccupationStatus.HAS_SPACE).orElse(null);
        McFriend.LOGGER.info("Боря: ты хочешь в кровать {}, где я сплю, — уступаю, {}", была.toShortString(), другая == null ? "другой нет, стою" : "иду в " + другая.toShortString());
        if (другая == null || !who.WalkTo(другая)) {
            this.кончил = true;
            return;
        }
        this.кровать = другая;
        this.чужая = !другая.equals(who.кровать().где());
        this.шёл = 0;
        this.trip = who.trip();
        if (this.чужая) {
            who.кровать().замена(мир, другая);
        }
    }

    private void встал(BoryaEntity who, String почему) {
        who.bubble().спит(false);
        this.лёг = false;
        this.кончил = true;
        McFriend.LOGGER.info("Боря: проснулся — {}", почему);
    }

    private void глядеть(BoryaEntity who, Vec3d куда) {
        Gaze.глазами(who, куда);
        this.взгляд = who.eyes().точка();
    }

    private void глядеть(BoryaEntity who, Entity кто) {
        Gaze.глазами(who, кто);
        this.взгляд = кто;
    }

    private void неГлядеть(BoryaEntity who) {
        Gaze.отпустить(who, this.взгляд);
        this.взгляд = null;
    }

    private void неПройти(BoryaEntity who, String почему) {
        Remark.сказать(who, Lines.КРОВАТЬ_НЕ_ПРОЙТИ, null);
        this.неДошёл(who, почему);
    }

    private void ужеНеМоя(BoryaEntity who) {
        this.кончил = true;
        if (who.кровать().где() != null) {
            Remark.сказать(who, Lines.КРОВАТЬ_УЖЕ_НЕ_МОЯ, null);
        }
        McFriend.LOGGER.info("Боря: у самой кровати {} — уже не моя", this.кровать.toShortString());
    }

    private void неДошёл(BoryaEntity who, String почему) {
        this.неГлядеть(who);
        this.кончил = true;
        this.плохие.add(this.кровать);
        World world = who.getWorld();
        if (world instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            if (this.кровать.equals(who.кровать().где())) {
                who.кровать().недоступна(this.кровать, мир);
            }
        }
        McFriend.LOGGER.info("Боря: до кровати {} не дошёл — {}", this.кровать.toShortString(), почему);
    }

    @Override
    public void end(BoryaEntity who) {
        ServerWorld мир;
        if (who.isSleeping()) {
            who.wakeUp();
        }
        who.bubble().спит(false);
        who.bubble().оборвать(Sleep.ИДУ_СПАТЬ_ЧЬЯ);
        if (this.лёг && who.hurtTime > 0) {
            long сейчас = who.getWorld().getTime();
            Entity напал = who.getAttacker();
            // CFR не связал два перехода: оба вели к общему сообщению.
            if (напал instanceof PlayerEntity && who.ударВоСне(сейчас) >= 3) {
                PlayerEntity ты = (PlayerEntity)напал;
                who.ударыВоСнеЗабыть();
                who.обиделсяДо(сейчас + 1200L);
                who.ворчать(Lines.ДАЛ_СДАЧИ, Set.of(), ты);
                who.датьСдачи(ты);
            }
            Remark.сказать(who, Lines.УДАРИЛИ_СОННОГО, null, Set.of(Sleep.случайСна(who, this.лёгСТобой)));
        }
        if (this.идёт(who)) {
            who.stop();
        }
        this.навес.бросить();
        this.ищет = false;
        if (this.ломал >= 0 && this.кровать != null && who.getWorld() instanceof ServerWorld) {
            мир = (ServerWorld)who.getWorld();
            this.трещиныПрочь(who, мир);
        }
        this.ломал = -1;
        this.ворчал = -1;
        this.гонит = -1;
        this.желает = false;
        this.уступает = false;
        this.уступаетКому = null;
        this.уступилДо = -1L;
        this.уступилКому = null;
        this.уступил = null;
        this.лёгВ = -1L;
        this.чужая = false;
        this.неГлядеть(who);
        who.безЛопаты(false);
        who.вплавь(false);
        this.лёг = false;
        this.trip = -1;
        this.кровать = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    private boolean идёт(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private boolean ворчитСтоя(BoryaEntity who) {
        PlayerEntity ты = who.ворчитНа();
        if (ты != null && who.bubble().чья() == who.ворчание()) {
            if (this.ворчалСтоя == null) {
                this.ворчалСтоя = ты;
                if (this.идёт(who)) {
                    who.stop();
                }
            }
            Gaze.глазами(who, (Entity)ты);
            return true;
        }
        if (this.ворчалСтоя == null) {
            return false;
        }
        Gaze.отпустить(who, this.ворчалСтоя);
        this.ворчалСтоя = null;
        if (!this.идёт(who) && !Sleep.рядом(who, this.кровать)) {
            if (!who.WalkTo(this.кровать)) {
                this.неПройти(who, "договорил — а ноги не взяли цель");
                return true;
            }
            this.trip = who.trip();
        }
        return false;
    }

    private Set<BlockPos> плохие(ServerWorld мир) {
        long ночьСейчас = мир.getTimeOfDay() / 24000L;
        if (ночьСейчас != this.ночьПлохих) {
            this.плохие.clear();
            this.ночьПлохих = ночьСейчас;
        }
        return this.плохие;
    }

    BlockPos любаяРядом(ServerWorld мир, BoryaEntity who) {
        Set<BlockPos> игроков = BoryaBed.кроватиИгроков(мир);
        Set<BlockPos> не = this.плохие(мир);
        return мир.getPointOfInterestStorage().getNearestPosition(тип -> тип.matchesKey(PointOfInterestTypes.HOME), где -> !игроков.contains(где) && !не.contains(где) && Sleep.свободна(мир, где), who.getBlockPos(), 48, PointOfInterestStorage.OccupationStatus.HAS_SPACE).orElse(null);
    }

    static boolean занятаИгроком(ServerWorld мир, BlockPos где) {
        return Sleep.занявший(мир, где) instanceof ServerPlayerEntity;
    }

    static boolean свободна(ServerWorld мир, BlockPos где) {
        BlockState s = мир.getBlockState(где);
        if (!(s.getBlock() instanceof BedBlock) || s.get((Property)BedBlock.PART) != BedPart.HEAD || (Boolean)s.get((Property)BedBlock.OCCUPIED) != false) {
            return false;
        }
        if (Compat.smartNpcОхраняемыйБлок(мир, где)) {
            return false;
        }
        Direction смотрит = (Direction)s.get((Property)BedBlock.FACING);
        BlockPos ноги = где.offset(смотрит.getOpposite());
        return !Compat.smartNpcОхраняемыйБлок(мир, ноги);
    }

    static boolean рядом(BoryaEntity who, BlockPos кровать) {
        if (Sleep.близко(who, кровать) && Sleep.виднаКровать(who, кровать)) {
            return true;
        }
        BlockState s = who.getWorld().getBlockState(кровать);
        if (s.getBlock() instanceof BedBlock && s.contains((Property)BedBlock.FACING)) {
            BlockPos нога = кровать.offset(((Direction)s.get((Property)BedBlock.FACING)).getOpposite());
            return Sleep.близко(who, нога) && Sleep.виднаКровать(who, нога);
        }
        return false;
    }

    // Кровать за стеной: одной дистанции мало, между глазами и кроватью
    // не должно быть блока на пути луча (ядро форка e29c716 без его
    // BedTransfer: у нас нет WorldAccess, на котором тот построен).
    private static boolean виднаКровать(BoryaEntity who, BlockPos клетка) {
        Vec3d глаза = who.getEyePos();
        Vec3d цель = Vec3d.ofCenter(клетка).add(0.0, -0.2, 0.0);
        var хит = who.getWorld().raycast(new net.minecraft.world.RaycastContext(глаза, цель, net.minecraft.world.RaycastContext.ShapeType.COLLIDER, net.minecraft.world.RaycastContext.FluidHandling.NONE, who));
        if (хит.getType() == net.minecraft.util.hit.HitResult.Type.MISS) {
            return true;
        }
        // Цель внутри коллизии кровати: луч упирается в саму кровать — это и есть «видно»,
        // а не стена. Попадание в чужой блок между нами — не видно (issue #67).
        BlockPos попал = хит.getBlockPos();
        if (клетка.equals(попал)) {
            return true;
        }
        BlockState s = who.getWorld().getBlockState(клетка);
        if (s.getBlock() instanceof BedBlock && s.contains((Property)BedBlock.FACING)) {
            Direction смотрит = (Direction)s.get((Property)BedBlock.FACING);
            BlockPos пара = s.get((Property)BedBlock.PART) == BedPart.HEAD ? клетка.offset(смотрит.getOpposite()) : клетка.offset(смотрит);
            return пара.equals(попал);
        }
        return false;
    }

    private static boolean близко(BoryaEntity who, BlockPos клетка) {
        double dz;
        Vec3d к = Vec3d.ofBottomCenter((Vec3i)клетка);
        double dx = who.getX() - к.x;
        return Math.sqrt(dx * dx + (dz = who.getZ() - к.z) * dz) <= 2.0 && Math.abs(who.getY() - к.y) <= 1.5;
    }

    private static boolean мирГроза(BoryaEntity who) {
        ServerWorld мир;
        World world = who.getWorld();
        return world instanceof ServerWorld && (мир = (ServerWorld)world).isThundering() && !Sleep.ночь(мир);
    }

    private static boolean тыЛёгРядом(BoryaEntity who) {
        ServerWorld мир;
        World world = who.getWorld();
        return world instanceof ServerWorld && Sleep.тыЛёг(мир = (ServerWorld)world, who);
    }

    static boolean ночь(ServerWorld мир) {
        long t = мир.getTimeOfDay() % 24000L;
        return t >= 12542L && t < 23460L;
    }
}

