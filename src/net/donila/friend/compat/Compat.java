package net.donila.friend.compat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/**
 * Совместимость с чужими модами без зависимости от их API (issue #41):
 * моды определяются по загрузчику рефлексией, предметы распознаются по
 * namespace и имени класса. TaCZ-стволы Боря держит как оружие (меч-слот),
 * рюкзак Sophisticated Backpacks носит и не отдаёт в лишнее, на Create и
 * полёт (Aeronautics/Valkyrien Skies) реагирует фразами. Стрельбы нет:
 * ствол в руке — только «держит», боевая ветка отдельная.
 * Отключение: "compatMods": false в config/mcfriend.json.
 */
public final class Compat {
    private static final List<String> МОДЫ = List.of("tacz", "create", "sophisticatedbackpacks", "aeronautics", "valkyrienskies");
    private static final Map<String, Boolean> ЕСТЬ = new HashMap<>();
    private static boolean проверено;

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

    private static Identifier ид(ItemStack s) {
        return Registries.ITEM.getId(s.getItem());
    }

    /** TaCZ-ствол: namespace tacz и класс предмета со словом Gun. */
    public static boolean этоПушка(ItemStack s) {
        if (s.isEmpty() || !включён()) {
            return false;
        }
        return "tacz".equals(ид(s).getNamespace()) && s.getItem().getClass().getSimpleName().contains("Gun");
    }

    /** Рюкзак Sophisticated Backpacks (содержимое едет в компонентах стека). */
    public static boolean рюкзак(ItemStack s) {
        if (s.isEmpty() || !включён()) {
            return false;
        }
        Identifier ид = ид(s);
        return "sophisticatedbackpacks".equals(ид.getNamespace()) && ид.getPath().contains("backpack");
    }

    /** Предметы, которые Боря не отдаёт в лишнее и не выбрасывает. */
    public static boolean защищено(ItemStack s) {
        return этоПушка(s) || рюкзак(s);
    }

    private static boolean вещьCreate(ItemStack s) {
        return !s.isEmpty() && "create".equals(ид(s).getNamespace());
    }

    private static boolean лётныйМод() {
        return установлен("aeronautics") || установлен("valkyrienskies");
    }

    public void tick(BoryaEntity who) {
        if (!проверено) {
            проверено = true;
            StringBuilder список = new StringBuilder();
            for (String id : МОДЫ) {
                if (установлен(id)) {
                    список.append(id).append(' ');
                }
            }
            McFriend.LOGGER.info("Боря: совместимость — включена {}, чужие моды: {}", включён() ? "да" : "нет", список.length() == 0 ? "нет" : список.toString().trim());
        }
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
        if (установлен("create")) {
            for (int i = 0; i < who.bag().size(); ++i) {
                if (вещьCreate(who.bag().getStack(i))) {
                    Remark.сказать(who, Lines.МОД_ВЕЩЬ, this);
                    return;
                }
            }
        }
    }
}
