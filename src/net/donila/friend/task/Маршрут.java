package net.donila.friend.task;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * Долгий переход к игроку: Боря строит маршрут через Router и идёт по
 * промежуточным точкам. Поиск больше не считается одним куском в тике —
 * он размазан по кадрам по 2 мс, иначе на длинных путях падал TPS.
 */
public final class Маршрут implements Task {
    static final int RANK = 12;
    private static final double БЮДЖЕТ_МС = 2.0;
    private static final int ПЕРЕСЧЁТ_ТИКОВ = 600;
    private static final int ПРЕДЕЛ_УЗЛОВ = 4000;
    private static final int СДВИГ_ЦЕЛИ = 24;

    private Route путь = Route.NONE;
    private Router.Search поиск;
    private BlockPos цельПоиска;
    private BlockPos цель;
    private int trip = -1;
    private long идтиДо = -1L;
    private int пересчёт;
    private int конец;
    private int безДороги;
    private int пыталсяТелепорт = Integer.MIN_VALUE / 2;

    @Override
    public String name() {
        return "строит маршрут";
    }

    @Override
    public int rank() {
        return RANK;
    }

    private static PlayerEntity хозяин(BoryaEntity who) {
        if (who.хозяин() == null) {
            return null;
        }
        return who.getWorld().getPlayerByUuid(who.хозяин());
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.isSleeping() || who.вОбмороке() || who.ordered() || !(who.getWorld() instanceof ServerWorld)) {
            return false;
        }
        Task дело = who.tasks().current();
        if (дело instanceof Fight || дело instanceof Foe || дело instanceof Faint || дело instanceof Fallen || дело instanceof Sleep) {
            return false;
        }
        // Долгий переход — только запасной вариант, когда Боря без дела.
        // Раньше «строит маршрут» (ранг 12) перебивал рубку и шахту (ранг 2):
        // он бросал дерево, шёл к игроку, у 20 блоков разворачивался обратно
        // и так по кругу. Игроки видели «ступор» на 10–40 блоках и то, что
        // добытое так и не доходит до них (issue #5, #10, #12).
        // «Иди за мной» — явный зов хозяина: даже вдали (>64 бл, где обычный
        // Follow уже не видит игрока) Боря должен идти, а не заниматься собой.
        boolean зовёт = who.switched("ходить за мной");
        if (!зовёт
                && дело != null
                && !(дело instanceof NothingToDo)
                && !(дело instanceof Follow)
                && !(дело instanceof HomeIdle)
                && !(дело instanceof УВхода)
                && !(дело instanceof Блоки)
                && !(дело instanceof Оффлайн)) {
            // На экстремальной дистанции (>256 бл) домашние дела не должны
            // держать Борю у базы вечно: он идёт к хозяину, а дело потом
            // запустится снова (issue #46: «стоит как истукан» в 300–600 бл).
            PlayerEntity далёкий = Маршрут.хозяин(who);
            if (далёкий == null || далёкий.squaredDistanceTo(who) <= 65536.0) {
                return false;
            }
        }
        // Идёт поход в свою шахту — не отбираем его долгим переходом.
        // Любая помеха (злой, бой, сон, застревание) роняет задачу шахты,
        // и «строит маршрут» вёл Борю к тебе; у 32 блоков дело кончалось,
        // и он снова спускался: игрок видел круги по 100 блоков туда-обратно
        // (issue #16). Шахту на время похода не трогаем.
        if (who.свояШахта().вПоходе()) {
            return false;
        }
        PlayerEntity хозяин = Маршрут.хозяин(who);
        // Долгий маршрут — только для по-настоящему дальней дистанции.
        // Раньше порог был 32 блока, и на 30–40 блоках Боря вставал и
        // «строил маршрут» вместо обычного шага: игрок видел его в 10–20
        // блоках и думал, что тот завис (issue #5, zzz321123-dev).
        return хозяин != null && !хозяин.isSpectator() && хозяин.squaredDistanceTo(who) > 2304.0;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.пересчёт = 0;
        this.конец = who.age + 2400;
        this.путь = Route.NONE;
        this.поиск = null;
        this.цельПоиска = null;
        this.цель = null;
        this.trip = -1;
        this.идтиДо = -1L;
        this.безДороги = 0;
        this.пыталсяТелепорт = Integer.MIN_VALUE / 2;
        // Первый тик после старта маршрута — остановиться: иначе Боря
        // продолжает идти по старой дороге, пока новая ещё не посчитана.
        who.stop();
        // Долгий переход к игроку — не повод строить мост из блоков:
        // разрешаем Боре плыть, иначе на воде он застревал.
        who.вплавь(true);
    }

    private void начатьПоиск(BoryaEntity who, PlayerEntity хозяин) {
        this.поиск = Router.begin(who.getWorld(), who.getBlockPos(), хозяин.getBlockPos(), who.body())
            .cap(ПРЕДЕЛ_УЗЛОВ);
        this.цельПоиска = хозяин.getBlockPos().toImmutable();
        this.пересчёт = who.age + ПЕРЕСЧЁТ_ТИКОВ;
    }

    /** Один шаг поиска за тик — не больше БЮДЖЕТ_МС, чтобы не жечь TPS. */
    private void шагПоиска(BoryaEntity who) {
        if (this.поиск == null) {
            return;
        }
        this.поиск.think(БЮДЖЕТ_МС);
        if (!this.поиск.done()) {
            return;
        }
        this.путь = this.поиск.visited() > 0 ? this.поиск.route() : Route.NONE;
        // Без дороги пробуем снова скоро (а не через полминуты): игрок мог
        // уйти в место, куда пути пока нет.
        this.пересчёт = who.age + (this.путь.isEmpty() ? 100 : ПЕРЕСЧЁТ_ТИКОВ);
        McFriend.LOGGER.info("Боря: маршрут к тебе — {} шагов, {}", this.путь.size(),
            this.путь.reached() ? "дошёл" : "ищу обход");
        this.поиск = null;
    }

    @Override
    public void tick(BoryaEntity who) {
        this.шагПоиска(who);
        PlayerEntity хозяин = Маршрут.хозяин(who);
        if (хозяин == null) {
            return;
        }
        // Пока идём к тебе, вода — не препятствие: плывём, а не строим мост.
        who.вплавь(true);
        who.вплавьДо(who.getWorld().getTime() + 40L);
        if (this.поиск == null && this.путь.isEmpty()) {
            if (this.безДороги == 0) {
                this.безДороги = who.age;
            } else if (who.age - this.безДороги > 600
                    && who.age - this.пыталсяТелепорт >= 600
                    && who.squaredDistanceTo(хозяин) > 256.0) {
                // Проверка и поиск места для переноса — дорогой BFS. Без
                // ограничения она гонялась каждый тик после 30 с без дороги
                // и съедала серверный поток (issue #72).
                this.пыталсяТелепорт = who.age;
                if (Teleport.кТебеНетДороги(who, хозяин, "маршрута нет")) {
                    this.безДороги = 0;
                    return;
                }
            }
        } else {
            this.безДороги = 0;
        }
        if (this.поиск == null && who.age >= this.пересчёт
                && (this.цельПоиска == null || this.цельПоиска.getSquaredDistance(хозяин.getBlockPos()) > (double)(СДВИГ_ЦЕЛИ * СДВИГ_ЦЕЛИ))) {
            this.начатьПоиск(who, хозяин);
        }
        List<BlockPos> точки = this.путь.positions();
        BlockPos новаяЦель = точки.isEmpty()
            ? хозяин.getBlockPos()
            : точки.get(Math.min(3, точки.size() - 1));
        // sendTo() каждый раз пересчитывает путь целиком — зовём его только
        // когда цель реально сменилась, дорога сбросилась или прошёл таймаут.
        // «Реально» — это на 3+ блока: игрок и промежуточная точка дрожат на
        // каждый шаг, и сравнение по equals запускало поиск по десять раз в
        // секунду, не давая ни одному досчитаться.
        if (this.цель == null || this.цель.getSquaredDistance(новаяЦель) >= 9.0
                || who.trip() != this.trip || who.age > this.идтиДо) {
            who.WalkTo(новаяЦель);
            this.trip = who.trip();
            this.цель = новаяЦель.toImmutable();
            this.идтиДо = who.age + 200L;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        PlayerEntity хозяин = Маршрут.хозяин(who);
        return who.age >= this.конец || хозяин == null || хозяин.squaredDistanceTo(who) <= 1024.0 || who.isSleeping() || who.вОбмороке();
    }

    @Override
    public void end(BoryaEntity who) {
        // Walker мог продолжать идти по последнему WalkTo — останавливаем.
        who.stop();
        this.поиск = null;
        who.вплавь(false);
        McFriend.LOGGER.info("Боря: переход по маршруту завершён, шагов {}", this.путь.size());
    }
}
