/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Burrow;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

final class Pillar {
    static final int НАД_ЗОМБИ = 3;
    static final int НЕ_ВЫШЕ = 5;
    static final int ПОДСТАВИТЬ = 12;
    static final int ПАУЗА = 4;
    static final int НЕ_НА_ЗЕМЛЕ = 20;
    static final double НА_СТОЛБЕ = 0.8;
    final BlockPos низ;
    final int высота;
    final List<BlockPos> блоки = new ArrayList<BlockPos>();
    boolean сказал;
    private BlockPos прыгнулС;
    private long прыгнулВ;
    private long паузаДо;
    private int неНаЗемле;

    private Pillar(BlockPos низ, int высота) {
        this.низ = низ.toImmutable();
        this.высота = высота;
    }

    static Pillar под(BoryaEntity who, ServerWorld мир, MobEntity от) {
        if (who.isTouchingWater() || who.isInLava()) {
            return null;
        }
        BlockPos низ = who.getBlockPos();
        for (int i = 0; i < 3 && мир.getBlockState(низ.down()).getCollisionShape((BlockView)мир, низ.down()).isEmpty(); ++i) {
            низ = низ.down();
        }
        double злой = Math.max(от.getY(), Pillar.ступенька(мир, низ, от));
        int высота = Math.max(3, MathHelper.ceil((double)(злой + 3.0 - (double)низ.getY() - 0.01)));
        if (высота > 5 || Burrow.блоков(who) < высота) {
            return null;
        }
        BlockState вНогах = мир.getBlockState(низ);
        if (!вНогах.isAir() && !вНогах.isReplaceable()) {
            return null;
        }
        int рост = MathHelper.ceil((float)who.getHeight());
        for (int i = 1; i <= высота + рост; ++i) {
            BlockPos над = низ.up(i);
            if (мир.getBlockState(над).getCollisionShape((BlockView)мир, над).isEmpty()) continue;
            return null;
        }
        return new Pillar(низ, высота);
    }

    static Pillar вверх(BoryaEntity who, ServerWorld мир, int высота) {
        if (who.isTouchingWater() || who.isInLava() || высота <= 0 || Burrow.блоков(who) < высота) {
            return null;
        }
        BlockPos низ = who.getBlockPos();
        BlockState вНогах = мир.getBlockState(низ);
        if (!вНогах.isAir() && !вНогах.isReplaceable()) {
            return null;
        }
        int рост = MathHelper.ceil((float)who.getHeight());
        for (int i = 1; i <= высота + рост; ++i) {
            BlockPos над = низ.up(i);
            if (мир.getBlockState(над).getCollisionShape((BlockView)мир, над).isEmpty()) continue;
            return null;
        }
        return new Pillar(низ, высота);
    }

