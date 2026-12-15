/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.okno;

import io.netty.buffer.Unpooled;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.okno.ОкноБориМир;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Position;
import net.minecraft.world.BlockView;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkNibbleArray;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.PalettedContainer;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.light.ChunkLightingView;

public final class МирВокругБори {
    public static final int ВОКРУГ = 2;
    public static final int ВВЕРХ_ВНИЗ = 1;
    static final int ПРЕДЕЛ = 700000;
    static final long ЗАЛИВАТЬ_РАЗ_В = 20L;
    static final Map<Integer, Видно> ВИДНО = new HashMap<Integer, Видно>();
    static final int ДОЛИТЬ_ДО = 32768;

    // Переиспользуемый буфер очереди BFS. 80 × 48 × 80 = 307 200 int.
    // Раньше new int[307200] выделялось на каждый вызов залить(), а залить()
    // вызывается при каждом сдвиге Бори (20 раз/сек) — это ~24 МБ/сек
    // мусора для young-gen GC. Теперь буфер один на поток (серверный).
    private static final ThreadLocal<int[]> ОЧЕРЕДЬ_БУФЕР =
            ThreadLocal.withInitial(() -> new int[80 * 48 * 80]);

    private МирВокругБори() {
    }

    public static boolean видноБоре(BoryaEntity боря, double x, double y, double z) {
        Видно в = ВИДНО.get(боря.getId());
        return в == null || в.виден(MathHelper.floor((double)x), MathHelper.floor((double)y), MathHelper.floor((double)z), false);
    }

    static boolean открыт(ServerWorld мир, BlockState что, BlockPos где) {
        return что.isAir() || !что.getFluidState().isEmpty() || !что.isOpaqueFullCube((BlockView)мир, где);
    }

    static Видно залить(ServerWorld мир, BoryaEntity боря, int sx, int sy, int sz) {
        int x0 = sx - 2 << 4;
        int y0 = sy - 1 << 4;
        int z0 = sz - 2 << 4;
        Видно в = new Видно(x0, y0, z0, 80, 48);
        ChunkSection[] секции = new ChunkSection[75];
        for (int dx = 0; dx <= 4; ++dx) {
            for (int dz = 0; dz <= 4; ++dz) {
                WorldChunk чанк = мир.getChunkManager().getWorldChunk(sx - 2 + dx, sz - 2 + dz);
                for (int dy = 0; dy <= 2; ++dy) {
                    int y = sy - 1 + dy;
                    if (чанк == null || y < мир.getBottomSectionCoord() || y >= мир.getTopSectionCoord()) continue;
                    секции[(dx * 3 + dy) * 5 + dz] = чанк.getSection(чанк.sectionCoordToIndex(y));
                }
            }
        }
        int нужно = в.шир * в.выс * в.шир;
        int[] очередь = ОЧЕРЕДЬ_БУФЕР.get();
        if (очередь.length < нужно) {
            очередь = new int[нужно];
            ОЧЕРЕДЬ_БУФЕР.set(очередь);
        }
        int голова = 0;
        int хвост = 0;
        BlockPos.Mutable p = new BlockPos.Mutable();
        for (BlockPos с : List.of(боря.getBlockPos(), BlockPos.ofFloored((Position)боря.getEyePos()))) {
            int i = в.где(с.getX(), с.getY(), с.getZ());
            if (i < 0 || в.залито.get(i)) continue;
            в.залито.set(i);
            очередь[хвост++] = i;
        }
        int[][] стороны = new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (голова < хвост) {
            int i = очередь[голова++];
            int dz = i % в.шир;
            int dy = i / в.шир % в.выс;
            int dx = i / (в.шир * в.выс);
            for (int[] ст : стороны) {
                BlockState что;
                ChunkSection секция;
                int j;
                int nx = dx + ст[0];
                int ny = dy + ст[1];
                int nz = dz + ст[2];
                if (nx < 0 || ny < 0 || nz < 0 || nx >= в.шир || ny >= в.выс || nz >= в.шир || в.залито.get(j = (nx * в.выс + ny) * в.шир + nz) || (секция = секции[((nx >> 4) * 3 + (ny >> 4)) * 5 + (nz >> 4)]) == null || !МирВокругБори.открыт(мир, что = секция.getBlockState(nx & 0xF, ny & 0xF, nz & 0xF), (BlockPos)p.set(x0 + nx, y0 + ny, z0 + nz))) continue;
                в.залито.set(j);
                очередь[хвост++] = j;
            }
        }
        return в;
    }

