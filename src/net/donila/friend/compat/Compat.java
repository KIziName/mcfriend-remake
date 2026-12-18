package net.donila.friend.compat;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.ChestType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * Совместимость с чужими модами без зависимости от их API (issue #41):
 * моды определяются по загрузчику рефлексией, предметы и блоки — по
 * namespace и имени класса. TaCZ-стволы и картофельная пушка Create
 * держатся как оружие (меч-слот), рюкзак Sophisticated Backpacks и
 * снаряжение Create носятся и не отдаются в лишнее, полёт
 * (Aeronautics/Valkyrien Skies) и Create-механизмы/поезда комментируются.
 * Create дополнительно: блоки Create не ломаются и не затираются при
 * стройке/разборе, опасные механизмы обходятся в поиске пути, а
 * item_vault используется как сундук через рефлексию.
 * SmartNpc: NPC считаются нейтральными соседями (не монстры), их
 * сундуки, дома и кровати не трогаются и не используются.
 * Отключение: "compatMods": false в config/mcfriend.json.
 */
public final class Compat {
    private static final List<String> МОДЫ = List.of("tacz", "create", "smart_npc", "sophisticatedbackpacks", "aeronautics", "valkyrienskies");
    private static final Map<String, Boolean> ЕСТЬ = new ConcurrentHashMap<>();
    private static boolean проверено;

    private static final Map<Block, String> ПУТЬ_БЛОКА = new ConcurrentHashMap<>();
    private static final Set<String> ОПАСНЫЕ_БЛОКИ = Set.of(
        "crushing_wheel", "mechanical_saw", "mechanical_drill", "deployer",
        "mechanical_harvester", "mechanical_plough", "mechanical_roller");
    private static final List<String> ЧАСТИ_МЕХАНИЗМА = List.of(
        "cogwheel", "shaft", "gearbox", "gearshift", "clutch", "bearing", "piston",
        "gantry", "belt", "chain_conveyor", "chain_drive", "press", "mixer", "drill",
        "saw", "plough", "roller", "harvester", "millstone", "fan", "propeller",
        "mechanical", "water_wheel", "flywheel", "steam_engine", "crushing_wheel",
        "turntable", "pump", "crafter", "depot", "funnel", "chute", "basin", "spout",
        "deployer");
    private static final Set<String> ОБОРУДОВАНИЕ_CREATE = Set.of(
        "wrench", "extendo_grip", "wand_of_symmetry", "handheld_worldshaper",
        "clipboard", "schedule", "shopping_list", "crafting_blueprint",
        "schematic", "empty_schematic", "schematic_and_quill",
        "goggles", "copper_backtank", "netherite_backtank",
        "potato_cannon", "copper_diving_helmet", "copper_diving_boots",
        "netherite_diving_helmet", "netherite_diving_boots",
        "linked_controller", "transmitter");
    private static final Set<String> ЦЕННОЕ_CREATE = Set.of(
        "refined_radiance", "shadow_steel", "chromatic_compound");

    public static boolean включён() {
        return Settings.get().compatMods;
    }

    public static boolean установлен(String id) {
        return (boolean)ЕСТЬ.computeIfAbsent(id, Compat::найтиПоId);
    }

    private static boolean найтиПоId(String id) {
        // Настоящий Fabric; в портах стаб без isModLoaded падает в catch.
        try {
            Class<?> ф = Class.forName("net.fabricmc.loader.api.FabricLoader");
            Object инст = ф.getMethod("getInstance").invoke(null);
            return (boolean)инст.getClass().getMethod("isModLoaded", String.class).invoke(инст, id);
        }
        catch (Throwable t) {
        }
        // NeoForge / Forge.
        for (String имя : List.of("net.neoforged.fml.ModList", "net.minecraftforge.fml.ModList")) {
            try {
                Class<?> к = Class.forName(имя);
                Object список = к.getMethod("get").invoke(null);
                return (boolean)список.getClass().getMethod("isLoaded", String.class).invoke(список, id);
            }
            catch (Throwable t) {
            }
        }
        return false;
    }

    public static boolean createУстановлен() {
        return включён() && установлен("create");
    }

    // ---- SmartNpc ----

    private static volatile Class<?> КЛАСС_НПС;
    private static volatile boolean КЛАСС_НПС_ИСКАЛИ;
    private static volatile МетодыНпс МЕТОДЫ_НПС;
    private static volatile boolean МЕТОДЫ_НПС_ИСКАЛИ;
    private static final Map<World, СнимокNpc> СНИМКИ_НПС = new WeakHashMap<>();
    private static final Map<BoryaEntity, Long> ЛОГ_НПС = new WeakHashMap<>();

    public static boolean smartNpcУстановлен() {
        return включён() && установлен("smart_npc");
    }

    private static Class<?> классНпс() {
        if (КЛАСС_НПС_ИСКАЛИ) {
            return КЛАСС_НПС;
        }
        synchronized (Compat.class) {
            if (КЛАСС_НПС_ИСКАЛИ) {
                return КЛАСС_НПС;
            }
            try {
                КЛАСС_НПС = Class.forName("com.pla.smart_npc.entity.PlayerNpcEntity");
            }
            catch (Throwable t) {
                КЛАСС_НПС = null;
            }
            КЛАСС_НПС_ИСКАЛИ = true;
            return КЛАСС_НПС;
        }
    }

    private static final class МетодыНпс {
        final Method ящик;
        final Method дом;
        final Method начало;
        final Method ширина;
        final Method глубина;

        МетодыНпс(Method ящик, Method дом, Method начало, Method ширина, Method глубина) {
            this.ящик = ящик;
            this.дом = дом;
            this.начало = начало;
            this.ширина = ширина;
            this.глубина = глубина;
        }
    }

    private static МетодыНпс методыНпс() {
        if (МЕТОДЫ_НПС_ИСКАЛИ) {
            return МЕТОДЫ_НПС;
        }
        synchronized (Compat.class) {
            if (МЕТОДЫ_НПС_ИСКАЛИ) {
                return МЕТОДЫ_НПС;
            }
            Class<?> к = классНпс();
            if (к == null) {
                МЕТОДЫ_НПС_ИСКАЛИ = true;
                return null;
            }
            Method ящик = null;
            Method дом = null;
            Method начало = null;
            Method ширина = null;
            Method глубина = null;
            try {
                ящик = к.getMethod("getOwnedChestPos");
            }
            catch (Throwable t) {
            }
            try {
                ClassLoader з = к.getClassLoader();
                Class<?> у = Class.forName("com.pla.smart_npc.util.PlayerNpcHomeUtil", false, з);
                дом = у.getMethod("getHome", к);
                Class<?> а = Class.forName("com.pla.smart_npc.util.PlayerNpcHomeUtil$HomeArea", false, з);
                начало = а.getMethod("origin");
                ширина = а.getMethod("width");
                глубина = а.getMethod("depth");
            }
            catch (Throwable t) {
                дом = null;
                начало = null;
                ширина = null;
                глубина = null;
            }
            МЕТОДЫ_НПС = new МетодыНпс(ящик, дом, начало, ширина, глубина);
            МЕТОДЫ_НПС_ИСКАЛИ = true;
            return МЕТОДЫ_НПС;
        }
    }

    private record ДомНпс(int x1, int y1, int z1, int x2, int y2, int z2) {
        boolean внутри(BlockPos p) {
            return p.getX() >= this.x1 && p.getX() <= this.x2
                && p.getY() >= this.y1 && p.getY() <= this.y2
                && p.getZ() >= this.z1 && p.getZ() <= this.z2;
        }
    }

    private static final class СнимокNpc {
        long время = Long.MIN_VALUE;
        final Set<Long> сундуки = new HashSet<>();
        final Set<Long> кровати = new HashSet<>();
        final List<ДомНпс> дома = new ArrayList<>();
    }

    /** Живой NPC SmartNpc (PlayerNpcEntity), а не монстр и не игрок. */
    public static boolean этоУмныйНпс(Entity e) {
        if (e == null || !smartNpcУстановлен()) {
            return false;
        }
        Class<?> к = классНпс();
        if (к != null && к.isInstance(e)) {
            return true;
        }
        try {
            if (e.getType() != null) {
                Identifier ид = Registries.ENTITY_TYPE.getId(e.getType());
                if (ид != null && "smart_npc".equals(ид.getNamespace())) {
                    return true;
                }
            }
        }
        catch (Throwable t) {
        }
        return e.getClass().getName().startsWith("com.pla.smart_npc.");
    }

    private static void добавитьКровать(ServerWorld мир, СнимокNpc с, BlockPos где) {
        BlockPos p = где.toImmutable();
        с.кровати.add(p.asLong());
        for (Direction d : Direction.Type.HORIZONTAL) {
            BlockPos n = p.offset(d);
            if (мир.getBlockState(n).getBlock() instanceof BedBlock) {
                с.кровати.add(n.asLong());
            }
        }
    }

    private static void добавитьЯщик(ServerWorld мир, СнимокNpc с, BlockPos где) {
        BlockPos p = где.toImmutable();
        с.сундуки.add(p.asLong());
        BlockState st = мир.getBlockState(p);
        if (!(st.getBlock() instanceof ChestBlock)) {
            return;
        }
        ChestType тип = st.get(Properties.CHEST_TYPE);
        if (тип == ChestType.SINGLE) {
            return;
        }
        Direction лицом = ChestBlock.getFacing(st);
        if (лицом == null) {
            return;
        }
        for (Direction d : new Direction[]{лицом.rotateYClockwise(), лицом.rotateYCounterclockwise()}) {
            BlockPos n = p.offset(d);
            BlockState sn = мир.getBlockState(n);
            if (sn.getBlock() instanceof ChestBlock && sn.getBlock() == st.getBlock()
                && ChestBlock.getFacing(sn) == лицом
                && sn.get(Properties.CHEST_TYPE) != ChestType.SINGLE
                && sn.get(Properties.CHEST_TYPE) != тип) {
                с.сундуки.add(n.asLong());
            }
        }
    }

    private static СнимокNpc собратьСнимок(ServerWorld мир, long сейчас) {
        СнимокNpc с = new СнимокNpc();
        с.время = сейчас;
        МетодыНпс м = методыНпс();
        for (Entity e : мир.iterateEntities()) {
            if (!этоУмныйНпс(e)) {
                continue;
            }
            if (e instanceof LivingEntity le && le.isSleeping()) {
                BlockPos кровать = le.getSleepingPosition().orElse(null);
                if (кровать != null) {
                    добавитьКровать(мир, с, кровать);
                }
            }
            if (м == null) {
                continue;
            }
            if (м.ящик != null) {
                try {
                    Object в = м.ящик.invoke(e);
                    if (в instanceof BlockPos p) {
                        добавитьЯщик(мир, с, p);
                    }
                }
                catch (Throwable t) {
                }
            }
            if (м.дом != null) {
                try {
                    Object в = м.дом.invoke(null, e);
                    if (в instanceof Optional<?> о && о.isPresent()) {
                        Object обл = о.get();
                        Object нач = м.начало.invoke(обл);
                        Object ш = м.ширина.invoke(обл);
                        Object г = м.глубина.invoke(обл);
                        if (нач instanceof BlockPos origin && ш instanceof Number шw && г instanceof Number гd) {
                            int width = шw.intValue();
                            int depth = гd.intValue();
                            if (width > 0 && depth > 0) {
                                width = Math.min(width, 512);
                                depth = Math.min(depth, 512);
                                int x1 = origin.getX();
                                int z1 = origin.getZ();
                                int y1 = origin.getY();
                                с.дома.add(new ДомНпс(x1, y1, z1, x1 + width - 1, y1 + 6, z1 + depth - 1));
                            }
                        }
                    }
                }
                catch (Throwable t) {
                }
            }
        }
        return с;
    }

    private static СнимокNpc снимок(World мир) {
        if (!(мир instanceof ServerWorld sw)) {
            return null;
        }
        long сейчас = sw.getTime();
        synchronized (СНИМКИ_НПС) {
            СнимокNpc с = СНИМКИ_НПС.get(sw);
            if (с != null && сейчас >= с.время && сейчас - с.время < 20L) {
                return с;
            }
            с = собратьСнимок(sw, сейчас);
            СНИМКИ_НПС.put(sw, с);
            return с;
        }
    }

    /** Сундук, принадлежащий NPC SmartNpc (включая вторую половину двойного). */
    public static boolean smartNpcЯщик(World мир, BlockPos где) {
        if (где == null || !smartNpcУстановлен()) {
            return false;
        }
        СнимокNpc с = снимок(мир);
        return с != null && с.сундуки.contains(где.asLong());
    }

    /** Территория дома NPC SmartNpc (стены, пол, крыша и внутренности). */
    public static boolean smartNpcДом(World мир, BlockPos где) {
        if (где == null || !smartNpcУстановлен()) {
            return false;
        }
        СнимокNpc с = снимок(мир);
        if (с == null) {
            return false;
        }
        for (ДомНпс д : с.дома) {
            if (д.внутри(где)) {
                return true;
            }
        }
        return false;
    }

    /** Кровать, в которой спит NPC SmartNpc. */
    public static boolean smartNpcКровать(World мир, BlockPos где) {
        if (где == null || !smartNpcУстановлен()) {
            return false;
        }
        СнимокNpc с = снимок(мир);
        return с != null && с.кровати.contains(где.asLong());
    }

    /** Любое охраняемое место SmartNpc: сундук, дом или кровать спящего NPC. */
    public static boolean smartNpcОхраняемыйБлок(World мир, BlockPos где) {
        if (где == null || !smartNpcУстановлен()) {
            return false;
        }
        СнимокNpc с = снимок(мир);
        if (с == null) {
            return false;
        }
        long ключ = где.asLong();
        if (с.сундуки.contains(ключ) || с.кровати.contains(ключ)) {
            return true;
        }
        for (ДомНпс д : с.дома) {
            if (д.внутри(где)) {
                return true;
            }
        }
        return false;
    }

    /** true, если блок охраняется SmartNpc; пишет в лог и говорит реплику. */
    public static boolean smartNpcНельзя(BoryaEntity who, BlockPos где) {
        if (who == null || где == null || !smartNpcОхраняемыйБлок(who.getWorld(), где)) {
            return false;
        }
        World мир = who.getWorld();
        long сейчас = мир.getTime();
        boolean сказать = false;
        synchronized (ЛОГ_НПС) {
            Long было = ЛОГ_НПС.get(who);
            if (было == null || сейчас - было >= 200L) {
                ЛОГ_НПС.put(who, сейчас);
                сказать = true;
            }
        }
        if (сказать && !мир.isClient) {
            boolean ящик = smartNpcЯщик(мир, где);
            String что = ящик ? "сундук" : (smartNpcКровать(мир, где) ? "кровать" : "дом");
            McFriend.LOGGER.info("Боря: SmartNpc — не трогаю {} в {}", что, где.toShortString());
            Remark.сказать(who, ящик ? Lines.МОД_SMART_NPC_СУНДУК : Lines.МОД_SMART_NPC_ДОМ, Compat.class);
        }
        return true;
    }

    private static boolean соседSmartNpcРядом(BoryaEntity who) {
        return !who.getWorld().getOtherEntities(who, who.getBoundingBox().expand(16.0), e -> smartNpcУстановлен() && этоУмныйНпс(e)).isEmpty();
    }

    private static Identifier ид(ItemStack s) {
        return Registries.ITEM.getId(s.getItem());
    }

    private static String путьБлока(Block block) {
        return ПУТЬ_БЛОКА.computeIfAbsent(block, б -> {
            Identifier id = Registries.BLOCK.getId(б);
            return "create".equals(id.getNamespace()) ? id.getPath() : "";
        });
    }

    private static boolean этоCreate(BlockState state) {
        return state != null && !state.isAir() && !путьБлока(state.getBlock()).isEmpty();
    }

    /** TaCZ-ствол: namespace tacz и класс предмета со словом Gun; Create — картофельная пушка. */
    public static boolean этоПушка(ItemStack s) {
        if (s.isEmpty() || !включён()) {
            return false;
        }
        Identifier ид = ид(s);
        if ("tacz".equals(ид.getNamespace())) {
            return s.getItem().getClass().getSimpleName().contains("Gun");
        }
        return "create".equals(ид.getNamespace()) && "potato_cannon".equals(ид.getPath());
    }

    /** Рюкзак Sophisticated Backpacks (содержимое едет в компонентах стека). */
    public static boolean рюкзак(ItemStack s) {
        if (s.isEmpty() || !включён()) {
            return false;
        }
        Identifier ид = ид(s);
        return "sophisticatedbackpacks".equals(ид.getNamespace()) && ид.getPath().contains("backpack");
    }

    /** Инструмент/снаряжение Create, которое нельзя выбрасывать как мусор. */
    public static boolean createОборудование(ItemStack s) {
        if (s.isEmpty() || !createУстановлен()) {
            return false;
        }
        Identifier ид = ид(s);
        return "create".equals(ид.getNamespace()) && ОБОРУДОВАНИЕ_CREATE.contains(ид.getPath());
    }

    /** Редкая вещь Create: Боря даёт ей отдельное имя в подарке. */
    public static String createЦенность(ItemStack s) {
        if (s.isEmpty() || !createУстановлен()) {
            return null;
        }
        Identifier ид = ид(s);
        if (!"create".equals(ид.getNamespace()) || !ЦЕННОЕ_CREATE.contains(ид.getPath())) {
            return null;
        }
        return switch (ид.getPath()) {
            case "refined_radiance" -> "сияние";
            case "shadow_steel" -> "тень";
            default -> "хром";
        };
    }

    /** Предметы, которые Боря не отдаёт в лишнее и не выбрасывает. */
    public static boolean защищено(ItemStack s) {
        return этоПушка(s) || рюкзак(s) || createОборудование(s);
    }

    private static boolean лётныйМод() {
        return установлен("aeronautics") || установлен("valkyrienskies");
    }

    /** Опасный механизм Create (режущий/давящий/бурящий) — обходим в поиске пути. */
    public static boolean createОпасныйБлок(BlockState state) {
        return state != null && !state.isAir() && ОПАСНЫЕ_БЛОКИ.contains(путьБлока(state.getBlock()));
    }

    /** Любой блок Create: Боря не ломает и не затирает чужие механизмы. */
    public static boolean createОхраняемыйБлок(BlockState state) {
        return createУстановлен() && этоCreate(state);
    }

    /** Хранилище Create (item_vault), которое можно использовать как сундук. */
    public static boolean createХранилищеБлок(BlockState state) {
        return createУстановлен() && thisПуть(state).equals("item_vault");
    }

    private static String thisПуть(BlockState state) {
        return state == null || state.isAir() ? "" : путьБлока(state.getBlock());
    }

    /** Транспорт/контрапция Create (поезд, сиденье, движущаяся платформа). */
    public static boolean createТранспорт(Entity e) {
        if (e == null) {
            return false;
        }
        try {
            Identifier ид = Registries.ENTITY_TYPE.getId(e.getType());
            if (ид != null && "create".equals(ид.getNamespace())) {
                return true;
            }
        }
        catch (Throwable t) {
        }
        String имя = e.getClass().getSimpleName();
        return имя.contains("Contraption") || имя.equals("SeatEntity") || имя.contains("Carriage");
    }

    /** Обёртка над NeoForge ItemStackHandler из Create item_vault. */
    public static Inventory createХранилище(BlockEntity entity) {
        if (entity == null || !createУстановлен()) {
            return null;
        }
        try {
            BlockState state = entity.getWorld() == null ? null
                : entity.getWorld().getBlockState(entity.getPos());
            if (!createХранилищеБлок(state)) {
                return null;
            }
            Method взять = entity.getClass().getMethod("getInventoryOfBlock");
            Object склад = взять.invoke(entity);
            if (склад == null) {
                return null;
            }
            return new ХранилищеCreate(entity, склад);
        }
        catch (Throwable t) {
            return null;
        }
    }

    /** Адаптер ItemStackHandler Create к ванильному Inventory без compile-зависимости. */
    private static final class ХранилищеCreate implements Inventory {
        private final BlockEntity сущность;
        private final Object склад;
        private final Method слотов;
        private final Method взять;
        private final Method положить;
        private final Method можно;

        ХранилищеCreate(BlockEntity сущность, Object склад) throws NoSuchMethodException {
            this.сущность = сущность;
            this.склад = склад;
            Class<?> к = склад.getClass();
            this.слотов = к.getMethod("getSlots");
            this.взять = к.getMethod("getStackInSlot", int.class);
            this.положить = к.getMethod("setStackInSlot", int.class, ItemStack.class);
            Method проверка;
            try {
                проверка = к.getMethod("isItemValid", int.class, ItemStack.class);
            }
            catch (NoSuchMethodException нет) {
                проверка = null;
            }
            this.можно = проверка;
        }

        public int size() {
            try {
                Object n = this.слотов.invoke(this.склад);
                return n instanceof Integer ? (Integer)n : 0;
            }
            catch (Throwable t) {
                return 0;
            }
        }

        public boolean isEmpty() {
            for (int i = 0; i < this.size(); ++i) {
                if (!this.getStack(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        public ItemStack getStack(int slot) {
            try {
                Object s = this.взять.invoke(this.склад, slot);
                return s instanceof ItemStack ? (ItemStack)s : ItemStack.EMPTY;
            }
            catch (Throwable t) {
                return ItemStack.EMPTY;
            }
        }

        public ItemStack removeStack(int slot, int amount) {
            ItemStack там = this.getStack(slot);
            if (там.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack взял = там.split(amount);
            this.setStack(slot, там);
            return взял;
        }

        public ItemStack removeStack(int slot) {
            return this.removeStack(slot, Integer.MAX_VALUE);
        }

        public void setStack(int slot, ItemStack stack) {
            try {
                this.положить.invoke(this.склад, slot, stack == null ? ItemStack.EMPTY : stack);
                this.сущность.markDirty();
            }
            catch (Throwable t) {
            }
        }

        public int getMaxCountPerStack() {
            return 64;
        }

        public boolean isValid(int slot, ItemStack stack) {
            if (this.можно == null) {
                return true;
            }
            try {
                Object r = this.можно.invoke(this.склад, slot, stack);
                return !(r instanceof Boolean) || (Boolean)r;
            }
            catch (Throwable t) {
                return true;
            }
        }

        public void markDirty() {
            try {
                this.сущность.markDirty();
            }
            catch (Throwable t) {
            }
        }

        public boolean canPlayerUse(PlayerEntity player) {
            return true;
        }

        public void clear() {
            for (int i = 0; i < this.size(); ++i) {
                this.setStack(i, ItemStack.EMPTY);
            }
        }
    }

    private static boolean механизм(String путь) {
        for (String часть : ЧАСТИ_МЕХАНИЗМА) {
            if (путь.contains(часть)) {
                return true;
            }
        }
        return false;
    }

    private void создатьРядом(BoryaEntity who) {
        World мир = who.getWorld();
        BlockPos ноги = who.getBlockPos();
        // Лента под ногами — отдельная реплика: Боря чувствует, что его везут.
        String под = путьБлока(мир.getBlockState(ноги.down()).getBlock());
        String в = путьБлока(мир.getBlockState(ноги).getBlock());
        if ("belt".equals(под) || "belt".equals(в) || "chain_conveyor".equals(под) || "chain_conveyor".equals(в)) {
            Remark.сказать(who, Lines.МОД_CREATE_БЕЛЬТ, this);
            return;
        }
        boolean опасность = false;
        boolean механизм = false;
        for (int dx = -2; dx <= 2 && !опасность; ++dx) {
            for (int dz = -2; dz <= 2 && !опасность; ++dz) {
                for (int dy = -1; dy <= 2; ++dy) {
                    String путь = путьБлока(мир.getBlockState(ноги.add(dx, dy, dz)).getBlock());
                    if (путь.isEmpty()) {
                        continue;
                    }
                    if (ОПАСНЫЕ_БЛОКИ.contains(путь)) {
                        опасность = true;
                        break;
                    }
                    if (механизм(путь)) {
                        механизм = true;
                    }
                }
            }
        }
        if (опасность) {
            Remark.сказать(who, Lines.МОД_CREATE_ОПАСНО, this);
        } else if (механизм) {
            Remark.сказать(who, Lines.МОД_CREATE_МЕХАНИЗМ, this);
        }
    }

    /** Один раз пишет в лог, какие чужие моды найдены и включена ли совместимость. */
    public static synchronized void проверить() {
        if (проверено) {
            return;
        }
        проверено = true;
        StringBuilder список = new StringBuilder();
        for (String id : МОДЫ) {
            if (установлен(id)) {
                список.append(id).append(' ');
            }
        }
        McFriend.LOGGER.info("Боря: совместимость — включена {}, чужие моды: {}", включён() ? "да" : "нет", список.length() == 0 ? "нет" : список.toString().trim());
    }

    public void tick(BoryaEntity who) {
        Compat.проверить();
        if (!включён() || who.age % 20 != 0 || who.isSleeping() || who.вОбмороке()) {
            return;
        }
        if (этоПушка(who.getMainHandStack())) {
            Remark.сказать(who, Lines.МОД_ОРУЖИЕ, this);
            return;
        }
        if (лётныйМод() && (who.hasVehicle() || who.isFallFlying())) {
            Remark.сказать(who, Lines.МОД_ЛЕТИТ, this);
            return;
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            if (рюкзак(who.bag().getStack(i))) {
                Remark.сказать(who, Lines.МОД_РЮКЗАК, this);
                return;
            }
        }
        if (smartNpcУстановлен() && who.age % 100 == 0 && соседSmartNpcРядом(who)) {
            Remark.сказать(who, Lines.МОД_SMART_NPC_СОСЕД, Compat.class);
        }
        if (createУстановлен()) {
            PlayerEntity хозяин = who.свойРядом(64.0);
            if (хозяин != null && хозяин.getVehicle() != null && createТранспорт(хозяин.getVehicle())) {
                Remark.сказать(who, Lines.МОД_CREATE_ПОЕЗД, this);
                return;
            }
            if (createОборудование(who.getMainHandStack()) || createОборудование(who.getOffHandStack())) {
                Remark.сказать(who, Lines.МОД_CREATE_ПОДАРОК, this);
                return;
            }
            for (int i = 0; i < who.bag().size(); ++i) {
                if (createОборудование(who.bag().getStack(i))) {
                    Remark.сказать(who, Lines.МОД_CREATE_ПОДАРОК, this);
                    return;
                }
            }
            for (int i = 0; i < who.bag().size(); ++i) {
                ItemStack s = who.bag().getStack(i);
                if (!s.isEmpty() && "create".equals(ид(s).getNamespace())) {
                    Remark.сказать(who, Lines.МОД_ВЕЩЬ, this);
                    return;
                }
            }
            if (who.age % 40 == 0) {
                this.создатьРядом(who);
            }
        }
    }
}