    static double ступенька(ServerWorld мир, BlockPos низ, MobEntity от) {
        int рост = Math.max(1, MathHelper.ceil((float)от.getHeight()));
        double верх = Double.NEGATIVE_INFINITY;
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                BlockPos блок;
                VoxelShape форма;
                if (dx == 0 && dz == 0 || (форма = мир.getBlockState(блок = низ.add(dx, 0, dz)).getCollisionShape((BlockView)мир, блок)).isEmpty() || форма.getMax(Direction.Axis.Y) > 1.0) continue;
                boolean встанет = true;
                for (int i = 1; i <= рост && встанет; ++i) {
                    BlockPos над = блок.up(i);
                    встанет = мир.getBlockState(над).getCollisionShape((BlockView)мир, над).isEmpty();
                }
                if (!встанет) continue;
                верх = Math.max(верх, (double)блок.getY() + форма.getMax(Direction.Axis.Y));
            }
        }
        return верх;
    }

    boolean готов() {
        return this.блоки.size() >= this.высота && this.прыгнулС == null;
    }

    boolean наСтолбе(BoryaEntity who) {
        double dx = who.getX() - ((double)this.низ.getX() + 0.5);
        double dz = who.getZ() - ((double)this.низ.getZ() + 0.5);
        double над = who.getY() - (double)this.низ.getY();
        return dx * dx + dz * dz <= 0.6400000000000001 && над >= -0.1 && над <= (double)this.блоки.size() + 1.5;
    }

    void держать(BoryaEntity who) {
        Vec3d v = who.getVelocity();
        who.setVelocity(0.0, v.y, 0.0);
        who.refreshPositionAndAngles((double)this.низ.getX() + 0.5, who.getY(), (double)this.низ.getZ() + 0.5, who.getYaw(), who.getPitch());
    }

    boolean строить(BoryaEntity who, ServerWorld мир) {
        long сейчас = мир.getTime();
        if (this.прыгнулС != null) {
            return this.прыжок(who, мир, сейчас);
        }
        this.держать(who);
        if (сейчас < this.паузаДо || !who.isOnGround() && this.неНаЗемле++ < 20) {
            return true;
        }
        this.неНаЗемле = 0;
        BlockPos ноги = who.getBlockPos();
        int рост = MathHelper.ceil((float)who.getHeight());
        for (int i = 1; i <= рост; ++i) {
            BlockPos над = ноги.up(i);
            if (мир.getBlockState(над).getCollisionShape((BlockView)мир, над).isEmpty()) continue;
            McFriend.LOGGER.info("Боря: столб от зомби — над головой {}", мир.getBlockState(над).getBlock());
            return false;
        }
        if (Burrow.блоков(who) == 0) {
            McFriend.LOGGER.info("Боря: столб от зомби — блоки кончились на {}", this.блоки.size());
            return false;
        }
        who.stop();
        who.getJumpControl().setActive();
        this.прыгнулС = ноги.toImmutable();
        this.прыгнулВ = сейчас;
        return true;
    }

    private boolean прыжок(BoryaEntity who, ServerWorld мир, long сейчас) {
        boolean выше;
        BlockPos клетка = this.прыгнулС;
        Vec3d v = who.getVelocity();
        who.setVelocity(0.0, v.y, 0.0);
        who.refreshPositionAndAngles((double)клетка.getX() + 0.5, who.getY(), (double)клетка.getZ() + 0.5, who.getYaw(), who.getPitch());
        boolean bl = выше = who.getY() >= (double)клетка.getY() + 1.0;
        if (!выше && сейчас - this.прыгнулВ <= 12L) {
            return true;
        }
        this.прыгнулС = null;
        BlockState вНогах = мир.getBlockState(клетка);
        if (!вНогах.isAir() && вНогах.isReplaceable() && !Compat.smartNpcОхраняемыйБлок(мир, клетка)) {
            мир.breakBlock(клетка, false, (Entity)who);
        }
        if (!мир.getBlockState(клетка).isAir() || !Burrow.поставить(who, мир, клетка)) {
            McFriend.LOGGER.info("Боря: столб от зомби — не поставил в {} ({})", клетка.toShortString(), мир.getBlockState(клетка).getBlock());
            return false;
        }
        this.блоки.add(клетка.toImmutable());
        McFriend.LOGGER.info("Боря: столб от зомби — блок {} из {} в {} ({})", new Object[]{this.блоки.size(), this.высота, клетка.toShortString(), выше ? "в прыжке" : "подставил"});
        if (!выше) {
            who.refreshPositionAndAngles((double)клетка.getX() + 0.5, (double)клетка.getY() + 1.0, (double)клетка.getZ() + 0.5, who.getYaw(), who.getPitch());
        }
        this.паузаДо = сейчас + 4L;
        return true;
    }

    boolean разобрать(BoryaEntity who, ServerWorld мир) {
        this.блоки.removeIf(б -> мир.getBlockState(б).isAir());
        if (this.блоки.isEmpty()) {
            return true;
        }
        if (!who.isOnGround()) {
            return false;
        }
        BlockPos под = who.getBlockPos().down();
        int i = this.блоки.indexOf(под);
        if (i < 0) {
            McFriend.LOGGER.info("Боря: столб от зомби — стою не на нём, {} блоков осталось", this.блоки.size());
            this.блоки.clear();
            return true;
        }
        this.держать(who);
        if (Burrow.выкопать(who, мир, под, this)) {
            this.блоки.remove(i);
        }
        double поворот = Math.toRadians(who.getHeadYaw());
        who.eyes().ноги(new Vec3d((double)под.getX() + 0.5 - Math.sin(поворот) * 0.35, (double)под.getY() + 1.0, (double)под.getZ() + 0.5 + Math.cos(поворот) * 0.35), true);
        return this.блоки.isEmpty();
    }
}

