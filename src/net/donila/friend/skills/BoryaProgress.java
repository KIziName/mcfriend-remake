/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.skills;

import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.WorldSkills;
import net.minecraft.server.world.ServerWorld;

public final class BoryaProgress {
    static final long ШАГ = 6000L;
    private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
    private static final String[] ЗА_ОЧКО = new String[]{"и1", "и2", "и3", "и4", "и5", "бой", "шахта", "добыча", BoryaSkills.ФОНАРИК, BoryaSkills.ГРЯДКА, BoryaSkills.ЗВЕРИ, BoryaSkills.УДАЧА, BoryaSkills.СИЛА, BoryaSkills.БЫСТРО, BoryaSkills.ДОЛГОЖИТЕЛЬ, BoryaSkills.РЫБАЛКА, BoryaSkills.ДОЗОР, BoryaSkills.ЗАЩИТА, BoryaSkills.ПОДАРКИ, BoryaSkills.УЛОВ};

    private BoryaProgress() {
    }

    static long нужно(int очков) {
        return 6000L * (long)очков * (long)(очков + 1) / 2L;
    }

    public static void боряЕсть(ServerWorld мир) {
        WorldSkills п = WorldSkills.get();
        if (СТЕНД || п.прожито >= 0L) {
            return;
        }
        п.прожито = 0L;
        п.часыБыли = мир.getTimeOfDay();
        п.изменено();
    }

    static void тик(ServerWorld мир) {
        long часы = мир.getTimeOfDay();
        for (WorldSkills п : WorldSkills.все()) {
            if (п.прожито < 0L) {
                continue;
            }
            long прошло = часы - п.часыБыли;
            п.часыБыли = часы;
            // Сон перескакивает ночь одним скачком (~11000 тиков). Это не
            // прожитое время Бори: раньше каждая ночь надувала прогресс на
            // пару очков. Большие скачки просто переставляют отметку.
            if (прошло > 1000L) {
                continue;
            }
            if (прошло > 0L) {
                п.прожито += прошло;
                п.изменено();
            }
        }
    }

    public static void часыСдвинули(ServerWorld мир) {
        WorldSkills п = WorldSkills.get();
        if (п.прожито >= 0L) {
            п.часыБыли = мир.getTimeOfDay();
            п.изменено();
        }
    }

    public static int заработано() {
        long прожито = WorldSkills.get().прожито;
        if (прожито < BoryaProgress.нужно(1)) {
            return 0;
        }
        // нужно(n) = 3000·n·(n+1), значит n = floor((√(1 + прожито/750) − 1) / 2).
        int очков = (int)Math.floor((Math.sqrt(1.0 + (double)прожито / 750.0) - 1.0) / 2.0);
        // Подчистка погрешности double у границы — 1–2 итерации вместо цикла до n.
        while (BoryaProgress.нужно(очков + 1) <= прожито) {
            ++очков;
        }
        while (очков > 0 && BoryaProgress.нужно(очков) > прожито) {
            --очков;
        }
        return очков;
    }

    public static float доля() {
        long прожито = WorldSkills.get().прожито;
        if (прожито <= 0L) {
            return 0.0f;
        }
        long было = BoryaProgress.нужно(BoryaProgress.заработано());
        return (float)(прожито - было) / (float)(BoryaProgress.нужно(BoryaProgress.заработано() + 1) - было);
    }

    public static int очки() {
        return Math.max(0, BoryaProgress.заработано() - WorldSkills.get().очкиБориВзято);
    }

    public static boolean естьЧтоВзять() {
        for (String id : ЗА_ОЧКО) {
            if (!BoryaProgress.доступен(id)) continue;
            return true;
        }
        return false;
    }

    public static boolean естьНаЧтоПотратить() {
        return BoryaProgress.очки() > 0 && BoryaProgress.естьЧтоВзять();
    }

    public static boolean доступен(String id) {
        if (OpenSkills.открыт("borya", id)) {
            return false;
        }
        if (id.length() == 2 && id.charAt(0) == 'и' && Character.isDigit(id.charAt(1))) {
            int ст = id.charAt(1) - 48;
            return ст == 1 || OpenSkills.открыт("borya", "и" + (ст - 1));
        }
        return true;
    }

    public static boolean взять(String id) {
        return BoryaProgress.взять("borya", id);
    }

    public static synchronized boolean взять(String ветка, String id) {
        if (BoryaProgress.очки() <= 0 || !BoryaProgress.доступен(ветка, id)) {
            return false;
        }
        WorldSkills п = WorldSkills.get();
        ++п.очкиБориВзято;
        OpenSkills.открыть(ветка, id);
        п.изменено();
        WorldSkills.наСервер("borya.take", ветка, id);
        return true;
    }

    public static boolean доступен(String ветка, String id) {
        if (!"borya".equals(ветка)) {
            // Раньше чужая ветка пропускалась как «ещё не открыт», и очки
            // Бори тратились на узлы чужих деревьев в обход их кошельков.
            return false;
        }
        return BoryaProgress.доступен(id);
    }

    public static synchronized int новоеОчко() {
        WorldSkills п = WorldSkills.get();
        int заработано = BoryaProgress.заработано();
        if (заработано <= п.очкиБориПоказано) {
            return 0;
        }
        п.очкиБориПоказано = заработано;
        п.изменено();
        return заработано;
    }
}

