package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.BranchPerks;
import net.donila.friend.skills.SkillTiers;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Task;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

/** Боря помогает разводить животных: подкармливает пару из своего мешка. */
public final class Животноводство implements Task {
    static final int RANK = 2;
    private long следующая;
    private int начал;
    private int сделано;

    @Override
    public String name() {
        return "помогает разводить зверей";
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld) || who.isSleeping() || who.вОбмороке()) {
            return false;
        }
        if (world.getTime() < this.следующая) {
            return false;
        }
        PlayerEntity ты = world.getClosestPlayer((Entity)who, this.дальность());
        if (ты == null || ты.isSpectator()) {
            return false;
        }
        List<AnimalEntity> звери = this.рядом((ServerWorld)world, ты);
        AnimalEntity[] пара = this.пара(звери);
        return пара != null && this.еда(who, пара[0], пара[1]) >= 0;
    }

    private static int уровень() {
        return Math.max(1, SkillTiers.ступень("herd"));
    }

    private static double дальность() {
        return 8.0 + (double)уровень() * 2.0;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.начал = who.age;
        this.сделано = 0;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!(who.getWorld() instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)who.getWorld();
        PlayerEntity ты = мир.getClosestPlayer((Entity)who, this.дальность());
        if (ты == null || ты.isSpectator()) {
            return;
        }
        List<AnimalEntity> звери = this.рядом(мир, ты);
        // Прокачка «Животноводство»: с 3-й ступени Боря кормит сразу
        // несколько пар за один заход.
        int пар = 1 + Math.max(0, уровень() - 2);
        if (BranchPerks.есть("herd", "golden_carrot")) {
            ++пар;
        }
        boolean накормил = false;
        for (int i = 0; i < пар; ++i) {
            AnimalEntity[] пара = this.пара(звери);
            int слот = пара == null ? -1 : this.еда(who, пара[0], пара[1]);
            if (пара == null || слот < 0) {
                break;
            }
            пара[0].lovePlayer(ты);
            boolean первый = пара[0].isInLove();
            пара[1].lovePlayer(ты);
            boolean второй = пара[1].isInLove();
            if (!первый && !второй) {
                break;
            }
            who.bag().removeStack(слот, 1);
            звери.remove(пара[0]);
            звери.remove(пара[1]);
            ++this.сделано;
            накормил = true;
            McFriend.LOGGER.info("Боря: звери — подкормил пару {} в {}", пара[0].getType().getUntranslatedName(), ты.getBlockPos().toShortString());
        }
        if (!накормил) {
            return;
        }
        if (this.сделано % 2 == 0) {
            BranchPoints.заработать(who, "herd", 1);
        }
        Remark.сказать(who, Lines.ЖИВОТНОВОДСТВО, this);
        long пауза = Math.max(50L, 200L - (long)уровень() * 30L);
        int этап = Math.max(1, SkillTiers.ступень("herd"));
        пауза = (long)((double)пауза * (1.0 - 0.2 * (этап - 1)));
        if (BranchPerks.есть("herd", "enchanted_golden_apple")) {
            пауза = (long)((double)пауза * 0.8);
        }
        this.следующая = мир.getTime() + пауза;
    }

    private List<AnimalEntity> рядом(ServerWorld мир, PlayerEntity ты) {
        return new ArrayList<AnimalEntity>(мир.getEntitiesByClass(AnimalEntity.class, new Box(ты.getBlockPos()).expand(this.дальность()), з -> з.isAlive() && !з.isInLove()));
    }

    private AnimalEntity[] пара(List<AnimalEntity> звери) {
        for (int i = 0; i < звери.size(); ++i) {
            for (int j = i + 1; j < звери.size(); ++j) {
                AnimalEntity а = звери.get(i);
                AnimalEntity б = звери.get(j);
                if (а.getType() == б.getType() && а.canBreedWith(б)) {
                    return new AnimalEntity[]{а, б};
                }
            }
        }
        return null;
    }

    private int еда(BoryaEntity who, AnimalEntity а, AnimalEntity б) {
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack еда = who.bag().getStack(i);
            if (!еда.isEmpty() && а.isBreedingItem(еда) && б.isBreedingItem(еда)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void end(BoryaEntity who) {
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.сделано >= 1 + уровень() / 2 || who.age - this.начал > 400;
    }
}
