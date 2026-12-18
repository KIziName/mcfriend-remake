/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Появление;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Terrain;
import net.donila.friend.perception.Ears;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Hide;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Survey;
import net.donila.friend.task.Task;
import net.donila.friend.task.Watched;
import net.donila.friend.task.Wood;
import net.donila.friend.task.Блоки;
import net.donila.friend.task.ДелаетВещи;
import net.donila.friend.task.Дорога;
import net.donila.friend.task.КопаетКамень;
import net.donila.friend.task.ПоТоннелю;
import net.donila.friend.task.Постройки;
import net.donila.friend.task.Теснота;
import net.donila.friend.wood.Request;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.event.GameEvent;

final class Follow
implements Task {
    static final int RANK = 10;
    static final int INNER = 2;
    static final int OUTER = 4;
    static final double CLOSE = 4.5;
    static final double REAIM = 3.0;
    static final int CHECK = 10;
    static final int GIVE_UP = 1200;
    static final double МИНУТА_БЛИЖЕ = 30.0;
    static final int REST = 40;
    static final int НЕ_ДОШЁЛ = 3;
    static final int REST_ДОЛГО = 200;
    static final int DOWN = 4;
    static final int UP = 3;
    static final int ПОГЛЯДЕТЬ_ОТ = 100;
    static final int ПОГЛЯДЕТЬ_ДО = 240;
    static final int ГЛЯДИТ_ОТ = 30;
    static final int ГЛЯДИТ_ДО = 60;
    static final int ЗАМЕТИЛ = 40;
    static final double БЕГОМ_ДАЛЬШЕ = 6.0;
    static final int ДОСМОТРЕТЬ = 20;
    static final double ОТСТАЛ_ДАЛЬ = 20.0;
    static final int ОТСТАЛ_ТИКОВ = 60;
    static final long ОТСТАЛ_ПОМНИТ = 6000L;
    static final double ТЫ_ИДЁШЬ = 0.5;
    static final int ТЫ_ШЁЛ_НЕДАВНО = 20;
    static final int ГЛЯНУЛ = 20;
    static final int НЕ_ДОЙТИ_ТИКОВ = 300;
    static final double НЕ_ДОЙТИ_СДВИГ = 3.0;
    static final int НЕ_ДОЙТИ_СМОТРЕТЬ = 20;
    private long неДойтиС = -1L;
    private Vec3d неДойтиГде;
    private boolean неДойтиНаверняка;
    private boolean уТвоихНог;
    private PlayerEntity player;
    private boolean догнать;
    private BlockPos aim;
    private Vec3d aimedFrom;
    private int trip = -1;
    private int walked;
    private double минутаДаль = -1.0;
    private int rest;
    private int неДошёл;
    private int nextCheck;
    private BlockPos лодкаКуда;
    private int лодкаВ = -1073741824;
    private final Survey осмотр = new Survey();
    private int поглядеть;
    private int глядитДо;
    private boolean наВзглядСказал;
    private boolean walking;
    private long отсталС = -1L;
    private Vec3d тыБыл;
    private int тыШёлТик = -1000;
    private Vec3d глянулКуда;
    private int глянулДо;
    static final double ПОВОДОК_ПЕРВЫЕ_ДНИ = 16.0;
    static final double ПОВОДОК_ТРЕНИРОВКА = 8.0;
    static final long ОТПУСТИТЬ_ТИКОВ = 600L;
    static final double ОТПУСТИТЬ_ДАЛЬ = 32.0;
    static final int ОТПУСТИТЬ_ВНИЗ = 5;
    private boolean просит;
    private int просилТик = -1000;
    static final double ТОННЕЛЬ_ДАЛЬ = 16.0;
    static final double ИДЁШЬ_НА_НЕГО = 2.0;
    static final int ВПЕРЁД = 3;
    static final int ТОННЕЛЬ_КОЛЬЦО = 3;
    static final double ТОННЕЛЬ_БЛИЖЕ = 3.5;
    static final int ИДЁШЬ_НА_НЕГО_ШАГОВ = 2;
    static final int ВБОК_ДАЛЬ = 4;
    static final int СБОКУ_ДОЛЬШЕ = 60;
    private BlockPos сбоку;
    private int сбокуДо;
    private Vec3d тыБылВТоннеле;
    private int тыБылТик;
    private int назадДо;
    private int назадВ;
    private final LongArrayList тыЛомал = new LongArrayList();
    static final int КОПАЕШЬ_ЛОМОК = 3;
    static final int КОПАЕШЬ_ЗА = 200;
    static final double ШИРОКО_БЛИЖЕ = 7.0;
    static final int ШИРОКО_ОТ = 4;
    static final int ШИРОКО_ДО = 6;
    private boolean подЗемлёй;
    private int впередиДо;
    private boolean тыНаВоде;
    private boolean видит = true;
    private int видитПроверял = -1000;
    static final int ВИДИТ_РАЗ_В = 10;
    private long неРядомС = -1L;
    private BlockPos столбБыл;
    private int nextLook;

    Follow() {
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    static boolean наХоду(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof Follow)) return false;
        Follow дело = (Follow)task;
        if (дело.догнать) return false;
        if (дело.walking) {
            if (дело.mine(who)) return true;
        }
        if (who.age - дело.тыШёлТик > 20) return false;
        return true;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    static boolean стоитСТобой(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof Follow)) return false;
        Follow дело = (Follow)task;
        if (дело.догнать) return false;
        if (Follow.наХоду(who)) return false;
        return true;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    static boolean самСтоит(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof Follow)) return false;
        Follow дело = (Follow)task;
        if (дело.догнать) return false;
        if (!дело.walking) return true;
        if (дело.mine(who)) return false;
        return true;
    }

    @Override
    public String name() {
        return "ходить за мной";
    }

    @Override
    public int rank() {
        return 10;
    }

    boolean стоитРядом(BoryaEntity who) {
        if (this.ведётВТоннеле(who)) {
            return false;
        }
        if (!this.walking && !this.догнать) {
            return true;
        }
        return !this.догнать && this.player != null && (double)who.distanceTo((Entity)this.player) <= 4.5;
    }

    @Override
    public String doing() {
        if (this.rest > 0) {
            return "пережидает";
        }
        if (this.догнать) {
            return "догоняет тебя";
        }
        return this.walking ? "идёт за тобой" : "рядом";
    }

    private boolean заТобой(BoryaEntity who) {
        if (who.switched("ходить за мной")) {
            return true;
        }
        if (who.вПутиДомой()) {
            return false;
        }
        if (this.вТоннеле(who) && !Follow.дроваПоПросьбе(who) && !(who.tasks().current() instanceof КопаетКамень)) {
            return true;
        }
        if (who.age - this.просилТик >= 20) {
            this.просилТик = who.age;
            this.просит = Tiredness.отдыхает(who) && !Sleep.естьГдеЛечь(who);
        }
        return this.просит;
    }

    private static boolean дроваПоПросьбе(BoryaEntity who) {
        Request р = who.дрова();
        return р != null && (р.идёт() || Wood.отдастСейчас(who));
    }

    private boolean вТоннеле(BoryaEntity who) {
        return this.player != null && who.тесно() && (double)who.distanceTo((Entity)this.player) <= 16.0;
    }

    public boolean ведётВТоннеле(BoryaEntity who) {
        return who.age < this.впередиДо && this.walking;
    }

    private boolean вперёдВТоннеле(BoryaEntity who) {
        BlockPos цель;
        int доНего;
        boolean отНего;
        if (!this.вТоннеле(who)) {
            this.тыБылВТоннеле = null;
            this.впередиДо = 0;
            this.сбоку = null;
            return false;
        }
        boolean ведёт = who.age < this.впередиДо && this.walking && this.mine(who);
        Vec3d ты = this.player.getPos();
        if (this.тыБылВТоннеле != null && who.age - this.тыБылТик < 5) {
            return ведёт;
        }
        Vec3d был = this.тыБылВТоннеле;
        this.тыБылВТоннеле = ты;
        this.тыБылТик = who.age;
        if (был == null || this.walking && !ведёт) {
            return ведёт;
        }
        if (ведёт && this.сбоку != null) {
            if (who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)this.сбоку)) > 0.7 && who.age < this.сбокуДо) {
                this.впередиДо = who.age + 40;
                return true;
            }
            McFriend.LOGGER.info("Боря: в тоннеле встал сбоку, {} — пропускаю тебя", this.сбоку.toShortString());
            this.сбоку = null;
            who.stop();
            this.walking = false;
            this.впередиДо = 0;
            return false;
        }
        Vec3d кНему = who.getPos().subtract(ты).multiply(1.0, 0.0, 1.0);
        Vec3d шаг = ты.subtract(был).multiply(1.0, 0.0, 1.0);
        boolean идёшь = шаг.length() >= 0.2;
        boolean bl = отНего = идёшь && кНему.length() > 0.001 && шаг.normalize().dotProduct(кНему.normalize()) < -0.3;
        if (ведёт && (!идёшь || отНего)) {
            McFriend.LOGGER.info("Боря: в тоннеле ты встал — встал и я");
            who.stop();
            this.walking = false;
            this.впередиДо = 0;
            return false;
        }
        if (!идёшь || шаг.dotProduct(кНему) <= 0.0 || кНему.length() > 4.5) {
            return ведёт;
        }
        if (ведёт && this.aim != null && who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)this.aim)) > 1.5) {
            this.впередиДо = who.age + 40;
            return true;
        }
        double рост = who.getHeight();
        BlockPos твоя = ПоТоннелю.клетка(who.getWorld(), this.player.getBlockPos(), рост);
        BlockPos его = ПоТоннелю.клетка(who.getWorld(), who.getBlockPos(), рост);
        ПоТоннелю дорога = твоя == null || его == null ? null : ПоТоннелю.от(who.getWorld(), твоя, его, рост);
        int n = доНего = дорога == null ? -1 : дорога.шагов(его);
        if (доНего < 0 || доНего > (ведёт ? 3 : 2)) {
            return ведёт;
        }
        List<BlockPos> путь = дорога.путьМимо(шаг);
        int он = путь.indexOf(его);
        if (он < 0 || он >= путь.size() - 1) {
            if (ведёт) {
                who.stop();
                this.walking = false;
            }
            this.впередиДо = 0;
            return false;
        }
        BlockPos сбоку = дорога.сбоку(путь, он, 4);
        BlockPos blockPos = цель = сбоку != null ? сбоку : путь.get(Math.min(он + 3, путь.size() - 1));
        if (сбоку != null) {
            McFriend.LOGGER.info("Боря: в тоннеле ты идёшь на меня — отхожу в сторону, {}, пропущу тебя", сбоку.toShortString());
        } else if (!ведёт) {
            McFriend.LOGGER.info("Боря: в тоннеле ты идёшь на меня — иду к выходу первым, {}", цель.toShortString());
        }
        who.hurry(false);
        who.WalkTo(цель);
        this.aim = цель;
        this.aimedFrom = ты;
        this.trip = who.trip();
        this.walking = true;
        this.walked = 0;
        this.минутаДаль = this.player != null ? (double)who.distanceTo((Entity)this.player) : -1.0;
        this.nextCheck = who.age + 10;
        this.впередиДо = who.age + 40;
        this.сбоку = сбоку;
        this.сбокуДо = who.age + 60;
        return true;
    }

    private boolean глазаВТоннеле(BoryaEntity who) {
        Ears.Звук звук;
        if (!this.вТоннеле(who) || this.walking) {
            return false;
        }
        long мир = who.getWorld().getTime();
        while ((звук = who.уши().взять(мир, з -> з.кто() == this.player && з.это((RegistryEntry.Reference<GameEvent>)GameEvent.BLOCK_DESTROY) && з.где().distanceTo(who.getEyePos()) <= 8.0)) != null) {
            this.тыЛомал.add(мир);
        }
        while (!this.тыЛомал.isEmpty() && мир - this.тыЛомал.getLong(0) > 200L) {
            this.тыЛомал.removeLong(0);
        }
        if (this.тыЛомал.size() >= 3) {
            who.присесть(true);
        } else if (this.тыЛомал.isEmpty()) {
            who.присесть(false);
        }
        int сейчас = who.age;
        if (this.назадВ == 0) {
            this.назадВ = сейчас + this.между(who, 60, 120);
        }
        if (сейчас >= this.назадВ) {
            Vec3d отТебя = who.getPos().subtract(this.player.getPos()).multiply(1.0, 0.0, 1.0);
            if (отТебя.length() > 0.001) {
                who.eyes().смотреть(who.getEyePos().add(отТебя.normalize().multiply(8.0)), false);
                this.назадДо = сейчас + this.между(who, 25, 40);
            }
            this.назадВ = сейчас + this.между(who, 80, 140);
        }
        return сейчас < this.назадДо;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        this.look(who);
        if (this.player == null) {
            return false;
        }
        if (who.шахта().нельзяЗаТобой()) {
            return false;
        }
        // Пока есть заказ /строй, Боря строит, а не ходит следом. Раньше
        // Follow ранга 10 перебивал Строит ранга 3, и стройка стояла, пока
        // игрок не подходил и не бросал блоки.
        if (who.стройки().первый() != null) {
            return false;
        }
        // Активный заказ «добудь блоки» тоже важнее следования.
        if (who.заказДобычи().активен()) {
            return false;
        }
        if (who.вПутиДомой()) {
            return false;
        }
        if (!who.switched("ходить за мной") && Wood.отдастСейчас(who)) {
            return false;
        }
        if (who.свояШахта().вПоходе()) {
            return false;
        }
        if (this.заТобой(who)) {
            if (Блоки.копаетРядомСТобой(who) && !Блоки.тыУшёл(who)) {
                return false;
            }
            if (КопаетКамень.копаетРядомСТобой(who) && !КопаетКамень.тыУшёл(who) || who.запасДерева().делатьРядом() || ДелаетВещи.делаетРядомСТобой(who) && !ДелаетВещи.тыУшёл(who)) {
                return false;
            }
            if (Hide.сТобойПрячется(who)) {
                return false;
            }
            return !Sleep.пораСпать(who);
        }
        if (Блоки.тыУшёл(who) || КопаетКамень.тыУшёл(who)) {
            return !Sleep.пораСпать(who);
        }
        Task сейчас = who.tasks().current();
        double поводок = who.шахта().встретить(who) ? 4.5 : (this.подЗемлёй ? 7.0 : (who.шахта().сам().тренировочнаяНочь(who) ? 8.0 : (Появление.первыеДни(who.getWorld()) ? 16.0 : 32.0)));
        return !(сейчас != null && !(сейчас instanceof NothingToDo) || who.уДома() || !((double)who.distanceTo((Entity)this.player) > поводок) || who.погода().вУкрытии() || who.погода().вСухомУДождя() && who.getWorld().hasRain(this.player.getBlockPos().up()) || Sleep.пораСпать(who) || who.запасБлоков().держитТут(who.getWorld().getTime()) || who.роща().держит(who.getWorld().getTime()));
    }

    @Override
    public void begin(BoryaEntity who) {
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.walked = 0;
        this.минутаДаль = -1.0;
        this.rest = 0;
        this.неДошёл = 0;
        this.nextCheck = 0;
        this.walking = false;
        this.неДойтиС = -1L;
        this.неДойтиНаверняка = false;
        this.неРядомС = -1L;
        this.уТвоихНог = false;
        this.догнать = !this.заТобой(who);
        this.поглядеть = 0;
        this.глядитДо = 0;
        this.отсталС = -1L;
        this.глянулКуда = null;
        this.лодкаКуда = null;
        this.лодкаВ = -1073741824;
        if (this.догнать) {
            McFriend.LOGGER.info("Боря: догоняю тебя — ты в {} бл", String.format("%.0f", Float.valueOf(who.distanceTo((Entity)this.player))));
        } else {
            McFriend.LOGGER.info("Боря: иду за тобой");
        }
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    @Override
    public boolean done(BoryaEntity who) {
        if (this.player == null) return true;
        if (who.шахта().нельзяЗаТобой()) {
            return true;
        }
        if (this.заТобой(who)) {
            if (Sleep.пораСпать(who)) return true;
            if (who.запасБлоков().можноРядом()) return true;
            if (who.запасДерева().камняРядом()) return true;
            if (who.запасДерева().делатьРядом()) return true;
            if (!Hide.сТобойПрячется(who)) return false;
            return true;
        }
        if (this.плывётСТобой(who) && !Sleep.пораСпать(who)) {
            return false;
        }
        if (!this.догнать) return true;
        if ((double)who.distanceTo((Entity)this.player) <= (this.подЗемлёй && !this.вТоннеле(who) ? 7.0 : 4.5)) return true;
        if (!Sleep.пораСпать(who)) return false;
        return true;
    }

    private boolean плывётСТобой(BoryaEntity who) {
        return this.тыНаВоде && Follow.мокрый(who) && !Tiredness.устал(who);
    }

    private static boolean мокрый(BoryaEntity who) {
        return who.isTouchingWater() || Terrain.wet((BlockView)who.getWorld(), who.getBlockPos()) || Terrain.wet((BlockView)who.getWorld(), who.getBlockPos().down());
    }

    private BlockPos водаНадТобой(BoryaEntity who) {
        BlockPos ноги = this.player.getBlockPos();
        for (BlockPos вода : List.of(ноги, ноги.down())) {
            if (!Terrain.wet((BlockView)who.getWorld(), вода)) continue;
            BlockPos верх = вода;
            while (Terrain.wet((BlockView)who.getWorld(), верх.up())) {
                верх = верх.up();
            }
            return верх;
        }
        return null;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.mine(who)) {
            who.stop();
        }
        who.hurry(false);
        who.догоняет(false);
        who.вплавь(false);
        who.строить(false);
        this.осмотр.сброс(who);
        Gaze.отпустить(who, this.player);
        Gaze.отпустить(who, this.глянулКуда);
        this.глянулКуда = null;
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.walking = false;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.player != null && this.player.getWorld() != who.getWorld()) {
            McFriend.LOGGER.info("Боря: ты в другом мире — к тебе не иду");
            this.player = null;
            this.nextLook = who.age;
        }
        this.look(who);
        if (this.player == null) {
            return;
        }
        if (this.сЛодкой(who)) {
            return;
        }
        if (this.догнать && this.заТобой(who)) {
            this.догнать = false;
        }
        if (this.плывётСТобой(who) || this.тыНаВоде) {
            who.вплавьДо(who.getWorld().getTime() + 40L);
        }
        if (this.отстал(who)) {
            return;
        }
        if (this.отпустить(who)) {
            return;
        }
        if (!this.догнать && Wood.помочьПоКнопке(who)) {
            return;
        }
        if (!this.вперёдВТоннеле(who)) {
            this.ноги(who);
        }
        this.заметить(who);
        this.глаза(who);
    }

    private void заметить(BoryaEntity who) {
        if (!Follow.наХоду(who)) {
            return;
        }
        Vec3d туда = Foe.заметилНаБегу(who, this);
        if (туда != null && !this.взглядДержат(who)) {
            this.глянулКуда = Gaze.вПределахЗрачков(who, туда);
            this.глянулДо = who.age + 20;
            this.осмотр.сброс(who);
            who.eyes().глянуть(this.глянулКуда);
        }
    }

    private boolean взглядДержат(BoryaEntity who) {
        return who.оДожде().держитВзгляд() || who.вода().мнётся() || !"НЕТ".equals(who.вода().наБерегу());
    }

    private boolean отпустить(BoryaEntity who) {
        if (this.догнать || !who.switched("ходить за мной")) {
            return false;
        }
        long сейчас = who.getWorld().getTime();
        if (who.шахта().заперта() || who.заМнойДалеко()) {
            who.заМнойОтсюда(this.player.getBlockPos(), сейчас);
            return false;
        }
        BlockPos где = who.заМнойМесто();
        if (где == null || Math.hypot(this.player.getX() - (double)где.getX(), this.player.getZ() - (double)где.getZ()) > 32.0) {
            who.заМнойОтсюда(this.player.getBlockPos(), сейчас);
            return false;
        }
        if (OpenSkills.шахта()) {
            if (this.player.getBlockY() > где.getY()) {
                who.заМнойОтсюда(new BlockPos(где.getX(), this.player.getBlockY(), где.getZ()), who.заМнойС());
                где = who.заМнойМесто();
            }
            if (где.getY() - this.player.getBlockY() >= 5) {
                who.заМнойОтсюда(this.player.getBlockPos(), сейчас);
                return false;
            }
        }
        if (сейчас - who.заМнойС() < 600L) {
            return false;
        }
        who.flip("ходить за мной", false);
        Remark.сказать(who, Lines.ЗА_МНОЙ_ХВАТИТ, this);
        McFriend.LOGGER.info("Боря: ты остановился — «иди за мной» выключилась, живу рядом сам");
        return true;
    }

    private boolean отстал(BoryaEntity who) {
        if (this.догнать || !who.switched("ходить за мной") || !Tiredness.шагом(who) || (double)who.distanceTo((Entity)this.player) <= 20.0 || who.шахта().заперта() || who.заМнойДалеко()) {
            this.отсталС = -1L;
            return false;
        }
        long сейчас = who.getWorld().getTime();
        if (this.отсталС < 0L) {
            this.отсталС = сейчас;
            return false;
        }
        if (сейчас - this.отсталС < 60L) {
            return false;
        }
        this.отсталС = -1L;
        who.flip("ходить за мной", false);
        who.скажуКогдаПодойдёшь(Lines.ОТСТАЛ, this.player, 6000L);
        this.player.sendMessage((Text)Text.translatable((String)"mcfriend.follow.tired", (Object[])new Object[]{who.getBlockX(), who.getBlockY(), who.getBlockZ()}), false);
        McFriend.LOGGER.info("Боря: ты убежал — отстал, за тобой больше не иду (ты в {} бл)", String.format(Locale.ROOT, "%.0f", Float.valueOf(who.distanceTo((Entity)this.player))));
        return true;
    }

    private void ноги(BoryaEntity who) {
        double away = who.distanceTo((Entity)this.player);
        this.сверитьДорогу(who, away);
        if (this.rest > 0) {
            --this.rest;
            return;
        }
        if (this.рядом(who, away)) {
            this.неДошёл = 0;
            this.arrived(who);
            return;
        }
        if (this.walking && !this.mine(who) && this.aim != null && who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)this.aim)) > 1.5) {
            this.неДойтиОтсюда(who);
            this.pause(who);
            if (++this.неДошёл >= 3) {
                this.rest = 200;
            }
            return;
        }
        if (this.walking && this.mine(who)) {
            this.onTheWay(who);
            return;
        }
        this.aimAt(who);
    }

    private void глаза(BoryaEntity who) {
        if (this.взглядДержат(who)) {
            return;
        }
        if (this.глянулКуда != null) {
            if (who.age < this.глянулДо) {
                return;
            }
            Gaze.отпустить(who, this.глянулКуда);
            this.глянулКуда = null;
        }
        if (this.walking && this.mine(who)) {
            this.наТебя(who);
            return;
        }
        int сейчас = who.age;
        Watched взгляд = who.watched();
        if (взгляд.смотрит() && взгляд.кто() == this.player && взгляд.копилка() >= 40) {
            this.глядитДо = Math.max(this.глядитДо, сейчас + 20);
            if (!this.наВзглядСказал && взгляд.копилка() >= 120) {
                this.наВзглядСказал = true;
                Remark.сказать(who, Lines.УСТАВИЛСЯ, this);
            }
        } else if (взгляд.копилка() < 40) {
            this.наВзглядСказал = false;
        }
        if (this.поглядеть == 0) {
            this.поглядеть = сейчас + this.между(who, 100, 240);
        }
        if (сейчас >= this.поглядеть) {
            this.глядитДо = Math.max(this.глядитДо, сейчас + this.между(who, 30, 60));
            this.поглядеть = сейчас + this.между(who, 100, 240);
        }
        if (сейчас < this.глядитДо) {
            this.наТебя(who);
            return;
        }
        Gaze.отпустить(who, this.player);
        if (this.глазаВТоннеле(who)) {
            return;
        }
        this.осмотр.tick(who);
    }

    private void наТебя(BoryaEntity who) {
        if (!this.видитТебя(who)) {
            Gaze.отпустить(who, this.player);
            if (!this.walking) {
                this.осмотр.tick(who);
            } else {
                this.осмотр.сброс(who);
            }
            return;
        }
        this.осмотр.сброс(who);
        Gaze.глазами(who, (Entity)this.player);
    }

    private boolean видитТебя(BoryaEntity who) {
        if (who.age - this.видитПроверял >= 10 || who.age < this.видитПроверял) {
            this.видитПроверял = who.age;
            this.видит = this.player != null && Sights.видитТебя((Entity)who, (Entity)this.player);
        }
        return this.видит;
    }

    private int между(BoryaEntity who, int least, int most) {
        return least + who.getRandom().nextInt(most - least + 1);
    }

    private void arrived(BoryaEntity who) {
        if (this.walking) {
            if (this.mine(who)) {
                who.stop();
            }
            who.hurry(false);
            who.догоняет(false);
            this.walking = false;
            this.aim = null;
            this.aimedFrom = null;
            this.trip = -1;
        }
    }

    private void onTheWay(BoryaEntity who) {
        if (++this.walked > 1200) {
            double даль = who.distanceTo((Entity)this.player);
            if (this.минутаДаль >= 0.0 && this.минутаДаль - даль >= 30.0) {
                McFriend.LOGGER.info("Боря: минуту иду за тобой, стал ближе на {} бл — иду дальше", ((int)(this.минутаДаль - даль)));
                this.walked = 0;
                this.минутаДаль = даль;
            } else {
                McFriend.LOGGER.info("Боря: за тобой не поспеть, пережду (за минуту ближе на {} бл)", (this.минутаДаль >= 0.0 ? String.valueOf((int)(this.минутаДаль - даль)) : "?"));
                this.pause(who);
                return;
            }
        }
        if (who.age < this.nextCheck) {
            return;
        }
        this.nextCheck = who.age + 10;
        if (this.aimedFrom != null && this.player.getPos().squaredDistanceTo(this.aimedFrom) > 9.0) {
            this.aimAt(who);
        }
    }

    // Хозяин в лодке: Боря садится в ту же лодку, а не плывёт следом (issue #45).
    private boolean сЛодкой(BoryaEntity who) {
        Entity транспорт = this.player.getVehicle();
        if (транспорт != null && Compat.createТранспорт(транспорт)) {
            if (who.hasVehicle()) {
                return true;
            }
            if (who.squaredDistanceTo(транспорт) <= 25.0 && who.startRiding(транспорт, true)) {
                return true;
            }
            if (who.age - this.лодкаВ >= 20 || this.лодкаКуда == null || транспорт.getBlockPos().getSquaredDistance((Vec3i)this.лодкаКуда) > 2.25) {
                this.лодкаКуда = транспорт.getBlockPos();
                who.WalkTo(this.лодкаКуда);
                this.лодкаВ = who.age;
            }
            return true;
        }
        if (транспорт instanceof BoatEntity лодка) {
            if (who.hasVehicle()) {
                return true;
            }
            if (who.squaredDistanceTo(лодка) <= 6.25) {
                who.startRiding(лодка, true);
                return true;
            }
            if (who.age - this.лодкаВ >= 20 || this.лодкаКуда == null || лодка.getBlockPos().getSquaredDistance((Vec3i)this.лодкаКуда) > 2.25) {
                this.лодкаКуда = лодка.getBlockPos();
                who.WalkTo(this.лодкаКуда);
                this.лодкаВ = who.age;
            }
            return true;
        }
        if (who.getVehicle() instanceof BoatEntity) {
            who.stopRiding();
        }
        return false;
    }

    private BlockPos тыСтоишь(BoryaEntity who) {
        BlockPos ноги = this.player.getBlockPos();
        if (this.player.isOnGround() || Follow.летит(this.player) || this.player.isTouchingWater() || this.player.isClimbing() || this.player.hasVehicle()) {
            return ноги;
        }
        return Terrain.footing((BlockView)who.getWorld(), ноги, this.player.getHeight());
    }

    private double тыВысота(BoryaEntity who) {
        BlockPos где = this.тыСтоишь(who);
        return где.equals(this.player.getBlockPos()) ? this.player.getY() : Terrain.footHeight((BlockView)who.getWorld(), где);
    }

    private void aimAt(BoryaEntity who) {
        boolean наХоду;
        BlockPos тыСтоишь = this.тыСтоишь(who);
        Vec3d ты = this.player.getPos();
        BlockPos вода = Tiredness.устал(who) ? null : this.водаНадТобой(who);
        BlockPos spot = Follow.мокрый(who) ? вода : null;
        Predicate<BlockPos> вровень = Теснота.подЗемлёй(who.getWorld(), who.getBlockPos()) ? this.вровень(who).and(место -> !Теснота.подСталактитом(who.getWorld(), место)).and(место -> !Постройки.уСпавнера(who, место)) : this.вровень(who);
        boolean столбом = false;
        if (spot == null && this.вТоннеле(who)) {
            spot = Spots.near((BlockView)who.getWorld(), Spots.of(who.getWorld()), тыСтоишь, 2, 3, 4, 3, who.getBlockPos(), who.getHeight(), вровень);
        }
        if (spot == null && this.подЗемлёй && !this.вТоннеле(who)) {
            spot = Spots.near((BlockView)who.getWorld(), Spots.of(who.getWorld()), тыСтоишь, 4, 6, 4, 3, who.getBlockPos(), who.getHeight(), место -> Vec3d.ofBottomCenter((Vec3i)место).distanceTo(ты) <= 7.0 && вровень.test((BlockPos)место));
        }
        if (spot == null) {
            spot = Spots.near((BlockView)who.getWorld(), Spots.of(who.getWorld()), тыСтоишь, 2, 4, 4, 3, who.getBlockPos(), who.getHeight(), место -> Vec3d.ofBottomCenter((Vec3i)место).distanceTo(ты) <= 4.5 && вровень.test((BlockPos)место));
        }
        if (spot == null) {
            spot = Spots.near((BlockView)who.getWorld(), Spots.of(who.getWorld()), тыСтоишь, 2, 4, 4, 3, who.getBlockPos(), who.getHeight(), вровень);
        }
        if (spot == null) {
            spot = Spots.near((BlockView)who.getWorld(), Spots.of(who.getWorld()), тыСтоишь, 1, 4, 4, 3, who.getBlockPos(), who.getHeight(), вровень);
        }
        if (spot == null && Постройки.уСпавнера(who, тыСтоишь)) {
            this.pause(who);
            return;
        }
        if (spot == null) {
            spot = вода;
        }
        if (spot == null) {
            this.неДойтиОтсюда(who);
            spot = this.столбКТебе(who);
            столбом = spot != null;
        }
        boolean bl = this.уТвоихНог = spot != null && spot.equals(who.getBlockPos());
        if (spot == null || this.уТвоихНог) {
            this.pause(who);
            return;
        }
        who.hurry(true);
        who.догоняет((double)who.distanceTo((Entity)this.player) > 6.0 || this.player.isSprinting());
        who.вплавь(true);
        // Если ты в воде, Боря плывёт за тобой, а не строит мост из блоков.
        who.строить(!this.тыНаВоде);
        boolean bl2 = наХоду = this.walking && this.mine(who) && who.перецелиться(spot, столбом);
        if (!наХоду) {
            if (столбом) {
                who.sendToExact(spot);
            } else {
                who.WalkTo(spot);
            }
        }
        this.aim = spot;
        this.aimedFrom = this.player.getPos();
        this.trip = who.trip();
        this.walking = true;
        this.walked = 0;
        this.минутаДаль = who.distanceTo((Entity)this.player);
        this.nextCheck = who.age + 10;
    }

    private void сверитьДорогу(BoryaEntity who, double away) {
        if (this.рядом(who, away) || this.уТвоихНог) {
            this.неДойтиС = -1L;
            this.неДойтиНаверняка = false;
            this.неРядомС = -1L;
            return;
        }
        // Обход дороги — до 512 клеток и десятки тысяч чтений блоков.
        // Раз в 20 тиков это тяжело для сервера; 3 секунды для проверки
        // «есть ли вообще дорога» ни на что не влияет.
        if (who.age % 60 == 0) {
            Дорога.Ответ дорога = Дорога.спросить(who, this.player);
            if (дорога == Дорога.Ответ.НЕТ) {
                this.неДойтиОтсюда(who);
                this.неДойтиНаверняка = true;
            } else if (дорога == Дорога.Ответ.ЕСТЬ && this.неДойтиНаверняка) {
                this.неДойтиС = -1L;
                this.неДойтиНаверняка = false;
            }
        }
        if (this.неДойтиС >= 0L && !this.неДойтиНаверняка && who.getPos().distanceTo(this.неДойтиГде) > 3.0) {
            this.неДойтиС = -1L;
        }
        long сейчас = who.getWorld().getTime();
        if (away <= 8.0 || !Теснота.подЗемлёй(who.getWorld(), who.getBlockPos()) && !Теснота.подЗемлёй(who.getWorld(), this.player.getBlockPos())) {
            this.неРядомС = -1L;
        } else if (this.неРядомС < 0L) {
            this.неРядомС = сейчас;
        } else if (сейчас - this.неРядомС >= 300L) {
            if (this.неДойтиС < 0L || this.неДойтиС > this.неРядомС) {
                this.неДойтиС = this.неРядомС;
                this.неДойтиГде = who.getPos();
                McFriend.LOGGER.info("Боря: под землёй дорога к тебе дольше {} с — как «дороги нет», телепорт", 15);
            }
            this.неДойтиНаверняка = true;
        }
    }

    private BlockPos столбКТебе(BoryaEntity who) {
        if (!who.естьЧемСтроить() || Follow.летит(this.player)) {
            return null;
        }
        BlockPos ты = this.тыСтоишь(who);
        BlockPos лучшее = null;
        double ближе = Double.MAX_VALUE;
        for (Direction сторона : Direction.Type.HORIZONTAL) {
            BlockPos к = ты.offset(сторона);
            boolean пусто = true;
            int y = 0;
            while ((double)y < Math.ceil(who.getHeight()) && пусто) {
                BlockPos клетка = к.up(y);
                пусто = who.getWorld().getBlockState(клетка).getCollisionShape((BlockView)who.getWorld(), клетка).isEmpty() && who.getWorld().getFluidState(клетка).isEmpty();
                ++y;
            }
            double д = к.getSquaredDistance((Vec3i)who.getBlockPos());
            if (!пусто || !(д < ближе)) continue;
            ближе = д;
            лучшее = к;
        }
        if (лучшее != null && !лучшее.equals(this.столбБыл)) {
            McFriend.LOGGER.info("Боря: места у тебя нет — строю столб к тебе, в {}", лучшее.toShortString());
        }
        this.столбБыл = лучшее;
        return лучшее;
    }

    private boolean рядом(BoryaEntity who, double away) {
        double d = this.вТоннеле(who) ? 3.5 : (this.подЗемлёй ? 7.0 : 4.5);
        if (away > d) {
            return false;
        }
        if (!who.естьЧемСтроить() || Follow.летит(this.player)) {
            return true;
        }
        return who.isOnGround() && this.вровень(who).test(who.getBlockPos());
    }

    private Predicate<BlockPos> вровень(BoryaEntity who) {
        double ты = this.тыВысота(who);
        return who.естьЧемСтроить() && !Follow.летит(this.player) ? место -> (double)место.getY() > ты - 1.0 : место -> true;
    }

    private static boolean летит(PlayerEntity ты) {
        return ты.getAbilities().flying || ты.isFallFlying();
    }

    private void неДойтиОтсюда(BoryaEntity who) {
        if (this.неДойтиС < 0L) {
            this.неДойтиС = who.getWorld().getTime();
            this.неДойтиГде = who.getPos();
            McFriend.LOGGER.info("Боря: дороги к тебе нет, через {} с телепорт", 15);
        }
    }

    boolean неДойти(BoryaEntity who) {
        return this.неДойтиС >= 0L && who.getWorld().getTime() - this.неДойтиС >= 300L;
    }

    private void pause(BoryaEntity who) {
        if (this.mine(who)) {
            who.stop();
        }
        who.hurry(false);
        who.догоняет(false);
        this.walking = false;
        this.aim = null;
        this.aimedFrom = null;
        this.trip = -1;
        this.rest = 40;
    }

    private boolean mine(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private void look(BoryaEntity who) {
        if (who.age < this.nextLook) {
            return;
        }
        this.nextLook = who.age + 10;
        this.player = who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 64.0, entity -> EntityPredicates.EXCEPT_SPECTATOR.test(entity) && entity.isAlive());
        if (who.хозяин() != null) {
            PlayerEntity хозяин = who.getWorld().getPlayerByUuid(who.хозяин());
            if (хозяин != null && !хозяин.isSpectator() && хозяин.isAlive() && хозяин.squaredDistanceTo(who) <= 4096.0) {
                this.player = хозяин;
            } else {
                this.player = null;
            }
        }
        // Если хозяин есть, но далеко, идти за чужим игроком нельзя: раньше
        // Боря цеплялся за первого, кто окажется рядом, и «строил маршрут»
        // к нему вместо хозяина (issue #10).
        if (this.player == null && who.хозяин() == null && !who.былРядом()) {
            this.player = who.свойРядом(-1.0);
        }
        this.тыНаВоде = this.player != null && this.водаНадТобой(who) != null;
        boolean bl = this.подЗемлёй = this.player != null && Теснота.подЗемлёй(who.getWorld(), this.player.getBlockPos());
        if (this.player != null) {
            Vec3d где = this.player.getPos();
            if (this.тыБыл != null && где.distanceTo(this.тыБыл) > 0.5) {
                this.тыШёлТик = who.age;
            }
            this.тыБыл = где;
        }
    }
}

