/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.talk;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.donila.friend.McFriend;

/**
 * Язык интерфейса и реплик.
 *
 * <p>Игра сама присылает выбранный язык клиента. Если это английский,
 * {@link #т(String)} подставляет перевод из {@code lang/ui_en.json}, а
 * {@link Lines} читает реплики из папки {@code lines_en}. Русский остаётся
 * языком по умолчанию: незнакомые строки возвращаются как есть.
 */
public final class Язык {
    private static final Gson GSON = new Gson();
    private static volatile String код = "ru_ru";
    private static volatile Map<String, String> словарь;

    private Язык() {
    }

    public static synchronized void установить(String язык) {
        if (язык == null || язык.isBlank()) {
            return;
        }
        String новый = язык.trim().toLowerCase(Locale.ROOT);
        if (!новый.equals(код)) {
            код = новый;
            McFriend.LOGGER.info("Боря: язык интерфейса — {}", новый);
        }
    }

    public static String код() {
        return код;
    }

    public static boolean английский() {
        return код.startsWith("en");
    }

    /** Перевод строки интерфейса. Неизвестные строки не трогаем. */
    public static String т(String русский) {
        if (русский == null || русский.isEmpty() || !английский()) {
            return русский;
        }
        Map<String, String> карта = словарь();
        String перевод = карта.get(русский);
        return перевод == null || перевод.isEmpty() ? русский : перевод;
    }

    private static Map<String, String> словарь() {
        Map<String, String> готовый = словарь;
        if (готовый != null) {
            return готовый;
        }
        synchronized (Язык.class) {
            готовый = словарь;
            if (готовый != null) {
                return готовый;
            }
            HashMap<String, String> новый = new HashMap<>();
            try (InputStream in = Язык.class.getResourceAsStream("/assets/mcfriend/lang/ui_en.json")) {
                if (in == null) {
                    McFriend.LOGGER.warn("Боря: ui_en.json не найден — остаются русские подписи");
                    словарь = Collections.emptyMap();
                    return словарь;
                }
                Map<String, String> прочитанный = GSON.fromJson(
                    new InputStreamReader(in, StandardCharsets.UTF_8),
                    new TypeToken<Map<String, String>>() {}.getType());
                if (прочитанный != null) {
                    новый.putAll(прочитанный);
                }
            } catch (Exception беда) {
                McFriend.LOGGER.warn("Боря: ui_en.json не прочитался — {}", беда.toString());
                словарь = Collections.emptyMap();
                return словарь;
            }
            словарь = Collections.unmodifiableMap(новый);
            return словарь;
        }
    }
}
