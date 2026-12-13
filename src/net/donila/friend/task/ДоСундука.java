/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.function.Consumer;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Посылка;
import net.minecraft.block.ChestBlock;
import net.minecraft.inventory.Inventory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

final class ДоСундука {
    static final int ДОЙТИ = 1200;
    static final int ПАУЗА = 10;
    private BlockPos сундук;
    private int шаг;
    private int пауза;
    private int начал;
    private final Посылка посылка = new Посылка();

    ДоСундука() {
    }

    void начать(BoryaEntity who, BlockPos сундук) {
        // Не теряем ссылку на открытый предыдущий сундук: закрываем его,
        // иначе он остаётся открытым в мире (issue #54).
        if (this.сундук != null && (this.шаг == 1 || this.шаг == 2) && who.getWorld() instanceof ServerWorld мир) {
            Box.close((World)мир, this.сундук);
        }
        this.сундук = сундук;
        this.шаг = 0;
        this.пауза = 0;
        this.начал = who.age;
        this.посылка.сброс();
    }

    BlockPos сундук() {
        return this.сундук;
    }

    Итог тик(ServerWorld мир, BoryaEntity who, Consumer<Inventory> дело) {
        if (this.сундук == null) {
            return Итог.НЕ_ДОШЁЛ;
        }
        if (this.шаг == 0) {
            double dz;
            double dx = who.getX() - ((double)this.сундук.getX() + 0.5);
            if (Math.hypot(dx, dz = who.getZ() - ((double)this.сундук.getZ() + 0.5)) <= 1.8 && Math.abs(who.getY() - (double)this.сундук.getY()) < 2.5) {
                this.стоп(who);
                if (!(мир.getBlockState(this.сундук).getBlock() instanceof ChestBlock) || Box.at((World)мир, this.сундук) == null) {
                    return Итог.НЕ_ДОШЁЛ;
                }
                Box.open((World)мир, this.сундук);
                Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.сундук));
                this.шаг = 1;
                this.пауза = 10;
                return Итог.ИДЁТ;
            }
            if (who.age - this.начал > 1200) {
                this.стоп(who);
                return Итог.НЕ_ДОШЁЛ;
            }
            this.посылка.к(who, this.сундук, Vec3d.ofCenter((Vec3i)this.сундук), 1.5);
            return Итог.ИДЁТ;
        }
        Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.сундук));
        if (this.пауза > 0) {
            --this.пауза;
            return Итог.ИДЁТ;
        }
        if (this.шаг == 1) {
            try {
                Inventory ящик = Box.at((World)мир, this.сундук);
                if (ящик != null) {
                    дело.accept(ящик);
                    ящик.markDirty();
                    who.bag().markDirty();
                }
            } finally {
                who.swingHand(Hand.MAIN_HAND);
                this.шаг = 2;
                this.пауза = 10;
            }
            return Итог.ИДЁТ;
        }
        Box.close((World)мир, this.сундук);
        this.шаг = 3;
        return Итог.ГОТОВО;
    }

    void закрыть(ServerWorld мир) {
        if (this.сундук != null && (this.шаг == 1 || this.шаг == 2)) {
            Box.close((World)мир, this.сундук);
        }
        this.сундук = null;
        this.шаг = 0;
        this.пауза = 0;
        this.начал = 0;
        this.посылка.сброс();
    }

    void стоп(BoryaEntity who) {
        if (this.посылка.идёт(who)) {
            who.stop();
        }
    }

    static enum Итог {
        ИДЁТ,
        ГОТОВО,
        НЕ_ДОШЁЛ;

    }
}

