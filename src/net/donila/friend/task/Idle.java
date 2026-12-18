/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Shelter;
import net.donila.friend.task.Spots;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

final class Idle {
    private final boolean голова;
    private static final double LOOK_DISTANCE = 8.0;
    private static final float TURN_MOST = 135.0f;
    private static final float PITCH_MOST = 35.0f;
    private static final float PITCH_STEP = 4.0f;
    private static final double STEP_SPEED = 0.8;
    private static final double STEP_DONE = 0.25;
    private static final double STEP_SLOW_FROM = 0.8;
    private static final double STEP_SLOWEST = 0.4;
    private static final int STEP_LIMIT = 40;
    private static final int AFTER_STEP_MIN = 8;
    private static final int AFTER_STEP_MAX = 20;
    private int nextTurn;
    private boolean looking;
    private float yaw;
    private float pitch;
    private float shownPitch;
    private BlockPos step;
    private int stepTicks;
    private Spots.Columns columns;

    Idle() {
        this(true);
    }

    Idle(boolean голова) {
        this.голова = голова;
    }

    void reset(BoryaEntity who, Spots.Columns columns) {
        this.columns = columns;
        this.looking = false;
        this.step = null;
        this.nextTurn = this.interval(who);
    }

    boolean stepping() {
        return this.step != null;
    }

    void halt() {
        this.step = null;
        this.looking = false;
    }

    void tick(BoryaEntity who, boolean mayStep) {
        if (who.eyes().оглядывается()) {
            this.step = null;
            this.looking = false;
            return;
        }
        if (this.step != null) {
            this.shuffle(who);
            return;
        }
        if (--this.nextTurn <= 0) {
            this.nextTurn = this.interval(who);
            if (mayStep && who.getRandom().nextDouble() < Settings.get().idleStepAsideChance()) {
                ServerWorld мир;
                World world;
                BlockPos spot = Spots.aside((BlockView)who.getWorld(), this.columns, (Entity)who);
                if (!(spot == null || !who.погода().вСухомУДождя() || (world = who.getWorld()) instanceof ServerWorld && Shelter.сухо(мир = (ServerWorld)world, spot))) {
                    spot = null;
                }
                if (spot != null) {
                    this.step = spot;
                    this.stepTicks = 0;
                    this.shuffle(who);
                    return;
                }
            }
            this.turn(who);
        }
        if (!this.looking || !this.голова) {
            return;
        }
        this.shownPitch += MathHelper.clamp((float)(this.pitch - this.shownPitch), (float)-4.0f, (float)4.0f);
        Vec3d eye = who.getEyePos();
        Gaze.at((MobEntity)who, eye.add(Vec3d.fromPolar((float)this.shownPitch, (float)this.yaw).multiply(8.0)));
    }

    private void turn(BoryaEntity who) {
        this.yaw = who.bodyYaw + (who.getRandom().nextFloat() * 2.0f - 1.0f) * 135.0f;
        this.pitch = (who.getRandom().nextFloat() - who.getRandom().nextFloat()) * 35.0f;
        if (!this.looking) {
            this.shownPitch = who.getPitch();
            this.looking = true;
        }
    }

    private void shuffle(BoryaEntity who) {
        double dz;
        Vec3d centre = Vec3d.ofBottomCenter((Vec3i)this.step);
        double dx = centre.x - who.getX();
        double gap = Math.sqrt(dx * dx + (dz = centre.z - who.getZ()) * dz);
        if (gap <= 0.25 || ++this.stepTicks > 40) {
            this.step = null;
            this.looking = false;
            this.nextTurn = 8 + who.getRandom().nextInt(13);
            return;
        }
        double speed = 0.8 * MathHelper.clamp((double)(gap / 0.8), (double)0.4, (double)1.0);
        who.getMoveControl().moveTo(centre.x, centre.y, centre.z, speed);
        if (this.голова) {
            who.getLookControl().lookAt(centre.x, who.getEyeY(), centre.z);
        }
    }

    private int interval(BoryaEntity who) {
        Settings settings = Settings.get();
        int least = Math.max(1, settings.idleLookAroundMinTicks());
        int most = Math.max(least, settings.idleLookAroundMaxTicks());
        return least + who.getRandom().nextInt(most - least + 1);
    }
}

