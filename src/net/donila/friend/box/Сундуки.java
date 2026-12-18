package net.donila.friend.box;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.compat.Compat;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.WorldChunk;

/**
 * Быстрый поиск сундуков рядом: идём по списку блок-сущностей загруженных
 * кусков, а не читаем каждую клетку области. Область 48×48×20 — это ~46 тысяч
 * клеток; блок-сущностей в ней обычно единицы, и поиск становится дешевле в
 * сотни раз.
 */
public final class Сундуки {
    private Сундуки() {
    }

    public static List<BlockPos> вРядом(ServerWorld мир, int cx, int cz, int радиус, int низ, int верх) {
        ArrayList<BlockPos> найдено = new ArrayList<BlockPos>();
        int кусков = (радиус >> 4) + 1;
        int chunkX = cx >> 4;
        int chunkZ = cz >> 4;
        for (int x = chunkX - кусков; x <= chunkX + кусков; ++x) {
            for (int z = chunkZ - кусков; z <= chunkZ + кусков; ++z) {
                WorldChunk кусок = мир.getChunkManager().getWorldChunk(x, z, false);
                if (кусок == null) {
                    continue;
                }
                for (BlockPos p : кусок.getBlockEntities().keySet()) {
                    if (Math.abs(p.getX() - cx) > радиус || Math.abs(p.getZ() - cz) > радиус
                        || p.getY() < низ || p.getY() > верх) {
                        continue;
                    }
                    if (Compat.smartNpcОхраняемыйБлок(мир, p)) {
                        continue;
                    }
                    BlockState состояние = мир.getBlockState(p);
                    if (состояние.getBlock() instanceof ChestBlock || Compat.createХранилищеБлок(состояние)) {
                        найдено.add(p);
                    }
                }
            }
        }
        return найдено;
    }
}
