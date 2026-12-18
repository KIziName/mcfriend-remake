/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Carved;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Task;
import net.donila.friend.task.Постройка;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

final class Разобрать
implements Task {
    static final int RANK = 1;
    static final double ДОМ_БЛИЖЕ = 32.0;
    static final double СВОЙ_ДВОР = 48.0;
    static final int СТОЛБ = 3;
    static final double РЯДОМ_С_ВЕРХОМ = 8.0;
    static final double РУКА = 4.5;
    static final int ПАДАТЬ = 3;
    static final int ИДТИ_ДОЛЬШЕ = 400;
    static final int МЕСТ = 3;
    static final int ТЫ_НА_НЁМ = 1200;
    static final int СМОТРЕТЬ_КАЖДЫЕ = 20;
    private BlockPos цель;
    private BlockPos стать;
    private int мест;
    private final Set<BlockPos> неСтать = new HashSet<BlockPos>();
    private int trip = -1;
    private long идтиДо;
    private boolean кончил;
    private final Map<BlockPos, Long> позже = new HashMap<BlockPos, Long>();
    private final Set<BlockPos> слезает = new HashSet<BlockPos>();
    private long смотрелВ = -1L;
    private boolean было;
    static final int ДОЙТИ_КЛЕТОК = 4000;
    static final double ДОМ_РЯДОМ = 3.5;
    static final int ДОЙТИ_ЗА_ТИК = 500;
    private static final Set<BlockPos> ЕЩЁ_СЧИТАЮ = Collections.unmodifiableSet(new HashSet());
    private BlockPos дойдётДля;
    private Set<BlockPos> дойдётОткуда;
    private ArrayDeque<BlockPos> дойдётОчередь;
    private boolean дойдётГотово;
    private double дойдётМс;
    private double дойдётДолгийТик;
    private int дойдётТиков;

    Разобрать() {
    }

    @Override
    public String name() {
        return "разобрать стройку";
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public String doing() {
        return this.цель == null ? "разбирает своё" : "разбирает свой блок " + this.цель.toShortString();
    }

    @Override
    public boolean claims(BoryaEntity who) {
        World world;
        if (who.ordered() || who.isSleeping() || who.isTouchingWater() || who.постройка().блоки().isEmpty() || !((world = who.getWorld()) instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        long сейчас = мир.getTime();
        if (this.смотрелВ < 0L || сейчас - this.смотрелВ >= 20L) {
            this.смотрелВ = сейчас;
            this.было = !this.что(who, мир).isEmpty();
        }
        return this.было;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.новая();
    }

    @Override
    public void tick(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            this.кончил = true;
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        long сейчас = мир.getTime();
        if (this.цель != null && !Постройка.стоит((World)мир, this.цель)) {
            who.постройка().забыть(this.цель);
            this.новая();
        }
        if (this.цель == null) {
            if (!who.isOnGround()) {
                return;
            }
            List<BlockPos> вРаботе = this.что(who, мир);
            if (вРаботе.isEmpty()) {
                this.кончил = true;
                return;
            }
            this.цель = Разобрать.следующий(мир, вРаботе, new HashSet<BlockPos>(who.постройка().блоки()));
        }
        BlockPos б = this.цель;
        for (PlayerEntity ты : мир.getPlayers()) {
            if (ты.isSpectator() || !ты.getBoundingBox().intersects(new Box(б).stretch(0.0, 1.0, 0.0))) continue;
            this.отложить(who, б, сейчас);
            return;
        }
        Set<BlockPos> дойдёт = this.дойдёт(мир, who, б);
        if (дойдёт == ЕЩЁ_СЧИТАЮ) {
            return;
        }
        if (who.isOnGround() && Разобрать.можно(мир, who.getPos(), who.getEyePos(), б, дойдёт)) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            this.trip = -1;
            if (Burrow.выкопать(who, мир, б, this)) {
                who.постройка().забыть(б);
                McFriend.LOGGER.info("Боря: разобрал свой блок {}, помню ещё {}", б.toShortString(), who.постройка().блоки().size());
                this.новая();
            }
            return;
        }
        if (this.trip >= 0 && who.trip() == this.trip && сейчас < this.идтиДо) {
            return;
        }
        if (this.стать != null) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            this.неСтать.add(this.стать);
            ++this.мест;
        }
        this.trip = -1;
        BlockPos blockPos = this.стать = this.мест < 3 ? this.место(мир, who, б, дойдёт) : null;
        if (this.стать == null) {
            this.оставить(who, б);
            return;
        }
        who.строить(false);
        who.вплавь(false);
        who.WalkTo(this.стать);
        this.trip = who.trip();
        this.идтиДо = сейчас + 400L;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        if (this.цель != null) {
            who.getWorld().setBlockBreakingInfo(who.getId(), this.цель, -1);
        }
        this.новая();
        this.слезает.clear();
        this.trip = -1;
        this.смотрелВ = -1L;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    private void новая() {
        this.цель = null;
        this.стать = null;
        this.мест = 0;
        this.неСтать.clear();
        this.дойдётДля = null;
        this.дойдётОткуда = null;
        this.дойдётОчередь = null;
        this.дойдётГотово = false;
    }

    private Set<BlockPos> дойдёт(ServerWorld мир, BoryaEntity who, BlockPos б) {
        boolean сНачала;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || this.слезает.contains(б) || Math.hypot((double)б.getX() + 0.5 - дом.x(), (double)б.getZ() + 0.5 - дом.z()) > 32.0) {
            return null;
        }
        if (б.equals(this.дойдётДля) && this.дойдётГотово) {
            return this.дойдётОткуда;
        }
        long начал = System.nanoTime();
        Carved вид = new Carved((BlockView)мир, Set.of(б));
        double рост = who.getHeight();
        boolean bl = сНачала = !б.equals(this.дойдётДля) || this.дойдётОчередь == null;
        if (сНачала) {
            this.дойдётДля = б.toImmutable();
            this.дойдётОткуда = new HashSet<BlockPos>();
            this.дойдётОчередь = new ArrayDeque();
            this.дойдётГотово = false;
            this.дойдётМс = 0.0;
            this.дойдётДолгийТик = 0.0;
            this.дойдётТиков = 0;
        }
        ArrayDeque<BlockPos> очередь = this.дойдётОчередь;
        Set<BlockPos> были = this.дойдётОткуда;
        for (int dx = -4; сНачала && dx <= 4; ++dx) {
            for (int dz = -4; dz <= 4; ++dz) {
                for (int dy = -1; dy <= 1; ++dy) {
                    BlockPos к = BlockPos.ofFloored((double)(дом.x() + (double)dx), (double)(дом.низ() + dy), (double)(дом.z() + (double)dz));
                    if (!(Math.hypot((double)к.getX() + 0.5 - дом.x(), (double)к.getZ() + 0.5 - дом.z()) <= 3.5) || !мир.isChunkLoaded(к) || Terrain.wet((BlockView)мир, к) || !Terrain.standable(вид, к, рост) || !были.add(к)) continue;
                    очередь.add(к);
                }
            }
        }
        int взято = 0;
        while (!очередь.isEmpty() && были.size() < 4000 && взято++ < 500) {
            BlockPos сюда = очередь.poll();
            for (Direction сторона : Direction.Type.HORIZONTAL) {
                for (int dy : new int[]{0, -1, 1, 2, 3}) {
                    BlockPos оттуда = сюда.offset(сторона).up(dy);
                    if (были.contains(оттуда) || !мир.isChunkLoaded(оттуда) || Terrain.wet((BlockView)мир, оттуда) || !Terrain.standable(вид, оттуда, рост)) continue;
                    boolean пусто = true;
                    for (int y = 2; y <= dy + 1 && пусто; ++y) {
                        BlockPos над = сюда.up(y);
                        пусто = вид.getBlockState(над).getCollisionShape((BlockView)вид, над).isEmpty();
                    }
                    if (!пусто) continue;
                    были.add(оттуда);
                    очередь.add(оттуда);
                }
            }
        }
        double мс = (double)(System.nanoTime() - начал) / 1000000.0;
        this.дойдётМс += мс;
        this.дойдётДолгийТик = Math.max(this.дойдётДолгийТик, мс);
        ++this.дойдётТиков;
        if (!очередь.isEmpty() && были.size() < 4000) {
            return ЕЩЁ_СЧИТАЮ;
        }
        this.дойдётГотово = true;
        this.дойдётОчередь = null;
        McFriend.LOGGER.info("Боря: разобрать — откуда дойду до дома без блока {}: клеток {}, сосчитано за {} мс в {} тиков (самый долгий тик {} мс)", new Object[]{б.toShortString(), были.size(), String.format(Locale.ROOT, "%.1f", this.дойдётМс), this.дойдётТиков, String.format(Locale.ROOT, "%.1f", this.дойдётДолгийТик)});
        return были;
    }

    private static BlockPos окажется(ServerWorld мир, Vec3d ноги, BlockPos б, double рост) {
        BlockPos тут = BlockPos.ofFloored((double)ноги.x, (double)(ноги.y + 0.01), (double)ноги.z);
        if (!BlockPos.ofFloored((double)ноги.x, (double)(ноги.y - 0.01), (double)ноги.z).equals(б)) {
            return тут;
        }
        Carved вид = new Carved((BlockView)мир, Set.of(б));
        BlockPos к = б;
        for (int i = 0; i <= 3 && !Terrain.standable(вид, к, рост); ++i) {
            к = к.down();
        }
        return к;
    }

    private List<BlockPos> что(BoryaEntity who, ServerWorld мир) {
        Постройка постройка = who.постройка();
        long сейчас = мир.getTime();
        ArrayList<BlockPos> есть = new ArrayList<BlockPos>();
        for (BlockPos б : new ArrayList<BlockPos>(постройка.блоки())) {
            if (!мир.isChunkLoaded(б)) continue;
            if (!Постройка.стоит((World)мир, б)) {
                постройка.забыть(б);
                continue;
            }
            if (Compat.createОхраняемыйБлок(мир.getBlockState(б))) {
                постройка.забыть(б);
                McFriend.LOGGER.info("Боря: разбор — {} теперь блок Create, не трогаю", б.toShortString());
                continue;
            }
            if (Compat.smartNpcНельзя(who, б)) {
                постройка.забыть(б);
                continue;
            }
            Long до = this.позже.get(б);
            if (до != null && сейчас < до) continue;
            есть.add(б);
        }
        ArrayList<BlockPos> вРаботе = new ArrayList<BlockPos>();
        HomeMemory.Дом дом = who.дом().дом();
        if (дом != null && Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) <= 48.0) {
            for (BlockPos б : есть) {
                if (!(Math.hypot((double)б.getX() + 0.5 - дом.x(), (double)б.getZ() + 0.5 - дом.z()) <= 32.0)) continue;
                вРаботе.add(б);
            }
        }
        this.слезает.addAll(Разобрать.наверху(who, есть));
        for (BlockPos б : есть) {
            if (!this.слезает.contains(б) || вРаботе.contains(б)) continue;
            вРаботе.add(б);
        }
        return вРаботе;
    }

    private static List<BlockPos> наверху(BoryaEntity who, List<BlockPos> есть) {
        if (!who.isOnGround()) {
            return List.of();
        }
        HashSet<BlockPos> свои = new HashSet<BlockPos>(есть);
        int ноги = MathHelper.floor((double)(who.getY() + 0.01));
        for (BlockPos б : есть) {
            if (б.getY() > ноги - 1 || б.getY() < ноги - 2 || свои.contains(б.up()) || Math.abs((double)б.getX() + 0.5 - who.getX()) > 8.0 || Math.abs((double)б.getZ() + 0.5 - who.getZ()) > 8.0) continue;
            ArrayList<BlockPos> столб = new ArrayList<BlockPos>();
            BlockPos к = б;
            while (свои.contains(к)) {
                столб.add(к);
                к = к.down();
            }
            if (столб.size() < 3) continue;
            return столб;
        }
        return List.of();
    }

    private static BlockPos следующий(ServerWorld мир, List<BlockPos> вРаботе, Set<BlockPos> свои) {
        Map<BlockPos, Integer> даль = Разобрать.отОпоры(мир, вРаботе, свои);
        return вРаботе.stream().max(Comparator.comparingInt(Vec3i::getY).thenComparingInt(б -> даль.getOrDefault(б, Integer.MAX_VALUE))).orElse(null);
    }

    private static Map<BlockPos, Integer> отОпоры(ServerWorld мир, List<BlockPos> вРаботе, Set<BlockPos> свои) {
        HashMap<BlockPos, Integer> даль = new HashMap<BlockPos, Integer>();
        ArrayDeque<BlockPos> очередь = new ArrayDeque<BlockPos>();
        HashSet<BlockPos> в = new HashSet<BlockPos>(вРаботе);
        block0: for (BlockPos б : вРаботе) {
            Direction[] directionArray = Direction.values();
            int n = directionArray.length;
            for (int i = 0; i < n; ++i) {
                Direction сторона = directionArray[i];
                BlockPos р = б.offset(сторона);
                if (свои.contains(р) || мир.getBlockState(р).getCollisionShape((BlockView)мир, р).isEmpty()) continue;
                даль.put(б, 0);
                очередь.add(б);
                continue block0;
            }
        }
        while (!очередь.isEmpty()) {
            BlockPos б = (BlockPos)очередь.poll();
            for (Direction сторона : Direction.values()) {
                BlockPos р = б.offset(сторона);
                if (!в.contains(р) || даль.containsKey(р)) continue;
                даль.put(р, (Integer)даль.get(б) + 1);
                очередь.add(р);
            }
        }
        return даль;
    }

    private static boolean можно(ServerWorld мир, Vec3d ноги, Vec3d глаза, BlockPos б, Set<BlockPos> дойдёт) {
        if (глаза.distanceTo(Vec3d.ofCenter((Vec3i)б)) > 4.5) {
            return false;
        }
        if (дойдёт != null && !дойдёт.contains(Разобрать.окажется(мир, ноги, б, глаза.y - ноги.y + 0.2))) {
            return false;
        }
        if (BlockPos.ofFloored((double)ноги.x, (double)(ноги.y - 0.01), (double)ноги.z).equals(б)) {
            return Разобрать.падать(мир, б) <= 3;
        }
        return (ноги.y <= (double)б.getY() + 1.01 || дойдёт != null) && Разобрать.видно(мир, глаза, б);
    }

    private static boolean видно(ServerWorld мир, Vec3d глаза, BlockPos б) {
        double[] к;
        for (double x : к = new double[]{0.05, 0.5, 0.95}) {
            for (double y : к) {
                for (double z : к) {
                    Vec3d точка;
                    BlockHitResult луч;
                    if ((x == 0.5 ? 0 : 1) + (y == 0.5 ? 0 : 1) + (z == 0.5 ? 0 : 1) == 2 || (луч = мир.raycast(new RaycastContext(глаза, точка = new Vec3d((double)б.getX() + x, (double)б.getY() + y, (double)б.getZ() + z), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, ShapeContext.absent()))).getType() != HitResult.Type.MISS && !луч.getBlockPos().equals(б)) continue;
                    return true;
                }
            }
        }
        return false;
    }

    private static int падать(ServerWorld мир, BlockPos б) {
        for (int i = 1; i <= 4; ++i) {
            BlockPos к = б.down(i);
            if (Terrain.burning((BlockView)мир, к)) {
                return Integer.MAX_VALUE;
            }
            if (мир.getBlockState(к).getCollisionShape((BlockView)мир, к).isEmpty()) continue;
            return i;
        }
        return 4;
    }

    private BlockPos место(ServerWorld мир, BoryaEntity who, BlockPos б, Set<BlockPos> дойдёт) {
        double рост = who.getHeight();
        double глаза = who.getStandingEyeHeight();
        BlockPos лучшее = null;
        double ближе = Double.MAX_VALUE;
        for (int dx = -4; dx <= 4; ++dx) {
            for (int dz = -4; dz <= 4; ++dz) {
                for (int dy = -4; dy <= (дойдёт != null ? 3 : 1); ++dy) {
                    double д;
                    Vec3d ноги;
                    BlockPos м = б.add(dx, dy, dz);
                    if (this.неСтать.contains(м) || !мир.isChunkLoaded(м) || Terrain.wet((BlockView)мир, м) || !Terrain.standable((BlockView)мир, м, рост) || !Разобрать.можно(мир, ноги = Vec3d.ofBottomCenter((Vec3i)м), ноги.add(0.0, глаза, 0.0), б, дойдёт) || !((д = who.getPos().squaredDistanceTo(ноги)) < ближе)) continue;
                    ближе = д;
                    лучшее = м;
                }
            }
        }
        return лучшее;
    }

    private void оставить(BoryaEntity who, BlockPos б) {
        HashSet<BlockPos> свои = new HashSet<BlockPos>(who.постройка().блоки());
        int сколько = 0;
        BlockPos к = б;
        while (свои.contains(к)) {
            who.постройка().забыть(к);
            ++сколько;
            к = к.down();
        }
        McFriend.LOGGER.info("Боря: свой блок {} не достать — оставляю его и под ним, {} бл", б.toShortString(), сколько);
        this.новая();
    }

    private void отложить(BoryaEntity who, BlockPos б, long сейчас) {
        HashSet<BlockPos> свои = new HashSet<BlockPos>(who.постройка().блоки());
        BlockPos к = б;
        while (свои.contains(к)) {
            this.позже.put(к, сейчас + 1200L);
            к = к.down();
        }
        McFriend.LOGGER.info("Боря: ты стоишь на моём блоке {} — минуту не трогаю", б.toShortString());
        this.новая();
    }
}

