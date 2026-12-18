/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Faint;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Threat;
import net.donila.friend.task.Уверенность;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.ai.TargetPredicate;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.DrownedEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PhantomEntity;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.entity.mob.RavagerEntity;
import net.minecraft.entity.mob.SlimeEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.VindicatorEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.item.TridentItem;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class Enemies {
    static final int КАЖДЫЕ = 5;
    public static final double ВИДНО = 32.0;
    static final double СЛЫШНО = 16.0;
    static final double ИЩЕТ = 48.0;
    static final int ПОМНИТ = 200;
    static final int ПОДХОДИТ_ЗА = 20;
    static final double ПОДХОДИТ_НА = 0.6;
    static final int ЗАБЫЛ = 600;
    static final int ОГЛЯДЫВАЕТСЯ_НЕ_ЧАЩЕ = 200;
    static final int СТОРОНИТСЯ_НЕ_ЧАЩЕ = 300;
    static final double ПРИСМАТРИВАЕТ = 16.0;
    static final double СЗАДИ_БЛИЖЕ = 6.0;
    static final double СЗАДИ_УГОЛ = 100.0;
    static final int ОБОРАЧИВАЕТСЯ_ЗА_ТЕБЯ = 30;
    static final int ДЕРЁШЬСЯ = 60;
    public static final int РЕАКЦИЯ = 4;
    static final int ВЗГЛЯД_ОПАЗДЫВАЕТ = 2;
    static final double СТЕРЕЧЬ = 32.0;
    static final double СТЕРЕЧЬ_ДРУГОГО = 3.0;
    static final int НЕ_ВИДНО_ТЕБЯ = 40;
    static final int ПОГЛЯДЫВАЕТ_НА = 20;
    static final int ПОГЛЯДЫВАЕТ_ПАУЗА = 80;
    static final double СПОКОЕН_ДАЛЬШЕ = 10.0;
    private final List<MobEntity> злые = new ArrayList<MobEntity>();
    private final Map<UUID, Long> видел = new HashMap<UUID, Long>();
    private final Map<UUID, Long> слышал = new HashMap<UUID, Long>();
    private final Map<UUID, Long> засчитан = new HashMap<UUID, Long>();
    private final Map<UUID, Long> заметил = new HashMap<UUID, Long>();
    private final Map<UUID, Long> оглядывался = new HashMap<UUID, Long>();
    private final Map<UUID, Long> сторонился = new HashMap<UUID, Long>();
    private final Map<UUID, Long> предупредил = new HashMap<UUID, Long>();
    private final Map<UUID, Long> увиделСзади = new HashMap<UUID, Long>();
    private final Map<UUID, Long> обернулсяЗаТебя = new HashMap<UUID, Long>();
    private final Map<UUID, Long> тыБил = new HashMap<UUID, Long>();
    private final Map<UUID, Long> заТебя = new HashMap<UUID, Long>();
    private final Set<UUID> испугалсяЗаТебя = new HashSet<UUID>();
    private final Map<UUID, Long> впервые = new HashMap<UUID, Long>();
    private final Map<UUID, Long> шипитС = new HashMap<UUID, Long>();
    private final Map<UUID, Long> нацелилсяС = new HashMap<UUID, Long>();
    private final Map<UUID, Vec3d> гдеБыл = new HashMap<UUID, Vec3d>();
    private final Map<UUID, Long> когдаБыл = new HashMap<UUID, Long>();
    private final Map<UUID, Long> подходил = new HashMap<UUID, Long>();
    private MobEntity стережёт;
    private long невидноС = -1L;
    private MobEntity поглядываетНа;
    private long поглядываетС;
    private boolean пауза;
    private long последнийРаз = -4611686018427387904L;
    private long убит = -4611686018427387904L;
    private long сейчас;
    static final double ЗАПАС = 1.0;
    public static final List<String> ПРИМЕТЫ = List.of("арбалет", "топор", "зелёный", "утопленник", "вызыватель", "трезубец");
    public static final List<String> ГРУППЫ = List.of("зомби", "скелет", "паук", "крипер", "ведьма", "разбойник", "слизень", "эндермен", "фантом", "зверь");
    static final double НОРА_НИЖЕ = 3.0;
    private Vec3d стонГде;
    private long стонВ = Long.MIN_VALUE;
    private boolean тыДрался;
    static final double ДРАКА_РЯДОМ = 8.0;

    public void tick(BoryaEntity who) {
        UUID кто;
        if (who.getWorld().isClient || !who.isAlive()) {
            return;
        }
        this.сейчас = who.getWorld().getTime();
        // No live perception while sleeping or fallen, but timed memories must
        // still expire. Release entity references and the gaze immediately.
        if (who.погиб() || who.isSleeping()) {
            this.злые.clear();
            this.стережёт = null;
            this.поглядываетНа = null;
            this.невидноС = -1L;
            this.пауза = false;
            this.тыДрался = false;
            who.eyes().стеречь(null);
            if (who.age % КАЖДЫЕ == 0) {
                this.забыть();
            }
            return;
        }
        for (MobEntity м22 : this.злые) {
            кто = м22.getUuid();
            if (м22.isAlive() && Enemies.шипит(м22)) {
                this.шипитС.putIfAbsent(кто, this.сейчас);
            } else {
                this.шипитС.remove(кто);
            }
            if (м22.isAlive() && Threat.наКого(м22) == who) {
                this.нацелилсяС.putIfAbsent(кто, this.сейчас);
                continue;
            }
            this.нацелилсяС.remove(кто);
        }
        this.присмотр(who);
        this.стеречьГлазами(who);
        if (who.age % 5 != 0) {
            return;
        }
        for (MobEntity м22 : this.злые) {
            if (!м22.isDead()) continue;
            this.убит = this.сейчас;
        }
        this.злые.clear();
        for (MobEntity м22 : who.getWorld().getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(48.0), м -> Enemies.злой(м) && м.squaredDistanceTo((Entity)who) <= 2304.0)) {
            this.злые.add(м22);
            кто = м22.getUuid();
            double даль = м22.distanceTo((Entity)who);
            boolean знал = this.знаетСразу(кто);
            if (даль <= 32.0 && !м22.isInvisible() && Sights.видитЧастьСпереди((Entity)who, (Entity)м22)) {
                this.видел.put(кто, this.сейчас);
                if (даль <= 16.0 || Threat.наКого(м22) != null) {
                    this.последнийРаз = this.сейчас;
                }
            }
            if (даль <= 16.0 && Enemies.шипит(м22)) {
                this.слышал.put(кто, this.сейчас);
                this.последнийРаз = this.сейчас;
            }
            if (даль <= 16.0 && м22 instanceof Голос) {
                Голос голос = (Голос)м22;
                long звук = голос.mcfriend$звучал();
                Long был = this.засчитан.get(кто);
                if (звук > Long.MIN_VALUE && (был == null || звук > был) && this.сейчас - звук <= 10L) {
                    this.засчитан.put(кто, звук);
                    this.слышал.put(кто, this.сейчас);
                    this.последнийРаз = this.сейчас;
                    this.стонГде = м22.getEyePos();
                    this.стонВ = this.сейчас;
                }
            }
            this.узнал(кто, знал);
            this.замеритьХод(who, м22, кто);
        }
        LivingEntity обидчик = who.getAttacker();
        MobEntity м22;
        if (обидчик instanceof MobEntity && Enemies.злой(м22 = (MobEntity)обидчик) && who.age - who.getLastAttackedTime() <= 10) {
            boolean знал = this.знаетСразу(м22.getUuid());
            this.видел.put(м22.getUuid(), this.сейчас);
            this.последнийРаз = this.сейчас;
            this.узнал(м22.getUuid(), знал);
            if (!this.злые.contains(м22)) {
                this.злые.add(м22);
            }
        }
        this.забыть();
        this.выбратьКогоСтеречь(who);
    }

    private void узнал(UUID кто, boolean знал) {
        if (!знал && this.знаетСразу(кто)) {
            this.впервые.put(кто, this.сейчас - 2L);
        }
    }

    private void забыть() {
        this.видел.values().removeIf(когда -> this.сейчас - когда > 600L);
        this.слышал.values().removeIf(когда -> this.сейчас - когда > 600L);
        this.засчитан.values().removeIf(когда -> this.сейчас - когда > 600L);
        this.заметил.keySet().removeIf(кто -> !this.видел.containsKey(кто));
        this.оглядывался.values().removeIf(когда -> this.сейчас - когда > 600L);
        this.сторонился.values().removeIf(когда -> this.сейчас - когда > 600L);
        this.предупредил.values().removeIf(когда -> this.сейчас - когда > 600L);
        this.увиделСзади.keySet().removeIf(кто -> !this.видел.containsKey(кто));
        this.обернулсяЗаТебя.values().removeIf(когда -> this.сейчас - когда > 200L);
        this.тыБил.values().removeIf(когда -> this.сейчас - когда > 600L);
        this.заТебя.values().removeIf(когда -> this.сейчас - когда > 600L);
        this.испугалсяЗаТебя.removeIf(кто -> !this.заТебя.containsKey(кто));
        this.впервые.keySet().removeIf(кто -> !this.видел.containsKey(кто) && !this.слышал.containsKey(кто));
        HashSet<UUID> рядом = new HashSet<UUID>();
        for (MobEntity м : this.злые) {
            рядом.add(м.getUuid());
        }
        this.шипитС.keySet().retainAll(рядом);
        this.нацелилсяС.keySet().retainAll(рядом);
        this.гдеБыл.keySet().retainAll(рядом);
        this.когдаБыл.keySet().retainAll(рядом);
        this.подходил.keySet().retainAll(рядом);
    }

    private void замеритьХод(BoryaEntity who, MobEntity м, UUID кто) {
        Long когда = this.когдаБыл.get(кто);
        if (когда != null && this.сейчас - когда < 20L) {
            return;
        }
        Vec3d был = this.гдеБыл.get(кто);
        if (когда != null && был != null && this.сейчас - когда <= 40L) {
            double шагнул;
            double кZ;
            double кX = who.getX() - был.x;
            double длина = Math.hypot(кX, кZ = who.getZ() - был.z);
            double d = шагнул = длина < 0.01 ? 0.0 : ((м.getX() - был.x) * кX + (м.getZ() - был.z) * кZ) / длина;
            if (шагнул >= 0.6) {
                this.подходил.put(кто, this.сейчас);
            } else {
                this.подходил.remove(кто);
            }
        }
        this.гдеБыл.put(кто, м.getPos());
        this.когдаБыл.put(кто, this.сейчас);
    }

    public boolean подходит(MobEntity м) {
        Long когда = this.подходил.get(м.getUuid());
        return когда != null && this.сейчас - когда <= 40L;
    }

    public MobEntity подходит(BoryaEntity who, double радиус) {
        MobEntity ближний = null;
        double ближе = радиус * радиус;
        for (MobEntity м : this.злые) {
            double даль;
            if (!м.isAlive() || !this.видит(м) || !this.подходит(м) || !((даль = м.squaredDistanceTo((Entity)who)) <= ближе)) continue;
            ближе = даль;
            ближний = м;
        }
        return ближний;
    }

    public static boolean ближеДругой(MobEntity моб, LivingEntity цель, TargetPredicate условия) {
        LivingEntity другой;
        double x = моб.getX();
        double y = моб.getEyeY();
        double z = моб.getZ();
        if (цель instanceof BoryaEntity) {
            BoryaEntity боря2 = (BoryaEntity)цель;
            if (Foe.бежитКТебе(боря2)) {
                return false;
            }
            другой = моб.getWorld().getClosestPlayer(условия, (LivingEntity)моб, x, y, z);
        } else if (цель instanceof PlayerEntity) {
            double даль = моб.getAttributeValue(EntityAttributes.GENERIC_FOLLOW_RANGE);
            List<BoryaEntity> бори = моб.getWorld().getEntitiesByClass(BoryaEntity.class, моб.getBoundingBox().expand(даль, 4.0, даль), боря -> Foe.прячетсяЗа(боря) == null);
            другой = бори.isEmpty() ? null : моб.getWorld().<LivingEntity>getClosestEntity(бори, условия, (LivingEntity)моб, x, y, z);
        } else {
            return false;
        }
        return другой != null && Math.sqrt(другой.squaredDistanceTo(x, y, z)) < Math.sqrt(цель.squaredDistanceTo(x, y, z)) - 1.0;
    }

    public static boolean злой(MobEntity м) {
        Angerable нейтральный;
        if (!м.isAlive() || м.isRemoved()) {
            return false;
        }
        if (Compat.этоУмныйНпс((Entity)м)) {
            return false;
        }
        if (м.getCommandTags().contains("mcfriend_povtor")) {
            return false;
        }
        if (Threat.угроза((Entity)м)) {
            return true;
        }
        if (!(м instanceof Monster)) {
            return false;
        }
        return !(м instanceof Angerable) || (нейтральный = (Angerable)м).hasAngerTime();
    }

    static boolean невраждебенСейчас(MobEntity м) {
        return м instanceof SpiderEntity && Threat.наКого(м) == null && м.getBrightnessAtEyes() >= 0.5f;
    }

    public boolean знает(MobEntity м) {
        return this.знаетСразу(м.getUuid()) && this.отозвался(this.впервые, м);
    }

    private boolean знаетСразу(UUID кто) {
        Long в = this.видел.get(кто);
        Long с = this.слышал.get(кто);
        return в != null && this.сейчас - в <= 200L || с != null && this.сейчас - с <= 200L;
    }

    private boolean отозвался(Map<UUID, Long> с, MobEntity м) {
        Long когда = с.get(м.getUuid());
        return когда == null || this.сейчас - когда >= 4L;
    }

    public boolean помнит(UUID кто) {
        return this.видел.containsKey(кто) || this.слышал.containsKey(кто);
    }

    public boolean видит(MobEntity м) {
        Long в = this.видел.get(м.getUuid());
        return в != null && this.сейчас - в <= 5L && this.отозвался(this.впервые, м);
    }

    public MobEntity нацелился(BoryaEntity who) {
        MobEntity ближний = null;
        double ближе = Double.MAX_VALUE;
        for (MobEntity м : this.злые) {
            double даль;
            if (!м.isAlive() || Threat.наКого(м) != who || !this.знает(м) || !this.отозвался(this.нацелилсяС, м) || !((даль = м.squaredDistanceTo((Entity)who)) < ближе)) continue;
            ближе = даль;
            ближний = м;
        }
        return ближний;
    }

    public static String группа(MobEntity м) {
        if (м instanceof ZombieEntity) {
            return "зомби";
        }
        if (м instanceof AbstractSkeletonEntity) {
            return "скелет";
        }
        if (м instanceof SpiderEntity) {
            return "паук";
        }
        if (м instanceof CreeperEntity) {
            return "крипер";
        }
        if (м instanceof WitchEntity) {
            return "ведьма";
        }
        if (м instanceof RaiderEntity && !(м instanceof RavagerEntity)) {
            return "разбойник";
        }
        if (м instanceof SlimeEntity) {
            return "слизень";
        }
        if (м instanceof EndermanEntity) {
            return "эндермен";
        }
        if (м instanceof PhantomEntity) {
            return "фантом";
        }
        return м instanceof Monster ? "" : "зверь";
    }

    public static Set<String> про(MobEntity м) {
        String группа;
        String string = группа = м == null ? "" : Enemies.группа(м);
        if (группа.isEmpty()) {
            return Set.of();
        }
        HashSet<String> метки = new HashSet<String>();
        метки.add(группа);
        if (м instanceof PillagerEntity) {
            метки.add("арбалет");
        } else if (м instanceof VindicatorEntity) {
            метки.add("топор");
        } else if (м.getType() == EntityType.ZOMBIE || м.getType() == EntityType.ZOMBIE_VILLAGER) {
            метки.add("зелёный");
        } else if (м instanceof DrownedEntity) {
            метки.add("утопленник");
        } else if (м instanceof EvokerEntity) {
            метки.add("вызыватель");
        }
        if (м.getMainHandStack().isOf(Items.TRIDENT)) {
            метки.add("трезубец");
        }
        return метки;
    }

    public static boolean шипит(MobEntity м) {
        CreeperEntity крипер;
        return м instanceof CreeperEntity && (крипер = (CreeperEntity)м).isAlive() && (крипер.getFuseSpeed() > 0 || крипер.isIgnited());
    }

    public MobEntity шипит(BoryaEntity who, double радиус) {
        MobEntity ближний = null;
        double ближе = радиус * радиус;
        for (MobEntity м : this.злые) {
            double даль;
            if (!Enemies.шипит(м) || !this.знает(м) || !this.отозвался(this.шипитС, м) || !((даль = м.squaredDistanceTo((Entity)who)) <= ближе)) continue;
            ближе = даль;
            ближний = м;
        }
        return ближний;
    }

    public static boolean стрелок(MobEntity м) {
        if (!(м instanceof RangedAttackMob)) {
            return false;
        }
        return м instanceof WitchEntity || Enemies.оружие(м.getMainHandStack().getItem()) || Enemies.оружие(м.getOffHandStack().getItem());
    }

    private static boolean оружие(Item что) {
        return что instanceof RangedWeaponItem || что instanceof TridentItem;
    }

    static double бьётДо(MobEntity м) {
        Item в = м.getMainHandStack().getItem();
        if (в instanceof BowItem) {
            return 15.0;
        }
        return в instanceof CrossbowItem ? 8.0 : 10.0;
    }

    public MobEntity стрелок(BoryaEntity who) {
        MobEntity ближний = null;
        double ближе = Double.MAX_VALUE;
        for (MobEntity м : this.злые) {
            double даль;
            if (!м.isAlive() || !Enemies.стрелок(м) || Threat.наКого(м) != who || !this.знает(м) || !this.отозвался(this.нацелилсяС, м) || !м.canSee((Entity)who) || (double)м.distanceTo((Entity)who) > Enemies.бьётДо(м) || !((даль = м.squaredDistanceTo((Entity)who)) < ближе)) continue;
            ближе = даль;
            ближний = м;
        }
        return ближний;
    }

    public MobEntity ближний(BoryaEntity who, double радиус) {
        MobEntity ближний = null;
        double ближе = радиус * радиус;
        for (MobEntity м : this.злые) {
            double даль;
            if (!м.isAlive() || !this.видит(м) || !((даль = м.squaredDistanceTo((Entity)who)) <= ближе)) continue;
            ближе = даль;
            ближний = м;
        }
        return ближний;
    }

    List<MobEntity> уНоры(BoryaEntity who, PlayerEntity ты) {
        ArrayList<MobEntity> кто = new ArrayList<MobEntity>();
        for (MobEntity м : this.злые) {
            if (!м.isAlive() || Threat.наКого(м) != who && (!((double)м.distanceTo((Entity)who) <= 16.0) || !(м.getY() >= who.getY() - 3.0) || !ты.canSee((Entity)м))) continue;
            кто.add(м);
        }
        return кто;
    }

    public MobEntity новый(BoryaEntity who) {
        MobEntity ближний = null;
        double ближе = Double.MAX_VALUE;
        for (MobEntity м : this.злые) {
            double даль;
            if (!м.isAlive() || !this.видит(м) || this.заметил.containsKey(м.getUuid()) || !((даль = м.squaredDistanceTo((Entity)who)) < ближе)) continue;
            ближе = даль;
            ближний = м;
        }
        return ближний;
    }

    public boolean замечен(MobEntity м) {
        return this.заметил.containsKey(м.getUuid());
    }

    public void заметил(MobEntity м) {
        this.заметил.put(м.getUuid(), this.сейчас);
        for (MobEntity другой : this.злые) {
            if (!this.видит(другой)) continue;
            this.заметил.put(другой.getUuid(), this.сейчас);
        }
    }

    public MobEntity услышан(BoryaEntity who) {
        MobEntity ближний = null;
        double ближе = Double.MAX_VALUE;
        for (MobEntity м : this.злые) {
            double даль;
            UUID кто = м.getUuid();
            Long с = this.слышал.get(кто);
            Long огл = this.оглядывался.get(кто);
            if (!м.isAlive() || с == null || this.сейчас - с > 10L || this.сейчас - с < 2L || this.видит(м) || огл != null && this.сейчас - огл < 200L || !((даль = м.squaredDistanceTo((Entity)who)) < ближе)) continue;
            ближе = даль;
            ближний = м;
        }
        return ближний;
    }

    public void оглянулся(MobEntity м) {
        this.оглядывался.put(м.getUuid(), this.сейчас);
    }

    public MobEntity слышуНевидного(BoryaEntity who, Predicate<MobEntity> годится) {
        MobEntity ближний = null;
        double ближе = Double.MAX_VALUE;
        for (MobEntity м : this.злые) {
            double даль;
            Long с = this.слышал.get(м.getUuid());
            if (!м.isAlive() || с == null || this.сейчас - с > 10L || this.видит(м) || !годится.test(м) || !((даль = м.squaredDistanceTo((Entity)who)) < ближе)) continue;
            ближе = даль;
            ближний = м;
        }
        return ближний;
    }

    public MobEntity злойРядом(Entity who, double даль) {
        for (MobEntity м : this.злые) {
            if (!м.isAlive() || м.getWorld() != who.getWorld() || (double)м.distanceTo(who) > даль) continue;
            Long с = this.слышал.get(м.getUuid());
            if (!this.замечен(м) && !this.видит(м) && (с == null || this.сейчас - с > 200L)) continue;
            return м;
        }
        return null;
    }

    public int слышноНевидных() {
        int всего = 0;
        for (MobEntity м : this.злые) {
            Long с = this.слышал.get(м.getUuid());
            if (!м.isAlive() || с == null || this.сейчас - с > 200L || this.видит(м)) continue;
            ++всего;
        }
        return всего;
    }

    public boolean сторонился(MobEntity м) {
        Long когда = this.сторонился.get(м.getUuid());
        return когда != null && this.сейчас - когда < 300L;
    }

    public void сторонится(MobEntity м) {
        this.сторонился.put(м.getUuid(), this.сейчас);
    }

    public long тихо() {
        return this.сейчас - this.последнийРаз;
    }

    public Vec3d стонПосле(long после) {
        return this.стонВ > после ? this.стонГде : null;
    }

    public long стонВ() {
        return this.стонВ;
    }

    public boolean рядом(BoryaEntity who, double радиус) {
        for (MobEntity м : this.злые) {
            if (!м.isAlive() || !(м.squaredDistanceTo((Entity)who) < радиус * радиус)) continue;
            return true;
        }
        return false;
    }

    public boolean убилиПоследнего() {
        return this.убит > this.последнийРаз;
    }

    public MobEntity вДоме(BoryaEntity who, Set<BlockPos> места) {
        for (MobEntity м : this.злые) {
            if (!м.isAlive() || !места.contains(м.getBlockPos()) || !м.canSee((Entity)who)) continue;
            return м;
        }
        return null;
    }

    public MobEntity наТебя(PlayerEntity ты) {
        MobEntity ближний = null;
        double ближе = Double.MAX_VALUE;
        for (MobEntity м : this.злые) {
            double даль;
            if (!м.isAlive() || Threat.наКого(м) != ты || !this.знает(м) || !((даль = м.squaredDistanceTo((Entity)ты)) < ближе)) continue;
            ближе = даль;
            ближний = м;
        }
        return ближний;
    }

    public List<MobEntity> злые() {
        return Collections.unmodifiableList(this.злые);
    }

    private void присмотр(BoryaEntity who) {
        if (Faint.лежит(who) || Foe.лежит(who) || who.погиб() || who.isSleeping()) {
            return;
        }
        PlayerEntity ты = who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
        if (ты == null) {
            this.тыДрался = false;
            return;
        }
        int ударДавно = ты.age - ты.getLastAttackTime();
        LivingEntity livingEntity = ты.getAttacking();
        if (livingEntity instanceof MobEntity) {
            MobEntity битый = (MobEntity)livingEntity;
            if (ударДавно <= 600) {
                this.тыБил.merge(битый.getUuid(), this.сейчас - (long)ударДавно, Math::max);
            }
        }
        for (MobEntity м2 : this.злые) {
            if (!м2.isAlive() || Threat.наКого(м2) != ты || !this.знает(м2)) continue;
            UUID кто2 = м2.getUuid();
            if (!this.заТебя.containsKey(кто2)) {
                this.заТебя.put(кто2, this.сейчас);
            }
            if (this.сейчас - this.заТебя.get(кто2) < 4L) continue;
            if ((double)м2.distanceTo((Entity)who) < 8.0 && !(who.tasks().current() instanceof Foe) && this.испугалсяЗаТебя.add(кто2)) {
                who.eyes().выходка(5, 1.0f);
            }
            if (!this.предупредил.containsKey(кто2) && !this.тыБил.containsKey(кто2) && (double)м2.distanceTo((Entity)ты) <= 6.0 && Enemies.сзади(ты, м2) && м2.canSee((Entity)ты) && !Fight.бьёт(who, м2)) {
                this.сзадиТебя(who, м2);
                continue;
            }
            this.увиделСзади.remove(кто2);
        }
        LivingEntity бьёшь = ты.getAttacking();
        MobEntity м2;
        if (бьёшь instanceof MobEntity && Enemies.злой(м2 = (MobEntity)бьёшь) && ты.age - ты.getLastAttackTime() <= 60 && (double)м2.distanceTo((Entity)who) <= 16.0 && (this.видит(м2) || Sights.видитЧастьСпереди((Entity)who, (Entity)ты))) {
            boolean сам;
            boolean bl = сам = who.дерётсяСейчас() || (Fight.всегда || OpenSkills.бой()) && !who.getCommandTags().contains("mcfriend.без_драки") && Уверенность.осилит(who, м2);
            if (!сам) {
                Remark.сказать(who, Lines.БОЙ_ДЕРЖИСЬ, null);
            }
            if (!this.тыДрался) {
                McFriend.LOGGER.info("Боря: ты дерёшься рядом — {}", м2.getType().getName().getString());
            }
            this.тыДрался = true;
        }
        if (this.тыДрался && !this.злыеУ(ты) && !(who.tasks().current() instanceof Foe)) {
            this.тыДрался = false;
            McFriend.LOGGER.info("Боря: злые у тебя кончились — гляну на тебя");
            who.послеДраки(ты);
        }
    }

    private void сзадиТебя(BoryaEntity who, MobEntity м) {
        UUID кто = м.getUuid();
        if (Foe.повёрнут(who, м) && Sights.видноЧасть((Entity)who, (Entity)м)) {
            this.увиделСзади.putIfAbsent(кто, this.сейчас);
            if (this.сейчас - this.увиделСзади.get(кто) >= 4L && Remark.сказать(who, Lines.БОЙ_СЗАДИ, null, Enemies.про(м))) {
                this.предупредил.put(кто, this.сейчас);
                this.увиделСзади.remove(кто);
            }
            return;
        }
        this.увиделСзади.remove(кто);
        if (!who.стеречьМожно() || who.дерётсяСейчас()) {
            return;
        }
        Long с = this.обернулсяЗаТебя.get(кто);
        if (с == null) {
            McFriend.LOGGER.info("Боря: злой у тебя за спиной, а я его не вижу — оборачиваюсь ({})", м.getType().getName().getString());
            this.обернулсяЗаТебя.put(кто, this.сейчас);
            с = this.сейчас;
        }
        if (this.сейчас - с < 30L) {
            who.eyes().вздрогнуть(м.getEyePos(), 2);
        }
    }

    public void забытьДраку() {
        this.тыДрался = false;
    }

    boolean злыеУ(PlayerEntity ты) {
        for (MobEntity м : this.злые) {
            LivingEntity на;
            if (!м.isAlive() || !this.знает(м) || (на = Threat.наКого(м)) != ты && !(на instanceof BoryaEntity) && !((double)м.distanceTo((Entity)ты) <= 8.0)) continue;
            return true;
        }
        return false;
    }

    static boolean сзади(PlayerEntity ты, MobEntity м) {
        Vec3d взгляд = ты.getRotationVec(1.0f);
        Vec3d до = м.getPos().subtract(ты.getPos());
        double в = Math.hypot(взгляд.x, взгляд.z);
        double д = Math.hypot(до.x, до.z);
        if (в < 1.0E-4 || д < 1.0E-4) {
            return false;
        }
        return (взгляд.x * до.x + взгляд.z * до.z) / (в * д) < Math.cos(Math.toRadians(100.0));
    }

    private void стеречьГлазами(BoryaEntity who) {
        PlayerEntity ты;
        Entity глазам;
        boolean можно;
        MobEntity кого = this.стережёт;
        boolean bl = можно = who.стеречьМожно() && !Foe.лежит(who) && !Faint.лежит(who) && !Follow.наХоду(who);
        if (!(кого == null || кого.isAlive() && !кого.isRemoved() && можно)) {
            кого = null;
        }
        this.пауза = false;
        if (кого != null && this.спокойный(who, кого)) {
            if (this.поглядываетНа != кого) {
                this.поглядываетНа = кого;
                this.поглядываетС = this.сейчас;
            }
            this.пауза = (this.сейчас - this.поглядываетС) % 100L >= 20L;
        } else {
            this.поглядываетНа = null;
        }
        глазам = this.пауза ? null : кого;
        if (this.стережёт == null && можно && this.невидноС >= 0L && this.сейчас - this.невидноС >= 40L && (ты = who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive())) != null && Sights.видноЧасть((Entity)who, (Entity)ты)) {
            глазам = ты;
        }
        who.eyes().стеречь((Entity)глазам);
    }

    private boolean спокойный(BoryaEntity who, MobEntity м) {
        LivingEntity на = Threat.наКого(м);
        if (на instanceof PlayerEntity || на instanceof BoryaEntity || Enemies.шипит(м)) {
            return false;
        }
        return Foe.сидитДома(who) || !this.подходит(м) && ((double)м.distanceTo((Entity)who) > 10.0 || this.сторонился(м));
    }

    public MobEntity неспокойный(BoryaEntity who, double радиус) {
        MobEntity ближний = null;
        double ближе = радиус * радиус;
        for (MobEntity м : this.злые) {
            double даль;
            if (!м.isAlive() || !this.видит(м) || this.спокойный(who, м) || !((даль = м.squaredDistanceTo((Entity)who)) <= ближе)) continue;
            ближе = даль;
            ближний = м;
        }
        return ближний;
    }

    private boolean знаетКого(BoryaEntity who) {
        for (MobEntity м : this.злые) {
            if (!м.isAlive() || м.isRemoved() || м.getWorld() != who.getWorld() || !((double)м.distanceTo((Entity)who) <= 32.0) || !this.знает(м)) continue;
            return true;
        }
        return false;
    }

    public boolean настороже() {
        return this.стережёт != null || this.невидноС >= 0L;
    }

    public String почемуНеСтережёт(BoryaEntity who) {
        MobEntity ближний = null;
        double ближе = Double.MAX_VALUE;
        for (MobEntity м : this.злые) {
            if (!м.isAlive() || м.isRemoved() || м.getWorld() != who.getWorld() || !((double)м.distanceTo((Entity)who) < ближе)) continue;
            ближе = м.distanceTo((Entity)who);
            ближний = м;
        }
        if (ближний == null) {
            return "";
        }
        if (this.пауза && this.стережёт != null) {
            return this.стережёт.getName().getString() + ": спокойный — поглядывает";
        }
        String кто = ближний.getName().getString() + ": ";
        String нельзя = who.почемуНеСтеречь();
        if (!нельзя.isEmpty()) {
            return кто + "нельзя — " + нельзя;
        }
        if (Foe.лежит(who) || Faint.лежит(who)) {
            return кто + "нельзя — лежит";
        }
        if (ближний.isInvisible()) {
            return кто + "невидимый";
        }
        if (ближе > 32.0) {
            return кто + "дальше 32";
        }
        if (!this.знает(ближний)) {
            return кто + "не знает — не видел и не слышал 10 с";
        }
        return Sights.видноЧасть((Entity)who, (Entity)ближний) ? кто + "ещё не выбрал" : кто + "не видно";
    }

    private void выбратьКогоСтеречь(BoryaEntity who) {
        MobEntity лучший = this.стережёт != null && this.годенСтеречь(who, this.стережёт) ? this.стережёт : null;
        double ближе = лучший != null ? (double)лучший.distanceTo((Entity)who) - 3.0 : 32.0;
        for (MobEntity м : this.злые) {
            double даль;
            if (м == лучший || !this.годенСтеречь(who, м) || !((даль = (double)м.distanceTo((Entity)who)) < ближе)) continue;
            ближе = даль;
            лучший = м;
        }
        this.стережёт = лучший;
        if (лучший != null) {
            this.невидноС = -1L;
        } else if (this.знаетКого(who)) {
            if (this.невидноС < 0L) {
                this.невидноС = this.сейчас;
            }
        } else {
            this.невидноС = -1L;
        }
    }

    private boolean годенСтеречь(BoryaEntity who, MobEntity м) {
        return м.isAlive() && !м.isRemoved() && !м.isInvisible() && м.getWorld() == who.getWorld() && (double)м.distanceTo((Entity)who) <= 32.0 && this.знает(м) && Sights.видноЧасть((Entity)who, (Entity)м);
    }

    public MobEntity стережёт() {
        return this.стережёт;
    }

    public void стеречь(MobEntity м) {
        this.стережёт = м;
    }

    public static interface Голос {
        public long mcfriend$звучал();
    }

    public static interface Цель {
        public boolean mcfriend$наИгрока();

        public TargetPredicate mcfriend$условия();
    }
}

