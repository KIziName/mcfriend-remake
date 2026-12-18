package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Пока игрока нет рядом, Боря не стоит столбом: гуляет рядом с домом
 * и тренируется, копя очки навыков. Когда игрок возвращается — задача сбрасывается.
 */
public final class Оффлайн implements Task {
    static final int RANK = 1;
    private BlockPos центр;
    private int начал;
    private boolean сказал;
    private double прошлыйX;
    private double прошлыйZ;
    private double путьЗаОкно;

    @Override
    public String name() {
        return "занимается собой";
    }

    @Override
    public int rank() {
        return RANK;
    }

    private static boolean игрокРядом(BoryaEntity who) {
        World world = who.getWorld();
        for (PlayerEntity p : world.getPlayers()) {
            if (!p.isSpectator() && p.isAlive() && p.squaredDistanceTo(who) <= 4096.0) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.isSleeping() || who.вОбмороке() || who.ordered() || who.switched("ходить за мной") || игрокРядом(who)) {
            return false;
        }
        Task дело = who.tasks().current();
        if (дело instanceof Fight || дело instanceof Foe || дело instanceof Faint || дело instanceof Fallen) {
            return false;
        }
        return who.getWorld() instanceof ServerWorld;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.начал = who.age;
        this.сказал = false;
        this.прошлыйX = who.getX();
        this.прошлыйZ = who.getZ();
        this.путьЗаОкно = 0.0;
        this.центр = who.дом().дом() != null
            ? BlockPos.ofFloored(who.дом().дом().x(), who.дом().дом().низ(), who.дом().дом().z())
            : who.getBlockPos();
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.сказал) {
            this.сказал = Remark.сказать(who, Lines.ОФФЛАЙН, this);
        }
        double шаг = Math.hypot(who.getX() - this.прошлыйX, who.getZ() - this.прошлыйZ);
        if (шаг < 2.0) {
            this.путьЗаОкно += шаг;
        }
        this.прошлыйX = who.getX();
        this.прошлыйZ = who.getZ();
        if (who.age % 100 == 0) {
            int x = this.центр.getX() + who.getRandom().nextInt(17) - 8;
            int z = this.центр.getZ() + who.getRandom().nextInt(17) - 8;
            // Y нельзя брать жёстко от основания дома: на склоне цель
            // оказывалась в холме или обрыве, WalkTo возвращал false — Боря
            // стоял. Ищем подходящую клетку по колонке вокруг высоты дома.
            BlockPos куда = Spots.ground(who.getWorld(), x, z, this.центр.getY(), 8, 8, who.getHeight());
            if (куда == null) {
                McFriend.LOGGER.info("Боря: оффлайн — в колонке {},{} нет места, точку пропускаю", x, z);
            } else if (!who.WalkTo(куда)) {
                McFriend.LOGGER.info("Боря: оффлайн — до {} не дойти, топчусь", куда.toShortString());
            }
        }
        // Очки — только за реально пройденный путь (>=8 бл за 10 с),
        // а не за сам факт окна: телепорт-догон и топтание не засчитываются.
        if (who.age % 200 == 0) {
            if (this.путьЗаОкно >= 8.0) {
                FightProgress.добавитьОпыт(1);
                MineProgress.добавитьОпыт(1);
                McFriend.LOGGER.info("Боря: тренируется без тебя — прошёл {} бл, очки копятся", String.format(java.util.Locale.ROOT, "%.1f", this.путьЗаОкно));
            }
            this.путьЗаОкно = 0.0;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return игрокРядом(who) || who.age - this.начал > 1200 || who.isSleeping() || who.вОбмороке();
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
    }
}
