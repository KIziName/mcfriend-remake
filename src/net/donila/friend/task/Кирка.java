/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.Placed;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Добывает;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.Получил;
import net.donila.friend.task.ПослеСна;
import net.donila.friend.task.Теснота;
import net.donila.friend.task.УчитсяКопать;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FallingBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.PickaxeItem;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class Кирка {
    public static final long ВМЕСТЕ_НАДО = 12000L;
    public static final long ВМЕСТЕ_САМ = 36000L;
    public static final double ВМЕСТЕ_БЛИЖЕ = 20.0;
    public static final int РУД_НАДО = 2;
    static final long ПОМНИТ_ПОКАЗ = 24000L;
    static final int ПОКАЗАННЫХ = 32;
    static final String ЖЕЛЕЗНАЯ = "к3";
    private final List<Показанная> показал = new ArrayList<Показанная>();
    boolean окноЖдёт;
    private final Map<Item, Integer> своя = new LinkedHashMap<Item, Integer>();
    BlockPos самОт;
    static final double ПОВОДОК = 16.0;
    static final int ЖИЛА_ТИКОВ = 600;
    static final double ОТ_ТЕБЯ = 24.0;
    static final long ТЫ_ВСКРЫЛ_ЖДЁТ = 100L;
    static final long БРОСИЛ_НЕ_ТРОГАЕТ = 3600L;
    static final long НЕ_ДОСТАТЬ = 1200L;
    static final int ЛАВА_ВОКРУГ = 2;
    static final int ЛАВА_ПОД = 4;
    long грустьДо = -1L;
    Жила жила;
    final Set<BlockPos> полВыбит = new LinkedHashSet<BlockPos>();
    final Set<BlockPos> местаУЛавы = new HashSet<BlockPos>();
    boolean трещалаСказал;
    private final Map<BlockPos, Long> неТрогать = new HashMap<BlockPos, Long>();
    final Set<BlockPos> мои = new HashSet<BlockPos>();
    final Set<Long> плохиеМеста = new HashSet<Long>();
    private final List<ТыСломал> тыСломал = new ArrayList<ТыСломал>();
    private int искалВ = -1073741824;
    private BlockPos нашёл;
    public static boolean навыкНаСтенде;
    private static final boolean СТЕНД;
    boolean другойКиркой;
    private static final double[] ТОЧКИ_ГРАНИ;
    static final double БЛИЗКО = 2.5;
    static final double РУКА_СТРОЯ = 3.7;
    private String самЛог;
    private int самЛогВ = -1073741824;
    private final Map<BlockPos, int[]> запретОт = new HashMap<BlockPos, int[]>();
    private final Map<BlockPos, Integer> отложены = new HashMap<BlockPos, Integer>();
    Item показано;
    private boolean послеЗагрузки = true;
    long рудуТебеВ = -1L;
    UUID рудуТебеКому;
    static final long ПРОСИТ_ЧЕРЕЗ = 1200L;
    long сломаласьВ = -1L;
    boolean просилЗаСпуск;
    private boolean былаХозяйкина;
    static final int КРОВАТЬ_РЯДОМ = 8;
    static final long КРОВАТЬ_СВЕЖАЯ = 2400L;
    static final double ТЫ_ТУТ = 8.0;
    BlockPos кроватьПослеСна;
    boolean тыБылТут;
    long проснулсяВ = -1L;
    boolean несётКровать;
    public BlockPos поблагодарилЗа;
    private boolean сказалНетВторой;

    static PlayerEntity ты(ServerWorld мир, BoryaEntity who, double ближе) {
        // Раньше — просто ближайший игрок: учёба кирке, окно шахты и надпись
        // «научился» могли уйти чужому игроку. Теперь — хозяин (ownerOnly).
        return who.свойРядом(ближе);
    }

    static boolean вместе(ServerWorld мир, BoryaEntity who, PlayerEntity ты) {
        return ты != null && (double)who.distanceTo((Entity)ты) <= 20.0 && Where.вШахте(мир, who.getBlockPos()) && Where.вШахте(мир, ты.getBlockPos());
    }

    public static boolean умеет() {
        return MineProgress.взят("к1");
    }

    public static boolean пораУчиться() {
        // Раньше учёба требовала ещё и купленный узел «Шахта» в ветке Бори.
        // Из-за этого опыт копился, а кирка не открывалась — выглядело как
        // «шахта не качается». Теперь достаточно вместе покопать.
        if (Кирка.умеет()) {
            return false;
        }
        long вместе = MineProgress.вместеВШахте();
        return вместе >= 36000L || вместе >= 12000L && MineProgress.рудыУчёбы().size() >= 2;
    }

    public void tick(BoryaEntity who) {
        PlayerEntity ты;
        ServerWorld мир;
        block11: {
            block10: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block10;
                мир = (ServerWorld)world;
                if (who.age % 20 == 0) break block11;
            }
            return;
        }
        if (!Кирка.умеет() && Кирка.вместе(мир, who, ты = Кирка.ты(мир, who, 20.0))) {
            boolean было = Кирка.пораУчиться();
            long стало = MineProgress.плюсВместе(20L);
            if (стало % 1200L < 20L) {
                McFriend.LOGGER.info("Боря: учёба кирке — вместе в шахте {} мин, руд {} {}", new Object[]{стало / 1200L, MineProgress.рудыУчёбы().size(), MineProgress.рудыУчёбы()});
            }
            if (!было && Кирка.пораУчиться()) {
                McFriend.LOGGER.info("Боря: учёба кирке — пора: вместе {} мин, руды {}", (стало / 1200L), MineProgress.рудыУчёбы());
            }
        }
        this.показал.removeIf(п -> мир.getTime() - п.когда() > 24000L);
        if (!this.мои.isEmpty() && !who.шахта().заперта()) {
            this.мои.clear();
        }
        this.проситьКирку(мир, who);
        this.нетВторой(мир, who);
        if (this.послеЗагрузки) {
            this.послеЗагрузки = false;
            if (Кирка.показная(who.getOffHandStack()) && !(who.tasks().current() instanceof Добывает)) {
                this.показано = who.getOffHandStack().getItem();
                Кирка.убратьПоказ(who);
            }
        }
        if (this.окноЖдёт && ПодЗемлёй.свободен(who) && !who.bubble().говорит() && (ты = Кирка.ты(мир, who, 64.0)) != null) {
            this.окноЖдёт = false;
            УчитсяКопать.послатьОкно(ты);
        }
    }

    public void показал(BoryaEntity who, BlockPos где, ПодЗемлёй.Руда какая) {
        if (где == null || какая == null || Кирка.умеет()) {
            return;
        }
        this.показал.add(new Показанная(где.toImmutable(), какая, who.getWorld().getTime()));
        while (this.показал.size() > 32) {
            this.показал.remove(0);
        }
    }

    public static void подключить() {
        PlayerBlockBreakEvents.AFTER.register((мир, ты, где, что, блок) -> {
            ServerWorld сервер;
            block4: {
                block3: {
                    if (!(мир instanceof ServerWorld)) break block3;
                    сервер = (ServerWorld)мир;
                    if (!ты.isSpectator()) break block4;
                }
                return;
            }
            boolean руда = Кирка.рудаЛюбая(что);
            for (BoryaEntity боря : сервер.getNonSpectatingEntities(BoryaEntity.class, ты.getBoundingBox().expand(24.0))) {
                // Событие приходит вне тика Бори — опыт и уроки кирки пишем
                // в профиль его хозяина, а не в общий.
                net.donila.friend.skills.WorldSkills.заХозяина(боря.хозяин(), () -> {
                    боря.кирка().тыСломалБлок(сервер, где);
                    if (руда) {
                        боря.кирка().тыДобыл(сервер, боря, ты, где, что);
                    }
                });
            }
        });
    }

    static boolean рудаЛюбая(BlockState s) {
        return ПодЗемлёй.руда(s) != null;
    }

    void тыДобыл(ServerWorld мир, BoryaEntity who, PlayerEntity ты, BlockPos где, BlockState что) {
        ПодЗемлёй.Руда какая;
        if (!Кирка.вместе(мир, who, ты)) {
            return;
        }
        // Чужой игрок, копающий рядом, не качает чужого Борю.
        if (net.donila.friend.mind.Settings.get().ownerOnly && !who.мой(ты)) {
            return;
        }
        if (!MineProgress.взят(ЖЕЛЕЗНАЯ)) {
            int уровень = MineProgress.добавитьОпыт(1);
            McFriend.LOGGER.info("Боря: шахта — ты добыл руду при мне, +1 опыта ({} из {}{})", new Object[]{MineProgress.опыт(), MineProgress.нужноОпыта(), уровень > 0 ? ", уровень " + уровень : ""});
        }
        if ((какая = ПодЗемлёй.руда(что)) == null || Кирка.умеет()) {
            return;
        }
        for (Показанная п : this.показал) {
            if (п.какая() != какая || !Кирка.близко(п.где(), где)) continue;
            if (MineProgress.плюсРуда(какая.метка)) {
                McFriend.LOGGER.info("Боря: учёба кирке — ты добыл руду, что я показал: {} (всего {} {})", new Object[]{какая.метка, MineProgress.рудыУчёбы().size(), MineProgress.рудыУчёбы()});
            }
            return;
        }
    }

    private static boolean близко(BlockPos показанный, BlockPos где) {
        return показанный.getSquaredDistance((Vec3i)где) <= 64.0;
    }

    public void добыл(Item что, int сколько) {
        if (сколько > 0) {
            this.своя.merge(что, сколько, Integer::sum);
        }
    }

    public int своя(BoryaEntity who, Item что) {
        Integer n = this.своя.get(что);
        if (n == null) {
            return 0;
        }
        int уНего = Кирка.сколькоУНего(who, что);
        if (уНего <= 0) {
            // Список «своей» руды мог разойтись с мешком (переложил, потерял,
            // съел печкой). Возвращаем 0 и убираем запись, чтобы не врать.
            this.своя.remove(что);
            return 0;
        }
        return Math.min(n, уНего);
    }

    public Map<Item, Integer> своя(BoryaEntity who) {
        LinkedHashMap<Item, Integer> есть = new LinkedHashMap<Item, Integer>();
        Iterator<Map.Entry<Item, Integer>> и = this.своя.entrySet().iterator();
        while (и.hasNext()) {
            Map.Entry<Item, Integer> е = и.next();
            int n = Math.min(е.getValue(), Кирка.сколькоУНего(who, е.getKey()));
            if (n <= 0) {
                и.remove();
                continue;
            }
            есть.put(е.getKey(), n);
        }
        return есть;
    }

    public void отдал(Item что, int сколько) {
        Integer n = this.своя.get(что);
        if (n == null) {
            return;
        }
        if (n - сколько <= 0) {
            this.своя.remove(что);
        } else {
            this.своя.put(что, n - сколько);
        }
    }

    static int сколькоУНего(BoryaEntity who, Item что) {
        int n = 0;
        if (who.getMainHandStack().isOf(что)) {
            n += who.getMainHandStack().getCount();
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            if (!who.bag().getStack(i).isOf(что)) continue;
            n += who.bag().getStack(i).getCount();
        }
        return n;
    }

    boolean сам() {
        return this.самОт != null;
    }

    boolean мояЖила(BlockPos где) {
        return this.мои.stream().anyMatch(м -> м.getSquaredDistance((Vec3i)где) <= 9.0);
    }

    public static int ступеньКирки() {
        if (!Кирка.какВИгре()) {
            return 5;
        }
        if (MineProgress.взят("к5")) {
            return 5;
        }
        if (MineProgress.взят("к4")) {
            return 4;
        }
        if (MineProgress.взят(ЖЕЛЕЗНАЯ)) {
            return 3;
        }
        if (MineProgress.взят("к2")) {
            return 2;
        }
        return Кирка.умеет() ? 1 : 0;
    }

    public static boolean какВИгре() {
        return !СТЕНД || навыкНаСтенде;
    }

    public static boolean хозяйкинаВДеле(BoryaEntity who) {
        return Кирка.какВИгре() && Кирка.умеет() && Кирка.естьХозяйкина(who) && !who.кирка().другойКиркой;
    }

    static boolean хозяйкинаНеБерёт(BoryaEntity who, BlockState s) {
        return Кирка.какВИгре() && Кирка.умеет() && Кирка.естьХозяйкина(who) && !КиркаХозяйки.новая().isSuitableFor(s);
    }

    static ItemStack эталон() {
        if (MineProgress.взят("к5")) {
            return new ItemStack((ItemConvertible)Items.NETHERITE_PICKAXE);
        }
        if (MineProgress.взят("к4")) {
            return new ItemStack((ItemConvertible)Items.DIAMOND_PICKAXE);
        }
        if (MineProgress.взят(ЖЕЛЕЗНАЯ)) {
            return new ItemStack((ItemConvertible)Items.IRON_PICKAXE);
        }
        if (MineProgress.взят("к2")) {
            return new ItemStack((ItemConvertible)Items.STONE_PICKAXE);
        }
        return Кирка.умеет() ? new ItemStack((ItemConvertible)Items.WOODEN_PICKAXE) : ItemStack.EMPTY;
    }

    static boolean поНавыку(BlockState s) {
        ItemStack э = Кирка.эталон();
        return !э.isEmpty() && ПодЗемлёй.руда(s) != null && э.isSuitableFor(s);
    }

    static boolean естьЧем(BoryaEntity who, BlockState s) {
        if (Кирка.годна(who.getMainHandStack(), s)) {
            return true;
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            if (!Кирка.годна(who.bag().getStack(i), s)) continue;
            return true;
        }
        return false;
    }

    private static boolean годна(ItemStack к, BlockState s) {
        return к.getItem() instanceof PickaxeItem && !КиркаХозяйки.спрятана(к) && МешокБори.поСилам(к) && к.isSuitableFor(s);
    }

    static String какаяНужна(BlockState s) {
        if (new ItemStack((ItemConvertible)Items.WOODEN_PICKAXE).isSuitableFor(s)) {
            return "деревянная кирка";
        }
        if (new ItemStack((ItemConvertible)Items.STONE_PICKAXE).isSuitableFor(s)) {
            return "каменная кирка";
        }
        return new ItemStack((ItemConvertible)Items.IRON_PICKAXE).isSuitableFor(s) ? "железная кирка" : "алмазная кирка";
    }

    static String какойУмеет() {
        if (MineProgress.взят("к5")) {
            return "незеритовая кирка";
        }
        if (MineProgress.взят("к4")) {
            return "алмазная кирка";
        }
        if (MineProgress.взят(ЖЕЛЕЗНАЯ)) {
            return "железная кирка";
        }
        return MineProgress.взят("к2") ? "каменная кирка" : "деревянная кирка";
    }

    static boolean былаБы(BoryaEntity who, BlockState s) {
        return Кирка.умеет() && Кирка.поНавыку(s) && !Кирка.естьЧем(who, s);
    }

    static Решение вместоПоказа(ServerWorld мир, BoryaEntity who, PlayerEntity ты, BlockPos б) {
        BlockState s = мир.getBlockState(б);
        if (!Кирка.поНавыку(s) || !Кирка.естьЧем(who, s) || Tiredness.устал(who) || ты == null || Vec3d.ofCenter((Vec3i)б).distanceTo(ты.getPos()) > 24.0) {
            return null;
        }
        return Кирка.решитьЖилу(мир, who, б);
    }

    static Решение решитьЖилу(ServerWorld мир, BoryaEntity who, BlockPos б) {
        BlockPos к2;
        Boolean л;
        ПодЗемлёй.Руда какая = ПодЗемлёй.руда(мир.getBlockState(б));
        if (какая == null) {
            return Решение.МОЛЧА;
        }
        Set<BlockPos> жила = ПодЗемлёй.жила((World)мир, б, какая);
        Boolean лава = null;
        Iterator<BlockPos> iterator = жила.iterator();
        while (iterator.hasNext() && ((л = Кирка.лаваУ(мир, who, к2 = iterator.next())) == null || !(лава = Boolean.valueOf(л != false || лава != null && лава != false)).booleanValue())) {
        }
        if (лава != null) {
            return лава != false ? Решение.ЛАВА_У : Решение.ЛАВА_ЗА;
        }
        for (BlockPos к3 : жила) {
            if (!Кирка.водаУ(мир, к3)) continue;
            return Решение.МОЛЧА;
        }
        return Решение.ДОБУДЕТ;
    }

    static Boolean лаваУ(ServerWorld мир, BoryaEntity who, BlockPos руда) {
        Boolean видна = null;
        Vec3d глаза = who.getEyePos();
        int лучей = 0;
        for (BlockPos к : Кирка.опасныеКлетки(мир, руда)) {
            if (!Кирка.лава(мир, к)) continue;
            if (видна == null) {
                видна = false;
            }
            if (видна.booleanValue() || лучей++ >= 24) continue;
            double верх = мир.getFluidState(к).getHeight((BlockView)мир, к);
            видна = Кирка.виднаТочка(мир, who, глаза, new Vec3d((double)к.getX() + 0.5, (double)к.getY() + Math.max(0.05, верх - 0.05), (double)к.getZ() + 0.5)) || Кирка.виднаТочка(мир, who, глаза, Vec3d.ofCenter((Vec3i)к));
        }
        return видна;
    }

    static List<BlockPos> опасныеКлетки(ServerWorld мир, BlockPos руда) {
        ArrayList<BlockPos> клетки = new ArrayList<BlockPos>();
        for (Direction d : Direction.values()) {
            клетки.add(руда.offset(d));
        }
        клетки.add(руда.down(2));
        return клетки;
    }

    static boolean лава(ServerWorld мир, BlockPos к) {
        return мир.getFluidState(к).isIn(FluidTags.LAVA);
    }

    static boolean лаваПод(ServerWorld мир, BlockPos руда) {
        return Кирка.лава(мир, руда.down()) || Кирка.лава(мир, руда.down(2));
    }

    static boolean жилаНадЛавой(ServerWorld мир, BlockPos б) {
        ПодЗемлёй.Руда какая = ПодЗемлёй.руда(мир.getBlockState(б));
        if (какая == null) {
            return false;
        }
        for (BlockPos к : ПодЗемлёй.жила((World)мир, б, какая)) {
            if (!Кирка.лаваПод(мир, к)) continue;
            return true;
        }
        return false;
    }

    private static boolean виднаТочка(ServerWorld мир, BoryaEntity who, Vec3d глаза, Vec3d точка) {
        BlockHitResult луч = мир.raycast(new RaycastContext(глаза, точка, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.ANY, (Entity)who));
        return луч.getType() != HitResult.Type.MISS && мир.getFluidState(луч.getBlockPos()).isIn(FluidTags.LAVA);
    }

    static boolean водаУ(ServerWorld мир, BlockPos руда) {
        for (Direction d : Direction.values()) {
            if (!мир.getFluidState(руда.offset(d)).isIn(FluidTags.WATER)) continue;
            return true;
        }
        return false;
    }

    static boolean сыплетсяСверху(ServerWorld мир, BlockPos руда) {
        return мир.getBlockState(руда.up()).getBlock() instanceof FallingBlock;
    }

    static boolean рудаЛи(ServerWorld мир, BlockPos б, ПодЗемлёй.Руда какая) {
        return ПодЗемлёй.руда(мир.getBlockState(б)) == какая;
    }

    static boolean рудаЛи(ServerWorld мир, BlockPos б, Жила жила) {
        return жила != null && Кирка.рудаЛи(мир, б, жила.какая)
                && ПодЗемлёй.sameOre(жила.образец, мир.getBlockState(б));
    }

    static boolean открыт(ServerWorld мир, BlockPos б) {
        for (Direction d : Direction.values()) {
            BlockPos перед = б.offset(d);
            if (!мир.getBlockState(перед).getCollisionShape((BlockView)мир, перед).isEmpty() || !мир.getFluidState(перед).isEmpty()) continue;
            return true;
        }
        return false;
    }

    static boolean можноПодСобой(ServerWorld мир, BlockPos руда) {
        BlockPos под = руда.down();
        return Block.isShapeFullCube((VoxelShape)мир.getBlockState(под).getCollisionShape((BlockView)мир, под)) && мир.getFluidState(под).isEmpty() && !Кирка.лаваПод(мир, руда);
    }

    static boolean подТобой(PlayerEntity ты, BlockPos б) {
        if (ты == null) {
            return false;
        }
        Box тело = ты.getBoundingBox();
        Box под = new Box(тело.minX, тело.minY - 0.6, тело.minZ, тело.maxX, тело.minY, тело.maxZ);
        return под.intersects(new Box(б));
    }

    static boolean дотянется(ServerWorld мир, BoryaEntity who, Vec3d глаза, BlockPos б) {
        return Кирка.дотянется(мир, who, глаза, б, 4.5);
    }

    static boolean дотянется(ServerWorld мир, BoryaEntity who, Vec3d глаза, BlockPos б, double рука) {
        Box box = new Box(б);
        if (box.squaredMagnitude(глаза) > рука * рука) {
            return false;
        }
        for (Direction d : Direction.values()) {
            BlockPos перед = б.offset(d);
            if (!мир.getBlockState(перед).getCollisionShape((BlockView)мир, перед).isEmpty()) continue;
            Vec3d нормаль = new Vec3d((double)d.getOffsetX(), (double)d.getOffsetY(), (double)d.getOffsetZ());
            Vec3d у = d.getAxis() == Direction.Axis.Y ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 1.0, 0.0);
            Vec3d в = d.getAxis() == Direction.Axis.Z ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 0.0, 1.0);
            for (double а : ТОЧКИ_ГРАНИ) {
                for (double бб : ТОЧКИ_ГРАНИ) {
                    BlockHitResult луч;
                    Vec3d точка = Vec3d.ofCenter((Vec3i)б).add(нормаль.multiply(0.45)).add(у.multiply(а)).add(в.multiply(бб));
                    if (глаза.subtract(точка).dotProduct(нормаль) <= 0.0 || (луч = мир.raycast(new RaycastContext(глаза, точка, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)who))).getType() != HitResult.Type.MISS && !луч.getBlockPos().equals(б)) continue;
                    return true;
                }
            }
        }
        return false;
    }

    static BlockPos гдеСтоит(ServerWorld мир, BoryaEntity who) {
        BlockPos я = who.getBlockPos();
        if (!who.isOnGround() || Terrain.standable((BlockView)мир, я, who.getHeight())) {
            return я;
        }
        Box коробка = who.getBoundingBox();
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;
        for (int x = MathHelper.floor((double)(коробка.minX + 0.001)); x <= MathHelper.floor((double)(коробка.maxX - 0.001)); ++x) {
            for (int z = MathHelper.floor((double)(коробка.minZ + 0.001)); z <= MathHelper.floor((double)(коробка.maxZ - 0.001)); ++z) {
                double даль;
                BlockPos клетка = new BlockPos(x, я.getY(), z);
                if (!Terrain.standable((BlockView)мир, клетка, who.getHeight()) || !((даль = who.squaredDistanceTo((double)x + 0.5, who.getY(), (double)z + 0.5)) < ближе)) continue;
                ближе = даль;
                лучшая = клетка;
            }
        }
        return лучшая != null ? лучшая : я;
    }

    static Vec3d глазаВ(BoryaEntity who, BlockPos ноги) {
        return Vec3d.ofBottomCenter((Vec3i)ноги).add(0.0, (double)who.getStandingEyeHeight(), 0.0);
    }

    static BlockPos гдеВстать(ServerWorld мир, BoryaEntity who, BlockPos б) {
        boolean[] уЛавы;
        Heat жар = Heat.of((BlockView)мир);
        BlockPos близко = Кирка.гдеВстать(мир, who, б, 2.5, жар, уЛавы = new boolean[1]);
        if (близко != null || уЛавы[0]) {
            return близко;
        }
        return Кирка.гдеВстать(мир, who, б, 4.2, жар, уЛавы);
    }

    static boolean местоУЛавы(ServerWorld мир, BoryaEntity who, BlockPos б) {
        boolean[] уЛавы;
        Heat жар = Heat.of((BlockView)мир);
        if (Кирка.гдеВстать(мир, who, б, 2.5, жар, уЛавы = new boolean[1]) != null) {
            return false;
        }
        if (уЛавы[0]) {
            return true;
        }
        if (Кирка.гдеВстать(мир, who, б, 4.2, жар, уЛавы) != null) {
            return false;
        }
        if (уЛавы[0]) {
            return true;
        }
        boolean[] точкаУЛавы = new boolean[1];
        return Кирка.гдеСтроить(мир, who, б, who.кирка().плохиеМеста, жар, точкаУЛавы) == null && точкаУЛавы[0];
    }

    void уЛавы(ServerWorld мир, BlockPos б) {
        if (this.местаУЛавы.size() > 256) {
            this.местаУЛавы.clear();
        }
        this.местаУЛавы.add(б.toImmutable());
        this.недостать(мир, б);
    }

    static boolean близко(BoryaEntity who, BlockPos место, BlockPos б) {
        return new Box(б).squaredMagnitude(Кирка.глазаВ(who, место)) <= 6.250001;
    }

    private static BlockPos гдеВстать(ServerWorld мир, BoryaEntity who, BlockPos б, double дальше, Heat жар, boolean[] уЛавы) {
        boolean сыплется = Кирка.сыплетсяСверху(мир, б);
        Set<Long> плохие = who.кирка().плохиеМеста;
        BlockPos лучшая = null;
        double лучше = Double.MAX_VALUE;
        double рука = дальше * дальше;
        for (BlockPos к : BlockPos.iterate((BlockPos)б.add(-4, -6, -4), (BlockPos)б.add(4, 1, 4))) {
            boolean горячо;
            if (к.equals(б) || к.down().equals(б) || плохие.contains(к.asLong()) || Кирка.лава(мир, к.down()) || Кирка.лава(мир, к.down(2)) || сыплется && к.getX() == б.getX() && к.getZ() == б.getZ() && к.getY() < б.getY()) continue;
            Vec3d глаза = Кирка.глазаВ(who, к);
            if (new Box(б).squaredMagnitude(глаза) > рука) continue;
            double оценка = к.getSquaredDistance((Vec3i)who.getBlockPos()) + 0.5 * Vec3d.ofCenter((Vec3i)б).squaredDistanceTo(глаза);
            boolean bl = горячо = жар.body(к) < 3;
            if (!горячо ? оценка >= лучше : уЛавы[0]) continue;
            if (!Terrain.standable((BlockView)мир, к, who.getHeight()) || !Кирка.дотянется(мир, who, глаза, б)) continue;
            if (горячо) {
                уЛавы[0] = true;
                continue;
            }
            лучшая = к.toImmutable();
            лучше = оценка;
        }
        return лучшая;
    }

    static BlockPos гдеСтроить(ServerWorld мир, BoryaEntity who, BlockPos б) {
        return Кирка.гдеСтроить(мир, who, б, who.кирка().плохиеМеста);
    }

    private static BlockPos гдеСтроить(ServerWorld мир, BoryaEntity who, BlockPos б, Set<Long> плохие) {
        return Кирка.гдеСтроить(мир, who, б, плохие, Heat.of((BlockView)мир), new boolean[1]);
    }

    private static BlockPos гдеСтроить(ServerWorld мир, BoryaEntity who, BlockPos б, Set<Long> плохие, Heat жар, boolean[] уЛавы) {
        if (!who.естьЧемСтроить()) {
            return null;
        }
        boolean сыплется = Кирка.сыплетсяСверху(мир, б);
        int рост = MathHelper.ceil((float)who.getHeight());
        double рука = 13.690000000000001;
        ArrayList<BlockPos> годные = new ArrayList<BlockPos>();
        ArrayList<BlockPos> горячие = new ArrayList<BlockPos>();
        for (BlockPos к2 : BlockPos.iterate((BlockPos)б.add(-4, -6, -4), (BlockPos)б.add(4, 2, 4))) {
            if (к2.equals(б) || к2.down().equals(б) || плохие.contains(к2.asLong()) || Compat.smartNpcОхраняемыйБлок(мир, к2) || к2.getX() == б.getX() && к2.getZ() == б.getZ() && к2.getY() > б.getY() || сыплется && к2.getX() == б.getX() && к2.getZ() == б.getZ() && к2.getY() < б.getY()) continue;
            if (new Box(б).squaredMagnitude(Кирка.глазаВ(who, к2)) > рука || Кирка.лава(мир, к2.down()) || Кирка.лава(мир, к2.down(2))) continue;
            boolean пусто = true;
            for (int y = 0; y < рост && пусто; ++y) {
                BlockPos клетка = к2.up(y);
                пусто = мир.getBlockState(клетка).getCollisionShape((BlockView)мир, клетка).isEmpty() && мир.getFluidState(клетка).isEmpty();
            }
            if (!пусто || Terrain.standable((BlockView)мир, к2, who.getHeight())) continue;
            (жар.body(к2) < 3 ? горячие : годные).add(к2.toImmutable());
        }
        BlockPos я = who.getBlockPos();
        годные.sort(Comparator.comparingDouble(к -> к.getSquaredDistance((Vec3i)я) + 0.5 * Vec3d.ofCenter((Vec3i)б).squaredDistanceTo(Кирка.глазаВ(who, к))));
        for (BlockPos к3 : годные) {
            if (!Кирка.дотянется(мир, who, Кирка.глазаВ(who, к3), б, 3.7)) continue;
            return к3;
        }
        for (BlockPos к4 : горячие) {
            if (!Кирка.дотянется(мир, who, Кирка.глазаВ(who, к4), б, 3.7)) continue;
            уЛавы[0] = true;
            break;
        }
        return null;
    }

    BlockPos найти(ServerWorld мир, BoryaEntity who) {
        if (!this.сам() && who.домойПоКнопке()) {
            this.нашёл = null;
            this.искалВ = -1073741824;
            return null;
        }
        if (who.age - this.искалВ < 20 && who.age >= this.искалВ) {
            return this.нашёл;
        }
        this.искалВ = who.age;
        this.нашёл = this.искать(мир, who);
        return this.нашёл;
    }

    private BlockPos искать(ServerWorld мир, BoryaEntity who) {
        String итог;
        boolean сам = this.сам();
        if (!Кирка.умеет() || Tiredness.устал(who) || !сам && !Теснота.подЗемлёй((World)мир, who.getBlockPos()) || who.getHealth() <= who.getMaxHealth() / 2.0f) {
            return null;
        }
        PlayerEntity ты = Кирка.ты(мир, who, 40.0);
        if (ты == null && !сам) {
            return null;
        }
        long сейчас = мир.getTime();
        this.неТрогать.values().removeIf(до -> до <= сейчас);
        this.снятьЗапретыПоМесту();
        this.тыСломал.removeIf(т -> сейчас - т.когда() > 100L);
        Vec3d глаза = who.getEyePos();
        BlockPos центр = BlockPos.ofFloored((Position)глаза);
        int r = 16;
        ArrayList<BlockPos> годные = new ArrayList<BlockPos>();
        BlockPos.Mutable к = new BlockPos.Mutable();
        for (int dx = -r; dx <= r; ++dx) {
            for (int dy = -r; dy <= r; ++dy) {
                for (int dz = -r; dz <= r; ++dz) {
                    if (dx * dx + dy * dy + dz * dz > r * r) continue;
                    к.set(центр.getX() + dx, центр.getY() + dy, центр.getZ() + dz);
                    BlockState s = мир.getBlockState((BlockPos)к);
                    if (!Кирка.поНавыку(s) || this.неТрогать.containsKey(к) || Compat.smartNpcОхраняемыйБлок(мир, к) || (сам ? к.getSquaredDistance((Vec3i)this.самОт) > 256.0 : Vec3d.ofCenter((Vec3i)к).distanceTo(ты.getPos()) > 24.0)) continue;
                    годные.add(к.toImmutable());
                }
            }
        }
        годные.sort(Comparator.comparingDouble(б -> Vec3d.ofCenter((Vec3i)б).squaredDistanceTo(глаза)));
        HashSet<BlockPos> мимо = new HashSet<BlockPos>();
        int неВижу = 0;
        int неБерёт = 0;
        int лаваВода = 0;
        for (BlockPos б2 : годные) {
            if (мимо.contains(б2)) {
                ++лаваВода;
                continue;
            }
            BlockState s = мир.getBlockState(б2);
            if (!Кирка.естьЧем(who, s)) {
                ++неБерёт;
                continue;
            }
            if (!ПодЗемлёй.видит((World)мир, who, б2)) {
                ++неВижу;
                continue;
            }
            if (who.подЗемлёй().тыЛомалЖилу(б2) || Кирка.подТобой(ты, б2) || Placed.of(мир).есть(б2) || this.тыВскрылНедавно(б2)) continue;
            Решение р = Кирка.решитьЖилу(мир, who, б2);
            if (р != Решение.ДОБУДЕТ) {
                мимо.addAll(ПодЗемлёй.жила((World)мир, б2, ПодЗемлёй.руда(s)));
                ++лаваВода;
                if (сам || р != Решение.ЛАВА_У && р != Решение.ЛАВА_ЗА || !who.подЗемлёй().лаваПоказ(мир, who, б2, р)) continue;
                return null;
            }
            return б2;
        }
        if (сам && !годные.isEmpty() && !(итог = годные.size() + " бл, не вижу " + неВижу + ", у лавы или воды " + лаваВода + ", кирка не берёт " + неБерёт).equals(this.самЛог) && who.age - this.самЛогВ >= 200) {
            this.самЛог = итог;
            this.самЛогВ = who.age;
            McFriend.LOGGER.info("Боря: добыча — руда не дальше {} бл от моего хода: {}; не беру; я в {}, смотрю от {}", new Object[]{16, итог, who.getBlockPos().toShortString(), this.самОт.toShortString()});
        }
        return null;
    }

    private boolean тыВскрылНедавно(BlockPos б) {
        for (ТыСломал т : this.тыСломал) {
            if (!(т.где().getSquaredDistance((Vec3i)б) <= 3.0)) continue;
            return true;
        }
        return false;
    }

    void тыСломалБлок(ServerWorld мир, BlockPos где) {
        this.тыСломал.add(new ТыСломал(где.toImmutable(), мир.getTime()));
        while (this.тыСломал.size() > 32) {
            this.тыСломал.remove(0);
        }
    }

    boolean начать(ServerWorld мир, BoryaEntity who, BlockPos начало) {
        BlockState s = мир.getBlockState(начало);
        ПодЗемлёй.Руда какая = ПодЗемлёй.руда(s);
        if (какая == null || Compat.smartNpcНельзя(who, начало)) {
            return false;
        }
        Set<BlockPos> блоки = ПодЗемлёй.жила((World)мир, начало, какая);
        блоки.removeIf(б -> Compat.smartNpcОхраняемыйБлок(мир, б));
        if (блоки.isEmpty()) {
            return false;
        }
        this.жила = new Жила(блоки, какая, s);
        this.мои.addAll(this.жила.блоки);
        this.плохиеМеста.clear();
        this.отложены.clear();
        this.нашёл = null;
        this.искалВ = -1073741824;
        McFriend.LOGGER.info("Боря: добыча — беру жилу: {} в {}, блоков {}, ты в {} бл", new Object[]{какая.метка, начало.toShortString(), this.жила.блоки.size(), String.format(Locale.ROOT, "%.0f", Math.sqrt(начало.getSquaredDistance((Position)who.getPos())))});
        return true;
    }

    BlockPos следующий(ServerWorld мир, BoryaEntity who, BlockPos прошлая) {
        if (this.жила == null) {
            return null;
        }
        PlayerEntity ты = Кирка.ты(мир, who, 64.0);
        Vec3d глаза = who.getEyePos();
        // Отложенные блоки — только когда остальная жила кончилась, и не
        // больше ОТЛОЖИТЬ_РАЗ раз. Раньше отложенный блок снова становился
        // целью после каждого добытого: Боря бегал туда-сюда — «добыл
        // один, вернулся к недостижимому, ушёл, добыл один…».
        for (int проход = 0; проход < 2; ++проход) {
            BlockPos лучшая = null;
            double ближе = Double.MAX_VALUE;
            for (BlockPos б : this.жила.блоки) {
                double д = Vec3d.ofCenter((Vec3i)б).squaredDistanceTo(глаза);
                Integer раз = this.отложены.get(б);
                if (раз != null && (проход == 0 || раз >= ОТЛОЖИТЬ_РАЗ)) continue;
                if (д >= ближе || !Кирка.рудаЛи(мир, б, this.жила) || !Кирка.открыт(мир, б) || this.неТрогать.containsKey(б) || Compat.smartNpcОхраняемыйБлок(мир, б) || Кирка.подТобой(ты, б) || Placed.of(мир).есть(б) || Кирка.лаваУ(мир, who, б) != null || Кирка.водаУ(мир, б)) continue;
                лучшая = б;
                ближе = д;
            }
            if (лучшая != null) {
                return лучшая;
            }
        }
        return null;
    }

    int осталось(ServerWorld мир) {
        if (this.жила == null) {
            return 0;
        }
        int n = 0;
        for (BlockPos б : this.жила.блоки) {
            if (!Кирка.рудаЛи(мир, б, this.жила)) continue;
            ++n;
        }
        return n;
    }

    boolean докопать(ServerWorld мир, BoryaEntity who) {
        return this.жила != null && (this.сам() || !who.домойПоКнопке() && Кирка.ты(мир, who, 24.0) != null) && who.getHealth() > who.getMaxHealth() / 2.0f && !Tiredness.устал(who) && Кирка.естьЧем(who, this.жила.образец) && this.осталось(мир) > 0 && this.жила.безТебя <= 600;
    }

    /** Явный возврат домой заканчивает жилу — не ownership уже добытого и не заказ добычи. */
    public void cancelForHome(ServerWorld мир) {
        this.бросить(мир, "игрок попросил идти домой");
        this.нашёл = null;
        this.искалВ = -1073741824;
    }

    void бросить(ServerWorld мир, String почему) {
        if (this.жила == null) {
            return;
        }
        long до = мир.getTime() + (this.сам() ? 24000L : 3600L);
        for (BlockPos б : this.жила.блоки) {
            this.неТрогать.put(б, до);
        }
        McFriend.LOGGER.info("Боря: добыча — бросаю жилу ({}): {}, добыл {}, копал {} с", new Object[]{почему, this.жила.какая.метка, this.жила.добыто, this.жила.тиков / 20});
        this.отложены.clear();
        this.жила = null;
    }

    void докопал(ServerWorld мир) {
        if (this.жила != null) {
            for (BlockPos б : this.отложены.keySet()) {
                if (!Кирка.рудаЛи(мир, б, this.жила)) continue;
                this.недостать(мир, б);
            }
        }
        this.отложены.clear();
        this.жила = null;
    }

    void недостать(ServerWorld мир, BlockPos б) {
        this.неТрогать.put(б.toImmutable(), мир.getTime() + (this.сам() ? 24000L : 1200L));
        if (this.сам()) {
            int[] было = this.запретОт.get(б);
            this.запретОт.put(б.toImmutable(), new int[]{this.самОт.getX(), this.самОт.getY(), this.самОт.getZ(), было == null ? 0 : было[3] + 1});
        }
    }

    private void снятьЗапретыПоМесту() {
        if (!this.сам() || this.запретОт.isEmpty()) {
            return;
        }
        for (Map.Entry<BlockPos, int[]> е : this.запретОт.entrySet()) {
            int[] о = е.getValue();
            if (о[3] >= 2) continue;
            BlockPos blockPos = new BlockPos(о[0], о[1], о[2]);
            if (!(this.самОт.getSquaredDistance((Vec3i)blockPos) >= 9.0)) continue;
            this.неТрогать.remove(е.getKey());
            о[3] = о[3] + 1;
            о[0] = -536870912;
        }
    }

    /** Сколько раз блок жилы можно отложить, прежде чем бросить его до конца жилы. */
    private static final int ОТЛОЖИТЬ_РАЗ = 2;

    void отложить(BlockPos б) {
        if (this.жила != null) {
            this.отложены.merge(б.toImmutable(), 1, Integer::sum);
        }
    }

    static BlockPos помеха(ServerWorld мир, BoryaEntity who, BlockPos б) {
        Vec3d глаза = who.getEyePos();
        Box box = new Box(б);
        if (box.squaredMagnitude(глаза) > 20.25) {
            return null;
        }
        double[] сдвиги = ТОЧКИ_ГРАНИ;
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;
        for (Direction d : Direction.values()) {
            BlockPos перед = б.offset(d);
            if (!мир.getBlockState(перед).getCollisionShape((BlockView)мир, перед).isEmpty()) continue;
            Vec3d нормаль = new Vec3d((double)d.getOffsetX(), (double)d.getOffsetY(), (double)d.getOffsetZ());
            Vec3d у = d.getAxis() == Direction.Axis.Y ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 1.0, 0.0);
            Vec3d в = d.getAxis() == Direction.Axis.Z ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 0.0, 1.0);
            for (double а : сдвиги) {
                for (double бб : сдвиги) {
                    BlockPos к;
                    double даль;
                    BlockHitResult луч;
                    Vec3d точка = Vec3d.ofCenter((Vec3i)б).add(нормаль.multiply(0.45)).add(у.multiply(а)).add(в.multiply(бб));
                    if (глаза.subtract(точка).dotProduct(нормаль) <= 0.0 || (луч = мир.raycast(new RaycastContext(глаза, точка, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)who))).getType() == HitResult.Type.MISS || луч.getBlockPos().equals(б) || !((даль = (к = луч.getBlockPos()).getSquaredDistance((Vec3i)б)) < ближе) || !Кирка.годнаПомеха(мир, who, к, глаза)) continue;
                    ближе = даль;
                    лучшая = к.toImmutable();
                }
            }
        }
        return лучшая;
    }

    static BlockPos заслон(ServerWorld мир, BoryaEntity who, BlockPos б) {
        Vec3d глаза = who.getEyePos();
        Box box = new Box(б);
        if (box.squaredMagnitude(глаза) > 20.25) {
            return null;
        }
        PlayerEntity ты = Кирка.ты(мир, who, 64.0);
        BlockPos лучший = null;
        double ближе = Double.MAX_VALUE;
        for (Direction d : Direction.values()) {
            double даль;
            BlockHitResult луч;
            BlockPos к;
            BlockState s;
            Vec3d нормаль = new Vec3d((double)d.getOffsetX(), (double)d.getOffsetY(), (double)d.getOffsetZ());
            if (глаза.subtract(Vec3d.ofCenter((Vec3i)б).add(нормаль.multiply(0.5))).dotProduct(нормаль) <= 0.0 || (s = мир.getBlockState(к = б.offset(d))).getCollisionShape((BlockView)мир, к).isEmpty() || ПодЗемлёй.руда(s) != null || Кирка.подТобой(ты, к) || !Кирка.годнаПомеха(мир, who, к, глаза) || (луч = мир.raycast(new RaycastContext(глаза, Vec3d.ofCenter((Vec3i)к), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)who))).getType() == HitResult.Type.MISS || !луч.getBlockPos().equals(к) || !((даль = Vec3d.ofCenter((Vec3i)к).squaredDistanceTo(глаза)) < ближе)) continue;
            ближе = даль;
            лучший = к.toImmutable();
        }
        return лучший;
    }

    private static boolean годнаПомеха(ServerWorld мир, BoryaEntity who, BlockPos к, Vec3d глаза) {
        BlockState s = мир.getBlockState(к);
        if (!Terrain.natural(s) || s.getHardness((BlockView)мир, к) < 0.0f || new Box(к).squaredMagnitude(глаза) > 20.25 || who.свояШахта().пол(к) || к.equals(who.getBlockPos().down()) || Placed.of(мир).есть(к) || мир.getBlockState(к.up()).getBlock() instanceof FallingBlock) {
            return false;
        }
        for (Direction d : Direction.values()) {
            if (мир.getFluidState(к.offset(d)).isEmpty()) continue;
            return false;
        }
        return true;
    }

    static BlockPos гдеВстатьБезЛуча(ServerWorld мир, BoryaEntity who, BlockPos б) {
        Heat жар = Heat.of((BlockView)мир);
        BlockPos лучшая = null;
        double лучше = Double.MAX_VALUE;
        double рука = 16.0;
        for (BlockPos к : BlockPos.iterate((BlockPos)б.add(-4, -5, -4), (BlockPos)б.add(4, 1, 4))) {
            double оценка;
            if (к.equals(б) || к.down().equals(б) || Кирка.лава(мир, к.down()) || Кирка.лава(мир, к.down(2)) || жар.body(к) < 3 || new Box(б).squaredMagnitude(Кирка.глазаВ(who, к)) > рука || !((оценка = к.getSquaredDistance((Vec3i)who.getBlockPos()) + 0.5 * Vec3d.ofCenter((Vec3i)б).squaredDistanceTo(Кирка.глазаВ(who, к))) < лучше) || !Terrain.standable((BlockView)мир, к, who.getHeight())) continue;
            лучшая = к.toImmutable();
            лучше = оценка;
        }
        return лучшая;
    }

    static String почемуОстался(ServerWorld мир, BoryaEntity who, BlockPos б) {
        String почему = Кирка.почемуОсталсяБлок(мир, who, б);
        return who.свояШахта().пол(б) ? "в полу его хода; " + почему : почему;
    }

    private static String почемуОсталсяБлок(ServerWorld мир, BoryaEntity who, BlockPos б) {
        if (Кирка.лаваУ(мир, who, б) != null || Кирка.водаУ(мир, б)) {
            return "у лавы или воды (не берёт по правилу)";
        }
        if (who.кирка().местаУЛавы.contains(б)) {
            return "у лавы или воды (не берёт по правилу): встать можно только ближе трёх клеток к лаве";
        }
        BlockPos поПравилу = null;
        double ближе = Double.MAX_VALUE;
        for (BlockPos к : BlockPos.iterate((BlockPos)б.add(-4, -6, -4), (BlockPos)б.add(4, 2, 4))) {
            Vec3d глаза;
            double даль;
            if (к.equals(б) || к.down().equals(б) || !Terrain.standable((BlockView)мир, к, who.getHeight()) || !((даль = new Box(б).squaredMagnitude(глаза = Кирка.глазаВ(who, к))) < ближе) || !(даль <= 20.25) || !Кирка.дотянется(мир, who, глаза, б)) continue;
            ближе = даль;
            поПравилу = к.toImmutable();
        }
        if (поПравилу != null) {
            return String.format(Locale.ROOT, "место есть в %s, оттуда достаёт (%.1f бл): не дошёл или место записано плохим", поПравилу.toShortString(), Math.sqrt(ближе));
        }
        if (!who.естьЧемСтроить()) {
            return "готового места нет, а строить нечем";
        }
        BlockPos точка = Кирка.гдеСтроить(мир, who, б, Set.of());
        if (точка != null) {
            return "точка для стройки есть в " + точка.toShortString() + (who.кирка().плохиеМеста.contains(точка.asLong()) ? ": записана плохой (ходок к ней не дошёл или оттуда не достал)" : ": к ней не шёл или не дошёл");
        }
        return "ни готового места, ни точки для стройки (грань в тесной щели или под точкой лава)";
    }

    static int[] осталосьОткрыто(ServerWorld мир, BoryaEntity who, Жила жила) {
        int[] счёт = new int[3];
        for (BlockPos б : жила.блоки) {
            if (!Кирка.рудаЛи(мир, б, жила)) continue;
            счёт[0] = счёт[0] + 1;
            if (!Кирка.открыт(мир, б)) continue;
            счёт[1] = счёт[1] + 1;
            if (Кирка.лаваУ(мир, who, б) == null && !Кирка.водаУ(мир, б) && !who.кирка().местаУЛавы.contains(б)) continue;
            счёт[2] = счёт[2] + 1;
        }
        return счёт;
    }

    void плохоеМесто(BlockPos к) {
        this.плохиеМеста.add(к.asLong());
    }

    static Map<Item, Integer> рудноеУНего(BoryaEntity who) {
        HashMap<Item, Integer> есть = new HashMap<Item, Integer>();
        if (ПодЗемлёй.рудное(who.getMainHandStack())) {
            есть.merge(who.getMainHandStack().getItem(), who.getMainHandStack().getCount(), Integer::sum);
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack s = who.bag().getStack(i);
            if (!ПодЗемлёй.рудное(s)) continue;
            есть.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        return есть;
    }

    static boolean показная(ItemStack s) {
        return Добывает.показывает(s);
    }

    static void убратьПоказ(BoryaEntity who) {
        who.показывать(false);
        Получил.убратьИзРуки(who);
        Кирка к = who.кирка();
        if (к.показано != null && who.getOffHandStack().isOf(к.показано)) {
            who.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.085f);
        }
        к.показано = null;
    }

    PlayerEntity рудуТебе(BoryaEntity who) {
        PlayerEntity ты = this.рудуТебеКому == null ? null : who.getWorld().getPlayerByUuid(this.рудуТебеКому);
        return ты != null && ты.isAlive() && !ты.isSpectator() && ты.getWorld() == who.getWorld() && (double)who.distanceTo((Entity)ты) <= 64.0 ? ты : null;
    }

    static boolean естьХозяйкина(BoryaEntity who) {
        if (КиркаХозяйки.она(who.getMainHandStack())) {
            return true;
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            if (!КиркаХозяйки.она(who.bag().getStack(i))) continue;
            return true;
        }
        return false;
    }

    public void сломалась(BoryaEntity who, Item что) {
        World world;
        if (!(что instanceof PickaxeItem) || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        boolean хозяйкина = this.былаХозяйкина && !Кирка.естьХозяйкина(who);
        this.былаХозяйкина = Кирка.естьХозяйкина(who);
        this.сломаласьВ = мир.getTime();
        if (хозяйкина) {
            this.грустьДо = мир.getTime() + 60L;
        }
        Remark.сказать(who, хозяйкина ? Lines.ШАХТА_КИРКА_ХОЗЯЙКИ_ВСЁ : Lines.ШАХТА_КИРКА_ВСЁ, null);
        McFriend.LOGGER.info("Боря: кирка сломалась — {}", (хозяйкина ? "кирка хозяйки" : что));
    }

    private void проситьКирку(ServerWorld мир, BoryaEntity who) {
        this.былаХозяйкина = Кирка.естьХозяйкина(who);
        if (!who.шахта().заперта()) {
            this.просилЗаСпуск = false;
        }
        if (this.сломаласьВ < 0L) {
            return;
        }
        if (who.естьКирка()) {
            this.сломаласьВ = -1L;
            return;
        }
        if (!Кирка.умеет() || !who.шахта().заперта() || this.просилЗаСпуск || мир.getTime() - this.сломаласьВ < 1200L || !ПодЗемлёй.свободен(who) || who.bubble().говорит() || Кирка.ты(мир, who, 24.0) == null) {
            return;
        }
        if (Remark.сказать(who, Lines.ШАХТА_ДАЙ_КИРКУ, null, Set.of(), Set.of(), Map.of("кирка", Кирка.какойУмеет()))) {
            this.просилЗаСпуск = true;
            McFriend.LOGGER.info("Боря: кирка сломалась минуту назад, новой нет — прошу у тебя ({})", Кирка.какойУмеет());
        }
    }

    public BlockPos тыПоставилКровать(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return null;
        }
        ServerWorld мир = (ServerWorld)world;
        for (BlockPos p : Placed.of(мир).свежие(who.getBlockPos(), 8, мир.getTime() - 2400L)) {
            BlockState s = мир.getBlockState(p);
            if (!(s.getBlock() instanceof BedBlock)) continue;
            return ПослеСна.изголовье(p, s);
        }
        return null;
    }

    public void проснулсяВШахте(BoryaEntity who, ServerWorld мир, BlockPos кровать) {
        PlayerEntity ты = Кирка.ты(мир, who, 512.0);
        this.кроватьПослеСна = кровать == null ? null : кровать.toImmutable();
        this.тыБылТут = ты != null && (double)who.distanceTo((Entity)ты) <= 8.0;
        this.проснулсяВ = мир.getTime();
        McFriend.LOGGER.info("Боря: сон в шахте — выспался до 7, ты {}", (ты == null ? "далеко" : String.format(Locale.ROOT, "в %.0f бл", Float.valueOf(who.distanceTo((Entity)ты)))));
    }

    private void нетВторой(ServerWorld мир, BoryaEntity who) {
        if (!who.шахта().заперта() || who.isSleeping() || !Sleep.тыЛёг(мир, who)) {
            this.сказалНетВторой = false;
            return;
        }
        if (this.сказалНетВторой || Sleep.кудаЛечь(мир, who) != null || who.bubble().говорит()) {
            return;
        }
        this.сказалНетВторой = Remark.сказать(who, Lines.СОН_НЕТ_ВТОРОЙ, null);
        if (this.сказалНетВторой) {
            McFriend.LOGGER.info("Боря: сон в шахте — ты лёг, а второй кровати рядом нет");
        }
    }

    public void save(NbtCompound tag) {
        NbtList список = new NbtList();
        for (Map.Entry<Item, Integer> е : this.своя.entrySet()) {
            NbtCompound т = new NbtCompound();
            т.putString("id", Registries.ITEM.getId(е.getKey()).toString());
            т.putInt("n", е.getValue().intValue());
            список.add(т);
        }
        tag.put("КиркаСвояРуда", (NbtElement)список);
        NbtList показал = new NbtList();
        for (Показанная п : this.показал) {
            NbtCompound т = new NbtCompound();
            т.putLong("где", п.где().asLong());
            т.putString("руда", п.какая().name());
            т.putLong("когда", п.когда());
            показал.add(т);
        }
        tag.put("КиркаПоказал", (NbtElement)показал);
        tag.putBoolean("КиркаОкноЖдёт", this.окноЖдёт);
        tag.putBoolean("КиркаТрещала", this.трещалаСказал);
        tag.putLong("КиркаСломалась", this.сломаласьВ);
        tag.putBoolean("КиркаПросил", this.просилЗаСпуск);
        if (this.кроватьПослеСна != null) {
            tag.putLong("КиркаКроватьСна", this.кроватьПослеСна.asLong());
        }
        tag.putBoolean("КиркаТыБылТут", this.тыБылТут);
        tag.putLong("КиркаПроснулся", this.проснулсяВ);
        tag.putBoolean("КиркаНесётКровать", this.несётКровать);
    }

    public void load(NbtCompound tag) {
        NbtCompound к;
        this.своя.clear();
        for (NbtElement т : tag.getList("КиркаСвояРуда", 10)) {
            к = (NbtCompound)т;
            Identifier id = Identifier.tryParse((String)к.getString("id"));
            if (id == null || !Registries.ITEM.containsId(id) || к.getInt("n") <= 0) continue;
            this.своя.merge((Item)Registries.ITEM.get(id), к.getInt("n"), Integer::sum);
        }
        this.показал.clear();
        for (NbtElement т : tag.getList("КиркаПоказал", 10)) {
            к = (NbtCompound)т;
            try {
                this.показал.add(new Показанная(BlockPos.fromLong((long)к.getLong("где")), ПодЗемлёй.Руда.valueOf(к.getString("руда")), к.getLong("когда")));
            }
            catch (IllegalArgumentException illegalArgumentException) {}
        }
        this.окноЖдёт = tag.getBoolean("КиркаОкноЖдёт");
        this.трещалаСказал = tag.getBoolean("КиркаТрещала");
        this.сломаласьВ = tag.contains("КиркаСломалась") ? tag.getLong("КиркаСломалась") : -1L;
        this.просилЗаСпуск = tag.getBoolean("КиркаПросил");
        this.кроватьПослеСна = tag.contains("КиркаКроватьСна") ? BlockPos.fromLong((long)tag.getLong("КиркаКроватьСна")) : null;
        this.тыБылТут = tag.getBoolean("КиркаТыБылТут");
        this.проснулсяВ = tag.contains("КиркаПроснулся") ? tag.getLong("КиркаПроснулся") : -1L;
        this.несётКровать = tag.getBoolean("КиркаНесётКровать");
    }

    static {
        СТЕНД = System.getProperty("fabric-api.gametest") != null;
        ТОЧКИ_ГРАНИ = new double[]{0.0, -0.35, 0.35};
    }

    private record Показанная(BlockPos где, ПодЗемлёй.Руда какая, long когда) {
    }

    public static enum Решение {
        ДОБУДЕТ,
        ЛАВА_ЗА,
        ЛАВА_У,
        МОЛЧА;

    }

    private record ТыСломал(BlockPos где, long когда) {
    }

    static final class Жила {
        final Set<BlockPos> блоки;
        final ПодЗемлёй.Руда какая;
        final BlockState образец;
        int тиков;
        int безТебя;
        int добыто;

        Жила(Set<BlockPos> блоки, ПодЗемлёй.Руда какая, BlockState образец) {
            this.блоки = блоки;
            this.какая = какая;
            this.образец = образец;
        }

        BlockState руда() {
            return this.образец;
        }
    }
}

