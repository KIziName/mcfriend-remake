/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Route;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Thinker;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public final class BedShelter {
    static final int ДАЛЬ = 50;
    static final int ЗА_ТИК = 400;
    static final int ВНИЗ = 12;
    static final int ПО_ВЫСОТЕ = 24;
    static final int ПУТЕЙ = 8;
    static final int РЯДОМ_С_НЕУДАЧЕЙ = 3;
    private Шаг шаг = Шаг.НЕ_ИЩЕТ;
    private BlockPos откуда;
    private HomeMemory.Дом дом;
    private int кольцо;
    private int вКольце;
    private final List<Место> кандидаты = new ArrayList<Место>();
    private final List<BlockPos> неудачи = new ArrayList<BlockPos>();
    private Thinker дорога;
    private Место пробуем;
    private Место нашёл;
    private int путей;
    private int столбов;
    private String итог = "";

    Место место() {
        return this.шаг == Шаг.НАШЁЛ ? this.нашёл : null;
    }

    boolean нет() {
        return this.шаг == Шаг.НЕТ;
    }

    String итог() {
        return this.итог;
    }

    void искать(BoryaEntity who, BlockPos откуда, Set<BlockPos> кроме) {
        this.бросить();
        this.откуда = откуда.toImmutable();
        this.дом = who.дом().дом();
        this.кольцо = 0;
        this.вКольце = 0;
        this.путей = 0;
        this.столбов = 0;
        this.кандидаты.clear();
        this.неудачи.clear();
        this.неудачи.addAll(кроме);
        this.нашёл = null;
        this.итог = "";
        this.шаг = Шаг.КОЛЬЦА;
    }

    void бросить() {
        if (this.дорога != null) {
            this.дорога.drop();
            this.дорога = null;
        }
        this.шаг = Шаг.НЕ_ИЩЕТ;
    }

    void tick(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        switch (this.шаг.ordinal()) {
            case 1: {
                this.кольца(who, мир);
                break;
            }
            case 2: {
                this.ждатьДорогу(who);
                break;
            }
        }
    }

    private void кольца(BoryaEntity who, ServerWorld мир) {
        int осталось = 400;
        while (осталось > 0) {
            int длина;
            if (this.кольцо > 50) {
                this.кандидаты.sort(Comparator.comparing((Место м) -> !м.вДоме()).thenComparingDouble(Место::даль));
                this.следующий(who);
                return;
            }
            int r = this.кольцо;
            int n = длина = r == 0 ? 1 : 8 * r;
            while (this.вКольце < длина && осталось > 0) {
                int[] dxz = BedShelter.наКольце(r, this.вКольце);
                if (dxz[0] * dxz[0] + dxz[1] * dxz[1] <= 2500) {
                    ++this.столбов;
                    Место м2 = this.вСтолбе(мир, this.откуда.getX() + dxz[0], this.откуда.getZ() + dxz[1], who.getHeight());
                    if (м2 != null) {
                        this.кандидаты.add(м2);
                    }
                }
                ++this.вКольце;
                --осталось;
            }
            if (this.вКольце < длина) {
                return;
            }
            ++this.кольцо;
            this.вКольце = 0;
        }
    }

    private static int[] наКольце(int r, int i) {
        int[] nArray;
        if (r == 0) {
            return new int[]{0, 0};
        }
        int сторона = 2 * r;
        int грань = i / сторона;
        int шаг = i % сторона;
        switch (грань) {
            case 0: {
                int[] nArray2 = new int[2];
                nArray2[0] = -r + шаг;
                nArray = nArray2;
                nArray2[1] = -r;
                break;
            }
            case 1: {
                int[] nArray3 = new int[2];
                nArray3[0] = r;
                nArray = nArray3;
                nArray3[1] = -r + шаг;
                break;
            }
            case 2: {
                int[] nArray4 = new int[2];
                nArray4[0] = r - шаг;
                nArray = nArray4;
                nArray4[1] = r;
                break;
            }
            default: {
                int[] nArray5 = new int[2];
                nArray5[0] = -r;
                nArray = nArray5;
                nArray5[1] = r - шаг;
            }
        }
        return nArray;
    }

    private Место вСтолбе(ServerWorld мир, int x, int z, double рост) {
        if (!мир.isChunkLoaded(x >> 4, z >> 4)) {
            return null;
        }
        int верх = мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        int низ = Math.max(верх - 12, this.откуда.getY() - 24);
        BlockPos.Mutable где = new BlockPos.Mutable();
        for (int y = Math.min(верх, this.откуда.getY() + 24); y >= низ; --y) {
            Место м;
            где.set(x, y, z);
            if (где.getSquaredDistance((Vec3i)this.откуда) > 2500.0 || (м = BedShelter.место(мир, где.toImmutable(), рост, this.дом, this.откуда)) == null) continue;
            return м;
        }
        return null;
    }

    static Место место(ServerWorld мир, BlockPos голова, double рост, HomeMemory.Дом дом, BlockPos откуда) {
        if (!BedShelter.клетка(мир, голова)) {
            return null;
        }
        Место наКровать = null;
        for (Direction смотрит : Direction.Type.HORIZONTAL) {
            BlockPos встать = BedShelter.годится(мир, голова, смотрит, рост);
            if (встать == null) continue;
            Место м = new Место(голова, смотрит, встать, дом != null && BoryaBed.вДоме(дом, голова), Math.sqrt(голова.getSquaredDistance((Vec3i)откуда)));
            if (!встать.equals(голова)) {
                return м;
            }
            if (наКровать != null) continue;
            наКровать = м;
        }
        return наКровать;
    }

    public static BlockPos годится(ServerWorld мир, BlockPos голова, Direction смотрит, double рост) {
        BlockPos ноги = голова.offset(смотрит.getOpposite());
        if (Compat.smartNpcОхраняемыйБлок(мир, голова) || Compat.smartNpcОхраняемыйБлок(мир, ноги)) {
            return null;
        }
        if (!BedShelter.клетка(мир, голова) || !BedShelter.клетка(мир, ноги)) {
            return null;
        }
        for (BlockPos половина : new BlockPos[]{голова, ноги}) {
            for (Direction d : Direction.Type.HORIZONTAL) {
                BlockPos рядом = половина.offset(d);
                if (рядом.equals(голова) || рядом.equals(ноги) || !мир.getFluidState(рядом).isEmpty() || !Terrain.standable((BlockView)мир, рядом, рост)) continue;
                return рядом.toImmutable();
            }
        }
        if (BedShelter.пусто(мир, голова.up()) && BedShelter.пусто(мир, голова.up(2))) {
            return голова.toImmutable();
        }
        return null;
    }

    static boolean клетка(ServerWorld мир, BlockPos к) {
        if (Compat.smartNpcОхраняемыйБлок(мир, к)) {
            return false;
        }
        BlockState s = мир.getBlockState(к);
        if (!s.getFluidState().isEmpty() || s.isIn(BlockTags.FIRE) || !s.isAir() && !s.isReplaceable()) {
            return false;
        }
        BlockPos под = к.down();
        if (!мир.getBlockState(под).isSideSolidFullSquare((BlockView)мир, под, Direction.UP)) {
            return false;
        }
        return BedShelter.подКрышей(мир, к) && !BedShelter.уДвери(мир, к);
    }

    static boolean подКрышей(ServerWorld мир, BlockPos к) {
        return мир.getTopPosition(Heightmap.Type.MOTION_BLOCKING, к).getY() > к.getY() + 1;
    }

    private static boolean уДвери(ServerWorld мир, BlockPos к) {
        for (Direction d : Direction.Type.HORIZONTAL) {
            BlockState s = мир.getBlockState(к.offset(d));
            if (!(s.getBlock() instanceof DoorBlock) && !(s.getBlock() instanceof FenceGateBlock) && !(s.getBlock() instanceof TrapdoorBlock)) continue;
            return true;
        }
        return false;
    }

    private static boolean пусто(ServerWorld мир, BlockPos к) {
        return мир.getBlockState(к).getCollisionShape((BlockView)мир, к).isEmpty() && мир.getFluidState(к).isEmpty();
    }

    private void следующий(BoryaEntity who) {
        this.кандидаты.removeIf(м -> this.уНеудачи(м.голова()));
        if (this.кандидаты.isEmpty()) {
            this.кончить(String.format(Locale.ROOT, "под крышей мест нет до %d бл, столбов %d, путей %d", 50, this.столбов, this.путей));
            return;
        }
        if (this.путей >= 8) {
            this.кончить(String.format(Locale.ROOT, "до %d ближних не дойти, столбов %d", this.путей, this.столбов));
            return;
        }
        this.пробуем = this.кандидаты.remove(0);
        ++this.путей;
        this.дорога = Thinker.start(who.getWorld(), who.getBlockPos(), this.пробуем.встать(), who.body(), 0.0, false);
        this.шаг = Шаг.ПУТЬ;
    }

    private void ждатьДорогу(BoryaEntity who) {
        if (this.дорога == null || !this.дорога.ready()) {
            return;
        }
        Route ответ = this.дорога.answer();
        this.дорога = null;
        if (ответ.reached()) {
            this.нашёл = this.пробуем;
            this.шаг = Шаг.НАШЁЛ;
            McFriend.LOGGER.info("Боря: навес для кровати — {} (столбов {}, путей {})", new Object[]{this.нашёл.словами(), this.столбов, this.путей});
            return;
        }
        McFriend.LOGGER.info("Боря: навес для кровати {} — не дойти: {}", this.пробуем.голова().toShortString(), ответ.why());
        this.неудачи.add(this.пробуем.голова());
        this.следующий(who);
    }

    private boolean уНеудачи(BlockPos где) {
        for (BlockPos н : this.неудачи) {
            if (н.getManhattanDistance((Vec3i)где) > 3) continue;
            return true;
        }
        return false;
    }

    private void кончить(String почему) {
        this.шаг = Шаг.НЕТ;
        this.итог = почему;
        McFriend.LOGGER.info("Боря: навеса для кровати нет — {}", почему);
    }

    private static enum Шаг {
        НЕ_ИЩЕТ,
        КОЛЬЦА,
        ПУТЬ,
        НАШЁЛ,
        НЕТ;

    }

    record Место(BlockPos голова, Direction смотрит, BlockPos встать, boolean вДоме, double даль) {
        BlockPos ноги() {
            return this.голова.offset(this.смотрит.getOpposite());
        }

        String словами() {
            return String.format(Locale.ROOT, "%s%s, %.0f бл от старой, встать %s", this.голова.toShortString(), this.вДоме ? " в доме" : "", this.даль, this.встать.equals(this.голова) ? "на кровать" : "рядом");
        }
    }
}