    static boolean долить(ServerWorld мир, Видно в, ChunkSectionPos sp) {
        BlockPos.Mutable p = new BlockPos.Mutable();
        BlockPos.Mutable q = new BlockPos.Mutable();
        ArrayDeque<int[]> очередь = new ArrayDeque<int[]>();
        int долито = 0;
        for (int y = 0; y < 16; ++y) {
            for (int z = 0; z < 16; ++z) {
                for (int x = 0; x < 16; ++x) {
                    BlockState что;
                    int bz;
                    int by;
                    int bx = sp.getMinX() + x;
                    int i = в.где(bx, by = sp.getMinY() + y, bz = sp.getMinZ() + z);
                    if (i < 0 || в.залито.get(i) || !МирВокругБори.уЗалитого(в, bx, by, bz) || (что = МирВокругБори.состояние(мир, q, bx, by, bz)) == null || !МирВокругБори.открыт(мир, что, (BlockPos)p.set(bx, by, bz))) continue;
                    в.залито.set(i);
                    очередь.add(new int[]{bx, by, bz});
                    ++долито;
                }
            }
        }
        int[][] стороны = new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!очередь.isEmpty() && долито < 32768) {
            int[] к = (int[])очередь.poll();
            for (int[] ст : стороны) {
                BlockState что;
                int nx = к[0] + ст[0];
                int ny = к[1] + ст[1];
                int nz = к[2] + ст[2];
                int j = в.где(nx, ny, nz);
                if (j < 0 || в.залито.get(j) || (что = МирВокругБори.состояние(мир, q, nx, ny, nz)) == null || !МирВокругБори.открыт(мир, что, (BlockPos)p.set(nx, ny, nz))) continue;
                в.залито.set(j);
                очередь.add(new int[]{nx, ny, nz});
                ++долито;
            }
        }
        return долито > 0;
    }

    private static boolean уЗалитого(Видно в, int x, int y, int z) {
        return в.залит(x + 1, y, z) || в.залит(x - 1, y, z) || в.залит(x, y + 1, z) || в.залит(x, y - 1, z) || в.залит(x, y, z + 1) || в.залит(x, y, z - 1);
    }

    private static BlockState состояние(ServerWorld мир, BlockPos.Mutable q, int x, int y, int z) {
        if (y < мир.getBottomY() || y >= мир.getTopY()) {
            return null;
        }
        WorldChunk чанк = мир.getChunkManager().getWorldChunk(x >> 4, z >> 4);
        return чанк == null ? null : чанк.getBlockState((BlockPos)q.set(x, y, z));
    }

    static ChunkSection скрыть(ServerWorld мир, ChunkSection было, ChunkSectionPos sp, Видно в) {
        ChunkSection стало = null;
        BlockPos.Mutable p = new BlockPos.Mutable();
        BlockState камень = Blocks.STONE.getDefaultState();
        BlockState сланец = Blocks.DEEPSLATE.getDefaultState();
        for (int y = 0; y < 16; ++y) {
            int by = sp.getMinY() + y;
            BlockState вместо = by < 0 ? сланец : камень;
            for (int z = 0; z < 16; ++z) {
                for (int x = 0; x < 16; ++x) {
                    BlockState что = было.getBlockState(x, y, z);
                    int bx = sp.getMinX() + x;
                    int bz = sp.getMinZ() + z;
                    if (что == вместо || в.виден(bx, by, bz, МирВокругБори.открыт(мир, что, (BlockPos)p.set(bx, by, bz)))) continue;
                    if (стало == null) {
                        стало = new ChunkSection(МирВокругБори.своя((PalettedContainer<BlockState>)было.getBlockStateContainer()), было.getBiomeContainer());
                    }
                    стало.setBlockState(x, y, z, вместо, false);
                }
            }
        }
        if (стало == null) {
            return было;
        }
        стало.calculateCounts();
        return стало;
    }

    // Копия PalettedContainer. Раньше клонировали через сериализацию
    // (writePacket → slice → readPacket) — на каждый затронутый скрытием
    // чанк-секшн. copy() делает то же самое нативно и без буфера.
    private static PalettedContainer<BlockState> своя(PalettedContainer<BlockState> было) {
        return было.copy();
    }

    public static ОкноБориМир что(Послано было, BoryaEntity боря) {
        long[] убрать;
        boolean залил;
        World world = боря.getWorld();
        if (!(world instanceof ServerWorld)) {
            return null;
        }
        ServerWorld мир = (ServerWorld)world;
        if (было.боря != боря.getId() || было.мир != мир.getRegistryKey()) {
            было.куски.clear();
            было.боря = боря.getId();
            было.мир = мир.getRegistryKey();
        }
        int sx = ChunkSectionPos.getSectionCoord((int)боря.getBlockX());
        int sy = ChunkSectionPos.getSectionCoord((int)боря.getBlockY());
        int sz = ChunkSectionPos.getSectionCoord((int)боря.getBlockZ());
        long сейчас = мир.getTime();
        // Раз в 10 с — полная переотправка: если какой-то пакет потерялся
        // (пришёл до открытия экрана), дельта уже не дошлёт эти чанки сама.
        if (сейчас - было.полнаяВ >= 200L || сейчас < было.полнаяВ) {
            было.полнаяВ = сейчас;
            было.куски.clear();
        }
        long стоит = боря.getBlockPos().asLong();
        boolean bl = залил = было.видно == null || было.видноГде != стоит || сейчас - было.видноВ >= 20L || сейчас < было.видноВ;
        if (залил) {
            было.видно = МирВокругБори.залить(мир, боря, sx, sy, sz);
            было.видноГде = стоит;
            было.видноВ = сейчас;
            ++было.видноНомер;
            ВИДНО.put(боря.getId(), было.видно);
        }
        HashMap<Long, ОкноБориМир.Кусок> сырые = new HashMap<Long, ОкноБориМир.Кусок>();
        boolean долил = false;
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                WorldChunk чанк = мир.getChunkManager().getWorldChunk(sx + dx, sz + dz);
                if (чанк == null) continue;
                for (int dy = -1; dy <= 1; ++dy) {
                    int y = sy + dy;
                    if (y < мир.getBottomSectionCoord() || y >= мир.getTopSectionCoord()) continue;
                    long где2 = ChunkSectionPos.asLong((int)(sx + dx), (int)y, (int)(sz + dz));
                    ОкноБориМир.Кусок как = МирВокругБори.снять(мир, где2, чанк.getSection(чанк.sectionCoordToIndex(y)));
                    сырые.put(где2, как);
                    Снимок прежний = было.снимки.get(где2);
                    if (залил || было.видно == null || прежний == null || прежний.сырой() == МирВокругБори.отпечаток(как)) continue;
                    долил |= МирВокругБори.долить(мир, было.видно, ChunkSectionPos.from((long)где2));
                }
            }
        }
        if (долил) {
            ++было.видноНомер;
        }
        HashSet<Long> нужны = new HashSet<Long>();
        ArrayList<ОкноБориМир.Кусок> куски = new ArrayList<ОкноБориМир.Кусок>();
        int размер = 0;
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                WorldChunk чанк = мир.getChunkManager().getWorldChunk(sx + dx, sz + dz);
                if (чанк == null) continue;
                for (int dy = -1; dy <= 1; ++dy) {
                    int y = sy + dy;
                    if (y < мир.getBottomSectionCoord() || y >= мир.getTopSectionCoord()) continue;
                    long где3 = ChunkSectionPos.asLong((int)(sx + dx), (int)y, (int)(sz + dz));
                    нужны.add(где3);
                    ОкноБориМир.Кусок к = МирВокругБори.снятьДляОкна(мир, чанк, где3, было, (ОкноБориМир.Кусок)сырые.get(где3));
                    int отпечаток = МирВокругБори.отпечаток(к);
                    Integer прежний = было.куски.get(где3);
                    if (прежний != null && прежний == отпечаток) continue;
                    int вес = к.блоки().length + к.небо().length + к.свет().length + 16;
                    if (!куски.isEmpty() && размер + вес > 700000) continue;
                    куски.add(к);
                    размер += вес;
                    было.куски.put(где3, отпечаток);
                }
            }
        }
        for (long где4 : убрать = было.куски.keySet().stream().filter(где -> !нужны.contains(где)).mapToLong(Long::longValue).toArray()) {
            было.куски.remove(где4);
            было.снимки.remove(где4);
        }
        return куски.isEmpty() && убрать.length == 0 ? null : new ОкноБориМир(боря.getId(), куски, убрать);
    }

    static ОкноБориМир.Кусок снятьДляОкна(ServerWorld мир, WorldChunk чанк, long где, Послано было) {
        return МирВокругБори.снятьДляОкна(мир, чанк, где, было, null);
    }

    static ОкноБориМир.Кусок снятьДляОкна(ServerWorld мир, WorldChunk чанк, long где, Послано было, ОкноБориМир.Кусок уже) {
        ChunkSection секция = чанк.getSection(чанк.sectionCoordToIndex(ChunkSectionPos.unpackY((long)где)));
        ОкноБориМир.Кусок как = уже != null ? уже : МирВокругБори.снять(мир, где, секция);
        int сырой = МирВокругБори.отпечаток(как);
        Снимок прежний = было.снимки.get(где);
        if (прежний != null && прежний.сырой() == сырой && прежний.заливка() == было.видноНомер) {
            return прежний.кусок();
        }
        ChunkSection скрытый = было.видно == null ? секция : МирВокругБори.скрыть(мир, секция, ChunkSectionPos.from((long)где), было.видно);
        ОкноБориМир.Кусок вОкно = скрытый == секция ? как : МирВокругБори.снять(мир, где, скрытый);
        было.снимки.put(где, new Снимок(сырой, было.видноНомер, вОкно));
        return вОкно;
    }

    public static ОкноБориМир.Кусок снять(ServerWorld мир, WorldChunk чанк, long где) {
        return МирВокругБори.снять(мир, где, чанк.getSection(чанк.sectionCoordToIndex(ChunkSectionPos.unpackY((long)где))));
    }

    static ОкноБориМир.Кусок снять(ServerWorld мир, long где, ChunkSection секция) {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer((int)секция.getPacketSize()));
        секция.toPacket(buf);
        byte[] блоки = new byte[buf.readableBytes()];
        buf.readBytes(блоки);
        ChunkSectionPos sp = ChunkSectionPos.from((long)где);
        return new ОкноБориМир.Кусок(где, блоки, МирВокругБори.свет(мир, LightType.SKY, sp), МирВокругБори.свет(мир, LightType.BLOCK, sp));
    }

    static byte[] свет(ServerWorld мир, LightType слой, ChunkSectionPos sp) {
        byte[] байты;
        ChunkLightingView слушатель = мир.getLightingProvider().get(слой);
        ChunkNibbleArray данные = слушатель.getLightSection(sp);
        if (данные != null) {
            if (данные.isArrayUninitialized()) {
                return new byte[]{(byte)данные.get(0, 0, 0)};
            }
            байты = данные.copy().asByteArray();
        } else {
            if (слой == LightType.BLOCK) {
                return new byte[]{0};
            }
            байты = new byte[2048];
            BlockPos.Mutable p = new BlockPos.Mutable();
            for (int z = 0; z < 16; ++z) {
                for (int x = 0; x < 16; ++x) {
                    int v = слушатель.getLightLevel((BlockPos)p.set(sp.getMinX() + x, sp.getMinY(), sp.getMinZ() + z));
                    for (int y = 0; y < 16; ++y) {
                        МирВокругБори.положить(байты, x, y, z, v);
                    }
                }
            }
        }
        byte первый = байты[0];
        if ((первый & 0xF) == (первый >> 4 & 0xF)) {
            for (byte b : байты) {
                if (b == первый) continue;
                return байты;
            }
            return new byte[]{(byte)(первый & 0xF)};
        }
        return байты;
    }

    static void положить(byte[] байты, int x, int y, int z, int v) {
        int i = y << 8 | z << 4 | x;
        int сдвиг = (i & 1) << 2;
        байты[i >> 1] = (byte)(байты[i >> 1] & ~(15 << сдвиг) | (v & 0xF) << сдвиг);
    }

    static int отпечаток(ОкноБориМир.Кусок к) {
        return (Arrays.hashCode(к.блоки()) * 31 + Arrays.hashCode(к.небо())) * 31 + Arrays.hashCode(к.свет());
    }

    static final class Видно {
        final int x0;
        final int y0;
        final int z0;
        final int шир;
        final int выс;
        final BitSet залито;

        Видно(int x0, int y0, int z0, int шир, int выс) {
            this.x0 = x0;
            this.y0 = y0;
            this.z0 = z0;
            this.шир = шир;
            this.выс = выс;
            this.залито = new BitSet(шир * выс * шир);
        }

        int где(int x, int y, int z) {
            int dx = x - this.x0;
            int dy = y - this.y0;
            int dz = z - this.z0;
            return dx < 0 || dy < 0 || dz < 0 || dx >= this.шир || dy >= this.выс || dz >= this.шир ? -1 : (dx * this.выс + dy) * this.шир + dz;
        }

        boolean залит(int x, int y, int z) {
            int i = this.где(x, y, z);
            return i >= 0 && this.залито.get(i);
        }

        boolean виден(int x, int y, int z, boolean открыт) {
            if (this.залит(x, y, z)) {
                return true;
            }
            return !открыт && (this.залит(x + 1, y, z) || this.залит(x - 1, y, z) || this.залит(x, y + 1, z) || this.залит(x, y - 1, z) || this.залит(x, y, z + 1) || this.залит(x, y, z - 1));
        }
    }

    public static final class Послано {
        int боря = -1;
        RegistryKey<World> мир;
        long полнаяВ;
        final Map<Long, Integer> куски = new HashMap<Long, Integer>();
        Видно видно;
        long видноГде = Long.MIN_VALUE;
        long видноВ = Long.MIN_VALUE;
        int видноНомер;
        final Map<Long, Снимок> снимки = new HashMap<Long, Снимок>();
    }

    record Снимок(int сырой, int заливка, ОкноБориМир.Кусок кусок) {
    }
}