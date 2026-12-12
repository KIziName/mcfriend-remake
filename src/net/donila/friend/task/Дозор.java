package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Навык «Ночной дозор»: Боря ходит кругами у дома и следит за злыми. */
public final class Дозор implements Task {
    static final int RANK = 2;
    private BlockPos центр;
    private int шаг;
    private int конец;
    private boolean тревога;

    @Override
    public String name() {
        return "стоит на страже";
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!BoryaSkills.есть(BoryaSkills.ДОЗОР) || !who.уДома() || who.isSleeping() || who.вОбмороке() || who.ordered()) {
            return false;
        }
        World world = who.getWorld();
        if (!(world instanceof ServerWorld) || !world.isNight()) {
            return false;
        }
        // Дозор — только когда делать нечего: раньше он перебивал почти
        // любое дело, если оно не в чёрном списке (issue #46).
        Task дело = who.tasks().current();
        return дело == null || дело instanceof NothingToDo || дело instanceof HomeIdle || дело instanceof УВхода;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.центр = who.getBlockPos();
        this.шаг = 0;
        this.конец = who.age + 2400;
        this.тревога = false;
    }

    @Override
    public void tick(BoryaEntity who) {
        ServerWorld мир = (ServerWorld)who.getWorld();
        boolean злойРядом = !мир.getEntitiesByClass(MobEntity.class,
            who.getBoundingBox().expand(12.0), м -> м.isAlive() && Enemies.злой(м)).isEmpty();
        if (злойРядом && !this.тревога) {
            this.тревога = Remark.сказать(who, Lines.ДОЗОР, this);
        }
        if (who.age % 80 != 0) {
            return;
        }
        double угол = (double)this.шаг * 0.9;
        int x = this.центр.getX() + (int)Math.round(Math.cos(угол) * 6.0);
        int z = this.центр.getZ() + (int)Math.round(Math.sin(угол) * 6.0);
        who.WalkTo(new BlockPos(x, this.центр.getY(), z));
        ++this.шаг;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return who.age >= this.конец || !who.getWorld().isNight() || who.isSleeping() || who.вОбмороке();
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        McFriend.LOGGER.info("Боря: закончил дозор, тревога {}", this.тревога);
    }
}
