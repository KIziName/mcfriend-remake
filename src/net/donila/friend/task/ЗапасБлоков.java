/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.lang.invoke.LambdaMetafactory;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Follow;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;
import net.donila.friend.task.Блоки;
import net.donila.friend.task.ЗапасДерева;
import net.donila.friend.task.УВхода;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public final class ЗапасБлоков {
    public static final int ПОЛНО = 128;
    public static final int МАЛО = 16;
    public static final int СТАК = 64;
    public static boolean наСтенде = Boolean.getBoolean("mcfriend.blocks.stand");
    private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
    static final double ДОМ = 32.0;
    static final double ИСКАТЬ_ДО = 64.0;
    static final int ПРЕДЕЛ_ДОМА = 8;
    static final int РАДИУС_С = 2;
    static final int ПРЕДЕЛ_РЯДОМ = 5;
    static final int ТЫ_СТОИШЬ = 60;
    static final double ТЫ_РЯДОМ = 6.0;
    static final double ТЫ_СДВИНУЛСЯ = 1.0;
    static final long ДНЁМ_ДО = 11000L;
    static final long ЗАКАТ = 11500L;
    static final int ИСКАТЬ_СНОВА = 1200;
    static final int ГОДНЫХ_У_МЕСТА = 15;
    static final int ГОДНЫХ_РЯДОМ = 4;
    static final int РЯДОМ_СКАЗАТЬ_СНОВА = 600;
    private boolean нужда;
    private Яма место;
    private boolean переехало;
    private boolean сказалУход;
    private boolean негде;
    private boolean неясно;
    private long искалВ = -1200L;
    private final List<BlockPos> плохие = new ArrayList<BlockPos>();
    private boolean просил;
    private BoryaEntity.Подобрал виделПодарок;
    private PlayerEntity тыБлизко;
    private Vec3d тыГде;
    private long тыСтоишьС;
    private boolean рядом;
    private boolean уВхода;
    private boolean тут;
    private Vec3d тутПустоГде;
    private long тутВ = -1L;
    private BlockPos тутГде;
    private long тутИскалВ;
    private Vec3d рядомПустоГде;
    private long рядомСказалВ = -600L;
    private long отпустилВ;
    private boolean отпущен;
    private Яма ямаУВхода;
    private BlockPos входЯмы;
    private long искалУВходаВ = -1200L;
    static final long ТУТ_МЕЖДУ = 400L;
    private static final int[][] СОСЕДИ_ТУТ = new int[][]{{5, 0}, {-5, 0}, {0, 5}, {0, -5}, {4, 4}, {4, -4}, {-4, 4}, {-4, -4}};
    static final int ОБХОД = 60000;

    static boolean выключен() {
        return СТЕНД && !наСтенде;
    }

    public static int всего(BoryaEntity who) {
        Inventory inventory = who.bag();
        if (!(inventory instanceof МешокБори)) {
            return 0;
        }
        МешокБори мешок = (МешокБори)inventory;
        ItemStack рука = who.getMainHandStack();
        return мешок.блоковВЯчейке() + мешок.блоковВМешке() + (МешокБори.блок(рука) ? рука.getCount() : 0);
    }

    public boolean нужда() {
        return this.нужда;
    }

    public float доляВОкне(BoryaEntity who) {
        return this.нужда ? Math.min(1.0f, (float)ЗапасБлоков.всего(who) / 128.0f) : -1.0f;
    }

    boolean можноРядом() {
        return this.рядом;
    }

    boolean можноУВхода() {
        return this.уВхода;
    }

    boolean отпущен() {
        return this.отпущен;
    }

    boolean можноТут() {
        return this.тут;
    }

    boolean держитТут(long сейчас) {
        return this.отпущен && this.нужда && this.тутВ >= 0L && сейчас - this.тутВ <= 400L;
    }

    void тутПусто(BoryaEntity who) {
        this.тутПустоГде = who.getPos();
        this.тут = false;
    }

    public void отпустил() {
        this.отпущен = true;
        this.отпустилВ = 0L;
        this.тутВ = -1L;
        McFriend.LOGGER.info("Боря: блоки — ты отпустил: не в походе, рядом с тобой не копаю");
    }

    PlayerEntity тыБлизко() {
        return this.тыБлизко;
    }

    Яма место() {
        return this.место;
    }

    boolean переехало() {
        return this.переехало;
    }

    boolean сказалУход() {
        return this.сказалУход;
    }

    void сказалУход(boolean было) {
        this.сказалУход = было;
        this.переехало = false;
    }

    void рядомПусто() {
        this.рядомПустоГде = this.тыГде;
        this.рядом = false;
    }

    boolean рядомСказать(long сейчас) {
        if (сейчас - this.рядомСказалВ < 600L) {
            return false;
        }
        this.рядомСказалВ = сейчас;
        return true;
    }

    void плохоеМесто() {
        if (this.место != null) {
            this.плохие.add(this.место.центр);
            McFriend.LOGGER.info("Боря: блоки — до места {} не дойти, ищу другое", this.место.центр.toShortString());
            this.место = null;
            this.искалВ = -1200L;
        }
    }

    void плохоеУВхода() {
        if (this.ямаУВхода != null) {
            this.плохие.add(this.ямаУВхода.центр);
            McFriend.LOGGER.info("Боря: блоки — у входа место {} не выходит, ищу другое", this.ямаУВхода.центр.toShortString());
            this.ямаУВхода = null;
            this.искалУВходаВ = -1200L;
        }
    }

    public void тик(BoryaEntity who) {
        int всего;
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        if (ЗапасБлоков.выключен()) {
            Inventory inventory;
            if (who.age % 10 == 0 && (inventory = who.bag()) instanceof МешокБори) {
                МешокБори мешок = (МешокБори)inventory;
                мешок.добратьБлоки();
            }
            this.нужда = false;
            this.рядом = false;
            this.уВхода = false;
            this.тут = false;
            return;
        }
        BoryaEntity.Подобрал п = who.подобрал();
        if (п != null && п != this.виделПодарок) {
            this.виделПодарок = п;
            this.подарок(who, п);
        }
        if (who.age % 10 != 0) {
            return;
        }
        Inventory inventory = who.bag();
        if (inventory instanceof МешокБори) {
            МешокБори мешок = (МешокБори)inventory;
            мешок.добратьБлоки();
        }
        // Запас блоков нужен для постройки, но не в первый же заход в мир.
        // Раньше Боря сразу выкапывал два стака земли рядом с игроком и не
        // брался ни за что другое (issue #5). Теперь «нужда» включается
        // только когда есть заказ на стройку; для неё материалы можно
        // добыть и по ходу дела.
        if ((всего = ЗапасБлоков.всего(who)) < 16 && !this.нужда
            && who.стройки().первый() != null) {
            this.нужда = true;
            McFriend.LOGGER.info("Боря: блоки — осталось {}, нужны", всего);
        }
        if (всего >= 128 && this.нужда) {
            this.нужда = false;
            this.сказалУход = false;
            McFriend.LOGGER.info("Боря: блоки — полно, {}", всего);
        }
        // Заказ на стройку закончился/отменён — снимаем нужду, чтобы Боря
        // не продолжал копать «в запас» после стройки.
        if (this.нужда && who.стройки().первый() == null) {
            this.нужда = false;
            this.сказалУход = false;
        }
        if (всего >= 16) {
            this.просил = false;
        }
        if (this.отпущен && this.отпустилВ == 0L) {
            this.отпустилВ = мир.getTime();
        }
        if (this.отпущен && (who.switched("ходить за мной") || who.tasks().current() instanceof Follow) && мир.getTime() - this.отпустилВ > 40L) {
            this.отпущен = false;
            McFriend.LOGGER.info("Боря: блоки — снова за тобой: поход");
        }
        if (!who.шахта().ждётУВхода(who)) {
            this.ямаУВхода = null;
            this.входЯмы = null;
        }
        long сейчас = мир.getTime();
        this.тыСтоишь(мир, who, сейчас);
        this.рядом = this.считатьРядом(мир, who, сейчас);
        this.уВхода = this.считатьУВхода(мир, who);
        this.тут = this.считатьТут(мир, who);
        if (this.тут || Блоки.копаетТут(who)) {
            this.тутВ = сейчас;
        }
        this.попросить(мир, who);
    }

    private boolean считатьТут(ServerWorld мир, BoryaEntity who) {
        if (!this.нужда || !this.отпущен || this.уСвоегоДома(who) || who.ordered() || who.isSleeping() || who.isTouchingWater() || who.вОбмороке()) {
            return false;
        }
        if (!ЗапасБлоков.днём(мир) || Sleep.тыЛёг(мир, who) || who.meters().value("энергия") < 5.0 || мир.isRaining() && мир.hasRain(who.getBlockPos().up())) {
            return false;
        }
        Task дело = who.tasks().current();
        if (дело != null && !(дело instanceof NothingToDo) && !(дело instanceof Блоки)) {
            return false;
        }
        BlockPos ноги = who.getBlockPos();
        if (this.можноТутГде(мир, who, ноги)) {
            this.тутГде = ноги;
            return true;
        }
        long сейчас = мир.getTime();
        if (сейчас - this.тутИскалВ < 20L) {
            return false;
        }
        this.тутИскалВ = сейчас;
        for (int[] с : СОСЕДИ_ТУТ) {
            int z;
            int x = ноги.getX() + с[0];
            BlockPos где = new BlockPos(x, мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z = ноги.getZ() + с[1]), z);
            if (Math.abs(где.getY() - ноги.getY()) > 3 || !this.можноТутГде(мир, who, где)) continue;
            this.тутГде = где;
            return true;
        }
        return false;
    }

    private boolean можноТутГде(ServerWorld мир, BoryaEntity who, BlockPos где) {
        if (this.тутПустоГде != null && Vec3d.ofBottomCenter((Vec3i)где).distanceTo(this.тутПустоГде) < 3.0) {
            return false;
        }
        return Яма.рядом(мир, где).годных(мир, who.дом().дом(), null, 4) >= 4;
    }

    BlockPos тутГде() {
        return this.тутГде;
    }

    private void тыСтоишь(ServerWorld мир, BoryaEntity who, long сейчас) {
        PlayerEntity ты = мир.getClosestPlayer((Entity)who, 8.0);
        if (ты == null || ты.isSpectator()) {
            this.тыБлизко = null;
            this.тыГде = null;
            return;
        }
        if (ты != this.тыБлизко || this.тыГде == null || ты.getPos().distanceTo(this.тыГде) > 1.0) {
            this.тыБлизко = ты;
            this.тыГде = ты.getPos();
            this.тыСтоишьС = сейчас;
        }
    }

    private boolean считатьРядом(ServerWorld мир, BoryaEntity who, long сейчас) {
        Follow за;
        if (!this.нужда || this.отпущен || this.тыБлизко == null || сейчас - this.тыСтоишьС < 60L || this.тыГде == this.рядомПустоГде) {
            return false;
        }
        if (who.ordered() || who.isSleeping() || who.isTouchingWater() || who.вОбмороке() || this.уСвоегоДома(who) || (double)who.distanceTo((Entity)this.тыБлизко) > 6.0) {
            return false;
        }
        if (!ЗапасБлоков.днём(мир) || Sleep.тыЛёг(мир, who) || who.meters().value("энергия") < 5.0 || мир.isRaining() && мир.hasRain(this.тыБлизко.getBlockPos().up())) {
            return false;
        }
        Task дело = who.tasks().current();
        if (!(дело == null || дело instanceof NothingToDo || дело instanceof Блоки || дело instanceof Follow && (за = (Follow)дело).стоитРядом(who))) {
            return false;
        }
        return Яма.рядом(мир, this.тыБлизко.getBlockPos()).годных(мир, who.дом().дом(), this.тыБлизко, 4) >= 4;
    }

    private boolean считатьУВхода(ServerWorld мир, BoryaEntity who) {
        Task дело = who.tasks().current();
        if (!this.нужда || !(дело instanceof УВхода) && !(дело instanceof Блоки) || !who.шахта().ждётУВхода(who) || who.isTouchingWater()) {
            return false;
        }
        if (!ЗапасБлоков.днём(мир) || who.meters().value("энергия") < 5.0 || мир.isRaining() && мир.hasRain(who.getBlockPos().up())) {
            return false;
        }
        return this.ямаУВхода(мир, who) != null;
    }

    Яма ямаУВхода(ServerWorld мир, BoryaEntity who) {
        Яма тут;
        BlockPos вход = who.шахта().вход();
        if (вход == null) {
            return null;
        }
        if (this.ямаУВхода != null && вход.equals(this.входЯмы) && !this.ямаУВхода.кончилось) {
            return this.ямаУВхода;
        }
        long сейчас = мир.getTime();
        if (сейчас - this.искалУВходаВ < 1200L) {
            return null;
        }
        this.искалУВходаВ = сейчас;
        this.ямаУВхода = null;
        BlockPos ц = this.найтиМесто(мир, who, who.дом().дом(), вход);
        if (ц == null && (тут = Яма.уНог(мир, who.getBlockPos(), 8, 2, 2)).годных(мир, who.дом().дом(), null, 4) >= 4) {
            this.ямаУВхода = тут;
            this.входЯмы = вход.toImmutable();
            McFriend.LOGGER.info("Боря: блоки — у входа {} места нет, копаю ямой вокруг себя", вход.toShortString());
            return this.ямаУВхода;
        }
        if (ц == null) {
            if (this.неясно) {
                this.искалУВходаВ = сейчас - 1200L + 200L;
                McFriend.LOGGER.info("Боря: блоки — у входа {} не понял, куда дойду, жду", вход.toShortString());
            } else {
                McFriend.LOGGER.info("Боря: блоки — у входа {} земли до {} блоков нет", вход.toShortString(), 64);
            }
            return null;
        }
        this.ямаУВхода = Яма.снять(мир, ц, 8, 2, 2);
        this.входЯмы = вход.toImmutable();
        McFriend.LOGGER.info("Боря: блоки — место у входа в шахту {}, от входа {} бл", ц.toShortString(), String.format("%.0f", Math.hypot(ц.getX() - вход.getX(), ц.getZ() - вход.getZ())));
        return this.ямаУВхода;
    }

    private void попросить(ServerWorld мир, BoryaEntity who) {
        if (this.просил || !this.негде || ЗапасБлоков.всего(who) >= 16 || who.злится() || who.age % 40 != 0) {
            return;
        }
        Task дело = who.tasks().current();
        if (!(дело == null || дело instanceof NothingToDo || дело instanceof HomeIdle || дело instanceof Follow)) {
            return;
        }
        PlayerEntity ты = мир.getClosestPlayer((Entity)who, 8.0);
        if (!(ты instanceof ServerPlayerEntity) || ты.isSpectator() || !who.canSee((Entity)ты)) {
            return;
        }
        if (who.ответить(Lines.БЛОКИ_ДАЙ, ты)) {
            this.просил = true;
            McFriend.LOGGER.info("Боря: блоки — земли рядом нет, попросил у тебя");
        }
    }

    private void подарок(BoryaEntity who, BoryaEntity.Подобрал п) {
        if (п.от() == null || !МешокБори.блок(п.что())) {
            return;
        }
        int до = ЗапасБлоков.всего(who) - п.что().getCount();
        if (ЗапасДерева.камняНеХватало(who, п, who.запасДерева().нужны())) {
            McFriend.LOGGER.info("Боря: блоки — ты дал {} {}, было {}: спасибо — за камень на вещи", new Object[]{п.что().getCount(), п.что().getItem(), до});
            return;
        }
        World world = who.getWorld();
        if (world instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            if (who.запасЖелеза().каменьНаПечку(who, мир, п)) {
                McFriend.LOGGER.info("Боря: блоки — ты дал {} {}, было {}: спасибо — за булыжник на печку", new Object[]{п.что().getCount(), п.что().getItem(), до});
                return;
            }
        }
        if (до < 128) {
            who.ответить(Lines.БЛОКИ_СПАСИБО, п.от());
        } else if (до >= 192) {
            who.ответить(Lines.БЛОКИ_МНОГО, п.от());
        }
        McFriend.LOGGER.info("Боря: блоки — ты дал {} {}, было {}", new Object[]{п.что().getCount(), п.что().getItem(), до});
    }

    static boolean днём(ServerWorld мир) {
        long t = мир.getTimeOfDay() % 24000L;
        return t < 11000L || t >= 23460L;
    }

    static boolean закат(ServerWorld мир) {
        long t = мир.getTimeOfDay() % 24000L;
        return t >= 11500L && t < 23460L;
    }

    boolean уСвоегоДома(BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null) {
            return false;
        }
        if (ЗапасБлоков.отКраяДома(дом, who.getX(), who.getZ()) <= 32.0) {
            return true;
        }
        return this.место != null && Math.hypot(who.getX() - ((double)this.место.центр.getX() + 0.5), who.getZ() - ((double)this.место.центр.getZ() + 0.5)) <= (double)(this.место.радиус + 8);
    }

    public static double отКраяДома(HomeMemory.Дом дом, double x, double z) {
        float[] xs = дом.углыX();
        float[] zs = дом.углыZ();
        int n = xs.length;
        if (n < 3) {
            return Math.hypot(x - дом.x(), z - дом.z());
        }
        boolean внутри = true;
        for (int i = 0; i < n; ++i) {
            int j = (i + 1) % n;
            if (!((double)(xs[j] - xs[i]) * (z - (double)zs[i]) - (double)(zs[j] - zs[i]) * (x - (double)xs[i]) < -1.0E-9)) continue;
            внутри = false;
            break;
        }
        if (внутри) {
            return 0.0;
        }
        double ближе = Double.MAX_VALUE;
        for (int i = 0; i < n; ++i) {
            int j = (i + 1) % n;
            double bx = xs[j];
            double ax = xs[i];
            double dx = bx - ax;
            double bz = zs[j];
            double az = zs[i];
            double dz = bz - az;
            double длина = dx * dx + dz * dz;
            double t = длина <= 1.0E-9 ? 0.0 : MathHelper.clamp((double)(((x - ax) * dx + (z - az) * dz) / длина), (double)0.0, (double)1.0);
            ближе = Math.min(ближе, Math.hypot(x - (ax + t * dx), z - (az + t * dz)));
        }
        return ближе;
    }

    Яма место(BoryaEntity who, ServerWorld мир, HomeMemory.Дом дом) {
        long сейчас;
        if (this.место != null) {
            if (ЗапасБлоков.отКраяДома(дом, (double)this.место.центр.getX() + 0.5, (double)this.место.центр.getZ() + 0.5) <= 32.0) {
                McFriend.LOGGER.info("Боря: блоки — дом подрос, моё место {} теперь у дома, ищу новое", this.место.центр.toShortString());
                this.место = null;
                this.переехало = true;
                this.искалВ = -1200L;
            } else if (this.место.кончилось) {
                McFriend.LOGGER.info("Боря: блоки — место {} выкопано, ищу новое", this.место.центр.toShortString());
                this.место = null;
                this.искалВ = -1200L;
            } else {
                return this.место;
            }
        }
        if ((сейчас = мир.getTime()) - this.искалВ < 1200L) {
            return null;
        }
        this.искалВ = сейчас;
        BlockPos ц = this.найтиМесто(мир, who, дом, null);
        if (ц == null && this.неясно) {
            this.искалВ = сейчас - 1200L + 200L;
            return null;
        }
        if (ц == null) {
            if (!this.негде) {
                McFriend.LOGGER.info("Боря: блоки — земли до {} блоков от дома нет", 64);
            }
            this.негде = true;
            return null;
        }
        this.негде = false;
        this.место = Яма.снять(мир, ц, 8, 2, 2);
        McFriend.LOGGER.info("Боря: блоки — место копать {}, от дома {} бл", ц.toShortString(), String.format("%.0f", ЗапасБлоков.отКраяДома(дом, (double)ц.getX() + 0.5, (double)ц.getZ() + 0.5)));
        return this.место;
    }

    /*
     * Unable to fully structure code
     */
    private BlockPos найтиМесто(ServerWorld мир, BoryaEntity who, HomeMemory.Дом дом, BlockPos откуда) {
        this.неясно = false;
        BlockPos старт = null;
        if (дом != null && (BoryaBed.вДоме(дом, who.getBlockPos()) || ЗапасБлоков.отКраяДома(дом, who.getX(), who.getZ()) <= 0.0) && (старт = ЗапасБлоков.заДверью(мир, who, дом)) == null) {
            this.неясно = true;
            return null;
        }
        double x0;
        double x1;
        double z0;
        double z1;
        if (откуда != null) {
            x0 = x1 = (double)откуда.getX();
            z0 = z1 = (double)откуда.getZ();
        } else {
            float[] xs = дом.углыX();
            float[] zs = дом.углыZ();
            x0 = дом.x() - 8.0;
            x1 = дом.x() + 8.0;
            z0 = дом.z() - 8.0;
            z1 = дом.z() + 8.0;
            for (int i = 0; i < xs.length; ++i) {
                x0 = Math.min(x0, (double)xs[i]);
                x1 = Math.max(x1, (double)xs[i]);
                z0 = Math.min(z0, (double)zs[i]);
                z1 = Math.max(z1, (double)zs[i]);
            }
        }
        int ox0 = MathHelper.floor(x0 - 64.0 - 8.0);
        int ox1 = MathHelper.ceil(x1 + 64.0 + 8.0);
        int oz0 = MathHelper.floor(z0 - 64.0 - 8.0);
        int oz1 = MathHelper.ceil(z1 + 64.0 + 8.0);
        LongOpenHashSet дойдёт = откуда != null ? null : ЗапасБлоков.обход(мир, who, дом, ox0, ox1, oz0, oz1, старт);
        if (дойдёт != null && дойдёт.size() < 100) {
            this.неясно = true;
            return null;
        }
        ArrayList<double[]> кандидаты = new ArrayList<double[]>();
        for (int x = MathHelper.floor(x0 - 64.0); x <= MathHelper.ceil(x1 + 64.0); x += 4) {
            for (int z = MathHelper.floor(z0 - 64.0); z <= MathHelper.ceil(z1 + 64.0); z += 4) {
                double д = откуда != null ? Math.hypot(x - откуда.getX(), z - откуда.getZ()) : ЗапасБлоков.отКраяДома(дом, (double)x + 0.5, (double)z + 0.5);
                // Оба перехода CFR вели к уДома = false; проверка дома закрывает NPE.
                boolean уДома = дом != null && (откуда == null ? д : ЗапасБлоков.отКраяДома(дом, (double)x + 0.5, (double)z + 0.5)) <= 35.0;
                if (уДома || д > 64.0 || дойдёт != null && !дойдёт.contains(ЗапасБлоков.столб(x, z))) continue;
                boolean плохое = false;
                for (BlockPos п : this.плохие) {
                    if (Math.abs(п.getX() - x) > 8 || Math.abs(п.getZ() - z) > 8) continue;
                    плохое = true;
                    break;
                }
                if (плохое) continue;
                кандидаты.add(new double[]{x, z, д});
            }
        }
        кандидаты.sort((а, б) -> Double.compare(а[2], б[2]));
        Placed поставил = Placed.of(мир);
        BlockPos лучшее = null;
        double первоеД = 0.0;
        int лучшийСклон = -1;
        int проверено = 0;
        int x;
        int z;
        BlockPos верх;
        int годных;
        int низ;
        int выс;
        int склон;
        BlockPos клетка;
        for (double[] к : кандидаты) {
            if (лучшее != null && к[2] > первоеД + 8.0 || ++проверено > 120) break;
            x = (int)к[0];
            z = (int)к[1];
            верх = new BlockPos(x, Яма.верхСтолба(мир, x, z), z);
            if (!Яма.земля(мир.getBlockState(верх))) continue;
            годных = 0;
            низ = 0x7FFFFFFF;
            выс = -2147483648;
            for (int dx = -2; dx <= 2; ++dx) {
                for (int dz = -2; dz <= 2; ++dz) {
                    клетка = new BlockPos(x + dx, Яма.верхСтолба(мир, x + dx, z + dz), z + dz);
                    if (!Яма.можноКопать(мир, клетка, дом, null)) continue;
                    ++годных;
                    низ = Math.min(низ, клетка.getY());
                    выс = Math.max(выс, клетка.getY());
                }
            }
            if (годных < 15 || поставил.естьРядом(верх, 8)) continue;
            склон = выс - низ;
            if (лучшее == null) {
                первоеД = к[2];
            }
            if (лучшее != null && склон <= лучшийСклон) continue;
            лучшее = верх;
            лучшийСклон = склон;
        }
        return лучшее;
    }

    static BlockPos заДверью(ServerWorld мир, BoryaEntity who, HomeMemory.Дом дом) {
        BlockPos где;
        float[] xs = дом.углыX();
        float[] zs = дом.углыZ();
        if (xs.length < 3) {
            return null;
        }
        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int z0 = Integer.MAX_VALUE;
        int z1 = Integer.MIN_VALUE;
        for (int i = 0; i < xs.length; ++i) {
            x0 = Math.min(x0, MathHelper.floor((float)xs[i]));
            x1 = Math.max(x1, MathHelper.ceil((float)xs[i]));
            z0 = Math.min(z0, MathHelper.floor((float)zs[i]));
            z1 = Math.max(z1, MathHelper.ceil((float)zs[i]));
        }
        BlockPos дверь = null;
        BlockPos проём = null;
        double дверьБлиже = Double.MAX_VALUE;
        double проёмБлиже = Double.MAX_VALUE;
        for (int y = дом.низ() - 1; y <= дом.низ() + 2; ++y) {
            for (int x = x0 - 1; x <= x1 + 1; ++x) {
                for (int z = z0 - 1; z <= z1 + 1; ++z) {
                    BlockPos п = new BlockPos(x, y, z);
                    BlockState s = мир.getBlockState(п);
                    if (s.getBlock() instanceof DoorBlock && s.get((Property)DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
                        Direction к = (Direction)s.get((Property)DoorBlock.FACING);
                        for (BlockPos у : new BlockPos[]{п.offset(к), п.offset(к.getOpposite())}) {
                            double д;
                            BlockPos ноги = ЗапасБлоков.снаружиВстать(мир, дом, у);
                            double d = д = ноги == null ? Double.MAX_VALUE : who.squaredDistanceTo(Vec3d.ofBottomCenter((Vec3i)ноги));
                            if (!(д < дверьБлиже)) continue;
                            дверьБлиже = д;
                            дверь = ноги;
                        }
                        continue;
                    }
                    if (дверь != null || !BoryaBed.вДоме(дом, п) || !ЗапасБлоков.встать(мир, п)) continue;
                    for (Direction к : Direction.Type.HORIZONTAL) {
                        BlockPos ноги = ЗапасБлоков.снаружиВстать(мир, дом, п.offset(к));
                        double d = ноги == null ? Double.MAX_VALUE : who.squaredDistanceTo(Vec3d.ofBottomCenter((Vec3i)ноги));
                        double д = d;
                        if (!(д < проёмБлиже)) continue;
                        проёмБлиже = д;
                        проём = ноги;
                    }
                }
            }
        }
        BlockPos blockPos = где = дверь != null ? дверь : проём;
        if (где != null) {
            McFriend.LOGGER.info("Боря: блоки — я в доме, место ищу от {} {}", (дверь != null ? "двери" : "проёма"), где.toShortString());
        }
        return где;
    }

    private static BlockPos снаружиВстать(ServerWorld мир, HomeMemory.Дом дом, BlockPos у) {
        if (BoryaBed.вДоме(дом, у) || ЗапасБлоков.отКраяДома(дом, (double)у.getX() + 0.5, (double)у.getZ() + 0.5) <= 0.0) {
            return null;
        }
        for (int вниз = 0; вниз <= 2; ++вниз) {
            BlockPos ноги = у.down(вниз);
            if (ЗапасБлоков.встать(мир, ноги)) {
                return ноги;
            }
            if (мир.getBlockState(ноги).getCollisionShape((BlockView)мир, ноги).isEmpty()) continue;
            return null;
        }
        return null;
    }

    private static boolean встать(ServerWorld мир, BlockPos ноги) {
        return мир.getBlockState(ноги).getCollisionShape((BlockView)мир, ноги).isEmpty() && мир.getFluidState(ноги).isEmpty() && мир.getBlockState(ноги.up()).getCollisionShape((BlockView)мир, ноги.up()).isEmpty() && !мир.getBlockState(ноги.down()).getCollisionShape((BlockView)мир, ноги.down()).isEmpty();
    }

    private static long столб(int x, int z) {
        return (long)x << 32 | (long)z & 0xFFFFFFFFL;
    }

    private static LongOpenHashSet обход(ServerWorld мир, BoryaEntity who, HomeMemory.Дом дом, int x0, int x1, int z0, int z1, BlockPos старт) {
        LongOpenHashSet был = new LongOpenHashSet();
        ArrayDeque<int[]> очередь = new ArrayDeque<int[]>();
        int sx = старт != null ? старт.getX() : who.getBlockX();
        int sz = старт != null ? старт.getZ() : who.getBlockZ();
        int sy = старт != null ? старт.getY() - 1 : MathHelper.floor((double)(who.getY() + 0.01)) - 1;
        был.add(ЗапасБлоков.столб(sx, sz));
        очередь.add(new int[]{sx, sz, sy});
        if (мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, sx, sz) - 1 > sy + 1) {
            for (int dx = -6; dx <= 6; ++dx) {
                for (int dz = -6; dz <= 6; ++dz) {
                    int y;
                    int x = sx + dx;
                    int z = sz + dz;
                    if (x < x0 || x > x1 || z < z0 || z > z1 || !мир.isChunkLoaded(new BlockPos(x, 0, z)) || Math.abs((y = мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1) - sy) > 1 || !был.add(ЗапасБлоков.столб(x, z))) continue;
                    очередь.add(new int[]{x, z, y});
                }
            }
        }
        int[][] стороны = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        Placed поставил = Placed.of(мир);
        while (!очередь.isEmpty() && был.size() < 60000) {
            int[] к = (int[])очередь.poll();
            for (int[] с : стороны) {
                int ny;
                BlockPos верх;
                int nx = к[0] + с[0];
                int nz = к[1] + с[1];
                if (nx < x0 || nx > x1 || nz < z0 || nz > z1 || был.contains(ЗапасБлоков.столб(nx, nz)) || !мир.isChunkLoaded(new BlockPos(nx, 0, nz)) || мир.getFluidState(верх = new BlockPos(nx, ny = мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, nx, nz) - 1, nz)).isIn(FluidTags.LAVA) || дом != null && BoryaBed.вДоме(дом, new BlockPos(nx, дом.низ(), nz)) || (ny - к[2] > 1 || к[2] - ny > 3) && (!Terrain.natural(мир.getBlockState(верх)) || поставил.есть(верх))) continue;
                был.add(ЗапасБлоков.столб(nx, nz));
                очередь.add(new int[]{nx, nz, ny});
            }
        }
        return был;
    }

    public void сохранить(NbtCompound tag) {
        tag.putBoolean("БлокиНужда", this.нужда);
        tag.putBoolean("БлокиСказалУход", this.сказалУход);
        tag.putBoolean("БлокиПереехало", this.переехало);
        tag.putBoolean("БлокиОтпущен", this.отпущен);
        if (this.место != null) {
            tag.putLong("БлокиМесто", this.место.центр.asLong());
            tag.putIntArray("БлокиВерх", this.место.верх);
            tag.putInt("БлокиРадиус", this.место.радиус);
        }
    }

    public void прочитать(NbtCompound tag) {
        int n;
        int[] верх;
        this.нужда = tag.getBoolean("БлокиНужда");
        this.сказалУход = tag.getBoolean("БлокиСказалУход");
        this.переехало = tag.getBoolean("БлокиПереехало");
        this.отпущен = tag.getBoolean("БлокиОтпущен");
        this.отпустилВ = 0L;
        this.место = null;
        if (tag.contains("БлокиМесто") && tag.contains("БлокиВерх") && (верх = tag.getIntArray("БлокиВерх")).length == (n = 17) * n) {
            this.место = new Яма(BlockPos.fromLong((long)tag.getLong("БлокиМесто")), 8, 2, верх, Math.max(2, tag.getInt("БлокиРадиус")));
        }
    }

    static final class Яма {
        final BlockPos центр;
        final int предел;
        final int слоёв;
        final int[] верх;
        int радиус;
        boolean кончилось;
        final Set<Long> пропущено = new HashSet<Long>();
        static final int РЯДОМ_ПО_ВЫСОТЕ = 2;

        Яма(BlockPos центр, int предел, int слоёв, int[] верх, int радиус) {
            this.центр = центр.toImmutable();
            this.предел = предел;
            this.слоёв = слоёв;
            this.верх = верх;
            this.радиус = Math.min(радиус, предел);
        }

        static Яма снять(ServerWorld мир, BlockPos центр, int предел, int слоёв, int радиус) {
            int n = 2 * предел + 1;
            int[] верх = new int[n * n];
            for (int dx = -предел; dx <= предел; ++dx) {
                for (int dz = -предел; dz <= предел; ++dz) {
                    int z;
                    int x = центр.getX() + dx;
                    верх[(dx + предел) * n + dz + предел] = мир.isChunkLoaded(new BlockPos(x, 0, z = центр.getZ() + dz)) ? Яма.верхСтолба(мир, x, z) : Integer.MIN_VALUE;
                }
            }
            return new Яма(центр, предел, слоёв, верх, радиус);
        }

        static Яма рядом(ServerWorld мир, BlockPos где) {
            return Яма.уНог(мир, где, 5, 1, 5);
        }

        static Яма уНог(ServerWorld мир, BlockPos где, int предел, int слоёв, int радиус) {
            Яма я = Яма.снять(мир, где, предел, слоёв, радиус);
            for (int i = 0; i < я.верх.length; ++i) {
                if (я.верх[i] == Integer.MIN_VALUE || Math.abs(я.верх[i] - (где.getY() - 1)) <= 2) continue;
                я.верх[i] = Integer.MIN_VALUE;
            }
            return я;
        }

        static int верхСтолба(ServerWorld мир, int x, int z) {
            int y = мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
            if (мир.getBlockState(new BlockPos(x, y, z)).isOf(Blocks.SNOW)) {
                --y;
            }
            return y;
        }

        static boolean земля(BlockState s) {
            return s.isOf(Blocks.GRASS_BLOCK) || s.isOf(Blocks.DIRT) || s.isOf(Blocks.PODZOL) || s.isOf(Blocks.MYCELIUM);
        }

        static boolean сверхуМожно(BlockState s) {
            return s.isAir() || s.isOf(Blocks.SNOW) || s.isOf(Blocks.SHORT_GRASS) || s.isOf(Blocks.TALL_GRASS) || s.isOf(Blocks.FERN) || s.isOf(Blocks.LARGE_FERN) || s.isOf(Blocks.DEAD_BUSH);
        }

        static boolean можноКопать(ServerWorld мир, BlockPos к, HomeMemory.Дом дом, PlayerEntity ты) {
            if (Compat.smartNpcОхраняемыйБлок(мир, к) || Compat.smartNpcОхраняемыйБлок(мир, к.up())) {
                return false;
            }
            if (!(мир.canSetBlock(к) && Яма.земля(мир.getBlockState(к)) && Яма.сверхуМожно(мир.getBlockState(к.up())))) {
                return false;
            }
            int небо = мир.getTopY(Heightmap.Type.MOTION_BLOCKING, к.getX(), к.getZ());
            for (int y = к.getY() + 2; y < небо && y < к.getY() + 24; ++y) {
                if (Яма.сверхуМожно(мир.getBlockState(new BlockPos(к.getX(), y, к.getZ())))) continue;
                return false;
            }
            BlockPos под = к.down();
            if (мир.getBlockState(под).getCollisionShape((BlockView)мир, под).isEmpty()) {
                return false;
            }
            for (int dx = -1; dx <= 1; ++dx) {
                for (int dy = -1; dy <= 1; ++dy) {
                    for (int dz = -1; dz <= 1; ++dz) {
                        if (мир.getFluidState(к.add(dx, dy, dz)).isEmpty()) continue;
                        return false;
                    }
                }
            }
            Placed поставил = Placed.of(мир);
            if (поставил.естьРядом(к, 1)) {
                return false;
            }
            if (дом != null && (BoryaBed.вДоме(дом, к) || ЗапасБлоков.отКраяДома(дом, (double)к.getX() + 0.5, (double)к.getZ() + 0.5) <= 32.0)) {
                return false;
            }
            return ты == null || Math.abs((double)к.getX() + 0.5 - ты.getX()) >= 1.3 || Math.abs((double)к.getZ() + 0.5 - ты.getZ()) >= 1.3 || (double)к.getY() >= ты.getY() || (double)к.getY() < ты.getY() - 3.0;
        }

        private int верх(int dx, int dz) {
            int n = 2 * this.предел + 1;
            return this.верх[(dx + this.предел) * n + dz + this.предел];
        }

        BlockPos следующая(ServerWorld мир, BoryaEntity who, HomeMemory.Дом дом, PlayerEntity ты) {
            while (true) {
                BlockPos лучшая = null;
                double ближе = Double.MAX_VALUE;
                for (int слой = 0; слой < this.слоёв; ++слой) {
                    int r = this.радиус - слой;
                    for (int dx = -r; dx <= r; ++dx) {
                        for (int dz = -r; dz <= r; ++dz) {
                            double д;
                            BlockPos к;
                            int в = this.верх(dx, dz);
                            if (в == Integer.MIN_VALUE || this.пропущено.contains((к = new BlockPos(this.центр.getX() + dx, в - слой, this.центр.getZ() + dz)).asLong()) || !Яма.можноКопать(мир, к, дом, ты) || !((д = who.squaredDistanceTo(Vec3d.ofCenter((Vec3i)к))) < ближе)) continue;
                            ближе = д;
                            лучшая = к;
                        }
                    }
                }
                if (лучшая != null) {
                    return лучшая;
                }
                if (this.радиус >= this.предел) {
                    this.кончилось = true;
                    return null;
                }
                ++this.радиус;
            }
        }

        int годных(ServerWorld мир, HomeMemory.Дом дом, PlayerEntity ты, int хватит) {
            int годных = 0;
            for (int слой = 0; слой < this.слоёв; ++слой) {
                int r = this.радиус - слой;
                for (int dx = -r; dx <= r; ++dx) {
                    for (int dz = -r; dz <= r; ++dz) {
                        int в = this.верх(dx, dz);
                        if (в == Integer.MIN_VALUE || !Яма.можноКопать(мир, new BlockPos(this.центр.getX() + dx, в - слой, this.центр.getZ() + dz), дом, ты) || ++годных < хватит) continue;
                        return годных;
                    }
                }
            }
            return годных;
        }
    }
}

