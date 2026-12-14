/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Afar;
import net.donila.friend.task.Ashore;
import net.donila.friend.task.BedCarry;
import net.donila.friend.task.Boom;
import net.donila.friend.task.Faint;
import net.donila.friend.task.Fallen;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Grumble;
import net.donila.friend.task.Hide;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Pickup;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;
import net.donila.friend.task.Tell;
import net.donila.friend.task.Wood;
import net.donila.friend.task.Блоки;
import net.donila.friend.task.Вернуть;
import net.donila.friend.task.ГрустьОКирке;
import net.donila.friend.task.ДелаетВещи;
import net.donila.friend.task.ДержитРыбу;
import net.donila.friend.task.ДержитЦенное;
import net.donila.friend.task.Добывает;
import net.donila.friend.task.ДомойПешком;
import net.donila.friend.task.ЗаПодарком;
import net.donila.friend.task.ЗаСаженцами;
import net.donila.friend.task.Замурован;
import net.donila.friend.task.ИграетСКристаллами;
import net.donila.friend.task.Инструмент;
import net.donila.friend.task.КопаетКамень;
import net.donila.friend.task.НоваяКирка;
import net.donila.friend.task.ОтдаётРуду;
import net.donila.friend.task.ПодбираетРуду;
import net.donila.friend.task.Поесть;
import net.donila.friend.task.ПоказываетРуду;
import net.donila.friend.task.Получил;
import net.donila.friend.task.ПослеСна;
import net.donila.friend.task.Прислушивается;
import net.donila.friend.task.ПроситКусочек;
import net.donila.friend.task.ПроситсяВШахту;
import net.donila.friend.task.ПроситсяДнём;
import net.donila.friend.task.ПроситсяНочью;
import net.donila.friend.task.Разглядывает;
import net.donila.friend.task.Разгрузиться;
import net.donila.friend.task.Разгрузка;
import net.donila.friend.task.Разобрать;
import net.donila.friend.task.РудаВСундук;
import net.donila.friend.task.РудуТебе;
import net.donila.friend.task.СажаетРощу;
import net.donila.friend.task.СаженцыВСундук;
import net.donila.friend.task.СамВШахту;
import net.donila.friend.task.Тушится;
import net.donila.friend.task.УВхода;
import net.donila.friend.task.Уступает;
import net.donila.friend.task.УчитсяКопать;
import net.donila.friend.task.Цветок;
import net.donila.friend.task.Ягоды;

public final class Tasks {
    // Раньше один сбой в задаче парализовал Борю на 30 секунд — выглядело как «застрял».
    private static final int BROKEN_TICKS = 40;
    private final List<Task> all;
    private Task current;
    private Task вытесняет;
    private int broken;

    private Tasks(List<Task> tasks) {
        this.all = new ArrayList<Task>(tasks);
        this.all.sort(Comparator.comparingInt(Task::rank).reversed());
    }

    public static Tasks forBorya() {
        return new Tasks(TaskRegistry.all());
    }

    public boolean безДела() {
        return this.current == null || this.current instanceof Follow || this.current instanceof NothingToDo || this.current instanceof HomeIdle || this.current instanceof УВхода || this.current instanceof Блоки;
    }

    public boolean стоитЗаТобой(BoryaEntity who) {
        Follow за;
        Task task = this.current;
        return task instanceof Follow && (за = (Follow)task).стоитРядом(who);
    }

    public boolean ведётВТоннеле(BoryaEntity who) {
        Follow за;
        Task task = this.current;
        return task instanceof Follow && (за = (Follow)task).ведётВТоннеле(who);
    }

    public boolean заТобой() {
        return this.current instanceof Follow;
    }

    public Task current() {
        return this.current;
    }

    public Task вытесняет() {
        return this.вытесняет;
    }

    public String откуда() {
        if (this.current == null) {
            return null;
        }
        String где = this.current.откуда();
        return где != null ? где : this.current.getClass().getSimpleName() + ".claims";
    }

    public String now() {
        if (this.current == null) {
            return "—";
        }
        String doing = this.current.doing();
        return doing.isEmpty() ? this.current.name() : this.current.name() + " · " + doing;
    }

    public void tick(BoryaEntity who) {
        if (this.broken > 0) {
            --this.broken;
            return;
        }
        try {
            this.step(who);
        }
        catch (RuntimeException fault) {
            this.fault(who, fault);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void step(BoryaEntity who) {
        if (who.ordered()) {
            this.drop(who, "приказ человека", true);
            return;
        }
        if (who.fleeing()) {
            this.drop(who, "жар — отходит", true);
            return;
        }
        if (who.выбирается()) {
            this.drop(who, "застрял — выбирается", true);
            return;
        }
        Task ended = null;
        if (this.current != null && this.current.done(who)) {
            ended = this.current;
            this.drop(who, "кончилось само", false);
            who.освободился();
        }
        for (Task task : this.all) {
            if (this.current != null && task.rank() <= this.current.rank()) break;
            if (task == ended) continue;
            // В простое этот цикл опрашивал claims() всех ~70 задач каждый тик.
            // Низкие ранги опрашиваются раз в 10 тиков (задержка ≤0.5 с),
            // срочные — каждый тик. Сдвиг по индексу не используем: у задач
            // бывают свои гейты по age (Sleep — age%20, Afar — age%4), и
            // смещённый опрос с ними не совпадал никогда (issue #63).
            if (task.rank() < 30 && who.age % 10 != 0) continue;
            if (!task.claims(who)) continue;
            if (this.current != null && this.current.держит(who) && task.rank() < 60) break;
            this.вытесняет = task;
            try {
                this.drop(who, "важнее «" + task.name() + "»", true);
            }
            finally {
                this.вытесняет = null;
            }
            this.current = task;
            McFriend.LOGGER.info("Боря: взялся за «{}»", task.name());
            task.begin(who);
            break;
        }
        if (this.current != null) {
            this.current.tick(who);
        }
    }

    public void прервать(BoryaEntity who, String why) {
        try {
            this.drop(who, why, true);
        }
        catch (RuntimeException fault) {
            this.fault(who, fault);
        }
    }

    private void drop(BoryaEntity who, String why, boolean прервали) {
        if (this.current == null) {
            return;
        }
        Task was = this.current;
        this.current = null;
        McFriend.LOGGER.info("Боря: бросил «{}» — {}", was.name(), why);
        if (!(!прервали || was instanceof Foe && this.вытесняет instanceof Fight)) {
            who.bubble().оборвать(was);
        }
        was.end(who);
    }

    private void fault(BoryaEntity who, RuntimeException fault) {
        Task was = this.current;
        this.current = null;
        this.broken = BROKEN_TICKS;
        McFriend.LOGGER.error("Боря: ДЕЛО УПАЛО{} — дела стоят {} с", new Object[]{was == null ? "" : " в «" + was.name() + "»", BROKEN_TICKS / 20, fault});
        if (was == null) {
            return;
        }
        who.bubble().оборвать(was);
        try {
            was.end(who);
        }
        catch (RuntimeException again) {
            McFriend.LOGGER.error("Боря: и убрать за делом не вышло", (Throwable)again);
        }
    }
}

