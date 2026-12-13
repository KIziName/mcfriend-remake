/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.HashSet;
import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.debug.Проверка;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.СвояШахта;
import net.minecraft.block.BlockState;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

final class ЗаписьСцены {
    private static int поколение;
    private static final int ВБОК_X = 18;
    private static final int ВБОК_Z = 14;
    private static final int ВНИЗ = 6;
    private static final int ВВЕРХ = 32;
    private static int сцен;
    private static Writer файл;
    private static BlockPos угол;
    private static int dx;
    private static int dy;
    private static int dz;
    private static char[] было;
    private static int запретовБыло;
    private static long начало;

    private ЗаписьСцены() {
    }

    static void начать(ServerWorld мир, BoryaEntity б) {
        String путь = System.getenv("SAM_ZAPIS");
        if (путь == null || путь.isBlank()) {
            return;
        }
        ЗаписьСцены.закрыть();
        ++сцен;
        try {
            Path куда = Path.of(путь.trim() + "-" + сцен + ".jsonl", new String[0]);
            if (куда.getParent() != null) {
                Files.createDirectories(куда.getParent(), new FileAttribute[0]);
            }
            файл = Files.newBufferedWriter(куда, StandardCharsets.UTF_8, new OpenOption[0]);
        }
        catch (IOException e) {
            McFriend.LOGGER.warn("ПРОВЕРКА | запись сцены: файл {} не открыть: {}", путь, e.toString());
            файл = null;
            return;
        }
        BlockPos я = б.getBlockPos();
        угол = new BlockPos(я.getX() - 18, я.getY() - 6, я.getZ() - 14);
        dx = 37;
        dy = 39;
        dz = 29;
        было = new char[dx * dy * dz];
        запретовБыло = -1;
        начало = мир.getTime();
        ЗаписьСцены.строка(String.format(Locale.ROOT, "{\"вид\":\"шапка\",\"угол\":[%d,%d,%d],\"размер\":[%d,%d,%d],\"z\":%d}", угол.getX(), угол.getY(), угол.getZ(), dx, dy, dz, я.getZ()));
        ЗаписьСцены.блоки(мир, б, true);
        McFriend.LOGGER.info("ПРОВЕРКА | запись сцены {} начата: коробка от {} размером {}×{}×{}", new Object[]{сцен, угол.toShortString(), dx, dy, dz});
        int моё = ++поколение;
        Проверка.ждать(кто -> {
            if (поколение != моё) return true;
            ЗаписьСцены.тик(мир, кто);
            return false;
        }, кто -> {});
    }

    private static void тик(ServerWorld мир, BoryaEntity б) {
        if (файл == null) {
            return;
        }
        long t = мир.getTime() - начало;
        if (t % 2L != 0L) {
            return;
        }
        if (t % 4L == 0L) {
            ЗаписьСцены.блоки(мир, б, false);
            ЗаписьСцены.запреты(б, t);
        }
        StringBuilder с = new StringBuilder(160);
        с.append(String.format(Locale.ROOT, "{\"вид\":\"кадр\",\"t\":%d,\"б\":[%.2f,%.2f,%.2f],\"hp\":%.0f,\"дело\":\"%s\",\"злые\":[", t, б.getX(), б.getY(), б.getZ(), Float.valueOf(б.getHealth()), б.tasks().now().replace("\\", "/").replace("\"", "'")));
        boolean первый = true;
        for (MobEntity м : мир.getEntitiesByClass(MobEntity.class, б.getBoundingBox().expand(48.0), кто -> кто instanceof Monster && кто.isAlive())) {
            с.append(первый ? "" : ",").append(String.format(Locale.ROOT, "[%.2f,%.2f,%.2f,\"%s\"]", м.getX(), м.getY(), м.getZ(), Registries.ENTITY_TYPE.getId(м.getType()).getPath()));
            первый = false;
        }
        ЗаписьСцены.строка(с.append("]}").toString());
    }

    private static void блоки(ServerWorld мир, BoryaEntity б, boolean все) {
        HashSet<BlockPos> стены = new HashSet<BlockPos>(б.свояШахта().стены());
        StringBuilder с = new StringBuilder();
        BlockPos.Mutable к = new BlockPos.Mutable();
        int i = 0;
        for (int z = 0; z < dz; ++z) {
            for (int y = 0; y < dy; ++y) {
                int x = 0;
                while (x < dx) {
                    char знак;
                    к.set(угол.getX() + x, угол.getY() + y, угол.getZ() + z);
                    BlockState блок = мир.getBlockState((BlockPos)к);
                    знак = стены.contains(к) && !блок.isAir() ? 'W' : (!блок.getFluidState().isEmpty() ? '~' : (блок.getCollisionShape((BlockView)мир, (BlockPos)к).isEmpty() ? '.' : '#'));
                    if (все) {
                        ЗаписьСцены.было[i] = знак;
                    } else if (было[i] != знак) {
                        ЗаписьСцены.было[i] = знак;
                        с.append(с.length() == 0 ? "" : ",").append("[").append(i).append(",\"").append(знак).append("\"]");
                    }
                    ++x;
                    ++i;
                }
            }
        }
        if (все) {
            ЗаписьСцены.строка("{\"вид\":\"блоки\",\"t\":0,\"все\":\"" + new String(было) + "\"}");
        } else if (с.length() > 0) {
            ЗаписьСцены.строка("{\"вид\":\"блоки\",\"t\":" + (мир.getTime() - начало) + ",\"смена\":[" + String.valueOf(с) + "]}");
        }
    }

    private static void запреты(BoryaEntity б, long t) {
        СвояШахта ш = б.свояШахта();
        int сейчас = ш.неКопать().size();
        if (сейчас == запретовБыло) {
            return;
        }
        запретовБыло = сейчас;
        StringBuilder с = new StringBuilder();
        for (BlockPos к : ш.неКопать()) {
            int x = к.getX() - угол.getX();
            int y = к.getY() - угол.getY();
            int z = к.getZ() - угол.getZ();
            if (x < 0 || x >= dx || y < 0 || y >= dy || z < 0 || z >= dz) continue;
            с.append(с.length() == 0 ? "" : ",").append(z * dx * dy + y * dx + x);
        }
        ЗаписьСцены.строка("{\"вид\":\"запреты\",\"t\":" + t + ",\"всего\":" + сейчас + ",\"клетки\":[" + String.valueOf(с) + "]}");
    }

    private static void строка(String что) {
        try {
            файл.write(что);
            файл.write(10);
            файл.flush();
        }
        catch (IOException e) {
            McFriend.LOGGER.warn("ПРОВЕРКА | запись сцены: не пишется: {}", e.toString());
            ЗаписьСцены.закрыть();
        }
    }

    private static void закрыть() {
        ++поколение;
        if (файл != null) {
            try {
                файл.close();
            }
            catch (IOException iOException) {
                // empty catch block
            }
            файл = null;
        }
    }

    static {
        запретовБыло = -1;
    }
}

