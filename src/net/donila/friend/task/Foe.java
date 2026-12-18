/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.debug.Откуда;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.face.Aim;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Terrain;
import net.donila.friend.perception.Ears;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Boom;
import net.donila.friend.task.Breach;
import net.donila.friend.task.Bunker;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Faint;
import net.donila.friend.task.Fallen;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Pillar;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Task;
import net.donila.friend.task.Threat;
import net.donila.friend.task.Wood;
import net.donila.friend.task.ЗлойВШахте;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.Постройки;
import net.donila.friend.task.СамВШахту;
import net.donila.friend.task.Снаряжение;
import net.donila.friend.task.Уверенность;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.Difficulty;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

public final class Foe
implements Task {
    static final int RANK = 55;
    static final double ОПАСНО_БЛИЖЕ = 16.0;
    static final double ПЯТИТСЯ = 20.0;
    static final double ПЯТИТСЯ_ДО = 22.0;
    static final double БЕЖАТЬ = 10.0;
    static final double К_ТЕБЕ = 32.0;
    static final double ДОМ = 100.0;
    static final double ДОМ_САМ = 30.0;
    public static double домСамПроводы = 30.0;
    public static double домСам = 100.0;
    static final int ТЫ_БЕЖИШЬ = 20;
    static final double ТЫ_БЕЖИШЬ_ШАГ = 2.4;
    static final int НА_СТОН = 25;
    static final int ДОМА_ГЛЯДИТ = 50;
    static final double СТОН_УГОЛ = 70.0;
    static final int ДОМА_ДАЛЬ = 12;
    static final double КРИЧИТ_БЛИЖЕ = 7.0;
    static final int ТУТ_ЖДЁТ = 40;
    static final int ТУТ_НЕДАВНО = 100;
    static final double ОТКОПАЛ_БЛИЖЕ = 8.0;
    static final int ВЫШЕЛ_ИДЁТ = 100;
    static final int УЗНАЛ_ЗЛЫХ = 10;
    static final double УШЁЛ_ОТ_НОРЫ = 10.0;
    static final double РЯДОМ_С_ТОБОЙ = 8.0;
    static final int ГЛЯДИТ = 30;
    static final int УДИВИЛСЯ = 12;
    static final int ОГЛЯДЫВАЕТСЯ = 30;
    static final int ДОСМОТРЕТЬ = 6;
    static final double БЕЖАТЬ_СРАЗУ = 8.0;
    static final double ВПЛОТНУЮ = 3.0;
    static final int ПЯТИТЬСЯ_ТИКОВ = 200;
    static final int ТИШИНА = 200;
    static final double ЗА_СПИНОЙ = 2.0;
    static final int ЗА_СПИНОЙ_ВЫСОТА = 1;
    static final double ДОШЁЛ = 1.6;
    static final double ОТСТАЛ = 3.0;
    static final int СПОКОЙНО = 40;
    static final int СПОКОЙНО_УБИТ = 20;
    static final int ЗА_СПИНОЙ_ГОВОРИТ = 100;
    static final int ПРОЧЬ = 14;
    static final double[] ПРОЧЬ_ВЕЕР = new double[]{0.0, 0.5, -0.5, 1.0, -1.0, 1.5, -1.5, 2.0, -2.0};
    static final int ПРОЧЬ_ВЫСОТА = 8;
    static final int ПРОЧЬ_ДУМАЕТ = 10;
    static final int ПРОЧЬ_ДУМАЕТ_ДО = 80;
    static final double СТОЛБ_ОТРЫВ = 8.0;
    static final int ДОМ_НЕ_ДОВЕРЯЕТ = 1200;
    static final int ДОМОЙ_ТИКОВ = 600;
    static final int ДВЕРЬ_ТИКОВ = 200;
    static final double У_ДВЕРИ = 1.6;
    static final double У_ДВЕРИ_ПОЧТИ = 2.2;
    static final int ЗАЛИВКА = 10;
    static final int ДВЕРЕЙ = 4;
    static final double ТЫ_У_ДВЕРИ = 2.0;
    static final double КОМНАТ_ДАЛЬ = 16.0;
    static final int КОМНАТ = 6;
    static final double НЕ_МИМО = 2.0;
    static final double НАСТИГ = 2.0;
    static final double КРИПЕР_БЛИЖЕ = 8.0;
    private static final Set<Шаг> СЛЫШИТ_НА_БЕГУ = EnumSet.of(Шаг.К_ТЕБЕ, Шаг.ЗА_СПИНОЙ, Шаг.ДОМОЙ, Шаг.НОРА, Шаг.ПРОЧЬ);
    static final double ОТ_КРИПЕРА = 8.0;
    static final int ОТ_КРИПЕРА_ТИКОВ = 120;
    static final double ЩИТ_ОТ_КРИПЕРА = 6.0;
    static final int УКРЫТИЕ_ИЩЕТ = 10;
    static final double ПОДОШЁЛ = 4.0;
    static final double УШЁЛ = 24.0;
    static final int ТИХО_ВЫЙТИ = 100;
    static final int СЛАТЬ_НЕ_ЧАЩЕ = 20;
    static final int НЕ_ПРОЙТИ = 3;
    static final int К_ТЕБЕ_НЕЛЬЗЯ = 600;
    static final int БИЛИ_У_ТЕБЯ = 40;
    static final double У_ТЕБЯ = 4.0;
    private Шаг шаг = Шаг.НЕТ;
    private static final Set<Шаг> ПРЯЧЕТСЯ = EnumSet.of(Шаг.ПЯТИТСЯ, new Шаг[]{Шаг.К_ТЕБЕ, Шаг.ЗА_СПИНОЙ, Шаг.ДОМОЙ, Шаг.ДОМА, Шаг.ДВЕРЬ, Шаг.В_КОМНАТУ, Шаг.НОРА, Шаг.СТОЛБ, Шаг.НА_СТОЛБЕ, Шаг.КОРОБКА, Шаг.В_КОРОБКЕ, Шаг.В_НОРЕ, Шаг.ПРОЧЬ, Шаг.ОТ_КРИПЕРА, Шаг.УКРЫТИЕ, Шаг.ОТ_ВЫЗЫВАТЕЛЯ});
    private MobEntity моб;
    private int тиков;
    private int trip = -1;
    private BlockPos куда;
    private Burrow нора;
    private boolean нораПодЗемлёй;
    private boolean лёжа;
    private boolean сказал;
    private int доехал = -1;
    private String откудаШаг;
    private BlockPos через;
    private boolean безОбхода;
    private long оглянулсяВ = -1L;
    private long оглянутьсяВ;
    private MobEntity глядит;
    private PlayerEntity заКем;
    private Set<BlockPos> дом = Set.of();
    private boolean закрыватьДвери;
    private ArrayDeque<BlockPos[]> комнаты;
    private Поиск комнатаПоиск;
    private BlockPos дверь;
    private BlockPos уДвери;
    private boolean закрывает;
    private final Set<BlockPos> неВышло = new HashSet<BlockPos>();
    private long заливкаВ;
    private boolean дырявый;
    private BlockPos ждётУ;
    private long спокойноС = -1L;
    private long прочьВ;
    private int прочьСдвиг;
    private long домНеДоверяетДо = Long.MIN_VALUE;
    private BlockPos[] кКомнате;
    private Set<BlockPos> ударенДома;
    private int кКомнатеТиков;
    private long ударенДомаВ;
    private long кТебеНельзяДо = Long.MIN_VALUE;
    private long послалВ = -4611686018427387904L;
    private int неДошёл;
    private boolean загнан;
    private long нораСноваВ = -4611686018427387904L;
    private long покинулКоробкуВ = -4611686018427387904L;
    private boolean пятитсяЗаТобой;
    private int толкнул;
    private long толкнутьВ = -4611686018427387904L;
    private long стонБыл = Long.MIN_VALUE;
    private List<BlockPos> проёмы;
    private Vec3d домаКуда;
    private long домаДо;
    private Vec3d тыБыл;
    private long тыБылВ;
    private long тыБежишьС = -1L;
    private boolean самДомой;
    private boolean комнатаВыбрана;
    private boolean кНореШёл;
    private boolean кНореПодошёл;
    private boolean крикнулТут;
    private boolean крикнулОнТут;
    private long ближеС = -1L;
    private long кричалТутВ = -4611686018427387904L;
    private boolean приТебе;
    private boolean сказатьЗарылся;
    private boolean зарылсяСказал;
    private long шлоВ = -4611686018427387904L;
    private Pillar столб;
    private Bunker коробка;
    static final double КОРОБКА_НЕ_БЛИЖЕ = 1.5;
    static final double У_КОРОБКИ = 16.0;
    private boolean сказатьЗаметил;
    static final int СКАЗАТЬ_НЕ_ПОЗЖЕ = 15;
    static final int ОГЛЯНУТЬСЯ_КАЖДЫЕ = 50;
    static final int ОГЛЯНУТЬСЯ_НА = 10;
    static final double ОБХОД = 2.0;
    static final double ОБХОД_СБОКУ = 3.0;
    static final double ДОБЕЖАЛ = 6.0;
    static final double ПРИЖАЛ = 1.0;
    static final double МЕСТО_ОТЪЕХАЛО = 1.0;
    static final double МЕСТО_ДОШЁЛ = 0.5;
    static final double СТРЕЛА_ДО_ТЕБЯ = 8.0;
    private static final BlockPos[] ИЩЕТ = new BlockPos[0];
    private Поиск поиск;
    static final double У_СТОЛБА = 4.0;
    private float сторонаВНоре;
    private int сторонаВНореДо;
    private int вНореБыл = -1000;
    static final int НОРА_СНОВА = 100;
    static final double ЗЛОЙ_НА_ПОДХОДЕ = 8.0;
    static final double ЗАГНАЛ_БЛИЖЕ = 4.0;
    static final double ВЫЗЫВАТЕЛЬ_ДОСТАЁТ = 22.0;
    static final double ВЫЗЫВАТЕЛЬ_ДАЛЬ = 26.0;
    static final double ВЫЗЫВАТЕЛЬ_НЕ_ДАЛЬШЕ = 42.0;
    static final double ВЫЗЫВАТЕЛЬ_ЗАБЫТЬ = 48.0;
    private double отВызывателяДаль = 26.0;
    private int отВызывателяУдар;
    static final double СБОКУ = 2.0;
    static final double СТОИШЬ_РЯДОМ = 3.0;
    static final double ТЫ_ИДЁШЬ = 0.04;
    private Vec3d провожуБыл;
    private long провожуБылВ;
    private Vec3d провожуШёл;
    static final double НЕ_ТУДА = 16.0;
    static final double ПРОВОДЫ_БЕГОМ = 6.0;
    private double доДомаВНачале = -1.0;
    private boolean неТудаСказал;
    private HomeMemory.Дом домПроводов;
    private long проводыС;
    private boolean проситьСнова;
    private boolean сразуИдём;
    static final int ПО_ДОРОГЕ_НЕ_РАНЬШЕ = 600;
    private static final double У_ДОМА = 24.0;
    static final int ДРАЛСЯ = 100;

    public boolean провожают() {
        return this.шаг == Шаг.ПРОВОЖАЮТ;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static boolean лежит(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof Foe)) return false;
        Foe дело = (Foe)task;
        if (!дело.лёжа) return false;
        return true;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static boolean сидитДома(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof Foe)) return false;
        Foe дело = (Foe)task;
        if (дело.шаг != Шаг.ДОМА) return false;
        return true;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    /** Шаг, где Боря спрятался сам (нора, коробка, столб, укрытие) — для аварийного маяка поиска. */
    public static boolean спрятался(BoryaEntity who) {
        if (!(who.tasks().current() instanceof Foe дело)) return false;
        return switch (дело.шаг) {
            case ДОМА, ДВЕРЬ, В_КОМНАТУ, НОРА, КОРОБКА, В_КОРОБКЕ, В_НОРЕ, СТОЛБ, НА_СТОЛБЕ, УКРЫТИЕ -> true;
            default -> false;
        };
    }

    public static PlayerEntity прячетсяЗа(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof Foe)) return null;
        Foe дело = (Foe)task;
        if (дело.шаг != Шаг.ЗА_СПИНОЙ) return null;
        PlayerEntity playerEntity = дело.заКем;
        return playerEntity;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static boolean бежитКТебе(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof Foe)) return false;
        Foe дело = (Foe)task;
        if (дело.шаг != Шаг.К_ТЕБЕ) return false;
        return true;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    static boolean заСпиной(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof Foe)) return false;
        Foe дело = (Foe)task;
        if (дело.шаг != Шаг.ЗА_СПИНОЙ) return false;
        return true;
    }

    @Override
    public String name() {
        return "враг атакует";
    }

    @Override
    public int rank() {
        return 55;
    }

    @Override
    public String doing() {
        return this.шаг.label;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!(who.getWorld() instanceof ServerWorld) || !who.isAlive() || who.погиб() || who.isSleeping()) {
            return false;
        }
        if (!who.нораОткрыть().isEmpty() && !who.обморокСохранён()) {
            return true;
        }
        if (who.проводить() != BoryaEntity.Проводить.НЕТ) {
            return true;
        }
        if (this.столб != null && this.столб.наСтолбе(who)) {
            return true;
        }
        if (this.коробка != null && this.коробка.наМесте(who)) {
            return true;
        }
        Enemies враги = who.враги();
        if (who.вПутиДомой()) {
            return враги.шипит(who, 8.0) != null || Foe.вызыватель(who) != null || who.ранен() && враги.ближний(who, 16.0) != null;
        }
        if (враги.шипит(who, 8.0) != null || Foe.вызыватель(who) != null || Foe.бежатьОт(who) != null || who.ранен() && враги.ближний(who, 16.0) != null) {
            return true;
        }
        if (Follow.наХоду(who)) {
            return false;
        }
        return враги.новый(who) != null || враги.услышан(who) != null && !ПодЗемлёй.слушаетСам(who) && !СамВШахту.слушаетСам(who) || Foe.пятиться(who) != null;
    }

    private static MobEntity бежатьОт(BoryaEntity who) {
        Enemies враги = who.враги();
        MobEntity стрелок = враги.стрелок(who);
        if (стрелок != null && !ЗлойВШахте.заСтеной(who, стрелок)) {
            return стрелок;
        }
        MobEntity нацелился = враги.нацелился(who);
        if (нацелился != null && ((double)нацелился.distanceTo((Entity)who) <= 10.0 || who.hurtTime > 0 || Foe.рядомСТобой(who)) && !Fight.возьмётся(who, нацелился) && !ЗлойВШахте.заСтеной(who, нацелился)) {
            return нацелился;
        }
        return null;
    }

    public static boolean рядомОпасно(BoryaEntity who) {
        Enemies враги = who.враги();
        return who.tasks().current() instanceof Foe || враги.нацелился(who) != null || враги.ближний(who, 16.0) != null;
    }

    public static Set<String> тонОтказа(BoryaEntity who) {
        Enemies враги = who.враги();
        MobEntity м = враги.нацелился(who);
        return Set.of(Уверенность.тонДоДраки(who, м != null ? м : враги.ближний(who, 16.0)));
    }

    @Override
    public void begin(BoryaEntity who) {
        MobEntity рядом;
        this.сброс();
        if (who.getWorld().getTime() - this.шлоВ > 200L) {
            this.зарылсяСказал = false;
        }
        if (this.коробка != null) {
            if (this.коробка.наМесте(who)) {
                this.моб = who.враги().нацелился(who);
                this.сказатьЗарылся = true;
                this.наШаг(Шаг.КОРОБКА);
                return;
            }
            McFriend.LOGGER.info("Боря: сбили с места — коробку бросаю");
            this.коробка = null;
        }
        if (!who.нораОткрыть().isEmpty()) {
            McFriend.LOGGER.info("Боря: перезашли — сижу в норе дальше");
            this.лечь(who);
            this.наШаг(who.нораСтоя() ? Шаг.В_КОРОБКЕ : Шаг.В_НОРЕ);
            return;
        }
        if (this.столб != null) {
            if (this.столб.наСтолбе(who)) {
                this.моб = who.враги().нацелился(who);
                this.наШаг(this.столб.готов() ? Шаг.НА_СТОЛБЕ : Шаг.СТОЛБ);
                return;
            }
            McFriend.LOGGER.info("Боря: сбили со столба — бросаю его");
            this.столб = null;
        }
        if (this.ударенДома != null && this.послеУдараДома(who)) {
            return;
        }
        if (who.проводить() == BoryaEntity.Проводить.ПРОСИТ) {
            this.наШаг(Шаг.ПРОСИТ);
            if (this.проситьСнова) {
                this.проситьСнова = false;
                McFriend.LOGGER.info("Боря: опасность кончилась — прошу снова");
                Remark.сказать(who, who.дом().дом() != null ? Lines.БОЙ_ПРОВОДИ_СНОВА : Lines.БОЙ_С_ТОБОЙ_СНОВА, this);
            }
            return;
        }
        if (who.проводить() == BoryaEntity.Проводить.ПРОВОЖАЮТ) {
            this.провожают(who);
            return;
        }
        Enemies враги = who.враги();
        MobEntity крипер = враги.шипит(who, 8.0);
        if (крипер != null) {
            this.отКрипера(who, крипер);
            return;
        }
        MobEntity вызыватель = Foe.вызыватель(who);
        if (вызыватель != null) {
            враги.заметил(вызыватель);
            this.отВызывателя(who, вызыватель);
            return;
        }
        MobEntity нацелился = Foe.бежатьОт(who);
        if (нацелился != null) {
            if (!враги.замечен(нацелился) && !Foe.сразу(who, нацелился)) {
                if (враги.видит(нацелился)) {
                    this.заметить(who, нацелился);
                } else {
                    this.оглянуться(who, нацелился);
                }
                return;
            }
            враги.заметил(нацелился);
            this.бежать(who, нацелился, null);
            return;
        }
        MobEntity mobEntity = рядом = who.ранен() ? враги.ближний(who, 16.0) : null;
        if (рядом != null) {
            враги.заметил(рядом);
            this.бежать(who, рядом, Lines.БОЙ_РАНЕН);
            return;
        }
        MobEntity новый = враги.новый(who);
        if (новый != null) {
            this.заметить(who, новый);
            return;
        }
        MobEntity услышан = враги.услышан(who);
        if (услышан != null) {
            this.оглянуться(who, услышан);
            return;
        }
        MobEntity от = Foe.пятиться(who);
        if (от != null) {
            this.пятиться(who, от);
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        MobEntity крипер;
        World world;
        if (this.шаг == Шаг.НЕТ || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        this.шлоВ = мир.getTime();
        if (this.грохнуло(who, мир)) {
            return;
        }
        ++this.тиков;
        if (ПРЯЧЕТСЯ.contains(this.шаг)) {
            who.eyes().бой(16);
        }
        if (this.щитОтКрипера(who)) {
            return;
        }
        if (СЛЫШИТ_НА_БЕГУ.contains(this.шаг) && (крипер = who.враги().шипит(who, 8.0)) != null) {
            who.крадётся(false);
            this.отКрипера(who, крипер);
            return;
        }
        who.бежитОтЗлого(this.бежит(who));
        this.оглядыватьсяНаБегу(who);
        who.закрыватьЗаСобой(this.шаг == Шаг.ДОМОЙ || this.шаг == Шаг.В_КОМНАТУ);
        switch (this.шаг.ordinal()) {
            case 0: {
                this.глядит(who);
                break;
            }
            case 1: {
                this.оглядывается(who);
                break;
            }
            case 2: {
                this.пятится(who);
                break;
            }
            case 3: 
            case 4: {
                this.уТебя(who);
                break;
            }
            case 5: {
                this.бежитДомой(who);
                break;
            }
            case 6: {
                this.дома(who);
                break;
            }
            case 7: {
                this.кДвери(who);
                break;
            }
            case 8: {
                this.вКомнате(who);
                break;
            }
            case 9: {
                this.прячется(who, мир);
                break;
            }
            case 10: {
                this.строитСтолб(who, мир);
                break;
            }
            case 11: {
                this.наСтолбе(who, мир);
                break;
            }
            case 12: {
                this.слезает(who, мир);
                break;
            }
            case 13: {
                this.строитКоробку(who, мир);
                break;
            }
            case 14: 
            case 15: {
                this.вНоре(who, мир);
                break;
            }
            case 16: {
                this.выходит(who, мир);
                break;
            }
            case 18: {
                this.отКрипера(who);
                break;
            }
            case 19: {
                this.вУкрытии(who);
                break;
            }
            case 20: {
                this.выкапывается(who, мир);
                break;
            }
            case 21: {
                this.вышелКТебе(who);
                break;
            }
            case 22: {
                this.просит(who, мир);
                break;
            }
            case 23: {
                this.провожаешь(who, мир);
                break;
            }
            case 17: {
                this.убегает(who);
                break;
            }
            case 24: {
                this.отходитОтВызывателя(who);
                break;
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        Object object;
        Task кто = who.tasks().вытесняет();
        who.опуститьЩит();
        who.закрыватьЗаСобой(false);
        who.бежитОтЗлого(false);
        who.неЗакрывать(this.дверь);
        who.вплавь(false);
        who.строить(false);
        who.строитьЕслиНет(false);
        this.через = null;
        if (who.hurtTime > 0 && who.getAttacker() instanceof MobEntity && !Compat.этоУмныйНпс((Entity)who.getAttacker())) {
            boolean бежит;
            boolean bl = бежит = this.шаг == Шаг.В_КОМНАТУ && this.ещёБежитВКомнату(who);
            if (бежит || this.шаг == Шаг.ДОМА || this.шаг == Шаг.ДВЕРЬ || this.шаг == Шаг.В_КОМНАТУ) {
                BlockPos[] blockPosArray;
                if (бежит) {
                    BlockPos[] blockPosArray2 = new BlockPos[2];
                    blockPosArray2[0] = this.дверь;
                    blockPosArray = blockPosArray2;
                    blockPosArray2[1] = this.уДвери;
                } else {
                    blockPosArray = null;
                }
                this.кКомнате = blockPosArray;
                this.ударенДома = this.дом;
                this.кКомнатеТиков = this.тиков;
                this.ударенДомаВ = who.getWorld().getTime();
            }
        }
        if (this.идёт(who)) {
            who.stop();
        }
        this.вольно(who);
        if (who.ordered()) {
            who.проводить(BoryaEntity.Проводить.НЕТ);
        }
        if (!(кто instanceof Faint) && !who.нораОткрыть().isEmpty() && (object = who.getWorld()) instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)object;
            for (BlockPos где : who.нораОткрыть()) {
                if (Compat.smartNpcОхраняемыйБлок(мир, где)) continue;
                мир.breakBlock(где, true, (Entity)who);
                who.подобрать(где);
            }
            who.нораОткрыть(List.of());
        }
        if (this.лёжа) {
            this.лёжа = false;
            if (!(кто instanceof Faint) && !(кто instanceof Fallen)) {
                who.setPose(EntityPose.STANDING);
            }
        }
        this.сброс();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.шаг == Шаг.НЕТ;
    }

    private void сброс() {
        this.наШаг(Шаг.НЕТ);
        this.моб = null;
        this.тиков = 0;
        this.trip = -1;
        this.куда = null;
        this.нора = null;
        this.сказал = false;
        this.доехал = -1;
        this.глядит = null;
        this.заКем = null;
        this.дом = Set.of();
        this.спокойноС = -1L;
        this.неДошёл = 0;
        this.закрыватьДвери = false;
        this.дверь = null;
        this.уДвери = null;
        this.закрывает = false;
        this.неВышло.clear();
        this.заливкаВ = 0L;
        this.поиск = null;
        this.комнаты = null;
        this.комнатаПоиск = null;
        this.дырявый = false;
        this.ждётУ = null;
        this.проёмы = null;
        this.домаКуда = null;
        this.тыБыл = null;
        this.тыБежишьС = -1L;
        this.самДомой = false;
        this.комнатаВыбрана = false;
        this.сказатьЗарылся = false;
        this.прочьСдвиг = 0;
        this.загнан = false;
        this.нораСноваВ = -4611686018427387904L;
        this.покинулКоробкуВ = -4611686018427387904L;
        this.толкнул = 0;
        this.толкнутьВ = -4611686018427387904L;
        this.пятитсяЗаТобой = false;
        this.изНорыЗабыть();
    }

    private void вольно(BoryaEntity who) {
        who.удирает(false);
        who.безЛопаты(false);
        who.крадётся(false);
        who.присесть(false);
        who.hurry(false);
        who.догоняет(false);
        who.eyes().отпустить();
    }

    private void кончить(BoryaEntity who) {
        if (this.идёт(who)) {
            who.stop();
        }
        this.вольно(who);
        this.наШаг(Шаг.НЕТ);
        this.зарылсяСказал = false;
        this.загнан = false;
    }

    private boolean идёт(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private boolean послать(BoryaEntity who, BlockPos цель) {
        this.куда = цель;
        this.послалВ = who.getWorld().getTime();
        boolean вплавь = this.шаг == Шаг.ПРОВОЖАЮТ && !Tiredness.устал(who);
        who.вплавь(вплавь);
        if (вплавь) {
            who.вплавьДо(who.getWorld().getTime() + 40L);
        }
        who.строить(false);
        who.строитьЕслиНет(this.шаг == Шаг.К_ТЕБЕ || this.шаг == Шаг.ЗА_СПИНОЙ);
        if (who.WalkTo(цель)) {
            this.trip = who.trip();
            return true;
        }
        this.trip = -1;
        ++this.неДошёл;
        return false;
    }

    private boolean можноСлать(BoryaEntity who) {
        return who.getWorld().getTime() - this.послалВ >= 20L;
    }

    private void заметить(BoryaEntity who, MobEntity м) {
        who.враги().заметил(м);
        this.наШаг(Шаг.ГЛЯДИТ);
        this.моб = м;
        this.тиков = 0;
        this.доехал = -1;
        who.eyes().смотреть((Entity)м);
        who.враги().стеречь(м);
        Foe.вздрогнуть(who, м);
        this.сказал = false;
        this.сказатьЗаметил = true;
        McFriend.LOGGER.info("Боря: заметил злого — {} в {} бл", м.getType().getName().getString(), String.format(Locale.ROOT, "%.1f", Float.valueOf(м.distanceTo((Entity)who))));
    }

    private void сказатьКакДоехал(BoryaEntity who) {
        if (!this.сказатьЗаметил || this.моб == null || !this.моб.isAlive() || !Foe.повёрнут(who, this.моб) && this.тиков < 15) {
            return;
        }
        this.сказатьЗаметил = false;
        boolean bl = Постройки.заметил(who, this.моб, this) || (ПодЗемлёй.вТемноте(who, this.моб) ? ПодЗемлёй.вТемнотеСказал(who, this.моб, this) : Remark.сказать(who, Lines.БОЙ_ЗАМЕТИЛ, this, Foe.заметилМетки(who, this.моб))) ? true : (this.сказал = false);
        if (this.сказал) {
            who.подЗемлёй().сказалПро(this.моб);
        }
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static boolean смотритНаЗлого(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof Foe)) return false;
        Foe дело = (Foe)task;
        if (дело.шаг == Шаг.ГЛЯДИТ) return true;
        if (дело.шаг != Шаг.ОГЛЯДЫВАЕТСЯ) return false;
        return true;
    }

    private void глядит(BoryaEntity who) {
        this.рывком(who);
        this.сказатьКакДоехал(who);
        if (this.досмотрел(who) && this.бежатьЕсли(who)) {
            return;
        }
        if (this.моб == null || !this.моб.isAlive()) {
            this.кончить(who);
            return;
        }
        Gaze.глазами(who, (Entity)this.моб);
        if (this.тиков == 12 && !this.сказал) {
            if (who.eyes().выходкаСейчас() == 15) {
                who.eyes().продлить(15, 1.0f);
            } else {
                who.eyes().выходка(15, 1.0f);
            }
        }
        if (this.тиков < 30) {
            return;
        }
        MobEntity от = Foe.пятиться(who);
        if (от != null) {
            this.пятиться(who, от);
        } else {
            this.кончить(who);
        }
    }

    private void оглянуться(BoryaEntity who, MobEntity м) {
        who.враги().оглянулся(м);
        this.наШаг(Шаг.ОГЛЯДЫВАЕТСЯ);
        this.моб = м;
        this.тиков = 0;
        this.доехал = -1;
        boolean близко = (double)м.distanceTo((Entity)who) <= 8.0;
        who.eyes().смотреть(м.getEyePos(), false);
        if (близко) {
            Foe.вздрогнуть(who, м);
            this.рывком(who);
        }
        McFriend.LOGGER.info("Боря: услышал злого — {}, оборачиваюсь{}", м.getType().getName().getString(), (близко ? " рывком" : ""));
    }

    private void рывком(BoryaEntity who) {
        MobEntity м = this.моб;
        if (м != null && м.isAlive() && (double)м.distanceTo((Entity)who) <= 8.0 && !Foe.повёрнут(who, м)) {
            who.eyes().вздрогнуть(м.getEyePos(), 2);
        }
    }

    private void оглядывается(BoryaEntity who) {
        this.рывком(who);
        if (this.досмотрел(who) && this.бежатьЕсли(who)) {
            return;
        }
        Enemies враги = who.враги();
        MobEntity новый = враги.новый(who);
        if (новый != null) {
            this.заметить(who, новый);
            return;
        }
        if (this.тиков >= 30 || this.моб == null || !this.моб.isAlive()) {
            MobEntity от = Foe.пятиться(who);
            if (от != null) {
                this.пятиться(who, от);
            } else {
                this.кончить(who);
            }
        }
    }

    static Vec3d заметилНаБегу(BoryaEntity who, Object чья) {
        Enemies враги = who.враги();
        MobEntity новый = враги.новый(who);
        if (новый != null) {
            boolean сказал;
            враги.заметил(новый);
            Foe.вздрогнуть(who, новый);
            сказал = Постройки.заметил(who, новый, чья) || (ПодЗемлёй.вТемноте(who, новый) ? ПодЗемлёй.вТемнотеСказал(who, новый, чья) : Remark.сказать(who, Lines.БОЙ_ЗАМЕТИЛ, чья, Foe.заметилМетки(who, новый)));
            if (сказал) {
                who.подЗемлёй().сказалПро(новый);
            }
            McFriend.LOGGER.info("Боря: заметил злого на бегу — {} в {} бл{}", new Object[]{новый.getType().getName().getString(), String.format(Locale.ROOT, "%.1f", Float.valueOf(новый.distanceTo((Entity)who))), сказал ? ", сказал" : ""});
            return новый.getEyePos();
        }
        MobEntity услышан = враги.услышан(who);
        if (услышан == null) {
            return null;
        }
        враги.оглянулся(услышан);
        if ((double)услышан.distanceTo((Entity)who) <= 8.0) {
            Foe.вздрогнуть(who, услышан);
        }
        McFriend.LOGGER.info("Боря: услышал злого на бегу — {}", услышан.getType().getName().getString());
        return услышан.getEyePos();
    }

    private static MobEntity пятиться(BoryaEntity who) {
        MobEntity м;
        Enemies враги = who.враги();
        MobEntity mobEntity = м = Foe.рядомСТобой(who) ? null : враги.подходит(who, 20.0);
        if (м == null && (м = враги.ближний(who, 10.0)) != null && Threat.наКого(м) == who) {
            м = null;
        }
        return м == null || враги.сторонился(м) || Foe.неПятится(who, м) || ЗлойВШахте.заСтеной(who, м) ? null : м;
    }

    private static boolean неПятится(BoryaEntity who, MobEntity м) {
        return Threat.наКого(м) == null && !Enemies.невраждебенСейчас(м) && "уверенный".equals(Уверенность.тонДоДраки(who, м));
    }

    private void пятиться(BoryaEntity who, MobEntity м) {
        this.наШаг(Шаг.ПЯТИТСЯ);
        this.моб = м;
        this.тиков = 0;
        if (this.идёт(who)) {
            who.stop();
        }
        who.крадётся(true);
        who.eyes().смотреть((Entity)м);
    }

    private void пятится(BoryaEntity who) {
        boolean хватит;
        if (this.бежатьЕсли(who)) {
            return;
        }
        Enemies враги = who.враги();
        MobEntity м = this.моб;
        boolean ты = Foe.рядомСТобой(who);
        boolean bl = хватит = м == null || !м.isAlive() || (double)м.distanceTo((Entity)who) > 10.0 && (ты || !враги.подходит(м) || !((double)м.distanceTo((Entity)who) <= 22.0));
        if (!хватит && this.тиков <= 200 && Fear.шагНазад(who, (Entity)м)) {
            return;
        }
        who.крадётся(false);
        if (!хватит) {
            if (Threat.наКого(м) == who) {
                McFriend.LOGGER.info("Боря: пятиться {} — бегу", (this.тиков > 200 ? "долго" : "некуда"));
                враги.заметил(м);
                this.бежать(who, м, null);
                return;
            }
            враги.сторонится(м);
        } else if (ты && м != null && м.isAlive()) {
            враги.сторонится(м);
        }
        this.кончить(who);
    }

    private boolean досмотрел(BoryaEntity who) {
        return this.досмотрел(who, 0);
    }

    private boolean досмотрел(BoryaEntity who, int наперёд) {
        boolean обернулсяКБлизкому;
        int тиков = this.тиков + наперёд;
        Enemies враги = who.враги();
        MobEntity нацелился = враги.нацелился(who);
        MobEntity близкий = враги.ближний(who, 8.0);
        boolean bl = обернулсяКБлизкому = this.моб != null && this.моб.isAlive() && (double)this.моб.distanceTo((Entity)who) <= 8.0 && Foe.повёрнут(who, this.моб) && !Sights.видноЧасть((Entity)who, (Entity)this.моб);
        if (тиков >= 30 || враги.шипит(who, 8.0) != null || близкий != null && Foe.повёрнут(who, близкий) || обернулсяКБлизкому || нацелился != null && Foe.сразу(who, нацелился)) {
            return true;
        }
        if (this.доехал < 0 && this.моб != null && враги.видит(this.моб) && Foe.повёрнут(who, this.моб)) {
            this.доехал = тиков;
        }
        return this.доехал >= 0 && тиков - this.доехал >= 6;
    }

    static boolean можноВДраку(BoryaEntity who, MobEntity м) {
        if (Foe.сразу(who, м)) {
            return true;
        }
        Task task = who.tasks().current();
        if (task instanceof Foe) {
            Foe дело = (Foe)task;
            return дело.шаг != Шаг.ГЛЯДИТ && дело.шаг != Шаг.ОГЛЯДЫВАЕТСЯ || дело.досмотрел(who, 1);
        }
        return who.враги().замечен(м);
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static boolean ударНеСбивает(BoryaEntity who) {
        Fight драка;
        Task task = who.tasks().current();
        if (task instanceof Fight && (драка = (Fight)task).доСмерти()) {
            return true;
        }
        task = who.tasks().current();
        if (!(task instanceof Foe)) return false;
        Foe дело = (Foe)task;
        if (дело.загнан) return true;
        if (дело.шаг == Шаг.К_ТЕБЕ) return true;
        if (!дело.идёт(who)) return false;
        if (дело.шаг == Шаг.ДОМОЙ) return true;
        if (дело.шаг == Шаг.ПРОЧЬ) return true;
        if (дело.шаг != Шаг.ОТ_КРИПЕРА) return false;
        return true;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    static boolean загнан(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof Foe)) return false;
        Foe дело = (Foe)task;
        if (!дело.загнан) return false;
        return true;
    }

    private boolean бежит(BoryaEntity who) {
        return (this.шаг == Шаг.К_ТЕБЕ || this.шаг == Шаг.ДОМОЙ || this.шаг == Шаг.НОРА || this.шаг == Шаг.ПРОЧЬ || this.шаг == Шаг.ОТ_КРИПЕРА || this.шаг == Шаг.В_КОМНАТУ || this.шаг == Шаг.ОТ_ВЫЗЫВАТЕЛЯ) && who.удираетСейчас() && this.идёт(who);
    }

    private void оглядыватьсяНаБегу(BoryaEntity who) {
        boolean бежит = this.бежит(who);
        MobEntity за = who.враги().нацелился(who);
        long сейчас = who.getWorld().getTime();
        if (!бежит || за == null) {
            if (this.оглянулсяВ >= 0L) {
                who.eyes().отпустить();
            }
            this.оглянулсяВ = -1L;
            this.оглянутьсяВ = сейчас + 50L;
            return;
        }
        if (this.оглянулсяВ >= 0L) {
            if (сейчас - this.оглянулсяВ >= 10L) {
                this.оглянулсяВ = -1L;
                this.оглянутьсяВ = сейчас + 50L;
                who.eyes().отпустить();
            }
            return;
        }
        if (сейчас >= this.оглянутьсяВ) {
            this.оглянулсяВ = сейчас;
            who.eyes().глянуть(за.getEyePos());
        }
    }

    private void наШаг(Шаг шаг) {
        this.шаг = шаг;
        this.откудаШаг = Откуда.где();
    }

    @Override
    public String откуда() {
        return this.откудаШаг;
    }

    static boolean повёрнут(BoryaEntity who, MobEntity м) {
        Vec3d глаза = м.getEyePos();
        float[] углы = Aim.pupil(who.getX(), who.getY() + 1.501, who.getZ(), глаза.x, глаза.y, глаза.z, who.getHeadYaw(), who.getPitch(), 1.0f);
        return Math.max(Math.abs(углы[0]), Math.abs(углы[1])) <= who.eyes().ходЗрачков();
    }

    private static void вздрогнуть(BoryaEntity who, MobEntity м) {
        who.eyes().выходка((double)м.distanceTo((Entity)who) < 8.0 ? 5 : 15, 1.0f);
    }

    private static boolean сразу(BoryaEntity who, MobEntity м) {
        return (double)м.distanceTo((Entity)who) <= 3.0 || who.hurtTime > 0;
    }

    private boolean бежатьЕсли(BoryaEntity who) {
        MobEntity рядом;
        Enemies враги = who.враги();
        MobEntity крипер = враги.шипит(who, 8.0);
        if (крипер != null) {
            who.крадётся(false);
            this.отКрипера(who, крипер);
            return true;
        }
        MobEntity вызыватель = Foe.вызыватель(who);
        if (вызыватель != null) {
            who.крадётся(false);
            враги.заметил(вызыватель);
            this.отВызывателя(who, вызыватель);
            return true;
        }
        MobEntity нацелился = Foe.бежатьОт(who);
        if (нацелился != null) {
            who.крадётся(false);
            враги.заметил(нацелился);
            this.бежать(who, нацелился, null);
            return true;
        }
        MobEntity mobEntity = рядом = who.ранен() ? враги.ближний(who, 16.0) : null;
        if (рядом != null) {
            who.крадётся(false);
            враги.заметил(рядом);
            this.бежать(who, рядом, Lines.БОЙ_РАНЕН);
            return true;
        }
        return false;
    }

    private void бежать(BoryaEntity who, MobEntity м, Identifier первая) {
        PlayerEntity ты;
        Set<BlockPos> места;
        this.моб = м;
        this.спокойноС = -1L;
        ServerWorld мир = (ServerWorld)who.getWorld();
        boolean домМожно = мир.getTime() >= this.домНеДоверяетДо;
        boolean говорить = true;
        if (ЗлойВШахте.заложить(who, мир, м)) {
            this.кончить(who);
            return;
        }
        if (первая == null && who.враги().стрелок(who) != null) {
            первая = Lines.БОЙ_СТРЕЛЯЕТ;
        }
        if (первая != null && Remark.сказать(who, первая, this, Enemies.про(м))) {
            говорить = false;
        }
        Set<BlockPos> set = места = домМожно ? Foe.домРядом(who, мир) : Set.of();
        if (места.contains(who.getBlockPos())) {
            McFriend.LOGGER.info(who.враги().вДоме(who, места) == null ? "Боря: злой нацелился — я дома, сижу дома" : "Боря: злой нацелился — я дома, и он в доме");
            this.дом = места;
            this.закрыватьДвери = true;
            this.вДоме(who);
            return;
        }
        if (Foe.битУТебя(who)) {
            McFriend.LOGGER.info("Боря: у тебя бьют, а я ранен — бегу без тебя");
            this.кТебеНельзяДо = мир.getTime() + 600L;
        }
        PlayerEntity playerEntity = ты = мир.getTime() < this.кТебеНельзяДо || who.вПутиДомой() ? null : Foe.игрок(who, 32.0);
        if (ты != null) {
            McFriend.LOGGER.info("Боря: злой нацелился — бегу к тебе");
            this.наШаг(Шаг.К_ТЕБЕ);
            this.тиков = 0;
            this.куда = null;
            if (говорить && (м.getType() != EntityType.WARDEN || !Постройки.заметил(who, м, this))) {
                Remark.сказать(who, Lines.БОЙ_К_ТЕБЕ, this, Enemies.про(м));
            }
            who.безЛопаты(true);
            who.удирает(true);
            who.eyes().отпустить();
            this.через = null;
            this.безОбхода = false;
            this.кТебе(who, ты, true);
            return;
        }
        BlockPos место = Burrow.серединаДома(места);
        BlockPos вСвойХод = ЗлойВШахте.кудаБежать(who, мир, м);
        if (вСвойХод != null && место != null && ЗлойВШахте.домойОтВхода(who, мир, м, вСвойХод)) {
            говорить = false;
        } else if (вСвойХод != null) {
            место = вСвойХод;
            места = Set.of();
            говорить = false;
        } else if (ЗлойВШахте.свои(who)) {
            место = null;
            места = Set.of();
        }
        if (место != null) {
            McFriend.LOGGER.info("Боря: злой нацелился — бегу домой, {}", место.toShortString());
            this.наШаг(Шаг.ДОМОЙ);
            this.тиков = 0;
            this.комнатаВыбрана = false;
            if (говорить) {
                Remark.сказать(who, Lines.БОЙ_ДОМОЙ, this, Enemies.про(м));
            }
            who.безЛопаты(true);
            who.удирает(true);
            who.eyes().отпустить();
            this.дом = места;
            if (this.послать(who, место)) {
                return;
            }
            McFriend.LOGGER.info("Боря: домой не добежать — дальше");
            this.домНеДоверяетДо = мир.getTime() + 1200L;
        }
        if (!Foe.домРядом(who, мир).contains(who.getBlockPos()) && this.вКоробку(who, мир, м, говорить)) {
            return;
        }
        this.сказатьЗарылся = this.вНору(who, мир, говорить);
    }

    private static BlockPos обход(BoryaEntity who, PlayerEntity ты, BlockPos цель) {
        double п;
        double dz;
        ArrayList<MobEntity> рядом = new ArrayList<MobEntity>();
        for (MobEntity м : who.враги().злые()) {
            if (!м.isAlive() || !who.враги().знает(м) || !((double)м.distanceTo((Entity)ты) <= 16.0)) continue;
            рядом.add(м);
        }
        Vec3d от = who.getPos();
        Vec3d до = Vec3d.ofBottomCenter((Vec3i)цель);
        double прямо = Foe.дальОтЗлых(от, до, рядом);
        if (рядом.isEmpty() || прямо >= 2.0) {
            return null;
        }
        double сx = 0.0;
        double сz = 0.0;
        for (MobEntity м : рядом) {
            сx += м.getX();
            сz += м.getZ();
        }
        double dx = ты.getX() - сx / (double)рядом.size();
        double длина = Math.hypot(dx, dz = ты.getZ() - сz / (double)рядом.size());
        if (длина < 0.001) {
            return null;
        }
        Vec3d лево = new Vec3d(ты.getX() - (dz /= длина) * 3.0, ты.getY(), ты.getZ() + (dx /= длина) * 3.0);
        Vec3d право = new Vec3d(ты.getX() + dz * 3.0, ты.getY(), ты.getZ() - dx * 3.0);
        double л = Math.min(Foe.дальОтЗлых(от, лево, рядом), Foe.дальОтЗлых(лево, до, рядом));
        if (Math.max(л, п = Math.min(Foe.дальОтЗлых(от, право, рядом), Foe.дальОтЗлых(право, до, рядом))) <= прямо) {
            return null;
        }
        return BlockPos.ofFloored((Position)(л >= п ? лево : право));
    }

    private static double дальОтЗлых(Vec3d а, Vec3d б, List<MobEntity> злые) {
        double мин = Double.MAX_VALUE;
        for (MobEntity м : злые) {
            double вx = б.x - а.x;
            double вz = б.z - а.z;
            double дл = вx * вx + вz * вz;
            double k = дл < 1.0E-6 ? 0.0 : MathHelper.clamp((double)(((м.getX() - а.x) * вx + (м.getZ() - а.z) * вz) / дл), (double)0.0, (double)1.0);
            мин = Math.min(мин, Math.hypot(м.getX() - (а.x + вx * k), м.getZ() - (а.z + вz * k)));
        }
        return мин;
    }

    private static boolean сзади(BoryaEntity who, Entity от, BlockPos где) {
        double назадX = who.getX() - от.getX();
        double назадZ = who.getZ() - от.getZ();
        double кX = (double)где.getX() + 0.5 - who.getX();
        double кZ = (double)где.getZ() + 0.5 - who.getZ();
        double длины = Math.hypot(назадX, назадZ) * Math.hypot(кX, кZ);
        return длины > 0.001 && (назадX * кX + назадZ * кZ) / длины >= -0.1;
    }

    private static boolean злойСзади(BoryaEntity who, Entity от) {
        double кX = who.getX() - от.getX();
        double кZ = who.getZ() - от.getZ();
        for (MobEntity м : who.getWorld().getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(3.0), к -> к != от && к.isAlive() && Enemies.злой(к))) {
            if (!((м.getX() - who.getX()) * кX + (м.getZ() - who.getZ()) * кZ > 0.0)) continue;
            return true;
        }
        return false;
    }

    private static BlockPos заСпиной(BoryaEntity who, PlayerEntity ты, MobEntity м) {
        double dz;
        Vec3d от = м != null && м.isAlive() ? м.getPos() : who.getPos();
        double dx = ты.getX() - от.x;
        double длина = Math.hypot(dx, dz = ты.getZ() - от.z);
        if (длина < 0.01) {
            dx = ты.getX() - who.getX();
            dz = ты.getZ() - who.getZ();
            длина = Math.hypot(dx, dz);
        }
        if (длина < 0.01) {
            return null;
        }
        int x = MathHelper.floor((double)(ты.getX() + dx / длина * 2.0));
        int z = MathHelper.floor((double)(ты.getZ() + dz / длина * 2.0));
        return Spots.ground((BlockView)who.getWorld(), x, z, ты.getBlockY(), 1, 1, who.getHeight());
    }

    private void кТебе(BoryaEntity who, PlayerEntity ты, boolean сразу) {
        boolean встал;
        BlockPos через;
        BlockPos цель;
        BlockPos blockPos = цель = this.тыУбегаешь(who) ? Foe.рядомСТобой(who, ты, 2.0) : Foe.заСпиной(who, ты, this.страшный(who, ты));
        if (цель == null) {
            цель = ты.getBlockPos();
        }
        if (this.через != null && who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)this.через)) <= 1.6) {
            this.через = null;
            сразу = true;
        }
        if (this.через == null && !this.безОбхода && (сразу || this.можноСлать(who)) && (через = Foe.обход(who, ты, цель)) != null && this.послать(who, через)) {
            this.через = через;
            return;
        }
        if (this.через != null) {
            return;
        }
        boolean bl = встал = !this.идёт(who) && who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)цель)) > 1.6;
        if (!сразу && !this.можноСлать(who)) {
            return;
        }
        if (сразу || this.куда == null || цель.getSquaredDistance((Vec3i)this.куда) > 2.25 || встал) {
            if (встал && !сразу) {
                ++this.неДошёл;
            }
            this.послать(who, цель);
        }
    }

    private MobEntity страшный(BoryaEntity who, PlayerEntity ты) {
        if (this.моб != null && Compat.этоУмныйНпс((Entity)this.моб)) {
            this.моб = null;
        }
        Enemies враги = who.враги();
        MobEntity м = враги.стрелок(who);
        if (м == null) {
            м = враги.нацелился(who);
        }
        if (м == null && ты != null) {
            м = враги.наТебя(ты);
        }
        if (м == null) {
            м = враги.ближний(who, 16.0);
        }
        return м != null ? м : (this.моб != null && this.моб.isAlive() ? this.моб : null);
    }

    private static int спокойно(BoryaEntity who) {
        return who.враги().убилиПоследнего() ? 20 : 40;
    }

    private static boolean опасно(BoryaEntity who, PlayerEntity ты) {
        Enemies враги = who.враги();
        return враги.злыеУ(ты) || who.ранен() && враги.ближний(who, 16.0) != null;
    }

    private static boolean битУТебя(BoryaEntity who) {
        PlayerEntity ты = Foe.игрок(who, 32.0);
        return ты != null && who.ранен() && who.getAttacker() instanceof MobEntity && !Compat.этоУмныйНпс((Entity)who.getAttacker()) && who.age - who.getLastAttackedTime() <= 40 && (double)ты.distanceTo((Entity)who) <= 4.0;
    }

    private boolean стрелаНаБегу(BoryaEntity who) {
        String доТебя;
        MobEntity стрелок;
        World world;
        DamageSource чем = who.getRecentDamageSource();
        if (чем == null || who.hurtTime <= 0 || !чем.isIn(DamageTypeTags.IS_PROJECTILE) || !((world = who.getWorld()) instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        PlayerEntity ты = Foe.игрок(who, 64.0);
        if (ты != null && (double)ты.distanceTo((Entity)who) <= 8.0) {
            return false;
        }
        Entity entity = чем.getAttacker();
        if (Compat.этоУмныйНпс(entity)) {
            return false;
        }
        MobEntity от = entity instanceof MobEntity ? (стрелок = (MobEntity)entity) : this.страшный(who, null);
        String string = доТебя = ты == null ? "—" : String.format(Locale.ROOT, "%.1f", Float.valueOf(ты.distanceTo((Entity)who)));
        if (!this.вКоробку(who, мир, от, true) && !this.зарыться(who, мир, true)) {
            return false;
        }
        McFriend.LOGGER.info("Боря: стрела на бегу к тебе, до тебя {} бл — дальше не бегу, прячусь на месте", доТебя);
        this.кТебеНельзяДо = мир.getTime() + 600L;
        return true;
    }

    /*
     * Unable to fully structure code
     */
    private void уТебя(BoryaEntity who) {
        MobEntity от;
        MobEntity м;
        MobEntity страшный;
        MobEntity отКого;
        Set<String> метки;
        PlayerEntity ты;
        BlockPos место;
        double доМеста;
        double доНего;
        long сейчас;
        if (this.шаг == Шаг.К_ТЕБЕ && this.стрелаНаБегу(who)) {
            return;
        }
        if (Foe.битУТебя(who) && who.getWorld().getTime() >= this.кТебеНельзяДо && (от = this.страшный(who, null)) != null) {
            this.бежать(who, от, null);
            return;
        }
        ты = Foe.игрок(who, 64.0);
        if (ты == null) {
            м = this.страшный(who, null);
            if (м == null) {
                this.спасся(who);
                return;
            }
            this.бежать(who, м, null);
            return;
        }
        сейчас = who.getWorld().getTime();
        if (Foe.опасно(who, ты)) {
            this.спокойноС = -1L;
        } else if (this.спокойноС < 0L) {
            this.спокойноС = сейчас;
        }
        if (this.спокойноС >= 0L && сейчас - this.спокойноС >= (long)Foe.спокойно(who)) {
            this.спасся(who);
            return;
        }
        страшный = this.страшный(who, ты);
        this.замеритьТебя(who, ты, страшный);
        if (this.тыУбегаешь(who) && (double)ты.distanceTo((Entity)who) > 24.0) {
            McFriend.LOGGER.info("Боря: ты убежал — не догнать, бегу без тебя");
            this.кТебеНельзяДо = сейчас + 600L;
            м = this.страшный(who, null);
            if (м != null) {
                this.бежать(who, м, null);
            } else {
                this.спасся(who);
            }
            return;
        }
        if (this.шаг != Шаг.ЗА_СПИНОЙ && this.тиков % 10 == 0) {
            this.кТебе(who, ты, false);
        }
        доМеста = this.куда == null ? 0.0 : who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)this.куда));
        if (this.через != null && (this.неДошёл >= 3 || !this.идёт(who) && доМеста > 1.6 && this.тиков > 20)) {
            McFriend.LOGGER.info("Боря: обход не вышел, {} — прямо к тебе", this.через.toShortString());
            this.через = null;
            this.безОбхода = true;
            this.неДошёл = 0;
            this.кТебе(who, ты, true);
            return;
        }
        if (this.шаг == Шаг.К_ТЕБЕ && !this.идёт(who) && доМеста > 1.6 && this.тиков > 20 && !Foe.добежал(who, ты) && (who.hurtTime > 0 || who.враги().нацелился(who) != null && (double)who.враги().нацелился(who).distanceTo((Entity)who) < 8.0)) {
            this.неДошёл = 3;
        }
        if (this.неДошёл >= 3) {
            if (Foe.добежал(who, ты)) {
                McFriend.LOGGER.info("Боря: на место не встать, но я рядом с тобой, в {} бл — за спину", String.format(Locale.ROOT, "%.1f", new Object[]{Float.valueOf(ты.distanceTo((Entity)who))}));
                this.неДошёл = 0;
                this.через = null;
                this.куда = who.getBlockPos();
                this.наШаг(Шаг.ЗА_СПИНОЙ);
                this.тиков = 0;
                this.заКем = ты;
                if (this.идёт(who)) {
                    who.stop();
                }
                who.удирает(false);
                this.отдатьМобов(who, ты);
                return;
            }
            McFriend.LOGGER.info("Боря: к тебе не пройти — бегу без тебя");
            this.кТебеНельзяДо = сейчас + 600L;
            this.неДошёл = 0;
            м = this.страшный(who, null);
            if (м != null) {
                this.бежать(who, м, null);
            } else {
                this.спасся(who);
            }
            return;
        }
        if (доМеста <= 1.6) {
            this.неДошёл = 0;
        }
        if (this.шаг == Шаг.К_ТЕБЕ && this.через == null && !this.тыУбегаешь(who) && (доМеста <= 1.6 || !this.идёт(who) && this.тиков > 20 && Foe.добежал(who, ты))) {
            this.наШаг(Шаг.ЗА_СПИНОЙ);
            this.тиков = 0;
            this.заКем = ты;
            if (this.идёт(who)) {
                who.stop();
            }
            who.удирает(false);
            this.отдатьМобов(who, ты);
        }
        if (this.шаг != Шаг.ЗА_СПИНОЙ) {
            return;
        }
        this.заКем = ты;
        if (this.тиков % 10 == 0) {
            this.отдатьМобов(who, ты);
        }
        отКого = страшный;
        место = страшный != null ? Foe.заСпиной(who, ты, страшный) : null;
        доНего = место == null ? доМеста : who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)место));
        boolean уехало = доНего > 3.0;
        // CFR не смог структурировать два перехода: оба вели к false.
        boolean местоСзади = место != null && доНего > (this.пятитсяЗаТобой ? 0.5 : 1.0) && Foe.сзади(who, (Entity)отКого, место);
        boolean надоНазад = страшный != null && ты != null && (ты.distanceTo((Entity)who) < (this.пятитсяЗаТобой ? 1.3 : 1.0) || местоСзади);
        if (надоНазад && !уехало && место != null && !this.тыУбегаешь(who) && !Foe.злойСзади(who, (Entity)отКого) && Fear.лицомК(who, (Entity)отКого, место)) {
            this.пятитсяЗаТобой = true;
            this.куда = who.getBlockPos();
            who.присесть(false);
            return;
        }
        this.пятитсяЗаТобой = false;
        if ((уехало || надоНазад) && this.можноСлать(who) || this.тыУбегаешь(who)) {
            this.наШаг(Шаг.К_ТЕБЕ);
            this.тиков = 0;
            who.присесть(false);
            who.удирает(true);
            this.глядетьНа(who, null);
            this.кТебе(who, ты, true);
            return;
        }
        this.глядетьНа(who, страшный);
        who.присесть(this.идёт(who) == false && доМеста <= 1.6);
        if (страшный != null && this.тиков >= 100) {
            метки = new HashSet<String>(Enemies.про(страшный));
            if (who.враги().нацелился(who) != null) {
                метки.add("на меня");
            }
            Remark.сказать(who, Lines.БОЙ_ЗА_СПИНОЙ, this, метки);
        }
    }

    private void замеритьТебя(BoryaEntity who, PlayerEntity ты, MobEntity злой) {
        long сейчас = who.getWorld().getTime();
        if (this.тыБыл != null && сейчас - this.тыБылВ < 10L) {
            return;
        }
        boolean прочь = false;
        if (this.тыБыл != null && злой != null && сейчас - this.тыБылВ <= 15L) {
            double шx = ты.getX() - this.тыБыл.x;
            double шz = ты.getZ() - this.тыБыл.z;
            double шаг = Math.hypot(шx, шz);
            double отx = ты.getX() - злой.getX();
            double отz = ты.getZ() - злой.getZ();
            double от = Math.hypot(отx, отz);
            boolean bl = прочь = шаг >= 2.4 && от > 0.01 && (шx * отx + шz * отz) / (шаг * от) >= 0.7;
        }
        if (!прочь) {
            this.тыБежишьС = -1L;
        } else if (this.тыБежишьС < 0L) {
            this.тыБежишьС = this.тыБылВ;
        }
        this.тыБыл = ты.getPos();
        this.тыБылВ = сейчас;
    }

    private static boolean добежал(BoryaEntity who, PlayerEntity ты) {
        return (double)ты.distanceTo((Entity)who) <= 6.0 && who.canSee((Entity)ты);
    }

    private boolean тыУбегаешь(BoryaEntity who) {
        return this.тыБежишьС >= 0L && who.getWorld().getTime() - this.тыБежишьС >= 20L;
    }

    private void отдатьМобов(BoryaEntity who, PlayerEntity ты) {
        if (!ты.canTakeDamage()) {
            return;
        }
        int сколько = 0;
        for (MobEntity м : who.враги().злые()) {
            if (!м.isAlive() || м.getTarget() != who) continue;
            м.setTarget((LivingEntity)ты);
            ++сколько;
        }
        if (сколько > 0) {
            McFriend.LOGGER.info("Боря: добежал за спину — мобы на тебя ({})", сколько);
        }
    }

    private void глядетьНа(BoryaEntity who, MobEntity м) {
        if (м != null && who.враги().видит(м)) {
            Gaze.глазами(who, (Entity)м);
            this.глядит = м;
        } else if (this.глядит != null) {
            Gaze.отпустить(who, this.глядит);
            this.глядит = null;
        }
    }

    private void бежитДомой(BoryaEntity who) {
        ServerWorld мир = (ServerWorld)who.getWorld();
        if (ЗлойВШахте.наБегу(who, мир, this.моб)) {
            this.кончить(who);
            return;
        }
        if (!this.комнатаВыбрана && this.дом.contains(who.getBlockPos()) && !who.закроетЗаСобой()) {
            this.комнатаВыбрана = true;
            Set<BlockPos> комната = this.комнатаГде(who.getBlockPos());
            if (this.куда != null && !комната.contains(this.куда)) {
                BlockPos сюда = Burrow.серединаДома(комната);
                McFriend.LOGGER.info("Боря: вошёл, дверь за собой закрыл — вглубь не иду, встану в {}", сюда.toShortString());
                this.послать(who, сюда);
            }
        }
        if (this.дом.contains(who.getBlockPos()) && (!this.идёт(who) || this.куда == null || who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)this.куда)) <= 1.0 && !who.закроетЗаСобой())) {
            if (this.самДомой) {
                McFriend.LOGGER.info("Боря: сам добежал домой");
                this.кончить(who);
                return;
            }
            this.закрыватьДвери = true;
            this.вДоме(who);
            return;
        }
        if (this.самДомой && (!this.идёт(who) || this.тиков > 600)) {
            McFriend.LOGGER.info("Боря: сам до дома не дошёл — дальше как было");
            this.кончить(who);
            return;
        }
        if (!this.идёт(who) || this.тиков > 600) {
            McFriend.LOGGER.info("Боря: до дома не добежал — дальше");
            ЗлойВШахте.неДобежал(who, this.куда);
            this.домНеДоверяетДо = мир.getTime() + 1200L;
            this.бежать(who, this.страшный(who, Foe.игрок(who, 32.0)), null);
        }
    }

    private Set<BlockPos> комнатаГде(BlockPos я) {
        HashSet<BlockPos> комната = new HashSet<BlockPos>();
        ArrayDeque<BlockPos> очередь = new ArrayDeque<BlockPos>();
        комната.add(я);
        очередь.add(я);
        while (!очередь.isEmpty()) {
            BlockPos к = (BlockPos)очередь.poll();
            for (Direction ход : Direction.Type.HORIZONTAL) {
                for (int dy = -1; dy <= 1; ++dy) {
                    BlockPos рядом = к.offset(ход).up(dy);
                    if (!this.дом.contains(рядом) || !комната.add(рядом)) continue;
                    очередь.add(рядом);
                }
            }
        }
        return комната;
    }

    private void вДоме(BoryaEntity who) {
        this.наШаг(Шаг.ДОМА);
        this.тиков = 0;
        if (this.идёт(who)) {
            who.stop();
        }
        who.удирает(false);
        who.безЛопаты(false);
        this.стонБыл = who.враги().стонВ();
        this.проёмы = null;
        this.домаКуда = null;
    }

    private void дома(BoryaEntity who) {
        if (this.опасноДома(who) || this.закрытьЕсли(who)) {
            return;
        }
        Enemies враги = who.враги();
        MobEntity ломится = враги.неспокойный(who, 32.0);
        this.глядетьНа(who, ломится);
        if (ломится == null) {
            this.оглядыватьсяДома(who);
        }
        if (враги.тихо() >= 200L) {
            this.спасся(who);
        }
    }

    private void оглядыватьсяДома(BoryaEntity who) {
        ServerWorld мир = (ServerWorld)who.getWorld();
        long сейчас = мир.getTime();
        Enemies враги = who.враги();
        Vec3d стон = враги.стонПосле(this.стонБыл);
        if (стон != null) {
            this.стонБыл = враги.стонВ();
            Vec3d куда = this.проёмК(who, мир, стон);
            if (куда != null) {
                who.eyes().оглянуться(куда, 25);
                this.домаКуда = куда;
                this.домаДо = сейчас + 25L + 50L;
                if (who.eyes().выходкаСейчас() == 15) {
                    who.eyes().продлить(15, 1.0f);
                } else if (!who.eyes().выходкаИдёт()) {
                    who.eyes().выходка(15, 1.0f);
                }
                McFriend.LOGGER.info("Боря: дома — стонут за стеной, гляжу на {} {}", (мир.getBlockState(BlockPos.ofFloored((Position)куда)).getBlock() instanceof DoorBlock ? "дверь" : "окно"), BlockPos.ofFloored((Position)куда).toShortString());
            }
        }
        if (this.домаКуда == null || сейчас >= this.домаДо) {
            this.домаКуда = this.кудаДома(who, мир);
            this.домаДо = сейчас + 50L + (long)who.getRandom().nextInt(50);
        }
        if (this.домаКуда != null) {
            Gaze.глазами(who, this.домаКуда);
        }
    }

    private List<BlockPos> проёмы(BoryaEntity who, ServerWorld мир) {
        if (this.проёмы != null) {
            return this.проёмы;
        }
        LinkedHashSet<BlockPos> нашли = new LinkedHashSet<BlockPos>();
        BlockPos я = who.getBlockPos();
        for (BlockPos клетка : this.дом) {
            if (клетка.getSquaredDistance((Vec3i)я) > 144.0) continue;
            for (Direction вбок : Direction.Type.HORIZONTAL) {
                for (int вверх = 0; вверх <= 2; ++вверх) {
                    BlockPos где = клетка.offset(вбок).up(вверх);
                    if (this.дом.contains(где)) continue;
                    BlockState блок = мир.getBlockState(где);
                    if (блок.getBlock() instanceof DoorBlock) {
                        нашли.add(блок.get((Property)DoorBlock.HALF) == DoubleBlockHalf.UPPER ? где.toImmutable() : где.up());
                        continue;
                    }
                    if (!(блок.getBlock() instanceof TransparentBlock) && !(блок.getBlock() instanceof PaneBlock)) continue;
                    нашли.add(где.toImmutable());
                }
            }
        }
        this.проёмы = new ArrayList<BlockPos>(нашли);
        return this.проёмы;
    }

    private Vec3d проёмК(BoryaEntity who, ServerWorld мир, Vec3d стон) {
        Vec3d глаза = who.getEyePos();
        double кx = стон.x - глаза.x;
        double кz = стон.z - глаза.z;
        double к = Math.hypot(кx, кz);
        Vec3d лучше = null;
        double ближе = Math.cos(Math.toRadians(70.0));
        if (к > 0.01) {
            for (BlockPos где : this.проёмы(who, мир)) {
                double угол;
                Vec3d с = Vec3d.ofCenter((Vec3i)где);
                double дx = с.x - глаза.x;
                double дz = с.z - глаза.z;
                double д = Math.hypot(дx, дz);
                if (д < 0.5 || д > 12.0 || !((угол = (кx * дx + кz * дz) / (к * д)) > ближе) || !Sights.видноВКлетке((Entity)who, где)) continue;
                ближе = угол;
                лучше = с;
            }
        }
        return лучше != null ? лучше : this.своюДверь(who, мир);
    }

    private Vec3d своюДверь(BoryaEntity who, ServerWorld мир) {
        Vec3d лучше = null;
        double ближе = Double.MAX_VALUE;
        for (BlockPos где : this.проёмы(who, мир)) {
            double д;
            if (!(мир.getBlockState(где).getBlock() instanceof DoorBlock) || !((д = who.getEyePos().squaredDistanceTo(Vec3d.ofCenter((Vec3i)где))) < ближе) || !Sights.видноВКлетке((Entity)who, где)) continue;
            ближе = д;
            лучше = Vec3d.ofCenter((Vec3i)где);
        }
        return лучше;
    }

    private Vec3d кудаДома(BoryaEntity who, ServerWorld мир) {
        Vec3d дверь;
        Random жребий = who.getRandom();
        if (жребий.nextInt(5) < 2 && (дверь = this.своюДверь(who, мир)) != null && (this.домаКуда == null || дверь.squaredDistanceTo(this.домаКуда) > 0.25)) {
            return дверь;
        }
        ArrayList<Vec3d> можно = new ArrayList<Vec3d>();
        for (BlockPos где : this.проёмы(who, мир)) {
            if (!Sights.видноВКлетке((Entity)who, где)) continue;
            можно.add(Vec3d.ofCenter((Vec3i)где));
        }
        for (Sights.Приметное п : Sights.приметное((World)мир, (Entity)who, 6, 2, жребий)) {
            if (п.вид() != Sights.Примета.ВЕЩЬ && п.вид() != Sights.Примета.СВЕТ || !this.уКомнаты(п.где()) || !Sights.видноВКлетке((Entity)who, п.где())) continue;
            можно.add(Vec3d.ofCenter((Vec3i)п.где()));
        }
        if (this.домаКуда != null) {
            Vec3d было = this.домаКуда;
            можно.removeIf(в -> в.squaredDistanceTo(было) < 0.25);
        }
        return можно.isEmpty() ? null : (Vec3d)можно.get(жребий.nextInt(можно.size()));
    }

    private boolean уКомнаты(BlockPos где) {
        if (this.дом.contains(где)) {
            return true;
        }
        for (Direction к : Direction.values()) {
            if (!this.дом.contains(где.offset(к))) continue;
            return true;
        }
        return false;
    }

    private boolean опасноДома(BoryaEntity who) {
        World world;
        MobEntity ворвался;
        boolean настиг;
        Enemies враги = who.враги();
        MobEntity вДоме = враги.вДоме(who, this.дом);
        MobEntity нацелился = враги.нацелился(who);
        boolean bl = настиг = нацелился != null && (double)нацелился.distanceTo((Entity)who) < 2.0 && нацелился.canSee((Entity)who);
        if (вДоме == null && !настиг && this.всёЕщёДома(who)) {
            this.комнаты = null;
            return false;
        }
        ворвался = вДоме != null ? вДоме : (настиг ? нацелился : null);
        if (ворвался != null && this.всёЕщёДома(who) && (world = who.getWorld()) instanceof ServerWorld) {
            BlockPos[] где;
            ServerWorld мир = (ServerWorld)world;
            if (this.комнаты == null) {
                this.комнаты = this.комнатыРядом(who, мир, ворвался);
                this.комнатаПоиск = new Поиск(who, Set.of());
                this.комнатаПоиск.учесть(ворвался);
            }
            if ((где = this.комната(мир)) == ИЩЕТ) {
                return true;
            }
            this.комнаты = null;
            if (где != null) {
                this.вКомнату(who, где, ворвался);
                return true;
            }
        }
        this.комнаты = null;
        this.изДома(who, вДоме, нацелился, настиг);
        return true;
    }

    private boolean всёЕщёДома(BoryaEntity who) {
        BlockPos где = who.getBlockPos();
        if (this.дом.contains(где)) {
            return true;
        }
        BlockState s = who.getWorld().getBlockState(где);
        if (!(s.getBlock() instanceof DoorBlock)) {
            return false;
        }
        Direction вдоль = (Direction)s.get((Property)DoorBlock.FACING);
        return this.дом.contains(где.offset(вдоль)) || this.дом.contains(где.offset(вдоль.getOpposite()));
    }

    private void изДома(BoryaEntity who, MobEntity вДоме, MobEntity нацелился, boolean настиг) {
        McFriend.LOGGER.info("Боря: дома опасно ({}) — бегу дальше", (вДоме != null ? "злой в доме" : (настиг ? "настиг" : "я не дома")));
        this.отДвери(who);
        this.домНеДоверяетДо = who.getWorld().getTime() + 1200L;
        this.бежать(who, вДоме != null ? вДоме : (нацелился != null ? нацелился : this.моб), (Identifier)(вДоме != null ? Lines.БОЙ_В_ДОМЕ : null));
    }

    private ArrayDeque<BlockPos[]> комнатыРядом(BoryaEntity who, ServerWorld мир, MobEntity вДоме) {
        Поиск поиск = new Поиск(who, Set.of());
        поиск.учесть(вДоме);
        List<MobEntity> злые = поиск.злые;
        ArrayList<BlockPos[]> все = new ArrayList<BlockPos[]>();
        for (BlockPos у : this.дом) {
            if (у.getSquaredDistance((Vec3i)who.getBlockPos()) > 256.0) continue;
            for (Direction к2 : Direction.Type.HORIZONTAL) {
                BlockPos дверь = у.offset(к2);
                BlockState s = мир.getBlockState(дверь);
                if (!Terrain.openableDoor(s) || s.get((Property)DoorBlock.HALF) != DoubleBlockHalf.LOWER || ((Direction)s.get((Property)DoorBlock.FACING)).getAxis() != к2.getAxis() || this.неВышло.contains(дверь) || !Foe.неМимо(who, у, злые)) continue;
                все.add(new BlockPos[]{дверь.toImmutable(), у});
            }
        }
        все.sort(Comparator.comparingDouble(к -> who.squaredDistanceTo(Vec3d.ofBottomCenter((Vec3i)к[1]))));
        return new ArrayDeque<BlockPos[]>(все.subList(0, Math.min(6, все.size())));
    }

    private BlockPos[] комната(ServerWorld мир) {
        BlockPos[] к = this.комнаты.poll();
        if (к == null) {
            return null;
        }
        Поиск п = this.комнатаПоиск;
        Breach.Итог итог = Breach.найти(мир, к[1], this.дом, п.где, п.падение, Set.of(к[0]));
        if (итог.вид() == Breach.Вид.ЗАКРЫТО) {
            return к;
        }
        return this.комнаты.isEmpty() ? null : ИЩЕТ;
    }

    private boolean послеУдараДома(BoryaEntity who) {
        MobEntity м;
        LivingEntity livingEntity;
        Set<BlockPos> места = new HashSet<BlockPos>(this.ударенДома);
        BlockPos[] где = this.кКомнате;
        this.ударенДома = null;
        this.кКомнате = null;
        if (who.getWorld().getTime() - this.ударенДомаВ > 40L) {
            return false;
        }
        MobEntity злой = who.враги().нацелился(who);
        if (злой == null && (livingEntity = who.getAttacker()) instanceof MobEntity && !Compat.этоУмныйНпс((Entity)livingEntity) && (м = (MobEntity)livingEntity).isAlive()) {
            злой = м;
        }
        this.дом = места;
        if (this.всёЕщёДома(who) && злой != null) {
            boolean настиг;
            MobEntity вДоме = who.враги().вДоме(who, места);
            boolean bl = настиг = (double)злой.distanceTo((Entity)who) < 2.0 && злой.canSee((Entity)who);
            if (где != null || вДоме != null || настиг) {
                this.моб = злой;
                this.закрыватьДвери = true;
                who.враги().заметил(злой);
                if (где == null) {
                    this.вДоме(who);
                    return true;
                }
                this.вКомнату(who, где, злой);
                if (this.шаг == Шаг.В_КОМНАТУ) {
                    this.тиков = this.кКомнатеТиков;
                }
                return true;
            }
        }
        this.дом = Set.of();
        this.домНеДоверяетДо = who.getWorld().getTime() + 1200L;
        return false;
    }

    boolean укрылся() {
        return switch (this.шаг.ordinal()) {
            case 9, 10, 11, 12, 13, 14, 15, 16, 20 -> true;
            default -> false;
        };
    }

    private boolean ещёБежитВКомнату(BoryaEntity who) {
        BlockState s = who.getWorld().getBlockState(this.дверь);
        return s.getBlock() instanceof DoorBlock && ((Boolean)s.get((Property)DoorBlock.OPEN) != false || who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)this.уДвери)) > 1.6);
    }

    private static boolean неМимо(BoryaEntity who, BlockPos куда, List<MobEntity> злые) {
        Vec3d а = who.getPos();
        Vec3d б = Vec3d.ofBottomCenter((Vec3i)куда);
        for (MobEntity м : злые) {
            if (!(м.getPos().distanceTo(а) < 2.0 ? б.subtract(а).normalize().dotProduct(м.getPos().subtract(а).normalize()) > 0.5 : Foe.доОтрезка(м.getPos(), а, б) < 2.0)) continue;
            return false;
        }
        return true;
    }

    private static double доОтрезка(Vec3d т, Vec3d а, Vec3d б) {
        double dx = б.x - а.x;
        double dz = б.z - а.z;
        double длина = dx * dx + dz * dz;
        double доля = длина < 1.0E-6 ? 0.0 : MathHelper.clamp((double)(((т.x - а.x) * dx + (т.z - а.z) * dz) / длина), (double)0.0, (double)1.0);
        return Math.hypot(т.x - (а.x + dx * доля), т.z - (а.z + dz * доля));
    }

    private void вКомнату(BoryaEntity who, BlockPos[] где, MobEntity вДоме) {
        McFriend.LOGGER.info("Боря: злой в доме — прячусь в другой комнате, за дверью {}", где[0].toShortString());
        who.неЗакрывать(this.дверь);
        this.дверь = где[0];
        this.уДвери = где[1];
        this.закрывает = false;
        this.наШаг(Шаг.В_КОМНАТУ);
        this.тиков = 0;
        who.безЛопаты(true);
        who.удирает(true);
        who.eyes().отпустить();
        Remark.сказать(who, Lines.БОЙ_В_ДОМЕ, this, Enemies.про(вДоме));
        if (who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)где[1])) <= 1.0) {
            if (this.идёт(who)) {
                who.stop();
            }
            this.trip = -1;
        } else if (!this.послать(who, где[1])) {
            this.изДома(who, вДоме, null, false);
        }
    }

    private void вКомнате(BoryaEntity who) {
        boolean закрывают;
        boolean наМесте;
        BlockState s;
        block9: {
            boolean настиг;
            MobEntity нацелился;
            block8: {
                s = who.getWorld().getBlockState(this.дверь);
                нацелился = who.враги().нацелился(who);
                настиг = нацелился != null && (double)нацелился.distanceTo((Entity)who) < 2.0 && нацелился.canSee((Entity)who);
                наМесте = who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)this.уДвери)) <= 1.6;
                закрывают = who.закрываетДверь();
                if (!(s.getBlock() instanceof DoorBlock) || this.тиков > 200 || настиг && (!наМесте ? !Foe.неМимо(who, this.уДвери, List.of(нацелился)) : (Boolean)s.get((Property)DoorBlock.OPEN) == false)) break block8;
                if ((!this.закрывает || закрывают || !((Boolean)s.get((Property)DoorBlock.OPEN)).booleanValue()) && (this.идёт(who) || наМесте || закрывают)) break block9;
            }
            this.изДома(who, who.враги().вДоме(who, this.дом), нацелился, настиг);
            return;
        }
        if (закрывают) {
            return;
        }
        if (!((Boolean)s.get((Property)DoorBlock.OPEN)).booleanValue()) {
            if (наМесте) {
                McFriend.LOGGER.info("Боря: спрятался за дверью {}", this.дверь.toShortString());
                this.неВышло.add(this.дверь);
                this.отДвери(who);
                this.вДоме(who);
            }
            return;
        }
        if (!наМесте || this.закрывает) {
            return;
        }
        if (this.идёт(who)) {
            who.stop();
        }
        who.закрытьДверь(this.дверь, this.уДвери);
        this.закрывает = true;
    }

    private boolean закрытьЕсли(BoryaEntity who) {
        BlockPos[] найдена;
        World world;
        if (!this.закрыватьДвери || who.закрываетДверь() || !((world = who.getWorld()) instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        if (this.поиск == null) {
            if (мир.getTime() < this.заливкаВ) {
                return false;
            }
            this.поиск = new Поиск(who, this.неВышло);
        }
        if ((найдена = this.искать(who, мир)) == null) {
            return false;
        }
        this.дверь = найдена[0];
        this.уДвери = найдена[1];
        this.закрывает = false;
        this.наШаг(Шаг.ДВЕРЬ);
        this.тиков = 0;
        if (Foe.доДвери(who, найдена[0]) <= 1.6) {
            if (this.идёт(who)) {
                who.stop();
            }
            this.trip = -1;
        } else if (!this.послать(who, найдена[1])) {
            McFriend.LOGGER.info("Боря: к двери не пройти — сижу дома как есть");
            this.неВышло.add(найдена[0]);
            this.отДвери(who);
            this.вДоме(who);
        }
        return true;
    }

    private BlockPos[] искать(BoryaEntity who, ServerWorld мир) {
        Поиск п = this.поиск;
        long с = System.nanoTime();
        Breach.Итог итог = Breach.найти(мир, who.getBlockPos(), this.дом, п.где, п.падение, п.мимо);
        п.нс += System.nanoTime() - с;
        п.клеток += итог.клеток();
        ++п.заливок;
        if (итог.вид() == Breach.Вид.ДВЕРЬ) {
            п.двери.add(итог);
            п.мимо.add(итог.дверь());
            if (п.двери.size() < 4) {
                return null;
            }
        } else if (итог.вид() == Breach.Вид.ДЫРЯВЫЙ && п.двери.isEmpty() && !this.дырявый && this.дом.contains(who.getBlockPos())) {
            this.дырявый = true;
            McFriend.LOGGER.info("Боря: дом дырявый — с улицы дойдут мимо дверей, двери не трогаю (заливка {} клеток)", п.клеток);
        }
        this.поиск = null;
        this.заливкаВ = мир.getTime() + 10L;
        return this.выбрать(who, мир, п);
    }

    private BlockPos[] выбрать(BoryaEntity who, ServerWorld мир, Поиск п) {
        Breach.Итог лучше = null;
        double ближе = Double.MAX_VALUE;
        for (Breach.Итог д : п.двери) {
            Vec3d середина = Vec3d.ofCenter((Vec3i)д.дверь());
            double мне = who.getPos().distanceTo(середина);
            if (п.злые.stream().anyMatch(м -> м.getPos().distanceTo(середина) < мне)) continue;
            if (Foe.тыУ(мир, д.дверь())) {
                if (д.дверь().equals(this.ждётУ)) continue;
                this.ждётУ = д.дверь();
                McFriend.LOGGER.info("Боря: ты у двери {} — жду, пока отойдёшь", д.дверь().toShortString());
                continue;
            }
            double даль = who.squaredDistanceTo(Vec3d.ofBottomCenter((Vec3i)д.изнутри()));
            if (!(даль < ближе)) continue;
            ближе = даль;
            лучше = д;
        }
        if (лучше == null) {
            return null;
        }
        this.ждётУ = null;
        McFriend.LOGGER.info("Боря: с улицы дойдут через дверь {} — иду закрыть (дверей {}, заливок {} по тику, {} клеток, {} мс)", new Object[]{лучше.дверь().toShortString(), п.двери.size(), п.заливок, п.клеток, String.format(Locale.ROOT, "%.2f", (double)п.нс / 1000000.0)});
        return new BlockPos[]{лучше.дверь(), лучше.изнутри()};
    }

    private static boolean тыУ(ServerWorld мир, BlockPos дверь) {
        Vec3d середина = Vec3d.ofBottomCenter((Vec3i)дверь);
        for (PlayerEntity ты : мир.getPlayers()) {
            if (!EntityPredicates.EXCEPT_SPECTATOR.test(ты) || !ты.isAlive() || !(Math.abs(ты.getY() - середина.y) < 2.0) || !(ты.getPos().subtract(середина).horizontalLength() < 2.0)) continue;
            return true;
        }
        return false;
    }

    private void кДвери(BoryaEntity who) {
        boolean уДвери;
        ServerWorld мир;
        if (this.опасноДома(who)) {
            return;
        }
        BlockState s = who.getWorld().getBlockState(this.дверь);
        if (!(s.getBlock() instanceof DoorBlock) || !((Boolean)s.get((Property)DoorBlock.OPEN)).booleanValue()) {
            McFriend.LOGGER.info("Боря: дверь {} закрыта — сижу дома", this.дверь.toShortString());
            this.отДвери(who);
            this.вДоме(who);
            return;
        }
        World world = who.getWorld();
        if (world instanceof ServerWorld && Foe.тыУ(мир = (ServerWorld)world, this.дверь)) {
            McFriend.LOGGER.info("Боря: ты у двери {} — жду, пока отойдёшь", this.дверь.toShortString());
            this.ждётУ = this.дверь;
            this.отДвери(who);
            this.вДоме(who);
            return;
        }
        if (this.тиков > 200 || this.закрывает && !who.закрываетДверь()) {
            McFriend.LOGGER.info("Боря: дверь {} закрыть не вышло — сижу дома как есть", this.дверь.toShortString());
            this.неВышло.add(this.дверь);
            this.отДвери(who);
            this.вДоме(who);
            return;
        }
        if (this.закрывает) {
            return;
        }
        this.глядетьНа(who, who.враги().ближний(who, 32.0));
        boolean bl = уДвери = Foe.доДвери(who, this.дверь) <= 1.6;
        if (this.идёт(who) && !уДвери) {
            return;
        }
        if (!уДвери && Foe.доДвери(who, this.дверь) > 2.2) {
            McFriend.LOGGER.info("Боря: до двери {} не дошёл — сижу дома как есть", this.дверь.toShortString());
            this.неВышло.add(this.дверь);
            this.отДвери(who);
            this.вДоме(who);
            return;
        }
        if (this.идёт(who)) {
            who.stop();
        }
        if (this.глядит != null) {
            Gaze.отпустить(who, this.глядит);
            this.глядит = null;
        }
        who.закрытьДверь(this.дверь, this.уДвери);
        this.закрывает = true;
    }

    private static double доДвери(BoryaEntity who, BlockPos дверь) {
        return who.getPos().subtract(Vec3d.ofBottomCenter((Vec3i)дверь)).horizontalLength();
    }

    private void отДвери(BoryaEntity who) {
        who.неЗакрывать(this.дверь);
        this.дверь = null;
        this.уДвери = null;
        this.закрывает = false;
        this.заливкаВ = 0L;
        this.поиск = null;
    }

    private boolean вНору(BoryaEntity who, ServerWorld мир, boolean говорить) {
        if (this.зарыться(who, мир, говорить)) {
            return true;
        }
        McFriend.LOGGER.info("Боря: злой нацелился — спрятаться негде, бегу прочь");
        this.прочь(who);
        return false;
    }

    private boolean зарыться(BoryaEntity who, ServerWorld мир, boolean говорить) {
        Burrow нора = Burrow.найтиБезДома(who, мир);
        if (нора == null) {
            return false;
        }
        McFriend.LOGGER.info("Боря: злой нацелился — прячусь: {}", нора);
        if (говорить) {
            HashSet<String> метки = new HashSet<String>(Enemies.про(this.моб));
            метки.addAll(Foe.небо(who));
            Remark.сказать(who, Lines.БОЙ_НОРА, this, метки);
        }
        this.нора = нора;
        this.нораПодЗемлёй = Where.подЗемлёй(мир, who.getBlockPos());
        this.наШаг(Шаг.НОРА);
        this.тиков = 0;
        this.изНорыЗабыть();
        who.безЛопаты(true);
        who.удирает(true);
        who.eyes().отпустить();
        return true;
    }

    private void прячется(BoryaEntity who, ServerWorld мир) {
        MobEntity нацелился = who.враги().нацелился(who);
        if (нацелился != null && (double)нацелился.distanceTo((Entity)who) < 2.0 && !this.нора.лёг && !this.загнан) {
            this.нора = null;
            this.моб = нацелился;
            if (this.наСтолб(who, мир, нацелился)) {
                return;
            }
            McFriend.LOGGER.info("Боря: прятался — настиг, бегу");
            this.прочь(who);
            return;
        }
        if (нацелился != null && this.загнан && !this.нора.лёг && (double)нацелился.distanceTo((Entity)who) < 2.0 && this.толкнул < 2 && мир.getTime() >= this.толкнутьВ) {
            ++this.толкнул;
            this.толкнутьВ = мир.getTime() + 12L;
            Bunker.оттолкнуть(who, нацелился);
        }
        if (!this.нора.tick(who, мир)) {
            McFriend.LOGGER.info("Боря: спрятаться не вышло — {}", this.нора);
            this.нора = null;
            this.нораСноваВ = мир.getTime() + 100L;
            this.прочь(who);
            return;
        }
        if (this.нора.лёг) {
            this.лечь(who);
            if (this.нора.шаг == Burrow.Шаг.ЛЕЖИТ) {
                if (this.нора.ниша()) {
                    this.нора.лицомКВыходу(who);
                }
                this.приТебе = Foe.игрок(who, 16.0) != null;
                this.наШаг(Шаг.В_НОРЕ);
                this.тиков = 0;
                this.загнан = false;
                this.зарылся(who, мир);
            }
        }
    }

    private void зарылся(BoryaEntity who, ServerWorld мир) {
        if (!this.сказатьЗарылся || this.зарылсяСказал) {
            return;
        }
        this.сказатьЗарылся = false;
        this.зарылсяСказал = true;
        PlayerEntity кому = мир.getClosestPlayer(who.getX(), who.getY(), who.getZ(), 512.0, кто -> кто.isAlive());
        if (кому != null) {
            кому.sendMessage((Text)Text.translatable((String)(who.нораСтоя() ? "mcfriend.box.hid" : "mcfriend.burrow.hid"), (Object[])new Object[]{who.getBlockX(), who.getBlockY(), who.getBlockZ()}), false);
        }
    }

    private boolean вКоробку(BoryaEntity who, ServerWorld мир, MobEntity от, boolean говорить) {
        Bunker коробка = Bunker.вокруг(who, мир, от);
        if (коробка == null) {
            return false;
        }
        if (от != null && (double)от.distanceTo((Entity)who) < 1.5) {
            if (this.наСтолб(who, мир, от)) {
                return true;
            }
            if (!this.загнан) {
                return false;
            }
            if (this.толкнул < 2 && мир.getTime() >= this.толкнутьВ) {
                ++this.толкнул;
                this.толкнутьВ = мир.getTime() + 12L;
                Bunker.оттолкнуть(who, от);
            }
        }
        McFriend.LOGGER.info("Боря: {} в {} бл — окапываюсь в {}", new Object[]{от != null ? от.getType().getName().getString() : "злых нет", от != null ? String.format(Locale.ROOT, "%.1f", Float.valueOf(от.distanceTo((Entity)who))) : "-", коробка.низ.toShortString()});
        if (говорить) {
            Remark.сказать(who, Lines.БОЙ_КОРОБКА, this, от != null ? Enemies.про(от) : Set.of());
        }
        коробка.толкнул = this.толкнул;
        this.коробка = коробка;
        this.нораПодЗемлёй = Where.подЗемлёй(мир, who.getBlockPos());
        this.нора = null;
        this.моб = от;
        this.сказатьЗарылся = true;
        this.наШаг(Шаг.КОРОБКА);
        this.тиков = 0;
        if (this.идёт(who)) {
            who.stop();
        }
        who.удирает(false);
        who.безЛопаты(false);
        who.eyes().отпустить();
        коробка.держать(who);
        return true;
    }

    private void строитКоробку(BoryaEntity who, ServerWorld мир) {
        MobEntity нацелился;
        if (this.коробка.готов()) {
            McFriend.LOGGER.info("Боря: окопался — {} блоков, {}", this.коробка.поставлено.size(), this.коробка.низ.toShortString());
            ArrayList<BlockPos> ломать = new ArrayList<BlockPos>(who.нораОткрыть());
            ломать.addAll(this.коробка.чтоЛомать(who, мир));
            who.нораОткрыть(ломать);
            who.нораСтоя(true);
            this.коробка = null;
            this.загнан = false;
            this.наШаг(Шаг.В_КОРОБКЕ);
            this.тиков = 0;
            this.изНорыЗабыть();
            this.зарылся(who, мир);
            return;
        }
        if (!this.коробка.наМесте(who) || !this.коробка.строить(who, мир)) {
            McFriend.LOGGER.info("Боря: коробка не вышла — поставил {}", this.коробка.поставлено.size());
            this.толкнул = this.коробка.толкнул;
            this.коробка = null;
            MobEntity нацелился2 = who.враги().нацелился(who);
            if (нацелился2 == null || !this.наСтолб(who, мир, нацелился2)) {
                this.прочь(who);
            }
            return;
        }
        if (this.коробка.ждёт() && (нацелился = who.враги().нацелился(who)) != null && who.canSee((Entity)нацелился)) {
            Gaze.глазами(who, (Entity)нацелился);
        }
    }

    private static boolean злойУКоробки(BoryaEntity who) {
        return who.враги().рядом(who, 16.0);
    }

    private boolean пробита(BoryaEntity who, ServerWorld мир) {
        MobEntity кто;
        if (who.age % 10 != 0 || !this.дыра(who, мир)) {
            return false;
        }
        MobEntity от = who.враги().нацелился(who);
        McFriend.LOGGER.info("Боря: коробку пробили");
        if (this.вКоробку(who, мир, от, false)) {
            return true;
        }
        who.нораОткрыть(List.of());
        MobEntity mobEntity = кто = от != null ? от : this.моб;
        if (кто != null && кто.isAlive()) {
            this.бежать(who, кто, null);
        } else {
            this.спасся(who);
        }
        return true;
    }

    private boolean дыра(BoryaEntity who, ServerWorld мир) {
        for (BlockPos где : who.нораОткрыть()) {
            if (!мир.getBlockState(где).isAir()) continue;
            return true;
        }
        return false;
    }

    private boolean наСтолб(BoryaEntity who, ServerWorld мир, MobEntity от) {
        Pillar столб;
        Pillar pillar = столб = от instanceof ZombieEntity ? Pillar.под(who, мир, от) : null;
        if (столб == null) {
            return false;
        }
        McFriend.LOGGER.info("Боря: {} в {} бл — ставлю столб в {} блока", new Object[]{от.getType().getName().getString(), String.format(Locale.ROOT, "%.1f", Float.valueOf(от.distanceTo((Entity)who))), столб.высота});
        this.столб = столб;
        this.наШаг(Шаг.СТОЛБ);
        this.тиков = 0;
        if (this.идёт(who)) {
            who.stop();
        }
        who.удирает(false);
        столб.держать(who);
        return true;
    }

    private void строитСтолб(BoryaEntity who, ServerWorld мир) {
        if (this.столб.готов()) {
            McFriend.LOGGER.info("Боря: на столбе — сижу, пока не уйдёт");
            if (!this.столб.сказал) {
                this.столб.сказал = true;
                Remark.сказать(who, Lines.БОЙ_НА_СТОЛБЕ, this, Enemies.про(this.моб));
            }
            this.наШаг(Шаг.НА_СТОЛБЕ);
            this.тиков = 0;
            return;
        }
        if (!this.столб.наСтолбе(who) || !this.столб.строить(who, мир)) {
            McFriend.LOGGER.info("Боря: столб не вышел — бегу");
            this.столб = null;
            this.прочь(who);
            return;
        }
        MobEntity внизу = who.враги().нацелился(who);
        if (внизу != null) {
            this.моб = внизу;
            Gaze.глазами(who, (Entity)внизу);
        }
    }

    private void наСтолбе(BoryaEntity who, ServerWorld мир) {
        MobEntity достаёт = Wood.достаёт(who);
        if (!this.столб.наСтолбе(who) || достаёт != null) {
            MobEntity от;
            McFriend.LOGGER.info("Боря: со столба — {}", достаёт != null ? "достаёт " + достаёт.getType().getName().getString() : "сбили");
            this.столб = null;
            MobEntity mobEntity = от = достаёт != null ? достаёт : who.враги().нацелился(who);
            if (от != null) {
                this.бежать(who, от, null);
            } else {
                this.спасся(who);
            }
            return;
        }
        this.столб.держать(who);
        MobEntity внизу = who.враги().нацелился(who);
        if (внизу != null) {
            this.моб = внизу;
            Gaze.глазами(who, (Entity)внизу);
            return;
        }
        if (Foe.тихоРядом(who) && !Foe.злойУСтолба(who)) {
            McFriend.LOGGER.info("Боря: ушёл — слезаю, разбирая столб");
            this.наШаг(Шаг.СЛЕЗАЕТ);
            this.тиков = 0;
        }
    }

    private static boolean злойУСтолба(BoryaEntity who) {
        for (MobEntity м : who.враги().злые()) {
            if (!м.isAlive() || !(Math.hypot(м.getX() - who.getX(), м.getZ() - who.getZ()) <= 4.0)) continue;
            return true;
        }
        return false;
    }

    private void слезает(BoryaEntity who, ServerWorld мир) {
        if (who.враги().нацелился(who) != null) {
            McFriend.LOGGER.info("Боря: слезал — снова нацелился, наверх");
            this.наШаг(Шаг.СТОЛБ);
            return;
        }
        if (this.столб.разобрать(who, мир)) {
            McFriend.LOGGER.info("Боря: слез, столб разобрал");
            this.столб = null;
            this.спасся(who);
        }
    }

    private void лечь(BoryaEntity who) {
        if (who.нораСтоя() || (this.нора != null ? this.нора.ниша() : Burrow.вРост(who))) {
            this.лёжа = false;
            if (who.isInPose(EntityPose.SLEEPING)) {
                who.setPose(EntityPose.STANDING);
            }
            Vec3d стоя = who.getVelocity();
            who.setVelocity(0.0, стоя.y, 0.0);
            return;
        }
        this.лёжа = true;
        who.удирает(false);
        if (!who.isInPose(EntityPose.SLEEPING)) {
            who.setPose(EntityPose.SLEEPING);
        }
        Vec3d v = who.getVelocity();
        who.setVelocity(0.0, v.y, 0.0);
    }

    private void бояться(BoryaEntity who) {
        if (!this.лёжа) {
            who.присесть(true);
        }
        who.осматриваться();
        if (who.age - this.вНореБыл > 40) {
            McFriend.LOGGER.info("Боря: в норе — {}, голова по сторонам, лицо страх", (this.лёжа ? "лёжа" : "присел"));
        }
        this.вНореБыл = who.age;
        if (who.age < this.сторонаВНореДо && this.сторонаВНореДо - who.age <= 120) {
            return;
        }
        float угол = 20.0f + who.getRandom().nextFloat() * 40.0f;
        this.сторонаВНоре = this.сторонаВНоре > 0.0f ? -угол : угол;
        float наклон = who.getRandom().nextFloat() < 0.3f ? -(5.0f + who.getRandom().nextFloat() * 15.0f) : 0.0f;
        this.сторонаВНореДо = who.age + 40 + who.getRandom().nextInt(61);
        Vec3d куда = who.getEyePos().add(Vec3d.fromPolar((float)наклон, (float)(who.bodyYaw + this.сторонаВНоре)).multiply(8.0));
        who.eyes().смотреть(куда, false);
        who.eyes().выходка(16, (float)(this.сторонаВНореДо - who.age) / 20.0f + 0.5f);
    }

    private boolean ночьДляНоры(ServerWorld мир) {
        return мир.isNight() && мир.getDifficulty() != Difficulty.PEACEFUL && !this.нораПодЗемлёй;
    }

    private void вНоре(BoryaEntity who, ServerWorld мир) {
        boolean вНише;
        this.лечь(who);
        this.бояться(who);
        boolean вКоробке = who.нораСтоя();
        if (вКоробке && this.пробита(who, мир)) {
            return;
        }
        if (!вКоробке && this.откопали(who, мир)) {
            return;
        }
        boolean тихо = this.тиков >= 10 && Foe.тихоУНоры(who) && (!вКоробке || !Foe.злойУКоробки(who) && this.тиков >= 100);
        this.кричатьИзНоры(who, тихо);
        вНише = !вКоробке && (this.нора != null ? this.нора.ниша() : Burrow.вРост(who));
        if ((вКоробке || вНише) && ЗлойВШахте.изКоробкиНаверх(who, мир, тихо)) {
            who.нораОткрыть(List.of());
            this.коробка = null;
            this.нора = null;
            this.лёжа = false;
            who.setPose(EntityPose.STANDING);
            this.кончить(who);
            return;
        }
        if (this.ночьДляНоры(мир) && (!who.вПутиДомой() || who.ранен())) {
            if ("провожу".equals(who.ответПроводить())) {
                who.ответПроводить("");
                this.сразуИдём = true;
                if (вКоробке) {
                    this.покинулКоробкуВ = мир.getTime() + 100L;
                }
                this.наШаг(Шаг.ВЫКАПЫВАЕТСЯ);
                this.тиков = 0;
                return;
            }
            if (Foe.игрок(who, 4.0) != null && !who.отказалиПроводить() && тихо) {
                if (вКоробке) {
                    this.покинулКоробкуВ = мир.getTime() + 100L;
                }
                this.наШаг(Шаг.ВЫКАПЫВАЕТСЯ);
                this.тиков = 0;
            }
            return;
        }
        if (вКоробке ? !тихо : !тихо || who.враги().тихо() < 200L && Foe.игрок(who, 4.0) == null) {
            return;
        }
        if (вКоробке) {
            // Начали вылезать из коробки — не закладываемся обратно,
            // пока не выберемся: иначе блок над головой ставится и
            // ломается по кругу (issue #6).
            this.покинулКоробкуВ = мир.getTime() + 100L;
        }
        this.наШаг(Шаг.ВЫХОДИТ);
        this.тиков = 0;
    }

    private static Set<BlockPos> домРядом(BoryaEntity who, ServerWorld мир) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || !мир.canSetBlock(BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z()))) {
            return Set.of();
        }
        return Burrow.местаДома(who, мир, 100.0);
    }

    private static boolean тихоРядом(BoryaEntity who) {
        Enemies враги = who.враги();
        return враги.нацелился(who) == null && враги.ближний(who, 16.0) == null && враги.тихо() >= 100L;
    }

    private static boolean тихоУНоры(BoryaEntity who) {
        PlayerEntity ты = Foe.игрок(who, 7.0);
        return ты != null ? who.враги().уНоры(who, ты).isEmpty() : Foe.тихоРядом(who);
    }

    private boolean откопали(BoryaEntity who, ServerWorld мир) {
        List<BlockPos> вход;
        PlayerEntity ты = Foe.игрок(who, 8.0);
        if (ты == null || who.age % 5 != 0) {
            return false;
        }
        List<BlockPos> list = вход = who.нораВход().isEmpty() ? who.нораОткрыть() : who.нораВход();
        if (вход.stream().noneMatch(где -> мир.getBlockState(где).isAir())) {
            return false;
        }
        McFriend.LOGGER.info("Боря: ты меня откопал");
        List<MobEntity> злые = who.враги().уНоры(who, ты);
        if (!злые.isEmpty() && Burrow.вРост(who)) {
            who.нораОткрыть(List.of());
            this.лёжа = false;
            who.setPose(EntityPose.STANDING);
            this.бежать(who, злые.get(0), null);
            return true;
        }
        this.наШаг(this.ночьДляНоры(мир) && !who.отказалиПроводить() ? Шаг.ВЫКАПЫВАЕТСЯ : Шаг.ВЫХОДИТ);
        this.тиков = 0;
        return true;
    }

    private void вылезКТебе(BoryaEntity who, ServerWorld мир, PlayerEntity ты) {
        BlockPos место;
        McFriend.LOGGER.info("Боря: вылез к тебе{}", (this.приТебе ? ", зарылся при тебе" : ""));
        if (мир.getTime() - this.кричалТутВ < 100L || !Remark.сказать(who, Lines.БОЙ_ВЫЛЕЗ, this, this.тыПришёл())) {
            who.eyes().выходка(9, 1.0f);
        }
        if ((место = Spots.near((BlockView)who.getWorld(), Spots.of(who.getWorld()), ты.getBlockPos(), 1, 4, 4, 3, ты.getBlockPos(), who.getHeight())) == null || место.equals(who.getBlockPos())) {
            this.кончить(who);
            return;
        }
        this.наШаг(Шаг.ВЫШЕЛ_К_ТЕБЕ);
        this.тиков = 0;
        who.hurry(true);
        if (!this.послать(who, место)) {
            this.кончить(who);
        }
    }

    private Set<String> тыПришёл() {
        return this.приТебе ? Set.of() : Set.of("ты пришёл");
    }

    private void вышелКТебе(BoryaEntity who) {
        if (this.бежатьЕсли(who)) {
            return;
        }
        if (!this.идёт(who) || this.тиков > 100) {
            this.кончить(who);
        }
    }

    private void кричатьИзНоры(BoryaEntity who, boolean тихо) {
        PlayerEntity ты = Foe.игрок(who, 16.0);
        double даль = ты == null ? Double.MAX_VALUE : (double)ты.distanceTo((Entity)who);
        long сейчас = who.getWorld().getTime();
        if (даль <= 4.0) {
            this.кНореПодошёл = true;
        }
        if (даль <= 7.0) {
            this.кНореШёл = true;
            if (this.ближеС < 0L) {
                this.ближеС = сейчас;
            }
            if (тихо && !this.крикнулТут && даль > 4.0 && сейчас - this.ближеС >= 40L) {
                this.крикнулТут = true;
                this.кричалТутВ = сейчас;
                McFriend.LOGGER.info("Боря: из норы тебе — «я тут»");
                Remark.сказать(who, Lines.БОЙ_Я_ТУТ, this, this.тыПришёл());
            } else if (!тихо && !this.крикнулОнТут && this.тиков >= 10) {
                this.крикнулОнТут = true;
                int злых = who.враги().уНоры(who, ты).size();
                McFriend.LOGGER.info("Боря: из норы тебе — «он ещё тут», злых {}", злых);
                Remark.сказать(who, Lines.БОЙ_ОН_ТУТ, this, Set.of(злых > 1 ? "много злых" : "один злой"));
            }
            return;
        }
        this.ближеС = -1L;
        if (даль > 10.0 && this.кНореШёл) {
            if (!this.кНореПодошёл) {
                McFriend.LOGGER.info("Боря: из норы тебе — «не уходи»");
                Remark.сказать(who, Lines.БОЙ_НЕ_УХОДИ, this);
            }
            this.изНорыЗабыть();
        }
    }

    private void изНорыЗабыть() {
        this.кНореШёл = false;
        this.кНореПодошёл = false;
        this.крикнулТут = false;
        this.крикнулОнТут = false;
        this.ближеС = -1L;
    }

    private boolean домойСам(BoryaEntity who, ServerWorld мир) {
        Set<BlockPos> места = Foe.домРядом(who, мир);
        BlockPos место = Burrow.серединаДома(места);
        if (место == null) {
            return false;
        }
        this.дом = места;
        this.самДомой = true;
        this.моб = null;
        this.наШаг(Шаг.ДОМОЙ);
        this.тиков = 0;
        this.комнатаВыбрана = false;
        who.безЛопаты(true);
        who.hurry(true);
        who.догоняет(true);
        who.eyes().отпустить();
        if (this.послать(who, место)) {
            return true;
        }
        this.самДомой = false;
        this.вольно(who);
        return false;
    }

    private void выходит(BoryaEntity who, ServerWorld мир) {
        if (who.нораСтоя() && мир.getTime() >= this.покинулКоробкуВ && who.враги().нацелился(who) != null && this.вКоробку(who, мир, who.враги().нацелился(who), false)) {
            McFriend.LOGGER.info("Боря: выходил из коробки — снова нацелился, закрываюсь");
            return;
        }
        if (!Burrow.открыть(who, мир, this)) {
            this.лечь(who);
            return;
        }
        this.лёжа = false;
        who.setPose(EntityPose.STANDING);
        PlayerEntity ты = Foe.игрок(who, 7.0);
        if (ты != null && !Foe.тыДрался(ты)) {
            List<MobEntity> злые = who.враги().уНоры(who, ты);
            if (!злые.isEmpty()) {
                this.бежать(who, злые.get(0), null);
            } else {
                this.вылезКТебе(who, мир, ты);
            }
            return;
        }
        this.спасся(who);
    }

    private void прочь(BoryaEntity who) {
        MobEntity от;
        BlockPos укрытие;
        MobEntity стрелок = who.враги().стрелок(who);
        BlockPos blockPos = укрытие = стрелок != null ? Foe.укрытие(who, стрелок) : null;
        if (укрытие != null) {
            McFriend.LOGGER.info("Боря: стреляют — в укрытие {}", укрытие.toShortString());
            Remark.сказать(who, Lines.БОЙ_СТРЕЛЯЕТ, this);
            this.моб = стрелок;
            this.наШаг(Шаг.УКРЫТИЕ);
            this.тиков = 0;
            this.спокойноС = -1L;
            who.безЛопаты(true);
            who.удирает(true);
            this.послать(who, укрытие);
            return;
        }
        MobEntity mobEntity = от = this.моб != null && this.моб.isAlive() ? this.моб : who.враги().нацелился(who);
        if (от == null) {
            this.кончить(who);
            return;
        }
        this.моб = от;
        this.наШаг(Шаг.ПРОЧЬ);
        this.тиков = 0;
        BlockPos цель = Foe.прочьОт(who, от, 14.0, this.прочьСдвиг);
        who.безЛопаты(true);
        who.удирает(true);
        this.прочьВ = who.getWorld().getTime();
        if (цель != null) {
            this.загнан = false;
            this.глядетьНа(who, null);
            this.послать(who, цель);
        } else {
            this.некуда(who);
        }
    }

    private void некуда(BoryaEntity who) {
        ServerWorld мир = (ServerWorld)who.getWorld();
        boolean был = this.загнан;
        this.загнан = true;
        this.куда = null;
        if (this.вКоробку(who, мир, this.моб != null && this.моб.isAlive() ? this.моб : who.враги().нацелился(who), false)) {
            return;
        }
        if (мир.getTime() >= this.нораСноваВ && this.зарыться(who, мир, false)) {
            this.сказатьЗарылся = true;
            return;
        }
        who.удирает(false);
        if (!был) {
            McFriend.LOGGER.info("Боря: бежать прочь некуда, зарыться негде — стою, гляжу на него");
        }
    }

    private void убегает(BoryaEntity who) {
        long сейчас = who.getWorld().getTime();
        MobEntity нацелился = who.враги().нацелился(who);
        if (нацелился != null || who.ранен() && who.враги().ближний(who, 16.0) != null) {
            boolean вплотную;
            boolean думает;
            this.спокойноС = -1L;
            if (нацелился != null && who.isOnGround() && (double)нацелился.distanceTo((Entity)who) >= 8.0 && (this.вКоробку(who, (ServerWorld)who.getWorld(), нацелился, true) || this.наСтолб(who, (ServerWorld)who.getWorld(), нацелился))) {
                return;
            }
            boolean идёт = this.идёт(who);
            boolean bl = думает = идёт && who.getRoute().isEmpty();
            if (идёт && !думает) {
                this.прочьСдвиг = 0;
            }
            MobEntity злой = нацелился != null ? нацелился : who.враги().ближний(who, 16.0);
            boolean bl2 = вплотную = злой != null && (double)злой.distanceTo((Entity)who) < 4.0;
            if (!идёт && !this.загнан && вплотную && this.куда != null && who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)this.куда)) > 1.6) {
                this.некуда(who);
                if (this.шаг != Шаг.ПРОЧЬ) {
                    return;
                }
            }
            if (this.загнан && вплотную) {
                if (сейчас - this.прочьВ >= 20L) {
                    this.прочьВ = сейчас;
                    this.некуда(who);
                    if (this.шаг != Шаг.ПРОЧЬ) {
                        return;
                    }
                }
                if (who.canSee((Entity)злой)) {
                    Gaze.глазами(who, (Entity)злой);
                    this.глядит = злой;
                }
                return;
            }
            if (!идёт && сейчас - this.прочьВ >= 20L || думает && сейчас - this.прочьВ >= (long)Math.min(80, 10 << this.прочьСдвиг)) {
                if (думает) {
                    this.прочьСдвиг = (this.прочьСдвиг + 1) % ПРОЧЬ_ВЕЕР.length;
                }
                this.моб = нацелился != null ? нацелился : this.моб;
                this.прочь(who);
            }
            return;
        }
        if (this.спокойноС < 0L) {
            this.спокойноС = сейчас;
        }
        if (сейчас - this.спокойноС >= (long)Foe.спокойно(who)) {
            this.спасся(who);
        }
    }

    private boolean грохнуло(BoryaEntity who, ServerWorld мир) {
        boolean знакомый;
        long сейчас = мир.getTime();
        Ears.Звук взрыв = who.уши().найти(сейчас, з -> з.это((RegistryEntry.Reference<GameEvent>)GameEvent.EXPLODE));
        if (взрыв == null) {
            return false;
        }
        boolean bl = знакомый = взрыв.кто() instanceof CreeperEntity && who.враги().помнит(взрыв.кто().getUuid());
        if (знакомый && !Boom.опасноРядом(who) && !this.claims(who)) {
            McFriend.LOGGER.info("Боря: рванул крипер, больше никого — гляну, где рванул ({})", this.шаг.label);
            PlayerEntity ты = Foe.игрок(who, 16.0);
            if (ты != null) {
                who.послеДраки(ты);
            } else {
                who.пронесло();
            }
            who.враги().забытьДраку();
            this.кончить(who);
            return true;
        }
        who.уши().взять(сейчас, з -> з == взрыв);
        McFriend.LOGGER.info("Боря: грохнуло в бою — вздрогнул ({})", this.шаг.label);
        Boom.вздрогнутьВБою(who, взрыв.где());
        return false;
    }

    private boolean щитОтКрипера(BoryaEntity who) {
        CreeperEntity к;
        MobEntity крипер = who.враги().шипит(who, 6.0);
        if (крипер == null || крипер instanceof CreeperEntity && Fight.успеет(who, к = (CreeperEntity)крипер) || !Снаряжение.умеетЩит(who) || !who.снаряжение().достатьЩит(who)) {
            who.опуститьЩит();
            return false;
        }
        if (this.идёт(who)) {
            who.stop();
        }
        Fear.телом(who, (Entity)крипер);
        who.eyes().смотреть((Entity)крипер);
        who.поднятьЩит();
        return true;
    }

    private void отКрипера(BoryaEntity who, MobEntity крипер) {
        McFriend.LOGGER.info("Боря: крипер шипит в {} бл — прочь", String.format(Locale.ROOT, "%.1f", Float.valueOf(крипер.distanceTo((Entity)who))));
        this.наШаг(Шаг.ОТ_КРИПЕРА);
        this.моб = крипер;
        this.тиков = 0;
        Remark.сказать(who, Lines.БОЙ_КРИПЕР, this);
        who.безЛопаты(true);
        who.удирает(true);
        who.eyes().отпустить();
        this.отКрипераНоги(who, крипер);
    }

    private void отКрипераНоги(BoryaEntity who, MobEntity крипер) {
        BlockPos цель = Foe.прочьОт(who, крипер, 11.0, 0);
        if (цель != null) {
            this.послать(who, цель);
        }
    }

    private void отКрипера(BoryaEntity who) {
        boolean далеко;
        MobEntity крипер = this.моб;
        boolean bl = далеко = крипер == null || !крипер.isAlive() || (double)крипер.distanceTo((Entity)who) >= 8.0;
        if (далеко || !Enemies.шипит(крипер) || this.тиков > 120) {
            MobEntity нацелился = who.враги().нацелился(who);
            if (нацелился != null && нацелился != крипер) {
                this.бежать(who, нацелился, null);
            } else if (крипер != null && крипер.isAlive() && Threat.наКого(крипер) == who && !далеко) {
                this.бежать(who, крипер, null);
            } else {
                this.спасся(who);
            }
            return;
        }
        if (!this.идёт(who) && this.можноСлать(who)) {
            this.отКрипераНоги(who, крипер);
        }
    }

    static MobEntity вызыватель(BoryaEntity who) {
        EvokerEntity ближний = null;
        double ближе = Double.MAX_VALUE;
        for (EvokerEntity м2 : who.getWorld().getEntitiesByClass(EvokerEntity.class, who.getBoundingBox().expand(22.0), м -> м.isAlive() && м.getTarget() != null)) {
            double д = м2.distanceTo((Entity)who);
            if (!(д <= 22.0) || !(д < ближе) || Fight.возьмётся(who, (MobEntity)м2)) continue;
            ближний = м2;
            ближе = д;
        }
        return ближний;
    }

    private void отВызывателя(BoryaEntity who, MobEntity м) {
        if (this.шаг != Шаг.ОТ_ВЫЗЫВАТЕЛЯ) {
            this.отВызывателяДаль = 26.0;
            this.отВызывателяУдар = who.getLastAttackedTime();
            McFriend.LOGGER.info("Боря: вызыватель в {} бл — отхожу от клыков", String.format(Locale.ROOT, "%.1f", Float.valueOf(м.distanceTo((Entity)who))));
        }
        this.наШаг(Шаг.ОТ_ВЫЗЫВАТЕЛЯ);
        this.моб = м;
        this.тиков = 0;
        who.удирает(true);
        who.eyes().отпустить();
        this.отВызывателяНоги(who, м);
    }

    private void отВызывателяНоги(BoryaEntity who, MobEntity м) {
        double ещё = Math.max(4.0, this.отВызывателяДаль - (double)м.distanceTo((Entity)who) + 2.0);
        BlockPos цель = Foe.прочьОт(who, м, ещё, 0);
        if (цель != null) {
            this.послать(who, цель);
        }
    }

    private void отходитОтВызывателя(BoryaEntity who) {
        EvokerEntity вызыватель;
        MobEntity м;
        Enemies враги = who.враги();
        MobEntity крипер = враги.шипит(who, 8.0);
        if (крипер != null) {
            this.отКрипера(who, крипер);
            return;
        }
        MobEntity другой = Foe.вызыватель(who);
        if (другой != null) {
            this.моб = другой;
        }
        if (!((м = this.моб) instanceof EvokerEntity) || !(вызыватель = (EvokerEntity)м).isAlive() || вызыватель.getWorld() != who.getWorld() || (double)вызыватель.distanceTo((Entity)who) > 48.0 || вызыватель.getTarget() == null && (double)вызыватель.distanceTo((Entity)who) > 22.0) {
            McFriend.LOGGER.info("Боря: вызывателя не стало — дальше как было");
            who.удирает(false);
            this.кончить(who);
            return;
        }
        if (who.getLastAttackedTime() != this.отВызывателяУдар && who.getAttacker() instanceof EvokerEntity) {
            this.отВызывателяУдар = who.getLastAttackedTime();
            this.отВызывателяДаль = Math.min(42.0, this.отВызывателяДаль + 8.0);
            McFriend.LOGGER.info("Боря: клыки задели и тут — отхожу дальше, на {} бл", ((int)this.отВызывателяДаль));
            who.удирает(true);
            this.отВызывателяНоги(who, (MobEntity)вызыватель);
            return;
        }
        if ((double)вызыватель.distanceTo((Entity)who) >= this.отВызывателяДаль - 2.0) {
            if (this.идёт(who)) {
                who.stop();
            }
            who.удирает(false);
            who.eyes().смотреть((Entity)вызыватель);
            return;
        }
        if (!this.идёт(who) && this.можноСлать(who)) {
            who.удирает(true);
            this.отВызывателяНоги(who, (MobEntity)вызыватель);
        }
    }

    static BlockPos прочьОт(BoryaEntity who, MobEntity от, double даль, int сдвиг) {
        double dz;
        double dx = who.getX() - от.getX();
        double угол = Math.hypot(dx, dz = who.getZ() - от.getZ()) < 0.01 ? who.getRandom().nextDouble() * Math.PI * 2.0 : Math.atan2(dz, dx);
        for (double сколько : new double[]{даль, даль * 0.7}) {
            for (int i = сдвиг; i < ПРОЧЬ_ВЕЕР.length; ++i) {
                double куда = угол + ПРОЧЬ_ВЕЕР[i];
                int x = MathHelper.floor((double)(who.getX() + Math.cos(куда) * сколько));
                int z = MathHelper.floor((double)(who.getZ() + Math.sin(куда) * сколько));
                BlockPos клетка = Spots.ground((BlockView)who.getWorld(), x, z, who.getBlockY(), 8, 8, who.getHeight());
                if (клетка == null || !(Vec3d.ofBottomCenter((Vec3i)клетка).distanceTo(от.getPos()) >= сколько - 1.0)) continue;
                return клетка;
            }
        }
        return null;
    }

    private static BlockPos укрытие(BoryaEntity who, MobEntity стрелок) {
        BlockPos лучше = null;
        double ближе = Double.MAX_VALUE;
        Vec3d глаза = стрелок.getEyePos();
        for (int dx = -10; dx <= 10; ++dx) {
            for (int dz = -10; dz <= 10; ++dz) {
                Vec3d низ;
                BlockPos клетка;
                double даль = dx * dx + dz * dz;
                if (даль > 100.0 || даль >= ближе || (клетка = Spots.ground((BlockView)who.getWorld(), who.getBlockX() + dx, who.getBlockZ() + dz, who.getBlockY(), 3, 3, who.getHeight())) == null || Vec3d.ofBottomCenter((Vec3i)клетка).distanceTo(стрелок.getPos()) < 4.0 || !Foe.закрыто(who, глаза, (низ = Vec3d.ofBottomCenter((Vec3i)клетка)).add(0.0, (double)who.getStandingEyeHeight(), 0.0), стрелок) || !Foe.закрыто(who, глаза, низ.add(0.0, (double)who.getHeight() * 0.5, 0.0), стрелок)) continue;
                ближе = даль;
                лучше = клетка;
            }
        }
        return лучше;
    }

    private static boolean закрыто(BoryaEntity who, Vec3d от, Vec3d до, MobEntity стрелок) {
        return who.getWorld().raycast(new RaycastContext(от, до, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)стрелок)).getType() != HitResult.Type.MISS;
    }

    private void вУкрытии(BoryaEntity who) {
        BlockPos другое;
        long сейчас = who.getWorld().getTime();
        MobEntity стрелок = who.враги().стрелок(who);
        MobEntity нацелился = who.враги().нацелился(who);
        if (нацелился != null && (double)нацелился.distanceTo((Entity)who) < 3.0) {
            this.моб = нацелился;
            this.прочь(who);
            return;
        }
        if (стрелок == null && нацелился == null) {
            if (this.спокойноС < 0L) {
                this.спокойноС = сейчас;
            }
            if (сейчас - this.спокойноС >= (long)Foe.спокойно(who)) {
                this.спасся(who);
            }
            return;
        }
        this.спокойноС = -1L;
        if (стрелок != null && !this.идёт(who) && this.тиков % 20 == 0 && (другое = Foe.укрытие(who, стрелок)) != null && !другое.equals(this.куда)) {
            who.удирает(true);
            this.послать(who, другое);
        }
        if (!this.идёт(who)) {
            who.удирает(false);
            this.глядетьНа(who, стрелок != null ? стрелок : нацелился);
        }
    }

    private void выкапывается(BoryaEntity who, ServerWorld мир) {
        if (!Burrow.открыть(who, мир, this)) {
            this.лечь(who);
            return;
        }
        this.лёжа = false;
        who.setPose(EntityPose.STANDING);
        if (this.сразуИдём) {
            this.сразуИдём = false;
            who.проводить(BoryaEntity.Проводить.ПРОВОЖАЮТ);
            McFriend.LOGGER.info("Боря: позвал колесом у норы — выкопался, идём");
            Remark.сказать(who, Lines.БОЙ_ПОШЛИ, this);
            this.проводыНачались(who);
            this.провожают(who);
            return;
        }
        PlayerEntity рядом = Foe.игрок(who, 7.0);
        if (who.switched("ходить за мной") && рядом != null) {
            this.вылезКТебе(who, мир, рядом);
            return;
        }
        if (Foe.доДома(who) <= домСам && this.домойСам(who, мир)) {
            McFriend.LOGGER.info("Боря: ночью в норе — ты пришёл, дом близко, бегу домой сам");
            Remark.сказать(who, Lines.БОЙ_ИЗ_НОРЫ_ДОМОЙ, this);
            return;
        }
        who.проводить(BoryaEntity.Проводить.ПРОСИТ);
        this.наШаг(Шаг.ПРОСИТ);
        this.тиков = 0;
        McFriend.LOGGER.info("Боря: ночью в норе — ты пришёл, выкопался, прошу {}", (who.дом().дом() != null ? "проводить" : "с тобой"));
        if (!who.бросили() || !Remark.сказать(who, Lines.БОЙ_БРОСИЛ, this)) {
            Remark.сказать(who, who.дом().дом() != null ? Lines.БОЙ_ПРОВОДИ : Lines.БОЙ_С_ТОБОЙ, this);
        }
    }

    private void просит(BoryaEntity who, ServerWorld мир) {
        if (this.бежатьЕсли(who)) {
            this.проситьСнова = true;
            return;
        }
        if (мир.isNight() && Foe.никогоВИгре(мир)) {
            return;
        }
        PlayerEntity ты = Foe.игрок(who, 24.0);
        if (!мир.isNight() || ты == null) {
            who.проводить(BoryaEntity.Проводить.НЕТ);
            if (мир.isNight()) {
                McFriend.LOGGER.info("Боря: ты ушёл, не ответив — зарываюсь обратно");
                this.вНору(who, мир, false);
            } else {
                this.кончить(who);
            }
            return;
        }
        Gaze.глазами(who, (Entity)ты);
        String ответ = who.ответПроводить();
        if ("провожу".equals(ответ)) {
            who.проводить(BoryaEntity.Проводить.ПРОВОЖАЮТ);
            McFriend.LOGGER.info("Боря: «Провожу» — идём домой");
            Remark.сказать(who, Lines.БОЙ_ПОШЛИ, this);
            this.проводыНачались(who);
            this.провожают(who);
        } else if ("не_провожу".equals(ответ)) {
            who.проводить(BoryaEntity.Проводить.НЕТ);
            who.отказалиПроводить(true);
            McFriend.LOGGER.info("Боря: «Нет» — зарываюсь обратно до утра");
            Remark.сказать(who, Lines.БОЙ_НЕ_ПРОВОДИЛ, this);
            this.вНору(who, мир, false);
        }
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static boolean вНоре(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof Foe)) return false;
        Foe дело = (Foe)task;
        if (дело.шаг == Шаг.В_НОРЕ) return true;
        if (дело.шаг != Шаг.В_КОРОБКЕ) return false;
        return true;
    }

    private void проводыНачались(BoryaEntity who) {
        this.доДомаВНачале = Foe.доДома(who);
        this.неТудаСказал = false;
        this.проводыС = who.getWorld().getTime();
    }

    private static double доДома(BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        return дом == null ? Double.MAX_VALUE : Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z());
    }

    private static boolean домЦел(HomeMemory.Дом дом) {
        return дом != null && (дом.вероятность() > 0.0 || дом.ночует());
    }

    private void освежитьДом(BoryaEntity who, ServerWorld мир) {
        HomeMemory.Дом д = who.дом().дом();
        if (д == this.домПроводов) {
            return;
        }
        boolean былПуст = this.дом.isEmpty();
        this.домПроводов = д;
        Set<BlockPos> set = this.дом = Foe.домЦел(д) ? Burrow.местаДома(who, мир, Double.MAX_VALUE) : Set.of();
        if (былПуст && !this.дом.isEmpty()) {
            this.доДомаВНачале = Foe.доДома(who);
            this.неТудаСказал = false;
            McFriend.LOGGER.info("Боря: провожаешь — дом появился, мест {}", this.дом.size());
        } else if (!былПуст && this.дом.isEmpty()) {
            McFriend.LOGGER.info("Боря: провожаешь — дома больше нет, иду с тобой дальше");
        }
    }

    private boolean домСтоит(BoryaEntity who, ServerWorld мир) {
        PlayerEntity playerEntity = Foe.игрок(who, 64.0);
        if (playerEntity instanceof ServerPlayerEntity) {
            ServerPlayerEntity ты = (ServerPlayerEntity)playerEntity;
            who.дом().проверить(who, ты);
        }
        this.освежитьДом(who, мир);
        return !this.дом.isEmpty();
    }

    private void провожают(BoryaEntity who) {
        ServerWorld мир = (ServerWorld)who.getWorld();
        this.домПроводов = who.дом().дом();
        this.дом = Foe.домЦел(this.домПроводов) ? Burrow.местаДома(who, мир, Double.MAX_VALUE) : Set.of();
        this.наШаг(Шаг.ПРОВОЖАЮТ);
        this.тиков = 0;
        this.куда = null;
        this.провожуБыл = null;
        this.провожуШёл = null;
        if (this.доДомаВНачале < 0.0) {
            this.проводыНачались(who);
        }
        this.вольно(who);
    }

    private void провожаешь(BoryaEntity who, ServerWorld мир) {
        boolean встал;
        double шёл;
        MobEntity отКого;
        Set<String> метки;
        Enemies враги;
        MobEntity новый;
        if (this.бежатьЕсли(who)) {
            return;
        }
        if (Sleep.тыЛёг(мир, who)) {
            this.проводыКончились(who);
            McFriend.LOGGER.info("Боря: провожал — ты лёг, ложусь и я");
            who.бросили(false);
            this.кончить(who);
            return;
        }
        this.освежитьДом(who, мир);
        if (this.дом.contains(who.getBlockPos()) && this.домСтоит(who, мир) && this.дом.contains(who.getBlockPos())) {
            this.проводыКончились(who);
            McFriend.LOGGER.info("Боря: проводил — дома");
            who.бросили(false);
            Remark.сказать(who, Lines.БОЙ_ДОШЛИ, this);
            this.кончить(who);
            return;
        }
        if (!мир.isNight()) {
            this.проводыКончились(who);
            McFriend.LOGGER.info("Боря: провожал — утро, дальше сам");
            who.бросили(false);
            Remark.сказать(who, Lines.БОЙ_УТРО, this, Foe.небо(who));
            this.кончить(who);
            return;
        }
        if (Foe.никогоВИгре(мир)) {
            return;
        }
        PlayerEntity ты = Foe.игрок(who, 64.0);
        if (ты == null || (double)ты.distanceTo((Entity)who) > 24.0) {
            this.проводыКончились(who);
            McFriend.LOGGER.info("Боря: провожал — ты ушёл, не успел; зарываюсь");
            PlayerEntity далеко = мир.getClosestPlayer(who.getX(), who.getY(), who.getZ(), 512.0, EntityPredicates.EXCEPT_SPECTATOR);
            if (далеко != null) {
                далеко.sendMessage((Text)Text.translatable((String)"mcfriend.escort.lost", (Object[])new Object[]{who.getBlockX(), who.getBlockY(), who.getBlockZ()}), false);
                who.бросили(далеко.isAlive());
            }
            this.вНору(who, мир, false);
            return;
        }
        if (!this.дом.isEmpty() && Foe.доДома(who) <= домСамПроводы && Foe.тихоРядом(who) && this.домСтоит(who, мир) && this.домойСам(who, мир)) {
            this.проводыКончились(who);
            McFriend.LOGGER.info("Боря: провожал — дом рядом, дальше сам");
            Remark.сказать(who, Lines.БОЙ_ДАЛЬШЕ_САМ, this);
            return;
        }
        if (!this.неТудаСказал && !this.дом.isEmpty() && Foe.доДома(who) >= this.доДомаВНачале + 16.0) {
            this.неТудаСказал = true;
            McFriend.LOGGER.info("Боря: провожаешь не к дому — спрашиваю");
            Remark.сказать(who, Lines.БОЙ_НЕ_ТУДА, this);
        }
        if (who.getWorld().getTime() - this.проводыС >= 600L) {
            Remark.сказать(who, Lines.БОЙ_ПО_ДОРОГЕ, this, Foe.небо(who));
        }
        if ((новый = (враги = who.враги()).новый(who)) != null) {
            враги.заметил(новый);
            Foe.вздрогнуть(who, новый);
            if (!Постройки.заметил(who, новый, this)) {
                Remark.сказать(who, Lines.БОЙ_ЗАМЕТИЛ, this, Foe.заметилМетки(who, новый));
            }
        }
        if ((отКого = Foe.пятиться(who)) != null) {
            McFriend.LOGGER.info("Боря: провожаешь — злой рядом, пячусь, как без проводов");
            this.пятиться(who, отКого);
            return;
        }
        if (who.isTouchingWater() && !Tiredness.устал(who)) {
            who.вплавьДо(who.getWorld().getTime() + 40L);
        }
        if (this.тиков % 5 != 0 || !this.можноСлать(who) && !this.идёт(who)) {
            return;
        }
        long сейчас = who.getWorld().getTime();
        Vec3d тыСейчас = ты.getPos();
        boolean стоишь = true;
        if (this.провожуБыл != null && сейчас > this.провожуБылВ && (шёл = Math.hypot(тыСейчас.x - this.провожуБыл.x, тыСейчас.z - this.провожуБыл.z)) / (double)(сейчас - this.провожуБылВ) >= 0.04) {
            стоишь = false;
            this.провожуШёл = new Vec3d(тыСейчас.x - this.провожуБыл.x, 0.0, тыСейчас.z - this.провожуБыл.z);
        }
        this.провожуБыл = тыСейчас;
        this.провожуБылВ = сейчас;
        if (стоишь && (double)who.distanceTo((Entity)ты) <= 3.0) {
            return;
        }
        BlockPos место = Foe.рядомСТобой(who, ты, 2.0, стоишь ? null : this.провожуШёл);
        if (место == null) {
            return;
        }
        boolean уехало = this.куда == null || место.getSquaredDistance((Vec3i)this.куда) > 2.25;
        boolean bl = встал = !this.идёт(who) && who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)место)) > 1.2;
        if ((уехало || встал) && this.можноСлать(who)) {
            who.hurry(true);
            who.догоняет(ты.isSprinting() || (double)who.distanceTo((Entity)ты) > 6.0);
            who.eyes().отпустить();
            this.послать(who, место);
        }
    }

    private static Set<String> небо(BoryaEntity who) {
        HashSet<String> метки = new HashSet<String>();
        if (!who.getWorld().isRaining() && !who.getWorld().isThundering()) {
            метки.add("ясно");
        }
        метки.add(who.getWorld().isSkyVisible(BlockPos.ofFloored((Position)who.getEyePos())) ? "не под крышей" : "под крышей");
        return метки;
    }

    private static Set<String> заметилМетки(BoryaEntity who, MobEntity м) {
        HashSet<String> метки = new HashSet<String>(Enemies.про(м));
        if (Foe.доДома(who) <= 24.0) {
            метки.add("у дома");
        }
        метки.add(Уверенность.тонДоДраки(who, м));
        return метки;
    }

    private void проводыКончились(BoryaEntity who) {
        who.проводить(BoryaEntity.Проводить.НЕТ);
        this.доДомаВНачале = -1.0;
        this.неТудаСказал = false;
    }

    private static BlockPos рядомСТобой(BoryaEntity who, PlayerEntity ты, double сбоку) {
        Vec3d взгляд = ты.getRotationVec(1.0f);
        if (Math.hypot(взгляд.x, взгляд.z) < 0.01) {
            взгляд = new Vec3d(who.getX() - ты.getX(), 0.0, who.getZ() - ты.getZ());
        }
        return Foe.рядомСТобой(who, ты, сбоку, взгляд);
    }

    private static BlockPos рядомСТобой(BoryaEntity who, PlayerEntity ты, double сбоку, Vec3d ход) {
        double бz;
        double бx;
        double вz;
        double вx = ход == null ? 0.0 : ход.x;
        double длина = Math.hypot(вx, вz = ход == null ? 0.0 : ход.z);
        if (длина < 0.01) {
            double кнего = Math.max(0.01, Math.hypot(who.getX() - ты.getX(), who.getZ() - ты.getZ()));
            бx = (who.getX() - ты.getX()) / кнего;
            бz = (who.getZ() - ты.getZ()) / кнего;
        } else {
            бx = -вz / длина;
            бz = вx / длина;
            if (бx * (who.getX() - ты.getX()) + бz * (who.getZ() - ты.getZ()) < 0.0) {
                бx = -бx;
                бz = -бz;
            }
        }
        int x = MathHelper.floor((double)(ты.getX() + бx * сбоку));
        int z = MathHelper.floor((double)(ты.getZ() + бz * сбоку));
        BlockPos плечом = Spots.ground((BlockView)who.getWorld(), x, z, ты.getBlockY(), 3, 3, who.getHeight());
        if (плечом != null) {
            return плечом;
        }
        BlockPos рядом = Spots.near((BlockView)who.getWorld(), Spots.of(who.getWorld()), ты.getBlockPos(), 2, 4, 4, 3, who.getBlockPos(), who.getHeight());
        if (рядом != null) {
            return рядом;
        }
        BlockPos ноги = ты.getBlockPos();
        for (BlockPos вода : List.of(ноги, ноги.down())) {
            if (!Terrain.wet(who.getWorld().getBlockState(вода))) continue;
            BlockPos верх = вода;
            while (Terrain.wet(who.getWorld().getBlockState(верх.up()))) {
                верх = верх.up();
            }
            return верх;
        }
        return null;
    }

    private void спасся(BoryaEntity who) {
        McFriend.LOGGER.info("Боря: опасность кончилась ({})", this.шаг.label);
        PlayerEntity ты = Foe.игрок(who, 16.0);
        if (ты != null && Foe.тыДрался(ты)) {
            who.послеДраки(ты);
            who.враги().забытьДраку();
        } else if (!Remark.сказать(who, Lines.БОЙ_СПАССЯ, this)) {
            who.eyes().выходка(9, 1.0f);
        }
        this.кончить(who);
    }

    static boolean тыДрался(PlayerEntity ты) {
        return ты.getAttacking() instanceof Monster && ты.age - ты.getLastAttackTime() <= 100;
    }

    private static boolean никогоВИгре(ServerWorld мир) {
        return мир.getServer().getPlayerManager().getCurrentPlayerCount() == 0;
    }

    static PlayerEntity игрок(BoryaEntity who, double даль) {
        if (who.шахта().тыНедоступен()) {
            return null;
        }
        return who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), даль, кто -> EntityPredicates.EXCEPT_SPECTATOR.test(кто) && кто.isAlive());
    }

    static boolean рядомСТобой(BoryaEntity who) {
        return Foe.игрок(who, 8.0) != null;
    }

    static enum Шаг {
        ГЛЯДИТ("заметил злого"),
        ОГЛЯДЫВАЕТСЯ("оглянулся на звук"),
        ПЯТИТСЯ("пятится от злого"),
        К_ТЕБЕ("бежит к тебе"),
        ЗА_СПИНОЙ("у тебя за спиной"),
        ДОМОЙ("бежит домой"),
        ДОМА("прячется дома"),
        ДВЕРЬ("закрывает дверь"),
        В_КОМНАТУ("прячется в другой комнате"),
        НОРА("прячется в нору"),
        СТОЛБ("лезет на столб"),
        НА_СТОЛБЕ("сидит на столбе"),
        СЛЕЗАЕТ("слезает со столба"),
        КОРОБКА("окапывается"),
        В_КОРОБКЕ("сидит в коробке"),
        В_НОРЕ("сидит в норе"),
        ВЫХОДИТ("выходит из норы"),
        ПРОЧЬ("убегает"),
        ОТ_КРИПЕРА("убегает от крипера"),
        УКРЫТИЕ("прячется от стрел"),
        ВЫКАПЫВАЕТСЯ("выкапывается к тебе"),
        ВЫШЕЛ_К_ТЕБЕ("вылез, идёт к тебе"),
        ПРОСИТ("просит проводить до дома"),
        ПРОВОЖАЮТ("идёт домой с тобой"),
        ОТ_ВЫЗЫВАТЕЛЯ("отходит от вызывателя"),
        НЕТ("");

        final String label;

        private Шаг(String label) {
            this.label = label;
        }
    }

    private static final class Поиск {
        final List<MobEntity> злые = new ArrayList<MobEntity>();
        final List<BlockPos> где = new ArrayList<BlockPos>();
        final Set<BlockPos> мимо;
        final List<Breach.Итог> двери = new ArrayList<Breach.Итог>();
        int падение = 3;
        int заливок;
        int клеток;
        long нс;

        Поиск(BoryaEntity who, Set<BlockPos> неВышло) {
            this.мимо = new HashSet<BlockPos>(неВышло);
            for (MobEntity м : who.враги().злые()) {
                if (!м.isAlive() || !who.враги().знает(м)) continue;
                this.злые.add(м);
                this.где.add(м.getBlockPos());
                this.падение = Math.max(this.падение, м.getSafeFallDistance());
            }
        }

        void учесть(MobEntity м) {
            if (!this.злые.contains(м)) {
                this.злые.add(м);
                this.где.add(м.getBlockPos());
                this.падение = Math.max(this.падение, м.getSafeFallDistance());
            }
        }
    }
}

