package net.donila.friend.compat;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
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
 * Отключение: "compatMods": false в config/mcfriend.json.
 */
public final class Compat {
    private static final List<String> МОДЫ = List.of("tacz", "create", "sophisticatedbackpacks", "aeronautics", "valkyrienskies");
    private static final Map<String, Boolean> ЕСТЬ = new HashMap<>();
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
