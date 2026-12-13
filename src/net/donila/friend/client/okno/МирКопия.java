/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.okno;

import io.netty.buffer.Unpooled;
import java.util.Iterator;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongCollection;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.donila.friend.client.okno.ОкноБориScreen;
import net.donila.friend.okno.ОкноБориМир;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.fluid.FluidState;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockRenderView;
import net.minecraft.world.LightType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.ColorResolver;
import net.minecraft.world.chunk.ChunkNibbleArray;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.light.LightingProvider;

@Environment(value=EnvType.CLIENT)
public final class МирКопия
implements BlockRenderView {
    public static final МирКопия ОН = new МирКопия();
    private final Long2ObjectOpenHashMap<Кусок> куски = new Long2ObjectOpenHashMap();
    final LongOpenHashSet грязные = new LongOpenHashSet();
    final LongArrayList убранные = new LongArrayList();
    private final Long2IntOpenHashMap верхи = new Long2IntOpenHashMap();
    private int боря = -1;
    private long последнийГде = Long.MIN_VALUE;
    private Кусок последний;

    private МирКопия() {
    }

    private static ОкноБориМир отложенный;

    static void принять(ОкноБориМир м) {
        MinecraftClient игра = MinecraftClient.getInstance();
        if (игра.world == null) {
            return;
        }
        if (!(игра.currentScreen instanceof ОкноБориScreen)) {
            // Пакет пришёл раньше экрана: сервер уже записал чанки как
            // отправленные и повторно не шлёт — без буфера окно пустое.
            отложенный = м;
            return;
        }
        ОН.взять(м, (Registry<Biome>)игра.world.getRegistryManager().get(RegistryKeys.BIOME));
    }

    static void применитьОтложенный() {
        ОкноБориМир м = отложенный;
        отложенный = null;
        MinecraftClient игра = MinecraftClient.getInstance();
        if (м == null || игра.world == null) {
            return;
        }
        ОН.взять(м, (Registry<Biome>)игра.world.getRegistryManager().get(RegistryKeys.BIOME));
    }

    void взять(ОкноБориМир м, Registry<Biome> места) {
        if (м.боря() != this.боря) {
            this.очистить();
            this.боря = м.боря();
        }
        for (long где : м.убрать()) {
            if (this.куски.remove(где) == null) continue;
            this.убранные.add(где);
            this.грязные.remove(где);
            this.соседи(где);
        }
        Iterator<ОкноБориМир.Кусок> iterator = м.куски().iterator();
        while (iterator.hasNext()) {
            ОкноБориМир.Кусок к = iterator.next();
            ChunkSection секция = new ChunkSection(места);
            try {
                секция.readDataPacket(new PacketByteBuf(Unpooled.wrappedBuffer((byte[])к.блоки())));
            }
            catch (RuntimeException e) {
                continue;
            }
            this.куски.put(к.где(), new Кусок(секция, МирКопия.слой(к.небо()), МирКопия.слой(к.свет())));
            this.грязные.add(к.где());
            this.соседи(к.где());
        }
        this.последнийГде = Long.MIN_VALUE;
        this.последний = null;
        this.верхи.clear();
    }

    private void соседи(long где) {
        for (Direction d : Direction.values()) {
            long сосед = ChunkSectionPos.offset((long)где, (Direction)d);
            if (!this.куски.containsKey(сосед)) continue;
            this.грязные.add(сосед);
        }
    }

    private static ChunkNibbleArray слой(byte[] б) {
        return б.length == 2048 ? new ChunkNibbleArray(б) : new ChunkNibbleArray(б.length > 0 ? б[0] & 0xF : 0);
    }

    void очистить() {
        this.убранные.addAll((LongCollection)this.куски.keySet());
        this.куски.clear();
        this.грязные.clear();
        this.боря = -1;
        this.верхи.clear();
        this.последнийГде = Long.MIN_VALUE;
        this.последний = null;
    }

    boolean есть(long где) {
        return this.куски.containsKey(где);
    }

    ChunkSection секция(long где) {
        Кусок к = (Кусок)this.куски.get(где);
        return к == null ? null : к.блоки;
    }

    private Кусок кусок(int x, int y, int z) {
        long где = ChunkSectionPos.asLong((int)(x >> 4), (int)(y >> 4), (int)(z >> 4));
        if (где != this.последнийГде) {
            this.последний = (Кусок)this.куски.get(где);
            this.последнийГде = где;
        }
        return this.последний;
    }

    int верх(int x, int z) {
        long ключ = (long)x << 32 ^ (long)z & 0xFFFFFFFFL;
        if (this.верхи.containsKey(ключ)) {
            return this.верхи.get(ключ);
        }
        int sx = x >> 4;
        int sz = z >> 4;
        int низ = Integer.MAX_VALUE;
        int верх = Integer.MIN_VALUE;
        LongIterator longIterator = this.куски.keySet().iterator();
        while (longIterator.hasNext()) {
            long где = (Long)longIterator.next();
            if (ChunkSectionPos.unpackX((long)где) != sx || ChunkSectionPos.unpackZ((long)где) != sz) continue;
            низ = Math.min(низ, ChunkSectionPos.unpackY((long)где));
            верх = Math.max(верх, ChunkSectionPos.unpackY((long)где));
        }
        int ответ = низ == Integer.MAX_VALUE ? Integer.MIN_VALUE : низ << 4;
        block1: for (int sy = верх; sy >= низ && низ != Integer.MAX_VALUE; --sy) {
            Кусок к = (Кусок)this.куски.get(ChunkSectionPos.asLong((int)sx, (int)sy, (int)sz));
            if (к == null) continue;
            for (int ly = 15; ly >= 0; --ly) {
                BlockState блок = к.блоки.getBlockState(x & 0xF, ly, z & 0xF);
                if (!блок.blocksMovement() && блок.getFluidState().isEmpty()) continue;
                ответ = (sy << 4) + ly + 1;
                break block1;
            }
        }
        this.верхи.put(ключ, ответ);
        return ответ;
    }

    Biome место(int x, int y, int z) {
        Кусок к = this.кусок(x, y, z);
        return к == null ? null : (Biome)к.блоки.getBiome((x & 0xF) >> 2, (y & 0xF) >> 2, (z & 0xF) >> 2).value();
    }

    public boolean есть(BlockPos p) {
        return this.кусок(p.getX(), p.getY(), p.getZ()) != null;
    }

    public BlockState getBlockState(BlockPos pos) {
        Кусок к = this.кусок(pos.getX(), pos.getY(), pos.getZ());
        return к == null ? Blocks.AIR.getDefaultState() : к.блоки.getBlockState(pos.getX() & 0xF, pos.getY() & 0xF, pos.getZ() & 0xF);
    }

    public FluidState getFluidState(BlockPos pos) {
        return this.getBlockState(pos).getFluidState();
    }

    public BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    public int getHeight() {
        return 4096;
    }

    public int getBottomY() {
        return -2048;
    }

    public float getBrightness(Direction direction, boolean shaded) {
        if (!shaded) {
            return 1.0f;
        }
        return switch (direction) {
            default -> throw new MatchException(null, null);
            case Direction.DOWN -> 0.5f;
            case Direction.UP -> 1.0f;
            case Direction.NORTH, Direction.SOUTH -> 0.8f;
            case Direction.WEST, Direction.EAST -> 0.6f;
        };
    }

    public LightingProvider getLightingProvider() {
        MinecraftClient игра = MinecraftClient.getInstance();
        return игра.world != null ? игра.world.getLightingProvider() : null;
    }

    public int getLightLevel(LightType type, BlockPos pos) {
        Кусок к = this.кусок(pos.getX(), pos.getY(), pos.getZ());
        if (к == null) {
            return type == LightType.SKY ? 15 : 0;
        }
        return (type == LightType.SKY ? к.небо : к.свет).get(pos.getX() & 0xF, pos.getY() & 0xF, pos.getZ() & 0xF);
    }

    public int getBaseLightLevel(BlockPos pos, int ambientDarkness) {
        return Math.max(this.getLightLevel(LightType.BLOCK, pos), this.getLightLevel(LightType.SKY, pos) - ambientDarkness);
    }

    public int getColor(BlockPos pos, ColorResolver colorResolver) {
        int r = 0;
        int g = 0;
        int b = 0;
        int n = 0;
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                Biome место = this.место(pos.getX() + dx, pos.getY(), pos.getZ() + dz);
                if (место == null) continue;
                int c = colorResolver.getColor(место, (double)(pos.getX() + dx), (double)(pos.getZ() + dz));
                r += c >> 16 & 0xFF;
                g += c >> 8 & 0xFF;
                b += c & 0xFF;
                ++n;
            }
        }
        if (n == 0) {
            return 0xFFFFFF;
        }
        return r / n << 16 | g / n << 8 | b / n;
    }

    @Environment(value=EnvType.CLIENT)
    private record Кусок(ChunkSection блоки, ChunkNibbleArray небо, ChunkNibbleArray свет) {
    }
}

