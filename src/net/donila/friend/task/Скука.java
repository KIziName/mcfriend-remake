package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Повадки при высокой скуке: ходит кругами, задумывается (и перестаёт
 * замечать блоки) или спотыкается. Скука падает после каждого «развлечения».
 */
public final class Скука extends NothingToDo {
    static final int RANK = 1;
    private static final int КРУГИ = 0;
    private static final int ЗАДУМАЛСЯ = 1;
    private static final int СПОТКНУЛСЯ = 2;
    private int шаг;
    private int конец;
    private int повтор;
    private long кругЦентр;
    private boolean сказал;

    @Override
    public String name() {
        return switch (this.шаг) {
            case ЗАДУМАЛСЯ -> "задумался";
            case СПОТКНУЛСЯ -> "споткнулся";
            default -> "ходит кругами";
        };
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.скука() < 60.0f || who.isSleeping() || who.вОбмороке() || who.ordered() || who.fleeing()) {
            return false;
        }
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return false;
        }
        PlayerEntity ты = world.getClosestPlayer((Entity)who, 14.0);
        return ты != null && !ты.isSpectator() && who.tasks().безДела();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.шаг = who.getRandom().nextInt(3);
        this.конец = who.age + 240;
        this.повтор = 0;
        this.сказал = false;
        this.кругЦентр = who.getBlockPos().asLong();
        if (this.шаг == КРУГИ) {
            this.идтиПоКругу(who);
        } else if (this.шаг == ЗАДУМАЛСЯ) {
            who.stop();
            who.задуматься(240);
            // Задумавшись, Боря не копает и не строит — «не замечает» блоков.
            who.пешком(true);
            who.безЛопаты(true);
            who.строить(false);
            who.eyes().глядетьГоловой(who.getEyePos().add(0.0, -6.0, 0.0), 240);
        } else {
            Vec3d вверх = who.getEyePos().add(0.0, 3.0, 0.0);
            who.eyes().вздрогнуть(вверх, 20);
            who.setVelocity(who.getVelocity().multiply(0.25));
            who.скукуСбросить(35.0f);
            this.конец = who.age + 60;
        }
    }

    private void идтиПоКругу(BoryaEntity who) {
        double угол = (double)this.повтор * 0.9;
        BlockPos центр = BlockPos.fromLong(this.кругЦентр);
        int x = центр.getX() + (int)Math.round(Math.cos(угол) * 3.0);
        int z = центр.getZ() + (int)Math.round(Math.sin(угол) * 3.0);
        BlockPos куда = Spots.ground(who.getWorld(), x, z, центр.getY(), 3, 3, who.getHeight());
        if (куда != null) {
            who.WalkTo(куда);
        }
        ++this.повтор;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.сказал && who.age % 20 == 0) {
            this.сказал = Remark.сказать(who, Lines.СКУКА, this);
        }
        if (this.шаг == КРУГИ && who.age % 30 == 0) {
            this.идтиПоКругу(who);
        } else if (this.шаг == ЗАДУМАЛСЯ && who.age % 60 == 0) {
            who.eyes().глядетьГоловой(who.getEyePos().add(0.0, -6.0, 0.0), 240);
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return who.age >= this.конец || who.скука() < 25.0f || who.isSleeping() || who.вОбмороке();
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        who.пешком(false);
        who.безЛопаты(false);
        who.строить(true);
        who.задуматься(0);
        who.eyes().отпустить();
        who.скукуСбросить(this.шаг == ЗАДУМАЛСЯ ? 15.0f : 30.0f);
        McFriend.LOGGER.info("Боря: скука — {} (уровень {})", this.name(), who.скука());
    }
}
