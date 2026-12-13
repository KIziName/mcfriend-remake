/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Task;
import net.donila.friend.task.Wood;
import net.donila.friend.task.Инструменты;
import net.donila.friend.task.Снаряжение;
import net.donila.friend.task.Цветы;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Получил
implements Task {
    static final int RANK = 11;
    static final int СМОТРЕТЬ = 10;
    static final int ДОВЕРНУТЬСЯ = 12;
    static final int ЖДЁТ = 60;
    private static final float ВЫПАДЕТ = 0.085f;
    private Шаг шаг = Шаг.СМОТРИТ;
    private PlayerEntity ты;
    private Vec3d рука;
    private int взялВ;
    private int смотритС;
    private boolean кончил;
    private ItemStack былоВЛевой = ItemStack.EMPTY;

    static boolean можно(BoryaEntity who) {
        return Цветы.свободен(who) || Follow.самСтоит(who) || who.tasks().current() instanceof Wood || who.tasks().current() instanceof Получил;
    }

    @Override
    public String name() {
        return "получил";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.шаг == Шаг.СМОТРИТ ? "смотрит, что дали" : "говорит спасибо";
    }

    @Override
    public boolean claims(BoryaEntity who) {
        Снаряжение.Получено дали = who.снаряжение().получено();
        if (дали == null) {
            return false;
        }
        if (who.getWorld().getTime() - дали.когда() > 60L) {
            who.снаряжение().забытьПолученное();
            who.ответить(дали.вид(), дали.от(), дали.метки());
            return false;
        }
        return Получил.можно(who) && !who.bubble().говорит();
    }

    @Override
    public void begin(BoryaEntity who) {
        Снаряжение.Получено дали = who.снаряжение().получено();
        this.шаг = Шаг.СМОТРИТ;
        this.кончил = дали == null;
        this.ты = null;
        this.рука = null;
        this.былоВЛевой = ItemStack.EMPTY;
        if (дали == null) {
            return;
        }
        who.stop();
        this.ты = дали.от();
        this.взялВ = who.age;
        this.смотритС = -1;
        // Запоминаем, что лежало в левой руке (обычно щит): раньше показ
        // подарка затирал его безвозвратно.
        this.былоВЛевой = who.getOffHandStack().copy();
        who.equipStack(EquipmentSlot.OFFHAND, дали.что().copyWithCount(1));
        who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.0f);
        this.рука = Получил.гдеРука(who);
        who.eyes().смотреть(this.рука, false);
    }

    private static Vec3d гдеРука(BoryaEntity who) {
        float угол = who.bodyYaw * ((float)Math.PI / 180);
        double вперёд = 0.55;
        double влево = 0.3;
        return new Vec3d(who.getX() - (double)MathHelper.sin((float)угол) * вперёд + (double)MathHelper.cos((float)угол) * влево, who.getY() + (double)who.getHeight() * 0.58, who.getZ() + (double)MathHelper.cos((float)угол) * вперёд + (double)MathHelper.sin((float)угол) * влево);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.шаг == Шаг.ГОВОРИТ) {
            if (this.ты != null) {
                Gaze.глазами(who, (Entity)this.ты);
            }
            return;
        }
        if (this.смотритС < 0) {
            if (!who.eyes().наЦели() && who.age - this.взялВ < 12) {
                return;
            }
            this.смотритС = who.age;
        }
        if (who.age - this.смотритС >= 10) {
            this.сказать(who);
        }
    }

    private void сказать(BoryaEntity who) {
        Снаряжение.Получено дали = who.снаряжение().получено();
        who.снаряжение().забытьПолученное();
        if (дали == null) {
            this.кончил = true;
            return;
        }
        if (this.ты != null) {
            who.eyes().смотреть((Entity)this.ты);
        }
        if (!Remark.сказать(who, дали.вид(), this, дали.метки())) {
            this.кончил = true;
            return;
        }
        this.шаг = Шаг.ГОВОРИТ;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || this.шаг == Шаг.ГОВОРИТ && !who.bubble().моя(this);
    }

    @Override
    public void end(BoryaEntity who) {
        Получил.убратьИзРуки(who);
        // Возвращаем левую руку всегда — даже если там было пусто: иначе
        // подарок (цветок/еда/блок) остаётся в руке с шансом выпадения 0,
        // а убратьИзРуки чистит только мечи/топоры/инструменты (issue #54).
        who.equipStack(EquipmentSlot.OFFHAND, this.былоВЛевой);
        who.setEquipmentDropChance(EquipmentSlot.OFFHAND, ВЫПАДЕТ);
        this.былоВЛевой = ItemStack.EMPTY;
        Gaze.отпустить(who, this.рука);
        Gaze.отпустить(who, this.ты);
        this.ты = null;
        this.рука = null;
    }

    public static void убратьИзРуки(BoryaEntity who) {
        ItemStack в = who.getOffHandStack();
        if (в.isIn(ItemTags.SWORDS) || в.isIn(ItemTags.AXES) || Инструменты.род(в) != null) {
            who.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.085f);
        }
    }

    private static enum Шаг {
        СМОТРИТ,
        ГОВОРИТ;

    }
}

