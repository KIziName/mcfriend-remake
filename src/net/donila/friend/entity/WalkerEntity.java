/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.entity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.TickMeter;
import net.donila.friend.diary.Where;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Hop;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.Steering;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.mind.Settings;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Campfires;
import net.donila.friend.move.Danger;
import net.donila.friend.move.Escape;
import net.donila.friend.move.Flood;
import net.donila.friend.move.Hazard;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.donila.friend.move.Snapshot;
import net.donila.friend.move.Surface;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Thinker;
import net.donila.friend.move.Tools;
import net.donila.friend.task.Кирка;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ButtonBlock;
import net.minecraft.block.CobwebBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.PowderSnowBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Property;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public class WalkerEntity
extends PathAwareEntity {
    private static final double SPEED_FACTOR = 2.158;
    public static final double SPRINT_FACTOR = 1.3;
    public static final double RUN_SPEED = 0.3606;
    public static final double DEFAULT_SPEED = 0.27738461538461534;
    public static final double WALK_SPEED = 0.3163;
    private boolean running;
    private static final double ARRIVED = 0.45;
    private static final int STUCK_TICKS = 40;
    private static final double BRAKE_FROM = 0.9;
    private static final double MIN_APPROACH = 0.5;
    private static final double ASCEND_REACH = 1.4;
    private static final double STILL_BELOW = 0.3;
    private static final int SEARCH_COOLDOWN = 10;
    private static final int MAX_FRUITLESS = 3;
    private static final int MAX_FRUITLESS_AIMED = 12;
    private BlockPos goal;
    private BlockPos выходНаверх;
    private boolean выходИщу;
    private boolean наверхПоход;
    private boolean наверхЗаказ;
    private boolean выходаНет;
    private Route route = Route.NONE;
    private int step;
    private int stuck;
    private int сбойТик = -1000;
    private BlockPos opened;
    private boolean закрыватьЗаСобой;
    private boolean дверьДела;
    private BlockPos toPress;
    private int turning;
    private static final int TURN_TICKS = 6;
    private double closest;
    private int fruitless;
    private int sinceSearch;
    private static final double SUNK = 0.3;
    private static final float TILT_EASE = 0.25f;
    public static boolean tracing;
    private int traced;
    private BlockPos digging;
    private double digProgress;
    private int sinceSwing;
    private final List<BlockPos> breaking = new ArrayList<BlockPos>(4);
    private int sinceReport;
    public static final double STEP_HEIGHT = 0.6;
    private final SimpleInventory bag = this instanceof BoryaEntity ? new МешокБори() : new SimpleInventory(27);
    private static final int BAG_SLOTS = 27;
    private boolean held;
    private Mode mode = Mode.FULL;
    private boolean кЦелиЗаказ;
    private boolean наверхКЦели;
    private boolean точно;
    private int ногиВелиТик = Integer.MIN_VALUE;
    private final Счёт счёт = new Счёт();
    private int копалДеломВ = -100;
    private static final double RUN_FROM = 10.0;
    private static final double DETOUR_LIMIT = 2.0;
    private long ближеТик;
    private boolean обычныйПусто;
    protected static final long ДОЛГО_НЕ_БЛИЖЕ = 3600L;
    private boolean обычныйИсчерпан;
    private boolean стартОтНог;
    private boolean наверхПотом;
    public static volatile boolean ПОСЛЕ_ПЕРЕНОСА_ИДЁТ;
    private BlockPos standInSaid;
    private int задержкаПоиска;
    private int ответНеРаньше;
    private int rejoinAt = -1;
    private Move missed;
    private final Map<Router.Leap, Tally> failures = new HashMap<Router.Leap, Tally>();
    private static final int FAILS_TO_BAN = 3;
    private static final long BAN_TICKS = 1200L;
    private static final double REJOIN_REACH = 8.0;
    private static final int СДВИНУЛО_ХОДОВ = 8;
    /** Последняя «сырая» цель, которую просили у WalkTo/sendTo. Нужна, чтобы
     *  задача, зовущая WalkTo каждый тик, не сбрасывала идущий поиск. */
    protected BlockPos заказЦель;
    private Thinker thinking;
    private boolean thinkingRun;
    private String thinkingWhy = "";
    private boolean thinkingTrial;
    private boolean thinkingKeep;
    private BlockPos thinkingFrom;
    private BlockPos thinkingGoal;
    private Route next = Route.NONE;
    private static final double AIM_MS = 300.0;
    private static final int AIM_TICKS = 2;
    private static final int REFRESH_LOG_EVERY = 20;
    private int quietRefresh;
    private static final double AHEAD_MS = 2000.0;
    private UUID orderedBy;
    private float searchMillis;
    private int searchCells;
    private int searchesTotal;
    private double searchMillisTotal;
    private int ждуЗапасС = -1;
    private static final int ЖДУ_ЗАПАС = 10;
    private int грёбТик = -1000;
    private static final int SWIM_DEPTH = 2;
    private boolean wasAfloat;
    private float swimPitch;
    private BlockPos закрытьИз;
    private int отходитТиков;
    private Vec3d отходитКуда;
    private static final int ОТХОДИТЬ = 20;
    private static final double ОТОШЁЛ = 1.3;
    private static final double ДВЕРЬ_ЗАБЫТЬ = 8.0;
    private String ярлык = "";
    private int выбираюсь;
    private int полегку;
    private BlockPos выход;
    private long некудаКогда = -1000L;
    private int пережидаю = -1;
    private static final int ПЕРЕЖДАТЬ = 40;
    private static final int ПОЛЕГКУ = 30;
    private static final int ПОЛЕГКУ_ВЯЗКО = 100;
    private static final int SWING_TICKS = 6;
    private static final double REACH = 3.2;
    private boolean laying;
    private int layRest;
    private static final double ТОНКО = 0.3;
    private static final double СНЕСЛО = 1.3;
    private static final double МЕЛКО_ГАЗ = 0.57;
    private static final double DUCK_ROOM = 0.05;
    private static final double DUCK_SPEED = 0.08;
    public static final Map<UUID, Predicate<Move>> постоятьНаСтенде;
    private boolean стоитСейчас;
    private int стоялТиков;
    private static final double SLIPPERY = 0.61;
    private static final int GLIDE_LOOK = 8;
    private static final double GLIDE_REACH = 5.0;
    private static final double SHARP_TURN = 60.0;
    private static final double SOFT_TURN = 25.0;
    private static final double SHARP_SPEED = 0.03;
    private static final double SOFT_SPEED = 0.1;
    private static final int HEAT_EVERY = 4;
    private static final int HEAT_AHEAD = 6;
    private static final int HEAT_REPLAN = 20;
    private Heat heat = Heat.NONE;
    private int heatAge = 4;
    private boolean fleeing;
    private BlockPos resumeGoal;
    private UUID resumeOwner;
    private long heatReplanAt = -1000000L;
    private BlockPos heatReplanCell;
    private boolean heatSameSaid;
    private static final int HEAT_SAME = 200;
    public static int обходовОгня;
    private long nowhereAt = -1000000L;
    private Flood flood = Flood.NONE;
    private int floodAge = 4;
    private static final int БЕРЕГ_БЛОКОВ = 40;
    private static final int БЕРЕГ_КЛЕТОК = 6000;
    private long берегИскатьВ;
    // Если берега в радиусе поиска нет (океан), нельзя просто стоять на воде:
    // плывём к игроку или вперёд, пока берег не найдётся.
    protected boolean плытьПоневоле;
    private long уплытьИскатьВ;
    // Сколько тиков подряд Боря стоит в воде почти без движения. Нужно, чтобы
    // вылезать на берег, даже когда у него есть активный маршрут (issue #5).
    private long вВодеС = -1L;
    private static final double ИЗ_ВОДЫ_ОТ_ЗЛЫХ = 8.0;
    public static volatile int СПОСОБ_ЗЛЫЕ;
    private static final double ТРЕВОГА = 10.0;
    private static final double ОТБЕГ_БЛИЖЕ = 10.0;
    private static final double ВПЛОТНУЮ_6 = 6.0;
    private static final int ЗАПАС_ХОДОВ = 3;
    private static final double РЕЗАТЬ_НЕ_БЛИЖЕ = 14.0;
    private double злойДо = Double.MAX_VALUE;
    private int злойДоТик = -1000000;
    private static final int УГРОЗА_КАЖДЫЕ = 5;
    private static final double КРУГ_ВЫХОД = 20.0;
    private static final double ВПЛОТНУЮ = 8.0;
    private static final int ОТБЕГ_ДО = 22;
    private static final int ОТБЕГ_БЛОКОВ = 26;
    private static final int ОТБЕГ_КЛЕТОК = 2500;
    private static final int ОБЪЕЗД_НЕ_ЧАЩЕ = 10;
    private static final int ОБЪЕЗД_У_ЦЕЛИ_НЕ_ЧАЩЕ = 60;
    private static final int ОТБЕГ_НЕ_ЧАЩЕ = 20;
    private boolean объездИдёт;
    private boolean объездДоСвоей;
    private List<Move> объездХвост = List.of();
    private boolean объездДошёлБы;
    private long объездВ = -1000000L;
    private long отбегВ = -1000000L;
    private boolean сменаНаХоду;
    private List<Move> своя = List.of();
    private boolean свояДошла;
    private boolean ждуСвою;
    public int объездов;
    public int отбегов;
    private static final double JUMP_VELOCITY = 0.42;
    private static final double STRAIGHT_ON = 0.7;
    private static final double MIN_LEAP = 0.15;
    private static final int MAX_AIR = 40;
    private static final double ALIGN = 0.15;
    private static final double CENTER_PULL = 0.5;
    private static final double CENTER_PACE = 0.2;
    private static final double FOOTHOLD = 0.1;
    private static final double LEAP_MARGIN = 0.9;
    private boolean leaping;
    private int airTicks;
    private boolean leftGround;
    private boolean crashed;
    private double launchSpeed;
    private boolean braking;
    private double leapX;
    private double leapZ;
    private BlockPos пузырь;
    private static final int ВОЗДУХ_ДОЛЯ = 3;
    private static final double ВНИЗ_ЗА_ТИК = 0.19;
    private static final double ВВЕРХ_ЗА_ТИК = 0.15;
    private static final int МАРШРУТ_ВПЕРЁД = 40;
    private static final int ХОД_ТИКОВ = 10;
    private static final int ВОЗДУХ_ЗАПАС = 30;
    private static final int ВОЗДУХ_ПОЛОСА = 20;
    private static final int ВОДА_ДАЛЬ = 64;
    private static final int НЕ_ДОПЛЫТЬ = 1000000;
    private static final int УПЁРСЯ_ТИКОВ = 20;
    private static final int УПЁРСЯ_ЖДАТЬ = 200;
    private boolean ныряю;
    private static final double ГЛАЗА_ПОД_ДВЕРЬЮ = 1.9;
    private int пузырьМокро;
    private static final int ПУЗЫРЬ_МОКРО = 20;
    private boolean доПолного;
    private double всплылY;
    private int всплылТиков;
    private long вверхЗакрыто;
    private final ArrayDeque<BlockPos> своиДвери = new ArrayDeque();
    private BlockPos шахтаГде;
    private int шахтаШаг;
    private int шахтаПауза;

    public static double ticksPerBlock(double attribute) {
        return attribute < 1.0E-6 ? Double.MAX_VALUE : 1.0 / (2.158 * attribute * attribute);
    }

    public void закрыватьЗаСобой(boolean надо) {
        this.закрыватьЗаСобой = надо;
    }

    public WalkerEntity(EntityType<? extends WalkerEntity> type, World level) {
        super(type, level);
        this.moveControl = new Steering((MobEntity)this);
        this.jumpControl = new Hop((MobEntity)this);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return PathAwareEntity.createMobAttributes().add(EntityAttributes.GENERIC_MAX_HEALTH, 20.0).add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.27738461538461534).add(EntityAttributes.GENERIC_STEP_HEIGHT, 0.6).add(EntityAttributes.PLAYER_MINING_EFFICIENCY).add(EntityAttributes.PLAYER_BLOCK_BREAK_SPEED);
    }

    protected void initGoals() {
        this.getNavigation().setCanSwim(true);
    }

    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.applyDefaultSpeed();
        this.readBag(nbt);
        if (nbt.contains("Режим")) {
            this.mode = nbt.getBoolean("Режим") ? Mode.DIRECTION : Mode.FULL;
        }
    }

    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        this.writeBag(nbt);
        nbt.putBoolean("Режим", this.mode == Mode.DIRECTION);
    }

    public Inventory bag() {
        return this.bag;
    }

    public int howMany(Item what) {
        int found = this.getMainHandStack().isOf(what) ? this.getMainHandStack().getCount() : 0;
        for (int slot = 0; slot < this.bag.size(); ++slot) {
            ItemStack stack = this.bag.getStack(slot);
            if (!stack.isOf(what)) continue;
            found += stack.getCount();
        }
        return found;
    }

    public ItemStack stow(ItemStack stack) {
        return this.bag.addStack(stack);
    }

    private void writeBag(NbtCompound tag) {
        NbtList list = new NbtList();
        for (int slot = 0; slot < this.bag.size(); ++slot) {
            ItemStack stack = this.bag.getStack(slot);
            if (stack.isEmpty()) continue;
            NbtCompound one = new NbtCompound();
            one.putByte("Место", (byte)slot);
            list.add(stack.encode((RegistryWrapper.WrapperLookup)this.getRegistryManager(), (NbtElement)one));
        }
        tag.put("Мешок", (NbtElement)list);
    }

    private void readBag(NbtCompound tag) {
        this.bag.clear();
        NbtList list = tag.getList("Мешок", 10);
        for (int i = 0; i < list.size(); ++i) {
            NbtCompound one = list.getCompound(i);
            int slot = one.getByte("Место") & 0xFF;
            if (slot >= this.bag.size()) continue;
            ItemStack.fromNbt((RegistryWrapper.WrapperLookup)this.getRegistryManager(), (NbtElement)one).ifPresent(stack -> this.bag.setStack(slot, stack));
        }
    }

    private void openBag(PlayerEntity player) {
        if (!(player instanceof ServerPlayerEntity)) {
            return;
        }
        player.openHandledScreen(new NamedScreenHandlerFactory(){

            public Text getDisplayName() {
                return Text.literal((String)"Мешок Ходока");
            }

            public ScreenHandler createMenu(int id, PlayerInventory theirs, PlayerEntity who) {
                return new GenericContainerScreenHandler(ScreenHandlerType.GENERIC_9X3, id, theirs, (Inventory)WalkerEntity.this.bag, 3){

                    public void onClosed(PlayerEntity player) {
                        super.onClosed(player);
                        if (WalkerEntity.this.goal != null) {
                            McFriend.LOGGER.info(WalkerEntity.this.ярлык() + "Ходок: в мешке что-то поменяли — пересчитываю");
                            WalkerEntity.this.replan();
                        }
                    }
                };
            }
        });
    }

    protected boolean тихоИдёт() {
        return false;
    }

    public void applyDefaultSpeed() {
        this.applySpeed(true);
    }

    private void applySpeed(boolean loud) {
        double effective;
        boolean run = this.running && !this.held && !this.тихоИдёт();
        this.setSprinting(run);
        double base = run ? 0.27738461538461534 : 0.3163;
        EntityAttributeInstance attribute = this.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        if (attribute == null) {
            return;
        }
        if (Math.abs(attribute.getBaseValue() - base) < 1.0E-6) {
            return;
        }
        double d = effective = run ? 0.3606 : 0.3163;
        if (loud) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: {} — база {}, действует {}, {} бл/тик, {} тиков на блок", new Object[]{run ? "БЕГОМ" : "ШАГОМ", String.format("%.4f", base), String.format("%.4f", effective), String.format("%.4f", 1.0 / WalkerEntity.ticksPerBlock(effective)), String.format("%.2f", WalkerEntity.ticksPerBlock(effective))});
        }
        attribute.setBaseValue(base);
    }

    private void hold(Move move) {
        Move next = this.step + 1 < this.route.size() ? this.route.move(this.step + 1) : null;
        boolean runUp = WalkerEntity.leaps(move) || WalkerEntity.leaps(next);
        this.hold(!runUp && (WalkerEntity.tricky(move) || WalkerEntity.tricky(next) || this.icy(move) || this.icy(next)));
    }

    private boolean icy(Move move) {
        return move != null && (this.slippery(move.from()) || this.slippery(move.to()));
    }

    private boolean slippery(BlockPos feet) {
        return Terrain.slippery((BlockView)this.getWorld(), feet);
    }

    private void hold(boolean want) {
        if (this.held == want) {
            return;
        }
        this.held = want;
        this.applySpeed(false);
    }

    private static boolean tricky(Move move) {
        if (move == null) {
            return false;
        }
        return switch (move.kind()) {
            case Move.Kind.JUMP, Move.Kind.DROP -> false;
            case Move.Kind.ASCEND, Move.Kind.DIG, Move.Kind.BRIDGE, Move.Kind.PILLAR, Move.Kind.STEP_OUT, Move.Kind.DRY_SHAFT -> true;
            default -> !move.breaks().isEmpty();
        };
    }

    private static boolean leaps(Move move) {
        return move != null && (move.kind() == Move.Kind.JUMP || move.kind() == Move.Kind.DROP);
    }

    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    public Mode mode() {
        return this.mode;
    }

    public Mode flipMode() {
        Mode mode = this.mode = this.mode == Mode.FULL ? Mode.DIRECTION : Mode.FULL;
        if (this.goal != null) {
            this.replan();
        }
        return this.mode;
    }

    public boolean sendTo(BlockPos destination) {
        return this.sendTo(destination, null);
    }

    public boolean sendTo(BlockPos destination, PlayerEntity owner) {
        if (!this.getWorld().isClient && !this.точно) {
            destination = Terrain.footing((BlockView)this.getWorld(), destination, this.body().height());
        }
        if (owner == null && !this.getWorld().isClient) {
            destination = this.cooler(destination);
        }
        this.goal = destination;
        this.выходНаверх = null;
        this.выходаНет = false;
        this.наверхПоход = this.наверхЗаказ;
        this.наверхКЦели = this.кЦелиЗаказ;
        this.closest = Double.MAX_VALUE;
        this.fruitless = 0;
        this.ближеТик = this.getWorld().getTime();
        this.обычныйПусто = false;
        this.sinceSearch = 10;
        this.orderedBy = owner == null ? null : owner.getUuid();
        return this.replan();
    }

    /**
     * Надёжный «иди туда»: проверяет цель и состояние перед тем, как считать путь.
     * Возвращает false вместо вылета, если идти сейчас нельзя.
     */
    public boolean WalkTo(BlockPos где) {
        return this.WalkTo(где, null);
    }

    public boolean WalkTo(BlockPos где, PlayerEntity кто) {
        try {
            World мир = this.getWorld();
            if (где == null || мир == null || мир.isClient || !this.isAlive() || this.безСознания()) {
                return false;
            }
            // Цель в незагруженном чанке — частый источник NPE в поиске пути.
            if (!мир.isChunkLoaded(где.getX() >> 4, где.getZ() >> 4)) {
                return false;
            }
            return this.sendTo(где, кто);
        }
        catch (RuntimeException fault) {
            if (this.age - this.сбойТик > 200) {
                this.сбойТик = this.age;
                McFriend.LOGGER.error("Ходок: WalkTo в {} не удался — сбросил дорогу", где, (Throwable)fault);
            }
            this.stop();
            return false;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public boolean выбратьсяНаверх() {
        BlockPos тут = this.getBlockPos();
        World level = this.getWorld();
        BlockPos верх = new BlockPos(тут.getX(), level.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, тут.getX(), тут.getZ()), тут.getZ());
        this.наверхЗаказ = true;
        try {
            if (!WalkerEntity.подЗемлёй(level, тут) && !WalkerEntity.выбрался(level, тут)) {
                int край = Integer.MAX_VALUE;
                for (Direction d : Direction.Type.HORIZONTAL) {
                    BlockPos к = тут.offset(d);
                    край = Math.min(край, level.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, к.getX(), к.getZ()));
                }
                boolean bl = this.sendToExact(new BlockPos(тут.getX(), край, тут.getZ()));
                return bl;
            }
            boolean bl = this.sendTo(верх);
            return bl;
        }
        finally {
            this.наверхЗаказ = false;
        }
    }

    public boolean выбратьсяНаверх(BlockPos край) {
        this.наверхЗаказ = true;
        this.кЦелиЗаказ = true;
        try {
            boolean bl = this.sendTo(край);
            return bl;
        }
        finally {
            this.наверхЗаказ = false;
            this.кЦелиЗаказ = false;
        }
    }

    public boolean перецелиться(BlockPos destination, boolean точно) {
        if (this.getWorld().isClient || this.goal == null || this.выбираюсь > 0 || this.fleeing || this.наверхПоход) {
            return false;
        }
        BlockPos куда = точно ? destination : Terrain.footing((BlockView)this.getWorld(), destination, this.body().height());
        куда = this.cooler(куда);
        BlockPos тут = this.getBlockPos();
        long dx = тут.getX() - куда.getX();
        long dz = тут.getZ() - куда.getZ();
        if (this.выходНаверх != null && dx * dx + dz * dz > 40000L && this.подЗемлёй(тут)) {
            this.goal = куда;
            return true;
        }
        if (this.thinking != null && (this.route.isEmpty() || this.step >= this.route.size())) {
            this.goal = куда;
            this.closest = Double.MAX_VALUE;
            this.fruitless = 0;
            this.ближеТик = this.getWorld().getTime();
            return true;
        }
        if (this.route.isEmpty() || this.step >= this.route.size()) {
            return false;
        }
        if (!this.route.reached() && !this.route.exhausted()) {
            this.goal = куда;
            this.closest = Double.MAX_VALUE;
            this.fruitless = 0;
            this.ближеТик = this.getWorld().getTime();
            return true;
        }
        this.goal = куда;
        this.выходНаверх = null;
        this.выходаНет = false;
        this.closest = Double.MAX_VALUE;
        this.fruitless = 0;
        this.ближеТик = this.getWorld().getTime();
        this.next = Route.NONE;
        int по = this.step + 1;
        this.route = new Route(List.copyOf(this.route.moves().subList(0, Math.min(по, this.route.size()))), false, this.route.visited(), false, this.route.clipped());
        McFriend.LOGGER.info(this.ярлык() + "Ходок: перецелился на ходу — {}, доделываю ход {} из {}, новую дорогу считаю от {}", new Object[]{куда.toShortString(), this.step + 1, this.route.size(), this.route.target(this.route.size() - 1).toShortString()});
        this.begin(this.runsNow(), "перецелился", false, true);
        return true;
    }

    public boolean sendToExact(BlockPos destination) {
        this.точно = true;
        try {
            boolean bl = this.sendTo(destination, null);
            return bl;
        }
        finally {
            this.точно = false;
        }
    }

    public void ходом(float вперёд, float вбок, double скорость) {
        MoveControl moveControl = this.moveControl;
        if (moveControl instanceof Steering) {
            Steering руль = (Steering)moveControl;
            руль.ходом(вперёд, вбок, скорость);
        }
    }

    public void stop() {
        this.goal = null;
        this.выходНаверх = null;
        this.наверхПоход = false;
        this.наверхКЦели = false;
        this.leaping = false;
        this.stopDigging();
        if (this.thinking != null) {
            this.thinking.drop();
            this.thinking = null;
        }
        this.rejoinAt = -1;
        this.сменуДорогиСбросить();
        this.next = Route.NONE;
        this.ждуЗапасС = -1;
        this.route = Route.NONE;
        this.step = 0;
        this.getNavigation().stop();
        this.running = false;
        this.applyDefaultSpeed();
    }

    public Route getRoute() {
        return this.route;
    }

    public boolean ищетДорогу() {
        return this.thinking != null;
    }

    public BlockPos цельХода() {
        return this.goal;
    }

    public boolean вПрыжке() {
        return this.leaping;
    }

    public int тиковВВоздухе() {
        return this.airTicks;
    }

    public int ходМаршрута() {
        return this.step;
    }

    public boolean бегом() {
        return this.running;
    }

    public boolean ногиВедутТело() {
        return this.ногиВелиТик >= this.age - 1;
    }

    protected void дорогиНет(BlockPos куда) {
    }

    public Счёт счёт() {
        return this.счёт;
    }

    public boolean копаетСейчас() {
        return !this.breaking.isEmpty() || this.age - this.копалДеломВ <= 1;
    }

    public void копаетДелом() {
        this.копалДеломВ = this.age;
    }

    public boolean кладётСейчас() {
        return this.laying;
    }

    public int getStep() {
        return this.step;
    }

    public static Moves.Body defaultBody() {
        return WalkerEntity.defaultBody(false);
    }

    public static Moves.Body defaultBody(boolean run) {
        double attribute = run ? 0.3606 : 0.3163;
        EntityDimensions size = ModEntities.WALKER.getDimensions();
        Moves.Body тело = new Moves.Body(WalkerEntity.ticksPerBlock(attribute), 0.6, size.height(), false, size.width(), run ? 1.1385 : 0.818).honestly();
        return run ? тело.hopping() : тело;
    }

    public Moves.Body body(boolean run) {
        return this.body(run ? 0.3606 : 0.3163, run);
    }

    private Moves.Body body(double attribute, boolean run) {
        Moves.Body тело = new Moves.Body(WalkerEntity.ticksPerBlock(attribute), this.getAttributeValue(EntityAttributes.GENERIC_STEP_HEIGHT), this.getHeight(), true, this.getWidth(), run ? 1.1385 : 0.818).honestly().digging(this.digs()).laying(this.bricks());
        return run ? тело.hopping() : тело;
    }

    private Moves.Laying bricks() {
        if (!this.стелитьВообще()) {
            return Moves.Laying.NO;
        }
        ItemStack found = this.brick();
        if (found.isEmpty()) {
            return Moves.Laying.NO;
        }
        return new Moves.Laying(true, found, ((BlockItem)found.getItem()).getBlock().getDefaultState(), this.кирпичей(found));
    }

    protected boolean стелитьВообще() {
        return Settings.get().lay;
    }

    protected boolean кирпич(ItemStack stack) {
        return Moves.canLayWith(stack);
    }

    protected int кирпичей(ItemStack found) {
        return this.howMany(found.getItem());
    }

    protected void положил(BlockPos cell) {
    }

    public void инструментДля(BlockState state) {
        this.takeBestFor(state);
    }

    public void подобрать(BlockPos cell) {
        this.pickUp(cell);
    }

    private ItemStack brick() {
        if (this.кирпич(this.getMainHandStack())) {
            return this.getMainHandStack();
        }
        SimpleInventory object = this.bag;
        if (object instanceof МешокБори) {
            BoryaEntity боря;
            МешокБори мешок = (МешокБори)object;
            WalkerEntity walkerEntity = this;
            if (!(walkerEntity instanceof BoryaEntity) || !(боря = (BoryaEntity)walkerEntity).ordered()) {
                мешок.дополнитьБлоки();
                for (int slot : МешокБори.БЛОКИ) {
                    if (!this.кирпич(this.bag.getStack(slot))) continue;
                    return this.bag.getStack(slot);
                }
                return ItemStack.EMPTY;
            }
        }
        for (int slot = 0; slot < this.bag.size(); ++slot) {
            ItemStack stack = this.bag.getStack(slot);
            if (!this.кирпич(stack)) continue;
            return stack;
        }
        return ItemStack.EMPTY;
    }

    private Moves.Digging digs() {
        double efficiency = Breaking.mining((LivingEntity)this);
        ItemStack hand = this.getMainHandStack();
        return new Moves.Digging(true, hand, efficiency, Breaking.haste((LivingEntity)this), Tools.of(hand, (Inventory)this.bag, efficiency, s -> !this.неПоСилам((ItemStack)s)));
    }

    private boolean неПоСилам(ItemStack s) {
        WalkerEntity walkerEntity = this;
        if (!(walkerEntity instanceof BoryaEntity)) {
            return false;
        }
        BoryaEntity боря = (BoryaEntity)walkerEntity;
        return МешокБори.лопатаНеПоСилам(s) || КиркаХозяйки.спрятана(s) || s.isIn(ItemTags.PICKAXES) && (!МешокБори.поСилам(s) || !КиркаХозяйки.она(s) && Кирка.хозяйкинаВДеле(боря));
    }

    private void takeBestFor(BlockState state) {
        double efficiency = Breaking.mining((LivingEntity)this);
        ItemStack held = this.getMainHandStack();
        boolean heldBanned = this.неПоСилам(held);
        double cheapest = Breaking.perHardness(state, heldBanned ? ItemStack.EMPTY : held, efficiency, 1.0, true);
        boolean добыча = Breaking.сДобычей(state, heldBanned ? ItemStack.EMPTY : held);
        int take = -1;
        for (int slot = 0; slot < this.bag.size(); ++slot) {
            ItemStack stack = this.bag.getStack(slot);
            if (stack.isEmpty() || this.неПоСилам(stack)) continue;
            double price = Breaking.perHardness(state, stack, efficiency, 1.0, true);
            boolean сДобычей = Breaking.сДобычей(state, stack);
            if (!Breaking.лучшеДляДобычи(сДобычей, price, добыча, cheapest)) continue;
            cheapest = price;
            take = slot;
            добыча = сДобычей;
        }
        if (take < 0) {
            if (heldBanned) {
                this.setStackInHand(Hand.MAIN_HAND, this.bag.addStack(held));
            }
            return;
        }
        ItemStack tool = this.bag.getStack(take);
        this.bag.setStack(take, held);
        this.setStackInHand(Hand.MAIN_HAND, tool);
        this.setEquipmentDropChance(EquipmentSlot.MAINHAND, 2.0f);
        McFriend.LOGGER.info(this.ярлык() + "Ходок: беру {} под {}", tool.getName().getString(), state.getBlock().getName().getString());
    }

    protected void dropEquipment(ServerWorld world, DamageSource source, boolean causedByPlayer) {
        super.dropEquipment(world, source, causedByPlayer);
        for (int slot = 0; slot < this.bag.size(); ++slot) {
            ItemStack stack = this.bag.getStack(slot);
            if (stack.isEmpty()) continue;
            this.dropStack(stack);
        }
        this.bag.clear();
    }

    private void pickUp(BlockPos cell) {
        Drops.gather((LivingEntity)this, new Box(cell).expand(0.5), this::stow, лежит -> !(лежит.getOwner() instanceof PlayerEntity));
    }

    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack now;
        if (this.getWorld().isClient) {
            return ActionResult.SUCCESS;
        }
        if (player.isSneaking()) {
            this.openBag(player);
            return ActionResult.SUCCESS;
        }
        ItemStack offered = player.getStackInHand(hand);
        ItemStack held = this.getMainHandStack();
        if (offered.isEmpty() && held.isEmpty()) {
            return ActionResult.PASS;
        }
        this.setStackInHand(Hand.MAIN_HAND, offered.isEmpty() ? ItemStack.EMPTY : offered.split(1));
        this.setEquipmentDropChance(EquipmentSlot.MAINHAND, 2.0f);
        if (!held.isEmpty()) {
            player.getInventory().offerOrDrop(held);
        }
        player.sendMessage((Text)Text.literal((String)("[Ходок взял: " + ((now = this.getMainHandStack()).isEmpty() ? "ничего" : now.getName().getString()) + "]")), true);
        if (!now.isEmpty()) {
            this.given(player, now);
        }
        if (this.goal != null) {
            this.replan();
        }
        return ActionResult.SUCCESS;
    }

    protected void given(PlayerEntity who, ItemStack what) {
    }

    public Moves.Body body() {
        return this.body(this.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED), this.isSprinting());
    }

    public static boolean runsFrom(double straight) {
        return straight > 10.0;
    }

    protected boolean runsNow() {
        return WalkerEntity.runsFrom(this.away());
    }

    protected boolean tryHarder(String why) {
        return false;
    }

    protected boolean послеПоследней() {
        return false;
    }

    protected boolean давноНеБлиже() {
        return this.getWorld().getTime() - this.ближеТик > 3600L;
    }

    protected boolean обычныйПусто() {
        return this.обычныйПусто;
    }

    protected boolean обычныйИсчерпан() {
        return this.обычныйИсчерпан;
    }

    protected long ближеТик() {
        return this.ближеТик;
    }

    protected boolean mayRunInstead() {
        return true;
    }

    protected final void наШаг(String why) {
        if (!this.running || this.goal == null || this.fleeing || this.leaping || this.laying || !this.breaking.isEmpty() || !this.isOnGround() || this.rejoinAt >= 0) {
            return;
        }
        McFriend.LOGGER.info(this.ярлык() + "Ходок: НА ШАГ — {}", why);
        this.begin(false, why, false);
    }

    protected boolean mustReach() {
        return false;
    }

    public static boolean walkFits(Route route, double straight, Moves.Body walking) {
        return route != null && route.reached() && route.cost() <= straight * walking.walkCost() * 2.0;
    }

    /**
     * Пересчитать путь к текущей цели. Нужно, когда Борю сдвинуло не по
     * маршруту — например, подбросило «порывом ветра» после удара булавой.
     */
    public void пересчитатьПуть() {
        this.replan();
    }

    private boolean replan() {
        if (this.goal == null) {
            return false;
        }
        if (this.runsNow()) {
            this.begin(true, "далеко", false);
        } else {
            this.begin(false, "близко", true);
        }
        return true;
    }

    private void begin(boolean run, String why, boolean trial) {
        this.begin(run, why, trial, false);
    }

    private void begin(boolean run, String why, boolean trial, boolean keep) {
        // Маршрут мог быть сброшен (stop/застрял) — тогда брать последний ход не откуда.
        BlockPos from = keep && this.route != null && !this.route.isEmpty() ? this.route.target(this.route.size() - 1) : this.standingCell();
        this.begin(run, why, trial, keep, from);
    }

    private BlockPos клеткаОпоры() {
        Box коробка = this.getBoundingBox();
        double рост = this.body().height();
        int y = MathHelper.floor((double)(this.getY() + 0.01));
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;
        for (int x = MathHelper.floor((double)(коробка.minX + 0.001)); x <= MathHelper.floor((double)(коробка.maxX - 0.001)); ++x) {
            for (int z = MathHelper.floor((double)(коробка.minZ + 0.001)); z <= MathHelper.floor((double)(коробка.maxZ - 0.001)); ++z) {
                for (int dy = 0; dy >= -1; --dy) {
                    double dz;
                    double dx;
                    BlockPos клетка = new BlockPos(x, y + dy, z);
                    if (!Terrain.standable((BlockView)this.getWorld(), клетка, рост) || Math.abs(Terrain.footHeight((BlockView)this.getWorld(), клетка) - this.getY()) > 0.05 || !((dx = (double)x + 0.5 - this.getX()) * dx + (dz = (double)z + 0.5 - this.getZ()) * dz < ближе)) continue;
                    ближе = dx * dx + dz * dz;
                    лучшая = клетка;
                }
            }
        }
        return лучшая;
    }

    private BlockPos standingCell() {
        if (this.стартОтНог) {
            this.стартОтНог = false;
            return this.getBlockPos();
        }
        return this.гдеСтоит();
    }

    public BlockPos гдеСтоит() {
        BlockPos опора;
        BlockPos feet = this.getBlockPos();
        double height = this.body().height();
        if (!Terrain.standable((BlockView)this.getWorld(), feet, height) && Terrain.standable((BlockView)this.getWorld(), feet.up(), height)) {
            return feet.up();
        }
        if (this.isOnGround() && !this.isTouchingWater() && !Terrain.standable((BlockView)this.getWorld(), feet, height) && (опора = this.клеткаОпоры()) != null) {
            return опора;
        }
        return feet;
    }

    private void begin(boolean run, String why, boolean trial, boolean keep, BlockPos from) {
        BlockPos target = this.standIn(this.goal);
        if (!keep && target != this.goal && from.equals(target)) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: в клетке цели {} не встать, стою у края в {} — дошёл", this.goal.toShortString(), target.toShortString());
            this.stop();
            return;
        }
        if (!this.сначалаНаружу(from)) {
            return;
        }
        this.begin(run, why, trial, keep, from, this.выходНаверх != null ? this.выходНаверх : target);
    }

    private boolean сначалаНаружу(BlockPos from) {
        long dz;
        ServerWorld server;
        block12: {
            block11: {
                World world = this.getWorld();
                if (!(world instanceof ServerWorld)) break block11;
                server = (ServerWorld)world;
                if (this.goal != null) break block12;
            }
            return true;
        }
        if (this.выходНаверх != null && !this.подЗемлёй(from)) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: уже наверху ({}) — к цели {}", from.toShortString(), this.goal.toShortString());
            this.выходНаверх = null;
            this.closest = Double.MAX_VALUE;
            this.fruitless = 0;
        }
        if (this.выходНаверх != null || this.выходаНет) {
            return true;
        }
        if (this.наверхКЦели) {
            return true;
        }
        long dx = from.getX() - this.goal.getX();
        if (dx * dx + (dz = (long)(from.getZ() - this.goal.getZ())) * dz <= 40000L && !this.наверхПоход || !this.подЗемлёй(from)) {
            return true;
        }
        BlockPos кудаШёл = this.goal;
        if (this.наверхБезКирки(from)) {
            if (ПОСЛЕ_ПЕРЕНОСА_ИДЁТ && this.goal == null) {
                this.goal = кудаШёл;
            }
            this.наверхПотом = true;
            return false;
        }
        if (this.выходИщу) {
            return false;
        }
        Surface.Exit близкий = Surface.near(server, from);
        if (близкий != null) {
            this.наВыход(близкий, from);
            return true;
        }
        this.выходИщу = true;
        BlockPos цель = this.goal;
        McFriend.LOGGER.info(this.ярлык() + "Ходок: под землёй, цель далеко — ищу выход наверх по карте мира");
        Surface.farLater(server, from).thenAcceptAsync(дальний -> {
            this.выходИщу = false;
            if (this.goal == null || !this.goal.equals(цель)) {
                return;
            }
            if (дальний == null) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: выхода наверх нет и по карте — иду к цели как есть");
                this.выходаНет = true;
            } else {
                this.наВыход((Surface.Exit)дальний, this.getBlockPos());
            }
            this.replan();
        }, (Executor)server.getServer());
        return false;
    }

    protected boolean наверхБезКирки(BlockPos from) {
        return false;
    }

    protected boolean выбираетсяНаружу() {
        return this.выходНаверх != null || this.наверхПоход;
    }

    private void наВыход(Surface.Exit выход, BlockPos from) {
        this.выходНаверх = выход.feet();
        this.closest = Double.MAX_VALUE;
        this.fruitless = 0;
        McFriend.LOGGER.info(this.ярлык() + "Ходок: под землёй ({}), цель {} далеко — сперва наружу: {}, {}", new Object[]{from.toShortString(), this.goal.toShortString(), выход.how(), выход.feet().toShortString()});
    }

    private boolean подЗемлёй(BlockPos feet) {
        return WalkerEntity.подЗемлёй(this.getWorld(), feet);
    }

    public static boolean выбрался(World level, BlockPos feet) {
        return !WalkerEntity.подЗемлёй(level, feet) && !WalkerEntity.вКолодце(level, feet);
    }

    static boolean вКолодце(World level, BlockPos feet) {
        if (level.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ()) > feet.getY() + 2) {
            return false;
        }
        for (Direction d : Direction.Type.HORIZONTAL) {
            boolean выше;
            BlockPos к = feet.offset(d);
            boolean bl = выше = WalkerEntity.пусто(level, к.up()) && WalkerEntity.пусто(level, к.up(2));
            if ((!WalkerEntity.пусто(level, к) || !WalkerEntity.пусто(level, к.up()) || WalkerEntity.подЗемлёй(level, к)) && (!выше || WalkerEntity.подЗемлёй(level, к.up()))) continue;
            return false;
        }
        return true;
    }

    private static boolean пусто(World level, BlockPos клетка) {
        BlockState блок = level.getBlockState(клетка);
        return блок.isIn(BlockTags.LEAVES) || !блок.blocksMovement() && блок.getFluidState().isEmpty();
    }

    public static boolean подЗемлёй(World level, BlockPos feet) {
        int верх = level.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
        for (int y = feet.getY() + 2; y < верх; ++y) {
            ServerWorld мир;
            BlockState над = level.getBlockState(new BlockPos(feet.getX(), y, feet.getZ()));
            if (!Terrain.natural(над) || над.isIn(BlockTags.LEAVES)) continue;
            return !(level instanceof ServerWorld) || y < Where.рельеф(мир = (ServerWorld)level, feet.getX(), feet.getZ(), Heightmap.Type.OCEAN_FLOOR_WG);
        }
        return false;
    }

    private BlockPos standIn(BlockPos goal) {
        boolean flooded;
        if (goal == null || !this.getWorld().canSetBlock(goal)) {
            return goal;
        }
        Moves.Body body = this.body();
        if (Terrain.standable((BlockView)this.getWorld(), goal, body.height())) {
            return goal;
        }
        boolean bl = flooded = !this.getWorld().getFluidState(goal).isEmpty() || !this.getWorld().getFluidState(goal.up()).isEmpty();
        if (!flooded && !this.walledOff(goal, body)) {
            return goal;
        }
        BlockPos best = null;
        double bestGap = Double.MAX_VALUE;
        for (BlockPos cell : BlockPos.iterate((BlockPos)goal.add(-2, -3, -2), (BlockPos)goal.add(2, 2, 2))) {
            double gap;
            if (!Terrain.standable((BlockView)this.getWorld(), cell, body.height()) || body.fearsWater() && Terrain.wet((BlockView)this.getWorld(), cell) || !((gap = cell.getSquaredDistance((Vec3i)goal)) < bestGap) && (gap != bestGap || cell.getY() >= best.getY())) continue;
            best = cell.toImmutable();
            bestGap = gap;
        }
        if (best == null) {
            return goal;
        }
        if (!best.equals(this.standInSaid)) {
            this.standInSaid = best;
            McFriend.LOGGER.info(this.ярлык() + "Ходок: в клетке цели {} не встать — иду к ближайшей рядом, {}", goal.toShortString(), best.toShortString());
        }
        return best;
    }

    private boolean walledOff(BlockPos goal, Moves.Body body) {
        Moves.Digging digs = body.digging();
        for (BlockPos cell : new BlockPos[]{goal, goal.up()}) {
            BlockState state = this.getWorld().getBlockState(cell);
            if (state.getCollisionShape((BlockView)this.getWorld(), cell).isEmpty() || digs.allowed() && Breaking.breakable((BlockView)this.getWorld(), cell, state) && digs.lets(cell, state)) continue;
            return true;
        }
        return false;
    }

    private void begin(boolean run, String why, boolean trial, boolean keep, BlockPos from, BlockPos where) {
        double cap;
        boolean aiming;
        if (this.running != run) {
            this.running = run;
            this.applyDefaultSpeed();
        }
        if (this.thinking != null) {
            this.thinking.drop();
        }
        boolean короткий = !trial && !keep && this.mode == Mode.FULL && where != null && this.короткийПервый(from, where);
        boolean bl = aiming = (this.mode == Mode.DIRECTION || короткий) && !trial;
        cap = aiming ? (keep ? 2000.0 : 300.0) : 0.0;
        if (короткий) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: цель далеко ({} бл), не у дома — первый кусок коротко, остальное на бегу", String.format("%.0f", Math.sqrt(from.getSquaredDistance((Vec3i)where))));
        }
        long snapped = System.nanoTime();
        HashSet<BlockPos> gone = new HashSet<BlockPos>();
        HashSet<BlockPos> put = new HashSet<BlockPos>();
        HashSet<BlockPos> dry = new HashSet<BlockPos>();
        if (keep) {
            this.unfinished(gone, put, dry);
        }
        this.thinking = Thinker.start(this.getWorld(), from, where, this.body(), cap, aiming, this.stickyCells(), this.banned(), gone, put, dry);
        this.ответНеРаньше = this.age + this.задержкаПоиска;
        TickMeter.searched((double)(System.nanoTime() - snapped) / 1000000.0);
        this.thinkingRun = run;
        this.thinkingWhy = короткий ? why + ", первый кусок коротко" : why;
        this.thinkingTrial = trial;
        this.thinkingKeep = keep;
        this.thinkingFrom = from;
        this.thinkingGoal = this.goal;
        if (keep) {
            return;
        }
        this.route = Route.NONE;
        this.next = Route.NONE;
        this.ждуЗапасС = -1;
        this.step = 0;
        this.stuck = 0;
        this.sinceSearch = 0;
        this.сменуДорогиСбросить();
        this.traced = 0;
    }

    private void ponder() {
        if (this.thinking == null || !this.thinking.ready() || this.age < this.ответНеРаньше) {
            return;
        }
        this.take();
    }

    public void задержкаПоиска(int тиков) {
        this.задержкаПоиска = Math.max(0, тиков);
    }

    private boolean rejoin() {
        if (this.thinking != null || this.route.isEmpty()) {
            return false;
        }
        BlockPos here = this.getBlockPos();
        int best = -1;
        double closest = Double.MAX_VALUE;
        for (int i = this.step; i < this.route.size(); ++i) {
            double away = Math.sqrt(this.route.target(i).getSquaredDistance((Vec3i)here));
            if (!(away < closest)) continue;
            closest = away;
            best = i;
        }
        if (best < 0 || closest > 8.0) {
            return false;
        }
        Set<Router.Leap> ban = this.banned();
        if (!ban.isEmpty()) {
            for (int i = best + 1; i < this.route.size(); ++i) {
                if (!ban.contains(new Router.Leap(this.route.move(i).from(), this.route.move(i).to()))) continue;
                return false;
            }
        }
        if (closest < 0.5) {
            int resume = best + 1;
            if (resume < this.route.size() && this.missed != null && this.route.move(resume).from().equals(this.missed.from()) && this.route.move(resume).to().equals(this.missed.to())) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: этот ход уже не вышел — не повторяю, считаю заново");
                return false;
            }
            this.step = resume;
            this.stuck = 0;
            McFriend.LOGGER.info(this.ярлык() + "Ходок: сорвался, но стою на своём маршруте — иду с хода {}", this.step);
            if (this.step >= this.route.size()) {
                this.arrived();
            }
            return true;
        }
        McFriend.LOGGER.info(this.ярлык() + "Ходок: сорвался — возвращаюсь на маршрут, до хода {} из {} ({} бл)", new Object[]{best, this.route.size(), String.format("%.1f", closest)});
        this.rejoinAt = best;
        this.begin(this.running, "возврат на маршрут", false, true, here, this.route.target(best));
        return true;
    }

    private void blame(Move move, String why) {
        int times;
        if (move == null) {
            return;
        }
        Router.Leap leap = new Router.Leap(move.from(), move.to());
        long now = this.getWorld().getTime();
        Tally was = this.failures.get(leap);
        int n = times = was == null ? 1 : was.times() + 1;
        if (times < 3) {
            this.failures.put(leap, new Tally(times, 0L));
            return;
        }
        this.failures.put(leap, new Tally(times, now + 1200L));
        McFriend.LOGGER.info(this.ярлык() + "Ходок: ХОД ЗАПРЕЩЁН на минуту — {} {} -> {} ({}, попыток {})", new Object[]{move.kind(), move.from().toShortString(), move.to().toShortString(), why, times});
    }

    private Set<Router.Leap> banned() {
        if (this.failures.isEmpty()) {
            return Set.of();
        }
        long now = this.getWorld().getTime();
        HashSet<Router.Leap> live = new HashSet<Router.Leap>();
        this.failures.entrySet().removeIf(seen -> {
            Tally tally = (Tally)seen.getValue();
            if (tally.until() > 0L && tally.until() <= now) {
                return true;
            }
            if (tally.until() > now) {
                live.add((Router.Leap)seen.getKey());
            }
            return false;
        });
        return live;
    }

    private Set<BlockPos> stickyCells() {
        if (this.route.isEmpty() || this.step >= this.route.size()) {
            return Set.of();
        }
        HashSet<BlockPos> cells = new HashSet<BlockPos>();
        for (int i = this.step; i < this.route.size(); ++i) {
            cells.add(this.route.target(i));
        }
        return cells;
    }

    private int сКлеткиПодНогами(Route дорога) {
        Move ход;
        BlockPos ноги = this.getBlockPos();
        if (ноги.equals(this.thinkingFrom)) {
            return 0;
        }
        int отсюда = 0;
        for (int i = 0; i < Math.min(дорога.size(), 8) && ((ход = дорога.move(i)).kind() == Move.Kind.WALK || ход.kind() == Move.Kind.DIAGONAL) && ход.breaks().isEmpty(); ++i) {
            BlockPos клетка = дорога.target(i);
            if (клетка.getY() != ноги.getY() || Math.abs(клетка.getX() - ноги.getX()) + Math.abs(клетка.getZ() - ноги.getZ()) > 1) continue;
            отсюда = i;
        }
        if (отсюда > 0) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: сдвинуло, пока думал — иду с хода {} из {}, а не с начала", отсюда, дорога.size());
        }
        return отсюда;
    }

    private static Route безПодСебя(Route found) {
        for (int i = 0; i < found.size(); ++i) {
            Move ход = found.move(i);
            if (ход.kind() != Move.Kind.DIG || !ход.to().equals(ход.from().down())) continue;
            return new Route(List.copyOf(found.moves().subList(0, i)), false, found.visited(), true, found.clipped());
        }
        return found;
    }

    private static Route безСтройки(Route found) {
        for (int i = 0; i < found.size(); ++i) {
            if (Moves.placed(found.move(i)) == null) continue;
            return new Route(List.copyOf(found.moves().subList(0, i)), false, found.visited(), true, found.clipped());
        }
        return found;
    }

    private void take() {
        Route found = this.thinking.answer();
        double spent = this.thinking.spent();
        int chunks = this.thinking.chunks();
        boolean edged = this.thinking.edged();
        boolean trial = this.thinkingTrial;
        boolean keep = this.thinkingKeep;
        this.thinking = null;
        this.searchMillis = (float)spent;
        this.searchCells = found.visited();
        ++this.searchesTotal;
        this.searchMillisTotal += spent;
        McFriend.LOGGER.info(this.ярлык() + "Ходок: {} {} ({}) — кусок {}, {} ходов, до цели {} бл, {} | клеток {}, {} мс В СТОРОНЕ, кусков мира {}{}", new Object[]{this.mode == Mode.DIRECTION ? "[направление]" : "[полный]", this.thinkingRun ? "БЕГОМ" : "ШАГОМ", this.thinkingWhy, found.isEmpty() ? "нет" : "до " + found.target(found.size() - 1).toShortString(), found.size(), String.format("%.0f", this.away()), found.why(), found.visited(), String.format("%.0f", spent), chunks, (keep ? " (в запас)" : "") + (edged ? " · упёрся в край мира" : "")});
        if (this.rejoinAt >= 0) {
            int back = this.rejoinAt;
            this.rejoinAt = -1;
            if (found.isEmpty()) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: вернуться на маршрут не вышло — считаю заново");
                this.carryOn("возврат на маршрут не нашёлся");
                return;
            }
            this.route = found.splice(this.route, back + 1);
            this.step = 0;
            this.stuck = 0;
            this.traced = 0;
            McFriend.LOGGER.info(this.ярлык() + "Ходок: вернулся на маршрут — {} ходов дорожки, всего {}", found.size(), this.route.size());
            return;
        }
        if (!keep && !this.mustReach()) {
            this.обычныйПусто = found.isEmpty();
            boolean bl = this.обычныйИсчерпан = !found.reached() && found.exhausted();
        }
        if (!found.isEmpty() && !found.reached() && this.mustReach()) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: кусок в {} ходов до цели не доводит — в последней попытке такой не беру", found.size());
            found = Route.NONE;
        }
        if (!found.reached() && found.exhausted() && this.body().laying().careful()) {
            found = WalkerEntity.безСтройки(found);
        }
        if (!found.reached() && found.exhausted()) {
            found = WalkerEntity.безПодСебя(found);
        }
        if (found.reached() && this.goal != null && this.thinkingGoal != null && !this.thinkingGoal.equals(this.goal) && this.выходНаверх == null) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: досчитал к прежней цели {}, а цель уже {} — дойду и пойду дальше", this.thinkingGoal.toShortString(), this.goal.toShortString());
            found = new Route(found.moves(), false, found.visited(), found.exhausted(), found.clipped());
        }
        if (this.ждуСвою) {
            this.ждуСвою = false;
            if (!found.isEmpty() && this.goal != null) {
                this.своя = found.moves();
                this.свояДошла = found.reached();
                McFriend.LOGGER.info(this.ярлык() + "Ходок: дорога к цели досчитана, пока отбегал ({} ходов), — возвращаюсь на неё", found.size());
                if (this.вернуться()) {
                    return;
                }
                this.begin(true, "от злого", false, true);
                return;
            }
        }
        if (keep) {
            if (this.объездИдёт) {
                this.объездИдёт = false;
                if (this.объездДоСвоей && found.reached() && !found.isEmpty()) {
                    ArrayList<Move> вместе = new ArrayList<Move>(found.moves());
                    вместе.addAll(this.объездХвост);
                    found = new Route(List.copyOf(вместе), this.объездДошёлБы, found.visited(), false, found.clipped());
                } else if (this.объездДоСвоей && found.reached()) {
                    found = new Route(this.объездХвост, this.объездДошёлБы, found.visited(), false, found.clipped());
                } else if (this.объездДоСвоей) {
                    found = new Route(found.moves(), false, found.visited(), found.exhausted(), found.clipped());
                }
                this.объездХвост = List.of();
            }
            this.next = found;
            return;
        }
        this.route = found;
        this.step = this.сКлеткиПодНогами(found);
        this.stuck = 0;
        this.traced = 0;
        if (trial && this.mayRunInstead() && !WalkerEntity.walkFits(this.route, this.away(), this.body())) {
            this.begin(true, "пешком не годится", false);
            return;
        }
        if (this.route.isEmpty()) {
            if (this.tryHarder("дороги нет")) {
                this.begin(this.thinkingRun, "вторая попытка", false);
                return;
            }
            if (this.послеПоследней()) {
                this.replan();
                return;
            }
            McFriend.LOGGER.info(this.ярлык() + "Ходок: продолжения нет, стою");
            this.tell("Отсюда туда дороги нет");
            this.дорогиНет(this.goal);
            this.stop();
            return;
        }
        this.tell(this.mode == Mode.DIRECTION ? "Иду в сторону " + this.goal.toShortString() : "Иду в " + this.goal.toShortString());
    }

    private void tell(String text) {
        World world;
        if (this.orderedBy == null || !((world = this.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld server = (ServerWorld)world;
        PlayerEntity player = server.getPlayerByUuid(this.orderedBy);
        if (player != null) {
            player.sendMessage((Text)Text.literal((String)("[ходок] " + text)), true);
        }
    }

    protected boolean короткийПервый(BlockPos from, BlockPos where) {
        return false;
    }

    public int searchesTotal() {
        return this.searchesTotal;
    }

    public double searchMillisTotal() {
        return this.searchMillisTotal;
    }

    public Route plan() {
        return this.route;
    }

    public int planStep() {
        return this.step;
    }

    public boolean pondering() {
        return this.thinking != null;
    }

    private double away() {
        BlockPos куда = this.выходНаверх != null ? this.выходНаверх : this.goal;
        return куда == null ? 0.0 : Math.sqrt(this.getBlockPos().getSquaredDistance((Vec3i)куда));
    }

    private String ктоРядом() {
        List<MobEntity> мобы = this.getWorld().getEntitiesByClass(MobEntity.class, this.getBoundingBox().expand(3.0), м -> м != this && м.isAlive());
        if (мобы.isEmpty()) {
            return "никого";
        }
        StringBuilder с = new StringBuilder();
        for (MobEntity м2 : мобы) {
            LivingEntity на = м2.getTarget();
            с.append(с.length() == 0 ? "" : "; ").append(м2.getType().getName().getString()).append(String.format(Locale.ROOT, " %.1f %.1f %.1f (%.1f бл)", м2.getX(), м2.getY(), м2.getZ(), Float.valueOf(м2.distanceTo((Entity)this)))).append((String)(на == null ? ", ни на кого" : ", идёт на " + на.getName().getString()));
        }
        return с.toString();
    }

    private void carryOn(String why) {
        int patience;
        this.счёт.пересчётов.merge(why, 1, Integer::sum);
        McFriend.LOGGER.info(this.ярлык() + "Ходок: БРОСАЮ МАРШРУТ — {} | пройдено {} из {}, до цели {} бл", new Object[]{why, this.step, this.route.size(), String.format("%.0f", this.away())});
        McFriend.LOGGER.info(this.ярлык() + "Ходок: рядом — {}", this.ктоРядом());
        double now = this.away();
        if (this.next.isEmpty() && this.thinking != null) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: кусок кончился, продолжение ЕЩЁ СЧИТАЕТСЯ — стою");
        }
        int n = patience = this.mode == Mode.DIRECTION ? 12 : 3;
        if (now < this.closest - 0.5) {
            this.closest = now;
            this.fruitless = 0;
            this.ближеТик = this.getWorld().getTime();
        } else if (++this.fruitless > patience) {
            if (this.tryHarder("ближе не подобраться")) {
                this.fruitless = 0;
                this.begin(false, "вторая попытка", false);
                return;
            }
            if (this.послеПоследней()) {
                this.fruitless = 0;
                this.replan();
                return;
            }
            McFriend.LOGGER.info(this.ярлык() + "Ходок: ближе {} блоков не подобраться, стою", String.format("%.0f", now));
            this.stop();
            return;
        }
        this.запасИлиПоиск(true);
    }

    private boolean ещёСкользит() {
        return !this.isOnGround() || this.getVelocity().horizontalLength() > 0.05;
    }

    private void запасИлиПоиск(boolean можноЖдать) {
        if (this.next.isEmpty() && this.thinking != null && (this.thinkingKeep || this.ждуСвою) && СПОСОБ_ЗЛЫЕ >= 3 && this.сменаНаХоду) {
            this.ждуЗапасС = this.age;
            return;
        }
        if (!this.next.isEmpty()) {
            Route ready = this.next;
            boolean fits = ready.moves().get(0).from().equals(this.getBlockPos());
            if (!fits && можноЖдать && this.ещёСкользит()) {
                this.ждуЗапасС = this.age;
                McFriend.LOGGER.info(this.ярлык() + "Ходок: кусок кончился, запас от {}, стою в {} — ещё скольжу, жду, пока встану", ready.moves().get(0).from().toShortString(), this.getBlockPos().toShortString());
                return;
            }
            this.next = Route.NONE;
            McFriend.LOGGER.info(this.ярлык() + "Ходок: кусок кончился, запас {} (запас от {}, стою в {})", new Object[]{fits ? "ГОДЕН — иду дальше" : "не годится, считаю заново", ready.moves().get(0).from().toShortString(), this.getBlockPos().toShortString()});
            if (fits) {
                this.route = ready;
                this.step = 0;
                this.stuck = 0;
                this.traced = 0;
                return;
            }
            if (СПОСОБ_ЗЛЫЕ >= 5 && this.сменаНаХоду) {
                this.своя = ready.moves();
                this.свояДошла = ready.reached();
                if (this.вернуться()) {
                    return;
                }
            }
        }
        if (!this.replan()) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: продолжения нет, стою");
            this.stop();
        }
    }

    public void tick() {
        if (this.наверхПотом && !this.getWorld().isClient()) {
            this.наверхПотом = false;
            this.replan();
        }
        super.tick();
        this.swimLook();
        if (this.handSwinging) {
            ++this.handSwingTicks;
            if (this.handSwingTicks >= 6) {
                this.handSwingTicks = 0;
                this.handSwinging = false;
            }
        } else {
            this.handSwingTicks = 0;
        }
        this.handSwingProgress = (float)this.handSwingTicks / 6.0f;
    }

    protected boolean присесть() {
        return false;
    }

    private void swimLook() {
        EntityPose want;
        boolean afloat;
        if (this.getWorld().isClient || this.isSleeping() || this.безСознания()) {
            return;
        }
        boolean bl = afloat = this.deepWater() && this.гребёт();
        if (afloat != this.isSwimming()) {
            this.setSwimming(afloat);
        }
        want = afloat ? EntityPose.SWIMMING : (this.присесть() ? EntityPose.CROUCHING : EntityPose.STANDING);
        if (this.getPose() != want) {
            this.setPose(want);
        }
        this.swimTilt(afloat);
    }

    private boolean гребёт() {
        if (!this.route.isEmpty() && this.step < this.route.size() || this.thinking != null || this.getVelocity().horizontalLengthSquared() > 9.0E-4) {
            this.грёбТик = this.age;
        }
        return this.age - this.грёбТик <= 20;
    }

    private boolean deepWater() {
        int deep;
        if (!this.isTouchingWater()) {
            return false;
        }
        BlockPos at = this.getBlockPos();
        if (!Terrain.wet((BlockView)this.getWorld(), at)) {
            at = at.down();
        }
        for (deep = 0; deep < 2 && Terrain.wet((BlockView)this.getWorld(), at.down(deep)); ++deep) {
        }
        return deep >= 2;
    }

    private void swimTilt(boolean afloat) {
        if (!afloat) {
            if (this.wasAfloat) {
                this.setPitch(0.0f);
                this.wasAfloat = false;
            }
            return;
        }
        if (!this.wasAfloat) {
            this.swimPitch = 0.0f;
        }
        this.wasAfloat = true;
        float want = 0.0f;
        if (!this.route.isEmpty() && this.step < this.route.size()) {
            want = this.swimWant(this.route.moves().get(this.step));
        }
        this.swimPitch += (want - this.swimPitch) * 0.25f;
        this.setPitch(this.swimPitch);
    }

    private float swimWant(Move move) {
        double dx = move.to().getX() - move.from().getX();
        double dy = move.to().getY() - move.from().getY();
        double dz = move.to().getZ() - move.from().getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        if (flat < 0.01 && Math.abs(dy) < 0.01) {
            return this.swimPitch;
        }
        return (float)(-Math.toDegrees(Math.atan2(dy, flat)));
    }

    protected void mobTick() {
        try {
            this.mobTickSafe();
        }
        catch (RuntimeException fault) {
            this.сбойВДвижении(fault);
        }
    }

    private void mobTickSafe() {
        super.mobTick();
        if (this.безСознания()) {
            this.getNavigation().stop();
            Vec3d v = this.getVelocity();
            this.setVelocity(0.0, v.y, 0.0);
            return;
        }
        ++this.sinceSearch;
        if (this.выбраться()) {
            this.report();
            return;
        }
        if (this.отдышаться()) {
            this.report();
            return;
        }
        this.instinct();
        this.угроза();
        this.ponder();
        this.walk();
        this.report();
    }

    private void сбойВДвижении(RuntimeException fault) {
        if (this.age - this.сбойТик > 200) {
            this.сбойТик = this.age;
            McFriend.LOGGER.error("Ходок: сбой в движении — сбросил дорогу, чтобы не уронить мир", (Throwable)fault);
        }
        this.stop();
    }

    private void walk() {
        this.стоитСейчас = false;
        this.забытьДальнююДверь();
        if (this.rejoinAt >= 0) {
            this.наПлаву();
            return;
        }
        if (this.pressUp() || this.отходит() || this.closeUp() || this.порогЗакрыть()) {
            return;
        }
        if (this.route.isEmpty() || this.step >= this.route.size()) {
            this.hold(false);
            this.наПлаву();
            if (!(this.ждуЗапасС < 0 || this.ещёСкользит() && this.age - this.ждуЗапасС < 10)) {
                this.ждуЗапасС = -1;
                this.запасИлиПоиск(false);
            }
            return;
        }
        Move move = this.route.move(this.step);
        if (!this.leaping && this.isOnGround() && !this.isTouchingWater() && this.getY() < Terrain.footHeight((BlockView)this.getWorld(), move.from()) - 0.5 && this.getY() < Terrain.footHeight((BlockView)this.getWorld(), move.to()) - 0.5) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: ход {} начинается в {}, а я стою ниже ({}) — пересчитываю от себя", new Object[]{move.kind(), move.from().toShortString(), String.format(Locale.ROOT, "%.2f", this.getY())});
            this.стартОтНог = true;
            this.carryOn("план не там, где тело");
            return;
        }
        if (Moves.ВОДА_ЧИНИТЬ && !this.leaping && this.isTouchingWater() && (move.kind() == Move.Kind.WALK || move.kind() == Move.Kind.DIAGONAL || move.kind() == Move.Kind.ASCEND || move.kind() == Move.Kind.DESCEND) && this.мимоХода(move) > 1.3) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: в воде снесло с хода {} {} -> {} на {} бл — пересчитываю от себя", new Object[]{move.kind(), move.from().toShortString(), move.to().toShortString(), String.format(Locale.ROOT, "%.1f", this.мимоХода(move))});
            this.carryOn("снесло с хода в воде");
            return;
        }
        this.hold(move);
        this.створкуСДороги(move);
        if (!this.leaping && !this.fleeing && !this.злойБлизко() && this.постоять(move)) {
            if (this.стоялТиков++ == 0) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: СТОЮ перед ходом {} {} -> {}", new Object[]{move.kind(), move.from().toShortString(), move.to().toShortString()});
            }
            this.стоять(move);
            return;
        }
        if (this.стоялТиков > 0) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: постоял {} тиков, иду дальше", this.стоялТиков);
            this.стоялТиков = 0;
        }
        if (move.kind() == Move.Kind.DRY_SHAFT && this.dryShaft(move)) {
            return;
        }
        if (!this.leaping && this.lay(move)) {
            return;
        }
        if (!this.leaping && this.mine(move)) {
            return;
        }
        if (this.leaping || move.kind() == Move.Kind.JUMP || move.kind() == Move.Kind.DROP) {
            this.leap(move);
            return;
        }
        if (this.reached(this.route.target(this.step)) && this.rungDone(move) && (!WalkerEntity.спускПешком(move) || this.isOnGround() || this.isTouchingWater() || this.isClimbing() || !this.спускТормозит())) {
            ++this.step;
            this.stuck = 0;
            if (this.opened != null && this.route.move(this.step - 1).from().equals(this.opened)) {
                this.закрытьИз = this.route.move(this.step - 1).to().toImmutable();
            }
            if (this.порогЗакрыть()) {
                return;
            }
            if (this.step >= this.route.size()) {
                if (this.opened != null && this.закрытьИз != null) {
                    this.отойтиОтДвери();
                    return;
                }
                this.arrived();
                return;
            }
            this.lookAhead();
            if (this.route.isEmpty() || this.step >= this.route.size()) {
                return;
            }
            move = this.route.move(this.step);
            this.hold(move);
            if (this.lay(move)) {
                return;
            }
            if (this.mine(move)) {
                return;
            }
            if (move.kind() == Move.Kind.JUMP) {
                this.leap(move);
                return;
            }
        }
        this.open(move);
        this.drive(move);
    }

    private void open(Move move) {
        int dz;
        int dx = move.to().getX() - move.from().getX();
        if (dx == 0 == ((dz = move.to().getZ() - move.from().getZ()) == 0)) {
            return;
        }
        Direction side = dx != 0 ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
        this.open(move.from(), side);
        this.open(move.to(), side);
    }

    private void open(BlockPos at, Direction side) {
        BlockPos mech;
        if (this.squaredDistanceTo(Vec3d.ofCenter((Vec3i)at)) > 9.0) {
            return;
        }
        if (Compat.smartNpcОхраняемыйБлок(this.getWorld(), at)) {
            return;
        }
        BlockState state = this.getWorld().getBlockState(at);
        if ((Terrain.shut(state) || Terrain.shutGate((BlockView)this.getWorld(), at)) && (mech = Terrain.mechPos((BlockView)this.getWorld(), at, this.getBlockPos())) != null && !Terrain.plate(this.getWorld().getBlockState(mech))) {
            this.toPress = mech;
            this.turning = 6;
            return;
        }
        if (Terrain.shutGate((BlockView)this.getWorld(), at)) {
            this.swingHand(Hand.MAIN_HAND);
            this.getWorld().setBlockState(at, (BlockState)state.with((Property)FenceGateBlock.OPEN, (Comparable)Boolean.valueOf(true)), 10);
            this.getWorld().playSound(null, at, SoundEvents.BLOCK_FENCE_GATE_OPEN, SoundCategory.BLOCKS, 1.0f, 1.0f);
            this.opened = at.toImmutable();
            return;
        }
        if (this.закрыватьЗаСобой && this.opened == null && Terrain.openableDoor(state) && !Terrain.shut(state)) {
            this.opened = at.toImmutable();
            return;
        }
        if (!Terrain.openableDoor(state) || !Terrain.shut(state)) {
            return;
        }
        if (!Terrain.doorBars((BlockView)this.getWorld(), at, side, true, this.getWidth()) && !Terrain.doorBars((BlockView)this.getWorld(), at, side, false, this.getWidth())) {
            return;
        }
        this.swingHand(Hand.MAIN_HAND);
        ((DoorBlock)state.getBlock()).setOpen((Entity)this, this.getWorld(), state, at, true);
        this.opened = at.toImmutable();
    }

    private boolean pressUp() {
        if (this.toPress == null || this.turning <= 0) {
            return false;
        }
        if (this.turnTo(this.toPress)) {
            return true;
        }
        BlockState state = this.getWorld().getBlockState(this.toPress);
        this.swingHand(Hand.MAIN_HAND);
        Block block = state.getBlock();
        if (block instanceof ButtonBlock) {
            ButtonBlock button = (ButtonBlock)block;
            button.powerOn(state, this.getWorld(), this.toPress, null);
            McFriend.LOGGER.info(this.ярлык() + "Ходок: нажал кнопку {}", this.toPress.toShortString());
        } else {
            block = state.getBlock();
            if (block instanceof LeverBlock) {
                LeverBlock lever = (LeverBlock)block;
                lever.togglePower(state, this.getWorld(), this.toPress, null);
                McFriend.LOGGER.info(this.ярлык() + "Ходок: дёрнул рычаг {}", this.toPress.toShortString());
            }
        }
        this.toPress = null;
        return true;
    }

    private boolean turnTo(BlockPos cell) {
        this.setVelocity(0.0, this.getVelocity().y, 0.0);
        this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), 1.0);
        this.stuck = 0;
        Vec3d точка = Vec3d.ofCenter((Vec3i)cell);
        double dx = точка.x - this.getX();
        double dz = точка.z - this.getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        float target = (float)(MathHelper.atan2((double)dz, (double)dx) * 57.29577951308232) - 90.0f;
        float yaw = this.getYaw() + MathHelper.wrapDegrees((float)(target - this.getYaw())) / (float)this.turning;
        this.setYaw(yaw);
        this.setBodyYaw(yaw);
        if (!this.глядетьГлазами(точка, true)) {
            this.headYaw = yaw;
        }
        double lift = точка.y + 0.5 - this.getEyeY();
        this.setPitch((float)(-(MathHelper.atan2((double)lift, (double)flat) * 57.29577951308232)));
        --this.turning;
        return this.turning > 0;
    }

    private boolean порогЗакрыть() {
        if (this.opened == null || this.закрытьИз == null || this.leaping || this.step <= 0 || this.step > this.route.size() || !this.route.move(this.step - 1).from().equals(this.закрытьИз)) {
            return false;
        }
        if (this.getBlockPos().equals(this.opened)) {
            this.закрытьИз = null;
            return false;
        }
        this.закрытьИз = null;
        this.turning = 6;
        return true;
    }

    private void забытьДальнююДверь() {
        if (this.opened != null && this.getPos().squaredDistanceTo(Vec3d.ofCenter((Vec3i)this.opened)) > 64.0) {
            this.неЗакрывать(this.opened);
        }
    }

    private void отойтиОтДвери() {
        Vec3d дверь = Vec3d.ofBottomCenter((Vec3i)this.opened);
        Vec3d рядом = Vec3d.ofBottomCenter((Vec3i)this.закрытьИз);
        this.отходитКуда = рядом.add(рядом.subtract(дверь));
        this.отходитТиков = 20;
        this.закрытьИз = null;
    }

    public void закрытьДверь(BlockPos дверь, BlockPos рядом) {
        this.opened = дверь.toImmutable();
        this.закрытьИз = рядом.toImmutable();
        this.дверьДела = true;
        this.отойтиОтДвери();
    }

    public boolean закроетЗаСобой() {
        return this.opened != null;
    }

    public boolean закрываетДверь() {
        return this.opened != null && (this.отходитТиков > 0 || this.turning > 0 && this.toPress == null);
    }

    public void неЗакрывать(BlockPos дверь) {
        if (дверь == null || !дверь.equals(this.opened)) {
            return;
        }
        this.opened = null;
        this.закрытьИз = null;
        this.отходитТиков = 0;
        this.отходитКуда = null;
        this.дверьДела = false;
        if (this.toPress == null) {
            this.turning = 0;
        }
    }

    private boolean отходит() {
        boolean отошёл;
        if (this.отходитТиков <= 0) {
            return false;
        }
        boolean bl = отошёл = this.opened == null || this.getPos().subtract(Vec3d.ofBottomCenter((Vec3i)this.opened)).horizontalLength() >= 1.3;
        if (!отошёл && --this.отходитТиков > 0) {
            this.getMoveControl().moveTo(this.отходитКуда.x, this.отходитКуда.y, this.отходитКуда.z, 1.0);
            return true;
        }
        this.отходитТиков = 0;
        this.отходитКуда = null;
        if (this.opened != null) {
            this.turning = 6;
        } else if (!this.route.isEmpty() && this.step >= this.route.size()) {
            this.arrived();
            return true;
        }
        return false;
    }

    private boolean closeUp() {
        if (this.opened == null || this.turning <= 0) {
            return false;
        }
        if (this.turnTo(this.opened)) {
            return true;
        }
        if (Compat.smartNpcОхраняемыйБлок(this.getWorld(), this.opened)) {
            this.opened = null;
            this.дверьДела = false;
            return false;
        }
        BlockState state = this.getWorld().getBlockState(this.opened);
        if (Terrain.openableDoor(state) && !Terrain.shut(state)) {
            BlockPos вторая;
            this.swingHand(Hand.MAIN_HAND);
            ((DoorBlock)state.getBlock()).setOpen((Entity)this, this.getWorld(), state, this.opened, false);
            McFriend.LOGGER.info(this.ярлык() + "Ходок: закрыл за собой дверь {}", this.opened.toShortString());
            BlockPos blockPos = вторая = this.закрыватьЗаСобой || this.дверьДела ? WalkerEntity.вторая(this.getWorld(), this.opened, state) : null;
            if (вторая != null) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: двойная — закрываю и вторую створку {}", вторая.toShortString());
                this.opened = вторая;
                this.turning = 6;
                return true;
            }
        } else if (Terrain.openableGate(state) && !Terrain.shutGate((BlockView)this.getWorld(), this.opened)) {
            this.swingHand(Hand.MAIN_HAND);
            this.getWorld().setBlockState(this.opened, (BlockState)state.with((Property)FenceGateBlock.OPEN, (Comparable)Boolean.valueOf(false)), 10);
            this.getWorld().playSound(null, this.opened, SoundEvents.BLOCK_FENCE_GATE_CLOSE, SoundCategory.BLOCKS, 1.0f, 1.0f);
            McFriend.LOGGER.info(this.ярлык() + "Ходок: закрыл за собой калитку {}", this.opened.toShortString());
        }
        this.opened = null;
        this.дверьДела = false;
        if (!this.route.isEmpty() && this.step >= this.route.size()) {
            this.arrived();
        }
        return true;
    }

    private static BlockPos вторая(World мир, BlockPos дверь, BlockState эта) {
        if (!(эта.getBlock() instanceof DoorBlock)) {
            return null;
        }
        Direction лицо = (Direction)эта.get((Property)DoorBlock.FACING);
        BlockPos низ = эта.get((Property)DoorBlock.HALF) == DoubleBlockHalf.UPPER ? дверь.down() : дверь;
        for (Direction вбок : new Direction[]{лицо.rotateYClockwise(), лицо.rotateYCounterclockwise()}) {
            Box проём;
            BlockPos там = низ.offset(вбок);
            BlockState та = мир.getBlockState(там);
            if (!Terrain.openableDoor(та) || Terrain.shut(та) || та.get((Property)DoorBlock.FACING) != лицо || та.get((Property)DoorBlock.HALF) != DoubleBlockHalf.LOWER || !мир.getEntitiesByClass(MobEntity.class, проём = new Box(там).stretch(0.0, 1.0, 0.0), м -> м.isAlive() && м instanceof Monster).isEmpty()) continue;
            return там.toImmutable();
        }
        return null;
    }

    private boolean rungDone(Move move) {
        if (move.kind() != Move.Kind.LADDER && move.kind() != Move.Kind.SWIM) {
            return true;
        }
        int dy = move.to().getY() - move.from().getY();
        if (dy > 0) {
            return this.getY() >= (double)move.to().getY() - 0.05;
        }
        if (dy < 0) {
            return this.getY() <= Moves.rungFloor((BlockView)this.getWorld(), move.to()) + 0.05;
        }
        return true;
    }

    private void rungDrive(Move move) {
        double sideZ;
        int dy = move.to().getY() - move.from().getY();
        BlockPos column = dy > 0 ? move.from() : move.to();
        Vec3d axis = Vec3d.ofBottomCenter((Vec3i)column);
        double sideX = move.to().getX() - column.getX();
        double aside = Math.sqrt(sideX * sideX + (sideZ = (double)(move.to().getZ() - column.getZ())) * sideZ);
        if (aside > 1.0E-4) {
            axis = axis.add(sideX / aside * 0.45, 0.0, sideZ / aside * 0.45);
        }
        if (dy > 0) {
            this.getJumpControl().setActive();
        }
        this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), 1.0);
        if (!this.глядетьГлазами(new Vec3d(axis.x, this.getY() + (double)this.getStandingEyeHeight(), axis.z), true)) {
            this.getLookControl().lookAt(axis.x, this.getY() + (double)this.getStandingEyeHeight(), axis.z);
        }
        Vec3d speed = this.getVelocity();
        this.setVelocity(MathHelper.clamp((double)(axis.x - this.getX()), (double)-0.1, (double)0.1), speed.y, MathHelper.clamp((double)(axis.z - this.getZ()), (double)-0.1, (double)0.1));
        if (++this.stuck > 120) {
            this.jammed(move);
            this.blame(move, "застрял на ходу");
            this.carryOn("застрял на ходу");
        }
    }

    private boolean reached(BlockPos cell) {
        double dz;
        Vec3d centre = Vec3d.ofBottomCenter((Vec3i)cell);
        double dx = this.getX() - centre.x;
        return dx * dx + (dz = this.getZ() - centre.z) * dz < 0.2025 && Math.abs(this.getY() - centre.y) < 1.0;
    }

    public void ярлык(String какой) {
        this.ярлык = какой == null || какой.isEmpty() ? "" : "[" + какой + "] ";
    }

    private String ярлык() {
        return this.ярлык;
    }

    private boolean выбраться() {
        int полегкуДо;
        BlockPos наНельзя;
        List<BlockPos> мешают = this.вБлоках();
        boolean вязнет = this.movementMultiplier.lengthSquared() > 1.0E-7;
        BlockPos blockPos = наНельзя = мешают.isEmpty() && !вязнет ? this.стоитНаНельзя() : null;
        if (мешают.isEmpty() && !вязнет && наНельзя == null) {
            if (this.выбираюсь > 0) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: выбрался за {} тиков, стою в {}", this.выбираюсь, this.getBlockPos().toShortString());
                this.выбираюсь = 0;
                this.полегку = 0;
                this.выход = null;
                this.stopDigging();
                int n = this.пережидаю = this.goal != null && !this.fleeing ? 0 : -1;
            }
            if (this.пережидаю >= 0) {
                if (this.goal == null || this.fleeing || !this.route.isEmpty() || this.thinking != null) {
                    this.пережидаю = -1;
                } else if (this.пережидаю < 40 && this.неУлеглось()) {
                    ++this.пережидаю;
                } else {
                    McFriend.LOGGER.info(this.ярлык() + "Ходок: вокруг улеглось за {} тиков — считаю путь", this.пережидаю);
                    this.пережидаю = -1;
                    this.replan();
                }
            }
            return false;
        }
        if (this.выбираюсь++ == 0) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: ЗАСТРЯЛ в {} — {}", this.getBlockPos().toShortString(), наНельзя != null ? "стою на " + this.getWorld().getBlockState(наНельзя).getBlock().getName().getString() + ", поиску тут стоять нельзя — схожу" : (мешают.isEmpty() ? "вязну" : "в блоке " + this.getWorld().getBlockState(мешают.get(0)).getBlock().getName().getString() + (String)(мешают.size() > 1 ? " и ещё " + (мешают.size() - 1) : "")));
            if (this.thinking != null) {
                this.thinking.drop();
                this.thinking = null;
            }
            this.route = Route.NONE;
            this.next = Route.NONE;
            this.step = 0;
            this.stuck = 0;
            this.leaping = false;
        }
        boolean толькоВязнет = мешают.isEmpty() && наНельзя == null;
        int n = полегкуДо = толькоВязнет && !this.быстроЛомается(this.вязкие()) ? 100 : 30;
        if (this.полегку < полегкуДо) {
            ++this.полегку;
            if (this.выход == null) {
                this.выход = this.кудаВыйти();
            }
            if (this.выход != null) {
                Vec3d куда = Vec3d.ofBottomCenter((Vec3i)this.выход);
                this.getNavigation().stop();
                this.getMoveControl().moveTo(куда.x, куда.y, куда.z, 1.0);
                if (!this.глядетьГлазами(куда.add(0.0, (double)this.getStandingEyeHeight(), 0.0), false)) {
                    this.getLookControl().lookAt(куда.x, куда.y + (double)this.getStandingEyeHeight(), куда.z);
                }
                if (this.выход.getY() > MathHelper.floor((double)(this.getY() + 0.01)) && this.isOnGround()) {
                    this.getJumpControl().setActive();
                }
                return true;
            }
        }
        ArrayList<BlockPos> ломать = new ArrayList<BlockPos>(мешают);
        ломать.addAll(this.вязкие());
        if (наНельзя != null) {
            ломать.add(наНельзя);
        }
        ломать.sort((a, b) -> Integer.compare(b.getY(), a.getY()));
        for (BlockPos клетка : ломать) {
            if (Compat.smartNpcОхраняемыйБлок(this.getWorld(), клетка)) continue;
            BlockState state = this.getWorld().getBlockState(клетка);
            double ticks = Breaking.ticks((BlockView)this.getWorld(), клетка, state, (LivingEntity)this);
            if (ticks >= 1000000.0) continue;
            this.выкапывать(клетка, state);
            return true;
        }
        if (this.getWorld().getTime() - this.некудаКогда >= 100L) {
            this.некудаКогда = this.getWorld().getTime();
            McFriend.LOGGER.info(this.ярлык() + "Ходок: ЗАСТРЯЛ в {} — и выбраться некуда: кругом неломаемое", this.getBlockPos().toShortString());
        }
        this.getNavigation().stop();
        return true;
    }

    private BlockPos стоитНаНельзя() {
        if (!this.isOnGround() || this.isTouchingWater() || this.isInLava()) {
            return null;
        }
        BlockPos ноги = this.getBlockPos();
        double рост = this.body().height();
        if (Terrain.standable((BlockView)this.getWorld(), ноги, рост) || Terrain.standable((BlockView)this.getWorld(), ноги.up(), рост)) {
            return null;
        }
        BlockPos ниже = ноги.down();
        if (!this.getWorld().getBlockState(ниже).getCollisionShape((BlockView)this.getWorld(), ниже).isEmpty() && this.getWorld().getBlockState(ниже).getCollisionShape((BlockView)this.getWorld(), ниже).getMax(Direction.Axis.Y) < 1.0 && Terrain.standable((BlockView)this.getWorld(), ниже, рост)) {
            return null;
        }
        if (this.клеткаОпоры() != null) {
            return null;
        }
        BlockPos под = this.getWorld().getBlockState(ноги).getCollisionShape((BlockView)this.getWorld(), ноги).isEmpty() ? ноги.down() : ноги;
        return this.getWorld().getBlockState(под).getCollisionShape((BlockView)this.getWorld(), под).isEmpty() ? null : под;
    }

    private void выкапывать(BlockPos клетка, BlockState state) {
        if (Compat.smartNpcОхраняемыйБлок(this.getWorld(), клетка)) {
            this.stopDigging();
            this.carryOn("блок соседа SmartNpc");
            return;
        }
        if (!клетка.equals(this.digging)) {
            this.stopDigging();
            this.digging = клетка;
            this.takeBestFor(state);
            McFriend.LOGGER.info(this.ярлык() + "Ходок: выкапываюсь — ломаю {} в {}", state.getBlock().getName().getString(), клетка.toShortString());
        }
        Vec3d centre = Vec3d.ofCenter((Vec3i)клетка);
        this.getNavigation().stop();
        this.setVelocity(this.getVelocity().multiply(0.6, 1.0, 0.6));
        if (!this.глядетьГлазами(centre, true)) {
            this.getLookControl().lookAt(centre.x, centre.y, centre.z);
        }
        double ticks = Breaking.ticks((BlockView)this.getWorld(), клетка, state, (LivingEntity)this);
        if (++this.sinceSwing >= 6) {
            this.sinceSwing = 0;
            this.swingHand(Hand.MAIN_HAND);
            BlockSoundGroup sound = state.getSoundGroup();
            this.getWorld().playSound(null, клетка, sound.getHitSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1.0f) / 8.0f, sound.getPitch() * 0.5f);
            this.chips(клетка, state);
        }
        this.digProgress += 1.0 / Math.max(ticks, 1.0);
        this.getWorld().setBlockBreakingInfo(this.getId(), клетка, Math.min(9, (int)(this.digProgress * 10.0)));
        if (this.digProgress >= 1.0) {
            if (state.getHardness((BlockView)this.getWorld(), клетка) > 0.0f) {
                this.getMainHandStack().damage(1, (LivingEntity)this, EquipmentSlot.MAINHAND);
            }
            this.getWorld().breakBlock(клетка, true, (Entity)this);
            this.pickUp(клетка);
            this.stopDigging();
            this.полегку = 0;
            this.выход = null;
        }
    }

    private List<BlockPos> вБлоках() {
        Box тело = this.getBoundingBox().contract(0.01);
        ArrayList<BlockPos> мешают = new ArrayList<BlockPos>(2);
        ShapeContext кто = ShapeContext.of((Entity)this);
        block0: for (BlockPos клетка : BlockPos.iterate((int)MathHelper.floor((double)тело.minX), (int)MathHelper.floor((double)тело.minY), (int)MathHelper.floor((double)тело.minZ), (int)MathHelper.floor((double)тело.maxX), (int)MathHelper.floor((double)тело.maxY), (int)MathHelper.floor((double)тело.maxZ))) {
            BlockState state = this.getWorld().getBlockState(клетка);
            VoxelShape форма = state.getCollisionShape((BlockView)this.getWorld(), клетка, кто);
            if (форма.isEmpty()) continue;
            for (Box часть : форма.getBoundingBoxes()) {
                if (!часть.offset(клетка).intersects(тело)) continue;
                мешают.add(клетка.toImmutable());
                continue block0;
            }
        }
        return мешают;
    }

    private List<BlockPos> вязкие() {
        Box тело = this.getBoundingBox();
        ArrayList<BlockPos> все = new ArrayList<BlockPos>(2);
        for (BlockPos клетка : BlockPos.iterate((int)MathHelper.floor((double)тело.minX), (int)MathHelper.floor((double)тело.minY), (int)MathHelper.floor((double)тело.minZ), (int)MathHelper.floor((double)тело.maxX), (int)MathHelper.floor((double)тело.maxY), (int)MathHelper.floor((double)тело.maxZ))) {
            Block блок = this.getWorld().getBlockState(клетка).getBlock();
            if (!(блок instanceof CobwebBlock) && !(блок instanceof PowderSnowBlock) && !(блок instanceof SweetBerryBushBlock)) continue;
            все.add(клетка.toImmutable());
        }
        return все;
    }

    private BlockPos кудаВыйти() {
        BlockPos ноги = this.getBlockPos();
        double рост = this.body().height();
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;
        for (int dy = 1; dy >= -1; --dy) {
            for (int dx = -1; dx <= 1; ++dx) {
                for (int dz = -1; dz <= 1; ++dz) {
                    double даль;
                    BlockPos клетка = ноги.add(dx, dy, dz);
                    if (dx == 0 && dz == 0 && dy != 1 || !Terrain.standable((BlockView)this.getWorld(), клетка, рост) || Terrain.wet((BlockView)this.getWorld(), клетка) || !((даль = Vec3d.ofBottomCenter((Vec3i)клетка).squaredDistanceTo(this.getPos())) < ближе)) continue;
                    ближе = даль;
                    лучшая = клетка;
                }
            }
        }
        return лучшая;
    }

    public boolean выбирается() {
        return this.выбираюсь > 0;
    }

    private boolean неУлеглось() {
        World world = this.getWorld();
        if (!(world instanceof ServerWorld)) {
            return false;
        }
        ServerWorld server = (ServerWorld)world;
        if (!server.getNonSpectatingEntities(FallingBlockEntity.class, this.getBoundingBox().expand(2.0, 6.0, 2.0)).isEmpty()) {
            return true;
        }
        BlockPos feet = this.getBlockPos();
        for (BlockPos клетка : BlockPos.iterate((BlockPos)feet.add(-2, -1, -2), (BlockPos)feet.add(2, 3, 2))) {
            BlockState state = server.getBlockState(клетка);
            FluidState fluid = state.getFluidState();
            if (!fluid.isEmpty() && server.getFluidTickScheduler().isQueued(клетка, fluid.getFluid())) {
                return true;
            }
            if (state.isAir() || !server.getBlockTickScheduler().isQueued(клетка, state.getBlock())) continue;
            return true;
        }
        return false;
    }

    private boolean быстроЛомается(List<BlockPos> клетки) {
        if (клетки.isEmpty()) {
            return false;
        }
        for (BlockPos клетка : клетки) {
            BlockState state = this.getWorld().getBlockState(клетка);
            if (state.getHardness((BlockView)this.getWorld(), клетка) <= 0.0f) continue;
            boolean есть = this.getMainHandStack().getMiningSpeedMultiplier(state) > 1.0f;
            for (int слот = 0; !есть && слот < this.bag.size(); ++слот) {
                есть = this.bag.getStack(слот).getMiningSpeedMultiplier(state) > 1.0f;
            }
            if (есть) continue;
            return false;
        }
        return true;
    }

    private void trace(String what, double gap) {
        if (!tracing || this.traced >= 600) {
            return;
        }
        ++this.traced;
        Vec3d v = this.getVelocity();
        McFriend.LOGGER.info("след {} | ход {}/{} {} | скорость {} | до цели {} | земля={} | упёрся={} | смотрит {} | идёт {}", new Object[]{String.format("%3d", this.traced), this.step, this.route.size(), what, String.format("%.4f", Math.sqrt(v.x * v.x + v.z * v.z)), String.format("%.3f", gap), this.isOnGround(), this.horizontalCollision, String.format("%+.0f", Float.valueOf(this.getYaw())), String.format("%+.0f", Math.toDegrees(Math.atan2(v.z, v.x)) - 90.0)});
    }

    private boolean lay(Move move) {
        Direction side;
        BlockPos against;
        ItemStack brick;
        BlockPos cell = Moves.placed(move);
        if (cell == null) {
            this.laying = false;
            return false;
        }
        if (move.kind() == Move.Kind.PILLAR) {
            this.lookUnderFeet(cell);
        }
        if ((brick = this.brick()).isEmpty()) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: стелить нечем, пересчитываю");
            this.laying = false;
            this.carryOn("блоки кончились");
            return true;
        }
        if (!this.getWorld().getBlockState(cell).isReplaceable()) {
            this.laying = false;
            return false;
        }
        if (this.layRest > 0) {
            --this.layRest;
            this.getNavigation().stop();
            Vec3d speed = this.getVelocity();
            this.setVelocity(speed.x * 0.5, speed.y, speed.z * 0.5);
            this.laying = true;
            return true;
        }
        Vec3d axis = Vec3d.ofBottomCenter((Vec3i)move.from());
        double off = Math.hypot(this.getX() - axis.x, this.getZ() - axis.z);
        if (move.kind() == Move.Kind.PILLAR && (this.getY() < (double)move.from().getY() + 1.0 || this.getVelocity().y > 0.0 || off > 0.3)) {
            this.laying = true;
            if (++this.stuck > 40) {
                this.laying = false;
                this.jammed(move);
                this.blame(move, "не встать к столбу");
                this.carryOn("не встать к столбу");
                return true;
            }
            this.getNavigation().stop();
            double drift = this.getVelocity().horizontalLength();
            if (this.isOnGround() && (off > 0.15 || drift > 0.02)) {
                this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), 1.0);
                double vx = (axis.x - this.getX()) * 0.5;
                double vz = (axis.z - this.getZ()) * 0.5;
                double pace = Math.sqrt(vx * vx + vz * vz);
                if (pace > 0.2) {
                    vx *= 0.2 / pace;
                    vz *= 0.2 / pace;
                }
                this.setVelocity(vx, this.getVelocity().y, vz);
                return true;
            }
            this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), 1.0);
            if (this.isOnGround()) {
                this.setSprinting(false);
                Vec3d speed = this.getVelocity();
                this.setVelocity(0.0, speed.y, 0.0);
                this.getJumpControl().setActive();
            }
            return true;
        }
        if (move.kind() == Move.Kind.STEP_OUT) {
            against = Moves.leanOn((BlockView)this.getWorld(), cell, move.from());
            Direction direction = side = against == null ? null : WalkerEntity.towards(against, cell);
            if (side != null && this.getBoundingBox().intersects(new Box(cell))) {
                Vec3d home = Vec3d.ofBottomCenter((Vec3i)move.from());
                this.laying = true;
                this.getMoveControl().moveTo(home.x, this.getY(), home.z, 0.5);
                if (++this.stuck > 40) {
                    this.laying = false;
                    this.blame(move, "не отплыть от места под блок");
                    this.carryOn("не отплыть от места под блок");
                }
                return true;
            }
        } else {
            against = move.from().down();
            Direction direction = side = move.kind() == Move.Kind.PILLAR ? Direction.UP : WalkerEntity.beside(move.from(), move.to());
        }
        if (side == null) {
            this.laying = false;
            return false;
        }
        Vec3d centre = Vec3d.ofCenter((Vec3i)cell);
        if (this.getEyePos().squaredDistanceTo(centre) > 10.240000000000002) {
            this.laying = false;
            return false;
        }
        this.getNavigation().stop();
        if (move.kind() == Move.Kind.PILLAR) {
            this.lookUnderFeet(cell);
        } else if (!this.глядетьГлазами(centre, true)) {
            this.getLookControl().lookAt(centre.x, centre.y, centre.z);
        }
        if (Compat.smartNpcОхраняемыйБлок(this.getWorld(), cell)) {
            this.laying = false;
            this.carryOn("место соседа SmartNpc");
            return true;
        }
        this.takeBrick(brick);
        if (!this.place(this.getMainHandStack(), against, side)) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: не дал положить блок в {} — пересчитываю", cell.toShortString());
            this.laying = false;
            this.carryOn("блок не лёг");
            return true;
        }
        this.swingHand(Hand.MAIN_HAND);
        McFriend.LOGGER.info(this.ярлык() + "Ходок: положил блок в {} ({})", cell.toShortString(), (move.kind() == Move.Kind.PILLAR ? "столб" : (move.kind() == Move.Kind.STEP_OUT ? "из воды" : "мост")));
        this.положил(cell.toImmutable());
        this.laying = false;
        this.applySpeed(false);
        this.layRest = Settings.get().layPause();
        return true;
    }

    private void takeBrick(ItemStack want) {
        if (this.getMainHandStack() == want) {
            return;
        }
        for (int slot = 0; slot < this.bag.size(); ++slot) {
            if (this.bag.getStack(slot) != want) continue;
            ItemStack held = this.getMainHandStack();
            this.bag.setStack(slot, held);
            this.setStackInHand(Hand.MAIN_HAND, want);
            this.setEquipmentDropChance(EquipmentSlot.MAINHAND, 2.0f);
            return;
        }
    }

    private static Direction towards(BlockPos from, BlockPos to) {
        for (Direction side : Direction.values()) {
            if (!from.offset(side).equals(to)) continue;
            return side;
        }
        return null;
    }

    private static Direction beside(BlockPos from, BlockPos to) {
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos step = from.offset(side);
            if (step.getX() != to.getX() || step.getZ() != to.getZ()) continue;
            return side;
        }
        return null;
    }

    private boolean place(ItemStack stack, BlockPos against, Direction side) {
        BlockPos куда = against.offset(side);
        if (Compat.smartNpcОхраняемыйБлок(this.getWorld(), against) || Compat.smartNpcОхраняемыйБлок(this.getWorld(), куда)) {
            return false;
        }
        Item item = stack.getItem();
        if (!(item instanceof BlockItem)) {
            return false;
        }
        BlockItem block = (BlockItem)item;
        Vec3d spot = new Vec3d((double)against.getX() + 0.5 + (double)side.getOffsetX() * 0.5, (double)against.getY() + 0.5 + (double)side.getOffsetY() * 0.5, (double)against.getZ() + 0.5 + (double)side.getOffsetZ() * 0.5);
        BlockHitResult hit = new BlockHitResult(spot, side, against, false);
        // Не подставляем ближайшего игрока: в креативе BlockItem.place не
        // тратил блок (бесконечный стройматериал), а миксин Placed помечал
        // блоки Бори как поставленные игроком. С null всё как у диспенсера.
        ItemPlacementContext use = new ItemPlacementContext(this.getWorld(), null, Hand.MAIN_HAND, stack, hit){};
        return block.place(use).isAccepted();
    }

    private boolean mine(Move move) {
        double ticks;
        if (this.fleeing) {
            this.stopDigging();
            return false;
        }
        this.breaking.clear();
        Moves.broken((BlockView)this.getWorld(), move.from(), move.to(), this.getHeight(), this.getWidth(), move.kind(), this.breaking);
        if (this.breaking.isEmpty()) {
            this.stopDigging();
            return false;
        }
        if (move.kind() == Move.Kind.LADDER && this.isClimbing()) {
            this.getJumpControl().setActive();
        }
        BlockPos cell = this.breaking.get(0);
        for (BlockPos other : this.breaking) {
            if (other.getY() <= cell.getY()) continue;
            cell = other;
        }
        if (Compat.smartNpcОхраняемыйБлок(this.getWorld(), cell)) {
            this.stopDigging();
            this.carryOn("блок соседа SmartNpc");
            return false;
        }
        Vec3d centre = Vec3d.ofCenter((Vec3i)cell);
        if (this.getEyePos().squaredDistanceTo(centre) > 10.240000000000002) {
            this.stopDigging();
            return false;
        }
        BlockState state = this.getWorld().getBlockState(cell);
        if (!cell.equals(this.digging)) {
            this.stopDigging();
            this.digging = cell;
            if (move.to().equals(move.from().down())) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: копаю ПОД СЕБЯ — {} в {}", state.getBlock().getName().getString(), cell.toShortString());
            }
            this.takeBestFor(state);
        }
        this.getNavigation().stop();
        this.setVelocity(this.getVelocity().multiply(0.6, 1.0, 0.6));
        if (!this.глядетьГлазами(centre, true)) {
            this.getLookControl().lookAt(centre.x, centre.y, centre.z);
        }
        if ((ticks = Breaking.ticks((BlockView)this.getWorld(), cell, state, (LivingEntity)this)) >= 1000000.0) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: {} не ломается — пересчитываю", cell.toShortString());
            this.stopDigging();
            this.carryOn("блок не ломается");
            return true;
        }
        if (++this.sinceSwing >= 6) {
            this.sinceSwing = 0;
            this.swingHand(Hand.MAIN_HAND);
            BlockSoundGroup sound = state.getSoundGroup();
            this.getWorld().playSound(null, cell, sound.getHitSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1.0f) / 8.0f, sound.getPitch() * 0.5f);
            this.chips(cell, state);
        }
        this.digProgress += 1.0 / Math.max(ticks, 1.0);
        this.getWorld().setBlockBreakingInfo(this.getId(), cell, Math.min(9, (int)(this.digProgress * 10.0)));
        if (this.digProgress >= 1.0) {
            boolean armed;
            boolean bl = armed = !this.getMainHandStack().isEmpty();
            if (state.getHardness((BlockView)this.getWorld(), cell) > 0.0f) {
                this.getMainHandStack().damage(1, (LivingEntity)this, EquipmentSlot.MAINHAND);
            }
            this.getWorld().breakBlock(cell, true, (Entity)this);
            this.pickUp(cell);
            this.stopDigging();
            if (armed && this.getMainHandStack().isEmpty()) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: инструмент сломался — пересчитываю");
                if (!this.replan()) {
                    McFriend.LOGGER.info(this.ярлык() + "Ходок: без инструмента дороги нет, стою");
                    this.stop();
                }
            }
        }
        return true;
    }

    private void stopDigging() {
        if (this.digging != null) {
            this.getWorld().setBlockBreakingInfo(this.getId(), this.digging, -1);
            this.digging = null;
        }
        this.digProgress = 0.0;
        this.sinceSwing = 0;
    }

    private void chips(BlockPos cell, BlockState state) {
        World world = this.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld level = (ServerWorld)world;
        Vec3d centre = Vec3d.ofCenter((Vec3i)cell);
        Vec3d toMe = this.getEyePos().subtract(centre);
        Direction face = Direction.getFacing((double)toMe.x, (double)toMe.y, (double)toMe.z);
        level.spawnParticles((ParticleEffect)new BlockStateParticleEffect(ParticleTypes.BLOCK, state), centre.x + (double)face.getOffsetX() * 0.55, centre.y + (double)face.getOffsetY() * 0.55, centre.z + (double)face.getOffsetZ() * 0.55, 6, 0.12, 0.12, 0.12, 0.02);
    }

    public void travel(Vec3d movementInput) {
        if ((this.isTouchingWater() || this.isInLava()) && movementInput.z > 0.0) {
            super.travel(new Vec3d(movementInput.x, movementInput.y, this.isTouchingWater() && this.isSprinting() && !this.deepWater() ? 0.57 : 1.0));
            return;
        }
        super.travel(movementInput);
    }

    public boolean updateMovementInFluid(TagKey<Fluid> tag, double speed) {
        boolean вВоде;
        boolean тонко;
        if (tag != FluidTags.WATER) {
            return super.updateMovementInFluid(tag, speed);
        }
        boolean bl = тонко = Moves.ВОДА_ЧИНИТЬ && this.водаУНог() < 0.3;
        if (тонко) {
            вВоде = super.updateMovementInFluid(tag, 0.0);
        } else if (Moves.ТЕЧЕНИЕ_ВДОЛЬ_ХОДА) {
            Vec3d вдоль;
            Vec3d толчок = this.толчокТечения();
            вВоде = super.updateMovementInFluid(tag, 0.0);
            Vec3d vec3d = вдоль = вВоде && толчок.lengthSquared() > 1.0E-10 ? this.вдольХода() : null;
            if (вдоль != null) {
                this.setVelocity(this.getVelocity().add(вдоль.multiply(толчок.dotProduct(вдоль) * Moves.ДОЛЯ_ТЕЧЕНИЯ)));
            }
        } else {
            вВоде = super.updateMovementInFluid(tag, speed * Math.min(1.0, Moves.ДОЛЯ_ТЕЧЕНИЯ));
        }
        if (вВоде && тонко) {
            this.fluidHeight.put(FluidTags.WATER, 0.0);
            this.onLanding();
            this.extinguish();
            return false;
        }
        return вВоде;
    }

    double водаУНог() {
        int низ;
        int y;
        Box тело = this.getBoundingBox();
        int x = MathHelper.floor((double)this.getX());
        int z = MathHelper.floor((double)this.getZ());
        BlockPos.Mutable к = new BlockPos.Mutable();
        double верх = Double.NEGATIVE_INFINITY;
        for (y = низ = MathHelper.floor((double)тело.minY); y <= MathHelper.floor((double)тело.maxY); ++y) {
            к.set(x, y, z);
            FluidState вода = this.getWorld().getFluidState((BlockPos)к);
            if (!вода.isIn(FluidTags.WATER)) continue;
            верх = Math.max(верх, (double)((float)y + вода.getHeight((BlockView)this.getWorld(), (BlockPos)к)));
        }
        if (верх == Double.NEGATIVE_INFINITY) {
            return 0.0;
        }
        for (y = низ; y >= низ - 2; --y) {
            к.set(x, y, z);
            if (this.getWorld().getFluidState((BlockPos)к).isIn(FluidTags.WATER)) continue;
            return y == низ ? Math.max(0.0, верх - ((double)низ + 1.0)) : верх - ((double)y + 1.0);
        }
        return 2.0;
    }

    Vec3d толчокТечения() {
        Box тело = this.getBoundingBox().contract(0.001);
        Vec3d сумма = Vec3d.ZERO;
        int клеток = 0;
        double глубина = 0.0;
        BlockPos.Mutable к = new BlockPos.Mutable();
        for (int x = MathHelper.floor((double)тело.minX); x < MathHelper.ceil((double)тело.maxX); ++x) {
            for (int y = MathHelper.floor((double)тело.minY); y < MathHelper.ceil((double)тело.maxY); ++y) {
                for (int z = MathHelper.floor((double)тело.minZ); z < MathHelper.ceil((double)тело.maxZ); ++z) {
                    double верх;
                    к.set(x, y, z);
                    FluidState вода = this.getWorld().getFluidState((BlockPos)к);
                    if (!вода.isIn(FluidTags.WATER) || (верх = (double)((float)y + вода.getHeight((BlockView)this.getWorld(), (BlockPos)к))) < тело.minY) continue;
                    глубина = Math.max(верх - тело.minY, глубина);
                    Vec3d течёт = вода.getVelocity((BlockView)this.getWorld(), (BlockPos)к);
                    сумма = сумма.add(глубина < 0.4 ? течёт.multiply(глубина) : течёт);
                    ++клеток;
                }
            }
        }
        if (клеток == 0 || сумма.length() <= 0.0) {
            return Vec3d.ZERO;
        }
        return сумма.multiply(1.0 / (double)клеток).normalize().multiply(0.014);
    }

    private Vec3d вдольХода() {
        double z;
        if (this.route.isEmpty() || this.step >= this.route.size()) {
            return null;
        }
        Move ход = this.route.move(this.step);
        double x = ход.to().getX() - ход.from().getX();
        double по = Math.sqrt(x * x + (z = (double)(ход.to().getZ() - ход.from().getZ())) * z);
        if (по < 1.0E-6) {
            int y = ход.to().getY() - ход.from().getY();
            return y == 0 ? null : new Vec3d(0.0, (double)Math.signum(y), 0.0);
        }
        return new Vec3d(x / по, 0.0, z / по);
    }

    private double мимоХода(Move ход) {
        double bz;
        double dz;
        double ax = (double)ход.from().getX() + 0.5;
        double az = (double)ход.from().getZ() + 0.5;
        double bx = (double)ход.to().getX() + 0.5;
        double dx = bx - ax;
        double длина = dx * dx + (dz = (bz = (double)ход.to().getZ() + 0.5) - az) * dz;
        double t = длина < 1.0E-9 ? 0.0 : MathHelper.clamp((double)(((this.getX() - ax) * dx + (this.getZ() - az) * dz) / длина), (double)0.0, (double)1.0);
        return Math.hypot(this.getX() - (ax + dx * t), this.getZ() - (az + dz * t));
    }

    protected float getBaseMovementSpeedMultiplier() {
        return 0.825f;
    }

    private boolean ledgeAhead(Move move) {
        BlockPos to = move.to();
        if (!Terrain.wet((BlockView)this.getWorld(), to)) {
            return false;
        }
        BlockPos under = to.down();
        VoxelShape floor = this.getWorld().getBlockState(under).getCollisionShape((BlockView)this.getWorld(), under);
        return !floor.isEmpty() && this.getY() < (double)under.getY() + floor.getMax(Direction.Axis.Y);
    }

    private boolean duck(Move move) {
        int floor = move.to().getY();
        double ceiling = Math.min(this.ceiling(this.getBlockPos(), floor), this.ceiling(move.to(), floor));
        if (this.getY() + (double)this.getHeight() <= ceiling - 0.05) {
            return false;
        }
        Vec3d v = this.getVelocity();
        this.setVelocity(v.x, Math.min(v.y, -0.08), v.z);
        return true;
    }

    private double ceiling(BlockPos column, int floor) {
        double пол = (double)this.getWidth() / 2.0;
        for (int up = 1; up <= 3; ++up) {
            BlockPos cell = new BlockPos(column.getX(), floor + up, column.getZ());
            VoxelShape shape = this.getWorld().getBlockState(cell).getCollisionShape((BlockView)this.getWorld(), cell);
            double низ = Double.MAX_VALUE;
            for (Box кусок : shape.getBoundingBoxes()) {
                if (!(кусок.maxX > 0.5 - пол) || !(кусок.minX < 0.5 + пол) || !(кусок.maxZ > 0.5 - пол) || !(кусок.minZ < 0.5 + пол)) continue;
                низ = Math.min(низ, кусок.minY);
            }
            if (!(низ < Double.MAX_VALUE)) continue;
            return (double)cell.getY() + низ;
        }
        return Double.MAX_VALUE;
    }

    protected boolean постоять(Move move) {
        Predicate<Move> проба = постоятьНаСтенде.get(this.getUuid());
        return проба != null && проба.test(move);
    }

    public boolean стоит() {
        return this.стоитСейчас;
    }

    private void стоять(Move move) {
        this.стоитСейчас = true;
        this.getNavigation().stop();
        this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), 1.0);
        Vec3d axis = Vec3d.ofBottomCenter((Vec3i)move.from());
        double vx = (axis.x - this.getX()) * 0.5;
        double vz = (axis.z - this.getZ()) * 0.5;
        double pace = Math.sqrt(vx * vx + vz * vz);
        if (pace > 0.2) {
            vx *= 0.2 / pace;
            vz *= 0.2 / pace;
        }
        this.setVelocity(vx, this.getVelocity().y, vz);
    }

    protected boolean глядетьГлазами(Vec3d куда, boolean работа) {
        return false;
    }

    protected boolean безСознания() {
        return false;
    }

    private void lookUnderFeet(BlockPos cell) {
        double yaw = Math.toRadians(this.bodyYaw);
        Vec3d at = Vec3d.ofCenter((Vec3i)cell).add(-Math.sin(yaw) * 0.3, 0.0, Math.cos(yaw) * 0.3);
        if (!this.глядетьГлазами(at, true)) {
            this.getLookControl().lookAt(at.x, at.y, at.z, (float)this.getMaxLookYawChange(), 90.0f);
        }
    }

    private boolean спускСадится(Move move) {
        int тиков;
        if (this.isOnGround() || this.isTouchingWater() || this.isInLava() || this.isClimbing() || !this.спускТормозит()) {
            return false;
        }
        Vec3d цель = Vec3d.ofBottomCenter((Vec3i)move.to());
        double пол = Terrain.footHeight((BlockView)this.getWorld(), move.to());
        double высота = this.getY() - пол;
        if (высота <= 0.02 || this.getY() > Terrain.footHeight((BlockView)this.getWorld(), move.from()) + 0.01) {
            return false;
        }
        Vec3d скорость = this.getVelocity();
        double y = высота;
        double vy = скорость.y;
        for (тиков = 0; y > 0.0 && тиков < 60; y += vy, ++тиков) {
            vy = (vy - 0.08) * 0.98;
        }
        double dx = цель.x - this.getX();
        double dz = цель.z - this.getZ();
        double даль = Math.sqrt(dx * dx + dz * dz);
        double ход = скорость.horizontalLength();
        double нужно = Math.min(Math.max(ход, 0.05), даль / (double)Math.max(1, тиков));
        this.getNavigation().stop();
        this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), 1.0);
        this.setVelocity(даль < 1.0E-4 ? 0.0 : dx / даль * нужно, скорость.y, даль < 1.0E-4 ? 0.0 : dz / даль * нужно);
        this.trace("СПУСК держу", даль);
        return true;
    }

    private static boolean спускПешком(Move move) {
        return (move.kind() == Move.Kind.DESCEND || move.kind() == Move.Kind.DIG) && move.to().getY() < move.from().getY();
    }

    private boolean спускТормозит() {
        if (this.step + 1 >= this.route.size()) {
            return true;
        }
        Move этот = this.route.move(this.step);
        Move дальше = this.route.move(this.step + 1);
        if (дальше.kind() != Move.Kind.WALK && дальше.kind() != Move.Kind.DESCEND) {
            return true;
        }
        int ax = Integer.signum(этот.to().getX() - этот.from().getX());
        int az = Integer.signum(этот.to().getZ() - этот.from().getZ());
        int bx = дальше.to().getX() - дальше.from().getX();
        int bz = дальше.to().getZ() - дальше.from().getZ();
        return ax != bx || az != bz;
    }

    private void drive(Move move) {
        boolean ducking;
        this.ногиВелиТик = this.age;
        boolean bl = ducking = this.isTouchingWater() && this.duck(move);
        if (!ducking && this.isTouchingWater() && (this.getY() < (double)move.to().getY() - 0.3 || this.ledgeAhead(move))) {
            this.getJumpControl().setActive();
        }
        if (this.isTouchingWater() && !ducking && move.to().getY() < move.from().getY() && this.getY() > (double)move.to().getY() + 0.05) {
            this.knockDownwards();
        }
        if (this.isInLava() && this.getY() < (double)move.to().getY() - 0.3) {
            this.getJumpControl().setActive();
        }
        if (move.kind() == Move.Kind.SWIM && move.to().getY() != move.from().getY()) {
            if (move.to().getY() > move.from().getY() && this.isTouchingWater()) {
                this.getJumpControl().setActive();
            }
            if (!this.rungDone(move)) {
                this.rungDrive(move);
                return;
            }
        }
        if (move.kind() == Move.Kind.LADDER) {
            if (move.to().getY() > move.from().getY() && this.isClimbing()) {
                this.getJumpControl().setActive();
            }
            if (!this.rungDone(move)) {
                this.rungDrive(move);
                return;
            }
        }
        if (WalkerEntity.спускПешком(move) && this.спускСадится(move)) {
            return;
        }
        Vec3d centre = Vec3d.ofBottomCenter((Vec3i)this.route.target(this.step));
        double dx = this.getX() - centre.x;
        double dz = this.getZ() - centre.z;
        this.trace(move.kind().toString(), Math.sqrt(dx * dx + dz * dz));
        this.getMoveControl().moveTo(centre.x, centre.y, centre.z, this.approach(move, dx, dz));
        if (move.kind() == Move.Kind.PILLAR) {
            this.lookUnderFeet(Moves.placed(move));
        } else {
            BlockPos впереди = this.route.target(Math.min(this.step + 2, this.route.size() - 1));
            Vec3d дорога = Vec3d.ofBottomCenter((Vec3i)впереди).add(0.0, (double)this.getStandingEyeHeight(), 0.0);
            Vec3d глаза = this.getEyePos();
            double неБлиже = 3.0;
            if (дорога.distanceTo(глаза) < неБлиже) {
                double вбокX = дорога.x - глаза.x;
                double вбокZ = дорога.z - глаза.z;
                double вбок = Math.sqrt(вбокX * вбокX + вбокZ * вбокZ);
                if (вбок < 0.3) {
                    Vec3d ход = Vec3d.fromPolar((float)0.0f, (float)this.getYaw());
                    вбокX = ход.x;
                    вбокZ = ход.z;
                    вбок = Math.max(1.0E-6, Math.sqrt(вбокX * вбокX + вбокZ * вбокZ));
                }
                дорога = new Vec3d(глаза.x + вбокX / вбок * неБлиже, дорога.y, глаза.z + вбокZ / вбок * неБлиже);
            }
            if (!this.глядетьГлазами(дорога, false)) {
                this.getLookControl().lookAt(centre.x, centre.y + (double)this.getStandingEyeHeight(), centre.z);
            }
        }
        double lift = Terrain.footHeight((BlockView)this.getWorld(), this.route.target(this.step)) - this.getY();
        if (move.kind() == Move.Kind.ASCEND && this.isOnGround() && lift > 0.3 && dx * dx + dz * dz < 1.9599999999999997) {
            this.getJumpControl().setActive();
        }
        if (++this.stuck > 40) {
            this.jammed(move);
            this.blame(move, "застрял перед прыжком");
            this.carryOn("застрял перед прыжком");
        }
    }

    private void jammed(Move move) {
        boolean here;
        BlockPos where = this.getBlockPos();
        double floor = Terrain.footHeight((BlockView)this.getWorld(), where);
        double from = Terrain.footHeight((BlockView)this.getWorld(), move.from());
        double to = Terrain.footHeight((BlockView)this.getWorld(), move.to());
        double rise = to - floor;
        double dx = (double)move.to().getX() + 0.5 - this.getX();
        double dz = (double)move.to().getZ() + 0.5 - this.getZ();
        double gap = Math.sqrt(dx * dx + dz * dz);
        double speed = this.getVelocity().horizontalLength();
        boolean bl = here = where.getX() == move.from().getX() && where.getZ() == move.from().getZ();
        Object why = !here ? "он не в клетке, из которой ход планировался — стоит в " + where.toShortString() : (rise > 1.25 ? String.format("подъём %.2f, а прыжок берёт %.2f — не допрыгнуть", rise, 1.25) : (this.horizontalCollision ? "упёрся в стену и продолжает толкаться" : (speed < 0.01 ? "стоит на месте, но ни во что не упёрся — его держит что-то ещё" : "идёт, но не приближается — цель хода недостижима с этого места")));
        McFriend.LOGGER.info(this.ярлык() + "Ходок: ЗАСТРЯЛ на ходу {} из {} | {} {} -> {}", new Object[]{this.step, this.route.size(), move.kind(), move.from().toShortString(), move.to().toShortString()});
        McFriend.LOGGER.info("   где он:     {} = клетка {}", String.format("%.2f, %.2f, %.2f", this.getX(), this.getY(), this.getZ()), where.toShortString());
        McFriend.LOGGER.info("   полы:       под ним {} | у начала хода {} | у цели {}", new Object[]{String.format("%.2f", floor), String.format("%.2f", from), String.format("%.2f", to)});
        McFriend.LOGGER.info("   подъём:     {} | переступает {} | прыжок берёт {}", new Object[]{String.format("%+.2f", rise), String.format("%.2f", this.getAttributeValue(EntityAttributes.GENERIC_STEP_HEIGHT)), String.format("%.2f", 1.25)});
        McFriend.LOGGER.info("   ход:        до цели {} | скорость {} | земля {} | упёрся {}", new Object[]{String.format("%.2f", gap), String.format("%.3f", speed), this.isOnGround(), this.horizontalCollision});
        McFriend.LOGGER.info("   ВЫВОД:      {}", why);
    }

    private double approach(Move move, double dx, double dz) {
        if (this.glide() < 1.0) {
            return 0.0;
        }
        if (this.step < this.route.size() - 1) {
            return 1.0;
        }
        if (move.kind() == Move.Kind.JUMP) {
            return 1.0;
        }
        double gap = Math.sqrt(dx * dx + dz * dz);
        if (gap >= 0.9) {
            return 1.0;
        }
        double part = (gap - 0.45) / 0.45;
        return MathHelper.clamp((double)(0.5 + 0.5 * part), (double)0.5, (double)1.0);
    }

    private double glide() {
        if (!this.isOnGround() || this.isTouchingWater() || this.route.isEmpty()) {
            return 1.0;
        }
        double friction = this.getWorld().getBlockState(this.getVelocityAffectingPos()).getBlock().getSlipperiness();
        if (friction <= 0.61) {
            return 1.0;
        }
        double keep = friction * 0.91;
        double[] stop = this.nextStop();
        if (stop == null) {
            return 1.0;
        }
        double allowed = stop[1] + stop[0] * (1.0 - keep) / keep;
        double speed = this.getVelocity().horizontalLength();
        return speed > allowed ? 0.0 : 1.0;
    }

    private double[] nextStop() {
        double lastX = this.getX();
        double lastZ = this.getZ();
        double along = 0.0;
        for (int i = this.step; i < this.route.size() && i < this.step + 8; ++i) {
            Move move = this.route.move(i);
            if (move.kind() == Move.Kind.JUMP || move.kind() == Move.Kind.DROP) {
                return null;
            }
            Vec3d centre = Vec3d.ofBottomCenter((Vec3i)move.to());
            along += Math.sqrt((centre.x - lastX) * (centre.x - lastX) + (centre.z - lastZ) * (centre.z - lastZ));
            lastX = centre.x;
            lastZ = centre.z;
            if (along > 5.0) {
                return null;
            }
            if (i == this.route.size() - 1) {
                double[] dArray;
                if (this.next.isEmpty()) {
                    double[] dArray2 = new double[2];
                    dArray2[0] = along;
                    dArray = dArray2;
                    dArray2[1] = 0.0;
                } else {
                    dArray = null;
                }
                return dArray;
            }
            double turn = WalkerEntity.turn(move, this.route.move(i + 1));
            if (turn >= 60.0) {
                return new double[]{along, 0.03};
            }
            if (!(turn >= 25.0)) continue;
            return new double[]{along, 0.1};
        }
        return null;
    }

    private static double turn(Move one, Move two) {
        double ax = one.to().getX() - one.from().getX();
        double az = one.to().getZ() - one.from().getZ();
        double bx = two.to().getX() - two.from().getX();
        double bz = two.to().getZ() - two.from().getZ();
        double a = Math.sqrt(ax * ax + az * az);
        double b = Math.sqrt(bx * bx + bz * bz);
        if (a < 1.0E-6 || b < 1.0E-6) {
            return 0.0;
        }
        double cos = MathHelper.clamp((double)((ax * bx + az * bz) / (a * b)), (double)-1.0, (double)1.0);
        return Math.toDegrees(Math.acos(cos));
    }

    private void lookAhead() {
        if (this.route.isEmpty() || this.route.reached()) {
            return;
        }
        if (this.thinking != null || !this.next.isEmpty()) {
            return;
        }
        McFriend.LOGGER.info(this.ярлык() + "Ходок: кусок кончается ({} из {}) — считаю продолжение от {}", new Object[]{this.step, this.route.size(), this.route.target(this.route.size() - 1).toShortString()});
        this.begin(this.running, "продолжение", false, true);
    }

    private void unfinished(Set<BlockPos> gone, Set<BlockPos> put, Set<BlockPos> dry) {
        if (this.route == null || this.route.isEmpty()) {
            return;
        }
        ArrayList<BlockPos> breaks = new ArrayList<BlockPos>();
        boolean lays = this.body().laying().state() != null;
        for (int i = Math.max(0, this.step); i < this.route.size(); ++i) {
            Move move = this.route.move(i);
            if (move.kind() == Move.Kind.DRY_SHAFT) {
                gone.addAll(move.breaks());
                put.addAll(Moves.shaftWalls((BlockView)this.getWorld(), move.from()));
                dry.add(move.from().toImmutable());
                dry.add(move.from().up().toImmutable());
                continue;
            }
            breaks.clear();
            Moves.broken((BlockView)this.getWorld(), move.from(), move.to(), this.getHeight(), this.getWidth(), move.kind(), breaks);
            gone.addAll(breaks);
            BlockPos block = Moves.placed(move);
            if (block == null || !lays) continue;
            put.add(block.toImmutable());
        }
    }

    private void arrived() {
        if (this.fleeing) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: отошёл от опасности в {}", this.getBlockPos().toShortString());
            this.calm();
            return;
        }
        if (this.route.reached()) {
            if (this.выходНаверх != null && !this.наверхПоход) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: выбрался наверх в {} — теперь к цели {}", this.выходНаверх.toShortString(), (this.goal == null ? this.getBlockPos() : this.goal).toShortString());
                this.выходНаверх = null;
                this.closest = Double.MAX_VALUE;
                this.fruitless = 0;
                this.replan();
                return;
            }
            McFriend.LOGGER.info(this.ярлык() + "Ходок: дошёл до {}", (this.goal == null ? this.getBlockPos() : this.goal).toShortString());
            this.stop();
            return;
        }
        this.carryOn("маршрут кончился, до цели не дошёл");
    }

    protected boolean плывётПоДелу() {
        return this.плытьПоневоле;
    }

    /**
     * Ближайший «свой» игрок. У Бори это только хозяин: в мультиплеере
     * другие игроки не должны уводить его с задания.
     */
    public PlayerEntity свойРядом(double радиус) {
        return this.getWorld().getClosestPlayer(this.getX(), this.getY(), this.getZ(), радиус,
            кто -> !кто.isSpectator() && кто.isAlive());
    }

    /** Плывём потому, что берега рядом нет, а не по задаче. */
    protected final boolean плывуПоневоле() {
        return this.плытьПоневоле;
    }

    public boolean fleeing() {
        return this.fleeing;
    }

    protected Danger злыеРядом() {
        return Danger.NONE;
    }

    private boolean злойБлизко() {
        return СПОСОБ_ЗЛЫЕ >= 6 && this.age - this.злойДоТик <= 10 && this.злойДо < 16.0;
    }

    private void угроза() {
        int вход;
        long сейчас;
        Danger злые;
        block15: {
            double доМеня;
            boolean сЗемли;
            block14: {
                if (СПОСОБ_ЗЛЫЕ < 3 || this.fleeing || this.goal == null || this.выбираюсь > 0 || this.getWorld().isClient || this.age % 5 != 0) {
                    return;
                }
                сЗемли = !this.leaping && (this.isOnGround() || this.isTouchingWater());
                Danger danger = злые = this.объезжатьЗлых() ? this.злыеРядом() : Danger.NONE;
                if (!злые.есть()) {
                    this.сменаНаХоду = false;
                    return;
                }
                сейчас = this.getWorld().getTime();
                BlockPos тут = this.getBlockPos();
                доМеня = злые.дальность(тут);
                boolean идёт = !this.route.isEmpty() && this.step < this.route.size();
                this.злойДо = доМеня;
                this.злойДоТик = this.age;
                if (!идёт) {
                    if (this.rejoinAt < 0 && сЗемли) {
                        double d = СПОСОБ_ЗЛЫЕ >= 6 ? 10.0 : 16.0;
                        if (доМеня < d && сейчас - this.отбегВ >= 20L) {
                            this.отбег(злые, доМеня);
                        }
                    }
                    return;
                }
                if (this.rejoinAt >= 0) {
                    return;
                }
                вход = -1;
                double тревога = СПОСОБ_ЗЛЫЕ >= 6 ? 10.0 : 16.0;
                for (int i = this.step; i < this.route.size(); ++i) {
                    double д = злые.дальность(this.route.target(i));
                    if (!(д < тревога) || !(д < доМеня - 1.0)) continue;
                    вход = i;
                    break;
                }
                if (вход < 0 || this.объездИдёт) {
                    return;
                }
                if (СПОСОБ_ЗЛЫЕ == 3) break block14;
                if (вход != this.step) break block15;
                double d = злые.дальность(this.route.target(this.step));
                double d2 = СПОСОБ_ЗЛЫЕ >= 6 ? 6.0 : 8.0;
                if (!(d < d2)) break block15;
            }
            if (сЗемли && сейчас - this.отбегВ >= 20L) {
                this.отбег(злые, доМеня);
            }
            return;
        }
        int выход = -1;
        for (int i = вход + 1; i < this.route.size(); ++i) {
            if (!(злые.дальность(this.route.target(i)) >= 20.0)) continue;
            выход = i;
            break;
        }
        if (сейчас - this.объездВ < (long)(выход < 0 ? 60 : 10)) {
            return;
        }
        this.объезд(вход, выход, сейчас);
    }

    protected boolean объезжатьЗлых() {
        return true;
    }

    private void сменуДорогиСбросить() {
        this.объездИдёт = false;
        this.объездХвост = List.of();
        this.своя = List.of();
        this.ждуСвою = false;
    }

    private void объезд(int вход, int выход, long сейчас) {
        int резать;
        int n = резать = СПОСОБ_ЗЛЫЕ >= 6 ? Math.max(this.step, Math.min(вход - 1, this.step + 3)) : this.step;
        if (СПОСОБ_ЗЛЫЕ >= 6) {
            Danger злые = this.злыеРядом();
            while (резать > this.step && злые.дальность(this.route.target(резать)) < 14.0) {
                --резать;
            }
        }
        BlockPos от = this.route.target(резать);
        BlockPos куда = выход < 0 ? null : this.route.target(выход);
        this.объездХвост = выход < 0 ? List.of() : List.copyOf(this.route.moves().subList(выход + 1, this.route.size()));
        this.объездДошёлБы = выход >= 0 && this.route.reached();
        this.объездДоСвоей = выход >= 0;
        this.объездИдёт = true;
        this.объездВ = сейчас;
        this.сменаНаХоду = true;
        ++this.объездов;
        McFriend.LOGGER.info(this.ярлык() + "Ходок: злой у дороги (ход {} из {}) — объезд на ходу от {} {}", new Object[]{вход + 1, this.route.size(), от.toShortString(), куда == null ? "до цели: за злым своей дороги нет" : "до своей дороги в " + куда.toShortString()});
        this.next = Route.NONE;
        this.route = new Route(List.copyOf(this.route.moves().subList(0, резать + 1)), false, this.route.visited(), false, this.route.clipped());
        this.closest = Double.MAX_VALUE;
        this.fruitless = 0;
        this.ближеТик = сейчас;
        if (куда != null) {
            this.begin(this.running, "объезд", false, true, от, куда);
        } else {
            this.begin(this.running, "объезд до цели", false, true);
        }
    }

    private void отбег(Danger злые, double доМеня) {
        boolean считается;
        long сейчас;
        this.отбегВ = сейчас = this.getWorld().getTime();
        long начал = System.nanoTime();
        Route прочь = Escape.find((BlockView)this.getWorld(), this.getBlockPos(), this.body(), злые, СПОСОБ_ЗЛЫЕ >= 6 ? 16 : 22, 26, 2500);
        double мс = (double)(System.nanoTime() - начал) / 1000000.0;
        TickMeter.searched(мс);
        if (прочь.moves().isEmpty()) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: злой в {} бл, а отбежать некуда", String.format(Locale.ROOT, "%.0f", доМеня));
            return;
        }
        boolean идёт = !this.route.isEmpty() && this.step < this.route.size();
        boolean bl = считается = СПОСОБ_ЗЛЫЕ >= 5 && !идёт && this.thinking != null && this.rejoinAt < 0 && !this.объездИдёт;
        if (СПОСОБ_ЗЛЫЕ >= 5 && !считается) {
            if (this.объездИдёт) {
                this.своя = this.объездХвост;
                this.свояДошла = this.объездДошёлБы;
            } else if (идёт) {
                ArrayList<Move> остаток = new ArrayList<Move>(this.route.moves().subList(Math.min(this.step + 1, this.route.size()), this.route.size()));
                boolean дошла = this.route.reached();
                if (!this.next.isEmpty()) {
                    остаток.addAll(this.next.moves());
                    дошла = this.next.reached();
                }
                this.своя = List.copyOf(остаток);
                this.свояДошла = дошла;
            }
        } else if (СПОСОБ_ЗЛЫЕ < 5) {
            this.своя = List.of();
        }
        if (!считается && this.thinking != null) {
            this.thinking.drop();
            this.thinking = null;
        }
        this.ждуСвою = считается;
        this.rejoinAt = -1;
        this.stopDigging();
        this.объездИдёт = false;
        this.объездХвост = List.of();
        this.сменаНаХоду = true;
        ++this.отбегов;
        this.route = new Route(прочь.moves(), false, прочь.visited(), false, 0);
        this.next = Route.NONE;
        this.ждуЗапасС = -1;
        this.step = 0;
        this.stuck = 0;
        this.traced = 0;
        this.closest = Double.MAX_VALUE;
        this.fruitless = 0;
        this.ближеТик = сейчас;
        this.running = true;
        this.applyDefaultSpeed();
        McFriend.LOGGER.info(this.ярлык() + "Ходок: злой в {} бл — отбегаю в {} ({} ходов; отбег сосчитан за {} мс в тике, клеток {}), {}", new Object[]{String.format(Locale.ROOT, "%.0f", доМеня), (this.route.isEmpty() ? this.getBlockPos() : this.route.target(this.route.size() - 1)).toShortString(), this.route.size(), String.format(Locale.ROOT, "%.1f", мс), прочь.visited(), считается ? "дорога к цели считается дальше — вернусь на неё" : (!this.своя.isEmpty() ? "потом на свою дорогу" : "дорогу к цели считаю оттуда")});
        if (считается) {
            return;
        }
        if (!this.своя.isEmpty() && this.вернуться()) {
            return;
        }
        this.begin(true, "от злого", false, true);
    }

    private boolean вернуться() {
        if (this.своя.isEmpty() || this.goal == null) {
            return false;
        }
        Danger злые = this.злыеРядом();
        boolean идёт = !this.route.isEmpty() && this.step < this.route.size();
        BlockPos от = идёт ? this.route.target(this.route.size() - 1) : this.standingCell();
        int куда = -1;
        double лучше = Double.MAX_VALUE;
        for (int i = 0; i < this.своя.size(); ++i) {
            double д;
            BlockPos клетка = this.своя.get(i).to();
            if (злые.есть() && злые.дальность(клетка) < 20.0 || !((д = Math.sqrt(клетка.getSquaredDistance((Vec3i)от))) <= лучше)) continue;
            лучше = д;
            куда = i;
        }
        if (куда < 0) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: вся своя дорога у злых ({} ходов) — считаю новую", this.своя.size());
            this.своя = List.of();
            return false;
        }
        BlockPos клетка = this.своя.get(куда).to();
        McFriend.LOGGER.info(this.ярлык() + "Ходок: на свою дорогу — от {} до её хода {} из {} в {} ({} бл)", new Object[]{от.toShortString(), куда + 1, this.своя.size(), клетка.toShortString(), String.format(Locale.ROOT, "%.0f", лучше)});
        this.объездХвост = List.copyOf(this.своя.subList(куда + 1, this.своя.size()));
        this.объездДошёлБы = this.свояДошла;
        this.объездДоСвоей = true;
        this.объездИдёт = true;
        this.объездВ = this.getWorld().getTime();
        this.сменаНаХоду = true;
        this.next = Route.NONE;
        if (!идёт) {
            this.ждуЗапасС = this.age;
        }
        this.begin(true, "на свою дорогу", false, true, от, клетка);
        return true;
    }

    protected void fled() {
    }

    private void instinct() {
        boolean going;
        if (++this.heatAge >= 4) {
            this.heatAge = 0;
            this.heat = Heat.of((BlockView)this.getWorld());
        }
        if (this.fleeing) {
            if (!this.route.isEmpty()) {
                return;
            }
            if (this.thinking != null) {
                this.thinking.drop();
                this.thinking = null;
            }
            this.calm();
        }
        int here = this.heat.body(this.getBlockPos());
        boolean bl = going = !this.route.isEmpty() || this.thinking != null;
        if (this.isInLava() || here == 0) {
            this.flee(this.isInLava() ? "в лаве" : "огонь в самой клетке");
            return;
        }
        if (this.наКостре()) {
            this.flee(new Campfires((BlockView)this.getWorld()), 1, "стоит на костре");
            return;
        }
        if (!going && here < 3) {
            this.flee("огонь ближе трёх клеток");
            return;
        }
        // В воде, но почти не двигаюсь — значит не плыву, а застрял (например,
        // меня столкнули в пруд). Тогда ищем берег, даже если есть маршрут:
        // иначе «строит маршрут» висит вечно, а Боря не вылезает (issue #5).
        boolean застрялВВоде = false;
        if (this.isTouchingWater()) {
            Vec3d v = this.getVelocity();
            if (v.x * v.x + v.z * v.z < 0.0025) {
                if (this.вВодеС < 0) {
                    this.вВодеС = this.age;
                }
                застрялВВоде = this.age - this.вВодеС > 60;
            } else {
                this.вВодеС = -1L;
            }
        } else {
            this.вВодеС = -1L;
        }
        if ((!going || застрялВВоде) && this.water()) {
            return;
        }
        if (going && this.flooded()) {
            return;
        }
        if (this.goal != null && !this.route.isEmpty() && this.getWorld().getTime() - this.heatReplanAt >= 20L) {
            BlockPos hot = this.aheadHot();
            if (hot != null && this.heatReplanCell != null && hot.getSquaredDistance((Vec3i)this.heatReplanCell) <= 4.0 && this.getWorld().getTime() - this.heatReplanAt < 200L) {
                if (!this.heatSameSaid) {
                    this.heatSameSaid = true;
                    McFriend.LOGGER.info(this.ярлык() + "Ходок: у огня {} обхода нет — иду той же дорогой", hot.toShortString());
                }
            } else if (hot != null) {
                this.heatReplanAt = this.getWorld().getTime();
                this.heatReplanCell = hot.toImmutable();
                this.heatSameSaid = false;
                ++обходовОгня;
                McFriend.LOGGER.info(this.ярлык() + "Ходок: на пути огонь у {} — ищу дорогу в обход", hot.toShortString());
                this.replan();
            }
        }
    }

    private boolean наКостре() {
        Box тело = this.getBoundingBox().contract(0.001);
        for (BlockPos клетка : BlockPos.iterate((BlockPos)BlockPos.ofFloored((double)тело.minX, (double)тело.minY, (double)тело.minZ), (BlockPos)BlockPos.ofFloored((double)тело.maxX, (double)Math.min(тело.maxY, тело.minY + 1.0), (double)тело.maxZ))) {
            if (!Terrain.litCampfire(this.getWorld().getBlockState(клетка))) continue;
            return true;
        }
        return false;
    }

    private BlockPos aheadHot() {
        int last = Math.min(this.route.size(), this.step + 6);
        for (int i = this.step; i < last; ++i) {
            BlockPos cell = this.route.target(i);
            if (this.heat.body(cell) > 1) continue;
            return cell;
        }
        return null;
    }

    private boolean water() {
        if (this.isTouchingWater()) {
            boolean отошёл;
            if (this.плывётПоДелу()) {
                return false;
            }
            long сейчас = this.getWorld().getTime();
            if (сейчас < this.берегИскатьВ) {
                return false;
            }
            Hazard wet = Flood.wet((BlockView)this.getWorld());
            final Danger злые = this.злыеРядом();
            Hazard простоВода = wet;
            if (злые.есть()) {
                final Hazard вода = wet;
                wet = new Hazard(){

                    @Override
                    public int body(BlockPos feet) {
                        return вода.body(feet) >= 1 && злые.дальность(feet) >= 8.0 ? 1 : 0;
                    }

                    @Override
                    public double toll(BlockPos feet, double walkCost) {
                        return вода.toll(feet, walkCost) + злые.toll(feet, walkCost);
                    }
                };
            }
            Snapshot снимок = Snapshot.around(this.getWorld(), this.getBlockPos(), 42);
            Set<Router.Leap> нельзя = Moves.ВОДА_ЧИНИТЬ ? this.banned() : Set.of();
            Route берег = Escape.find(снимок, this.getBlockPos(), this.body(), wet, 1, 40, 6000, нельзя);
            if (берег.moves().isEmpty() && злые.есть()) {
                берег = Escape.find(снимок, this.getBlockPos(), this.body(), простоВода, 1, 40, 6000, нельзя);
            }
            if (!(отошёл = this.flee(берег, "в воде — выбираюсь на сушу"))) {
                this.берегИскатьВ = сейчас + 20L;
                // Берега в радиусе 40 блоков нет — это океан. Раньше Боря
                // просто висел на воде и ждал игрока. Теперь плывём сами:
                // к ближайшему игроку или вперёд по курсу.
                if (берег.moves().isEmpty() && сейчас >= this.уплытьИскатьВ) {
                    this.уплытьИскатьВ = сейчас + 40L;
                    BlockPos куда = this.кудаПлыть();
                    this.плытьПоневоле = true;
                    if (куда != null && this.WalkTo(куда)) {
                        McFriend.LOGGER.info(this.ярлык() + "Ходок: берега нет — плыву к {}", куда.toShortString());
                        return true;
                    }
                    this.плытьПоневоле = false;
                }
            }
            return отошёл;
        }
        this.плытьПоневоле = false;
        this.уплытьИскатьВ = 0L;
        this.берегИскатьВ = 0L;
        this.refreshFlood();
        if (this.flood.flowing() && this.flood.body(this.getBlockPos()) <= 1) {
            return this.flee(this.flood, 3, "рядом разливается вода");
        }
        return false;
    }

    /** Куда плыть, если берега рядом нет: к игроку, иначе вперёд по курсу. */
    private BlockPos кудаПлыть() {
        PlayerEntity ты = this.свойРядом(128.0);
        if (ты != null) {
            return ты.getBlockPos();
        }
        Vec3d v = this.getVelocity();
        double dx = -Math.sin(Math.toRadians(this.bodyYaw));
        double dz = Math.cos(Math.toRadians(this.bodyYaw));
        if (v.x * v.x + v.z * v.z > 0.0025) {
            double длина = Math.sqrt(v.x * v.x + v.z * v.z);
            dx = v.x / длина;
            dz = v.z / длина;
        }
        return BlockPos.ofFloored(this.getX() + dx * 48.0, this.getY(), this.getZ() + dz * 48.0);
    }

    private boolean flooded() {
        this.refreshFlood();
        return this.flood.flowing() && this.flood.body(this.getBlockPos()) <= 1 && this.flee(this.flood, 3, "на пути разливается вода");
    }

    private void refreshFlood() {
        World world;
        if (++this.floodAge >= 4 && (world = this.getWorld()) instanceof ServerWorld) {
            ServerWorld server = (ServerWorld)world;
            this.floodAge = 0;
            this.flood = Flood.around(server, this.getBlockPos());
        }
    }

    private void flee(String why) {
        this.flee(this.heat, 5, why);
    }

    private boolean flee(Hazard hazard, int enough, String why) {
        return this.flee(Escape.find((BlockView)this.getWorld(), this.getBlockPos(), this.body(), hazard, enough), why);
    }

    private boolean flee(Route escape, String why) {
        if (escape.moves().isEmpty()) {
            if (this.getWorld().getTime() - this.nowhereAt >= 40L) {
                this.nowhereAt = this.getWorld().getTime();
                McFriend.LOGGER.info(this.ярлык() + "Ходок: ОПАСНО — {}, а отойти некуда", why);
            }
            return false;
        }
        if (this.goal != null && this.orderedBy != null) {
            this.resumeGoal = this.goal;
            this.resumeOwner = this.orderedBy;
        }
        if (this.thinking != null) {
            this.thinking.drop();
            this.thinking = null;
        }
        this.leaping = false;
        this.stopDigging();
        this.rejoinAt = -1;
        this.fleeing = true;
        this.goal = escape.moves().get(escape.moves().size() - 1).to();
        this.route = escape;
        this.next = Route.NONE;
        this.step = 0;
        this.stuck = 0;
        this.running = true;
        this.applyDefaultSpeed();
        this.fled();
        McFriend.LOGGER.info(this.ярлык() + "Ходок: ОПАСНО — {}, отхожу в {} ({} ходов)", new Object[]{why, this.goal.toShortString(), escape.moves().size()});
        return true;
    }

    private BlockPos cooler(BlockPos destination) {
        Heat around = Heat.of((BlockView)this.getWorld());
        if (around.body(destination) >= 3) {
            return destination;
        }
        Route aside = Escape.find((BlockView)this.getWorld(), destination, this.body(), around);
        return aside.moves().isEmpty() ? destination : aside.moves().get(aside.moves().size() - 1).to();
    }

    private void calm() {
        this.fleeing = false;
        BlockPos goal = this.resumeGoal;
        UUID owner = this.resumeOwner;
        this.resumeGoal = null;
        this.resumeOwner = null;
        this.stop();
        if (goal != null) {
            PlayerEntity who = owner == null ? null : this.getWorld().getPlayerByUuid(owner);
            McFriend.LOGGER.info(this.ярлык() + "Ходок: продолжаю путь к {}", goal.toShortString());
            this.sendTo(goal, who);
        }
    }

    private double maxLeap() {
        Moves.Body body = this.body();
        return Math.max(1.0 / body.walkCost(), Moves.airSpeed(body));
    }

    private boolean mustBrake(double ux, double uz) {
        double nz;
        if (this.step + 1 >= this.route.size()) {
            return true;
        }
        Move next = this.route.move(this.step + 1);
        double nx = next.to().getX() - next.from().getX();
        double len = Math.sqrt(nx * nx + (nz = (double)(next.to().getZ() - next.from().getZ())) * nz);
        if (len < 1.0E-4) {
            return true;
        }
        return nx / len * ux + nz / len * uz < 0.7;
    }

    private void crash(Move move) {
        double planned;
        ++this.счёт.врезался;
        Box box = this.getBoundingBox().expand(0.02, 0.0, 0.02);
        ArrayList<BlockPos> touched = new ArrayList<BlockPos>(2);
        block0: for (BlockPos cell : BlockPos.iterate((BlockPos)BlockPos.ofFloored((double)box.minX, (double)box.minY, (double)box.minZ), (BlockPos)BlockPos.ofFloored((double)box.maxX, (double)box.maxY, (double)box.maxZ))) {
            BlockState state = this.getWorld().getBlockState(cell);
            VoxelShape shape = state.getCollisionShape((BlockView)this.getWorld(), cell);
            if (shape.isEmpty()) continue;
            for (Box part : shape.getBoundingBoxes()) {
                if (!part.offset(cell).intersects(box)) continue;
                touched.add(cell.toImmutable());
                continue block0;
            }
        }
        ArrayList<BlockPos> paid = new ArrayList<BlockPos>(6);
        Moves.broken((BlockView)this.getWorld(), move.from(), move.to(), this.getHeight(), this.getWidth(), move.kind(), paid);
        BlockPos guilty = null;
        boolean known = false;
        for (BlockPos cell : touched) {
            if (paid.contains(cell)) {
                guilty = cell;
                known = true;
                break;
            }
            if (guilty != null) continue;
            guilty = cell;
        }
        Vec3d from = Vec3d.ofBottomCenter((Vec3i)move.from());
        double offX = this.getX() - from.x;
        double offZ = this.getZ() - from.z;
        double along = offX * this.leapX + offZ * this.leapZ;
        double side = -offX * this.leapZ + offZ * this.leapX;
        double takeoff = Terrain.footHeight((BlockView)this.getWorld(), move.from());
        double landing = Terrain.footHeight((BlockView)this.getWorld(), move.to());
        double flat = Math.sqrt(from.squaredDistanceTo(Vec3d.ofBottomCenter((Vec3i)move.to())));
        double air = move.kind() == Move.Kind.DROP ? Moves.fallTicks(takeoff - landing) : Moves.jumpTicks(landing - takeoff);
        double d = planned = air <= 0.0 ? 0.0 : flat / air;
        String why = guilty == null ? "коробка ни во что не упирается — упёрся кто-то другой, не блок" : (known ? "план ЗНАЛ про эту клетку и заплатил за снос, а руки её не сломали" : (this.getY() < takeoff - 0.01 ? String.format("дуга ушла ниже пола отрыва на %.2f — коридор туда не смотрит", takeoff - this.getY()) : (Math.abs(side) > (double)this.getWidth() / 2.0 ? String.format("снесло вбок на %.2f, а коридор щупал полосу шириной %.2f", Math.abs(side), Float.valueOf(this.getWidth())) : "ни одна из известных причин не подходит")));
        McFriend.LOGGER.info(this.ярлык() + "Ходок: УДАР на тике {} | ход {} {} -> {}", new Object[]{this.airTicks, move.kind(), move.from().toShortString(), move.to().toShortString()});
        McFriend.LOGGER.info("   задел:      {}", (touched.isEmpty() ? "ничего" : (touched).toString()));
        if (guilty != null) {
            McFriend.LOGGER.info("   это:        {} | в коридоре: {}", this.getWorld().getBlockState(guilty).getBlock().getName().getString(), (known ? "ДА" : "нет"));
        }
        McFriend.LOGGER.info("   где он:     {} | вбок {} | прошёл {} из {}", new Object[]{String.format("%.2f, %.2f, %.2f", this.getX(), this.getY(), this.getZ()), String.format("%+.2f", side), String.format("%.2f", along), String.format("%.2f", flat)});
        McFriend.LOGGER.info("   высота:     ноги {} | пол отрыва {} | пол посадки {}", new Object[]{String.format("%.2f", this.getY()), String.format("%.2f", takeoff), String.format("%.2f", landing)});
        McFriend.LOGGER.info("   скорость:   оторвался {} | план закладывал {}", String.format("%.3f", this.launchSpeed), String.format("%.3f", planned));
        McFriend.LOGGER.info("   ВЫВОД:      {}", why);
    }

    private void afloat(Move move) {
        if (this.reached(this.route.target(this.step))) {
            ++this.step;
            this.stuck = 0;
            if (this.step >= this.route.size()) {
                this.arrived();
            }
            return;
        }
        if (this.getY() < Terrain.footHeight((BlockView)this.getWorld(), move.from()) - 0.5) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: сорвался в воду с {} перед прыжком, пересчитываю", move.from().toShortString());
            this.blame(move, "сорвался в воду перед прыжком");
            this.carryOn("сорвался в воду перед прыжком");
            return;
        }
        if (move.kind() == Move.Kind.DROP) {
            this.drive(move);
            return;
        }
        if (++this.stuck > 40) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: из воды не прыгнуть на {}, пересчитываю", move.to().toShortString());
            this.blame(move, "прыжок из воды");
            this.carryOn("прыжок из воды");
        }
    }

    private void leap(Move move) {
        this.ногиВелиТик = this.age;
        Vec3d landing = Vec3d.ofBottomCenter((Vec3i)move.to());
        double dx = landing.x - this.getX();
        double dz = landing.z - this.getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        if (!this.leaping) {
            boolean crooked;
            if (!this.isOnGround()) {
                if (this.isTouchingWater() || this.isInLava()) {
                    this.afloat(move);
                }
                return;
            }
            if (move.kind() == Move.Kind.DROP && this.reached(this.route.target(this.step))) {
                ++this.step;
                this.stuck = 0;
                if (this.step >= this.route.size()) {
                    this.arrived();
                }
                return;
            }
            Vec3d from = Vec3d.ofBottomCenter((Vec3i)move.from());
            if (this.getY() < Terrain.footHeight((BlockView)this.getWorld(), move.from()) - 0.5) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: сорвался с {} перед прыжком, пересчитываю", move.from().toShortString());
                this.blame(move, "сорвался с кромки перед прыжком");
                this.carryOn("сорвался с кромки перед прыжком");
                return;
            }
            double lineX = landing.x - from.x;
            double lineZ = landing.z - from.z;
            double lineLen = Math.sqrt(lineX * lineX + lineZ * lineZ);
            double ux = lineLen < 1.0E-4 ? 0.0 : lineX / lineLen;
            double uz = lineLen < 1.0E-4 ? 0.0 : lineZ / lineLen;
            double offX = this.getX() - from.x;
            double offZ = this.getZ() - from.z;
            double along = offX * ux + offZ * uz;
            double side = -offX * uz + offZ * ux;
            double edge = Terrain.footingReach((BlockView)this.getWorld(), move.from(), ux, uz) + (double)this.getWidth() / 2.0 - 0.1 - this.maxLeap();
            edge = Math.max(0.0, edge);
            double rise = Terrain.footHeight((BlockView)this.getWorld(), move.to()) - this.getY();
            boolean sliding = move.kind() == Move.Kind.DROP;
            double air = Math.ceil(sliding ? Moves.fallTicks(-rise) : Moves.jumpTicks(rise));
            double ceiling = sliding ? 1.0 / this.body().walkCost() : this.maxLeap();
            boolean enough = flat <= air * ceiling * 0.9;
            boolean bl = crooked = Math.abs(side) > 0.15;
            if ((crooked || !enough) && along < edge) {
                double aimX = from.x + ux * edge;
                double aimZ = from.z + uz * edge;
                this.getMoveControl().moveTo(aimX, from.y, aimZ, 1.0);
                Vec3d кромка = new Vec3d(aimX, from.y + (double)this.getStandingEyeHeight(), aimZ);
                Vec3d глазаСейчас = this.getEyePos();
                if (кромка.distanceTo(глазаСейчас) < 3.0) {
                    кромка = new Vec3d(глазаСейчас.x + ux * 3.0, кромка.y, глазаСейчас.z + uz * 3.0);
                }
                if (!this.глядетьГлазами(кромка, false)) {
                    this.getLookControl().lookAt(кромка.x, кромка.y, кромка.z);
                }
                this.trace("К КРОМКЕ до неё " + String.format("%.2f", edge - along), flat);
                return;
            }
            double need = flat / air;
            double have = this.getVelocity().horizontalLength();
            double landRoom = Math.max(0.0, Terrain.footingReach((BlockView)this.getWorld(), move.to(), ux, uz) + (double)this.getWidth() / 2.0 - 0.1);
            double roomy = (flat + landRoom) / air;
            double speed = flat < 1.0E-4 ? 0.0 : MathHelper.clamp((double)Math.min(Math.max(need, have), roomy), (double)0.15, (double)ceiling);
            float yaw = (float)(MathHelper.atan2((double)dz, (double)dx) * 57.29577951308232) - 90.0f;
            this.setYaw(yaw);
            this.setBodyYaw(yaw);
            if (!this.глядетьГлазами(this.getEyePos().add(Vec3d.fromPolar((float)0.0f, (float)yaw).multiply(4.0)), false)) {
                this.headYaw = yaw;
            }
            this.setVelocity(flat < 1.0E-4 ? 0.0 : dx / flat * speed, sliding ? this.getVelocity().y : 0.42, flat < 1.0E-4 ? 0.0 : dz / flat * speed);
            this.velocityDirty = true;
            this.leaping = true;
            this.airTicks = 0;
            this.leftGround = false;
            this.crashed = false;
            this.launchSpeed = speed;
            if (sliding) {
                ++this.счёт.сходов;
            } else {
                ++this.счёт.прыжков;
            }
            this.braking = this.mustBrake(ux, uz);
            this.leapX = flat < 1.0E-4 ? 0.0 : dx / flat;
            this.leapZ = flat < 1.0E-4 ? 0.0 : dz / flat;
            this.trace("ОТРЫВ", flat);
            McFriend.LOGGER.info("Ходок: ОТРЫВ {} -> {} | мимо середины {} | вбок {} | лететь {} | скорость {} | полёт {} тиков (было бы 11,0) | тормоз={}", new Object[]{move.from().toShortString(), move.to().toShortString(), String.format("%+.3f", along), String.format("%+.3f", side), String.format("%.2f", flat), String.format("%.3f", speed), String.format("%.1f", air), this.braking});
            return;
        }
        ++this.airTicks;
        this.trace("полёт", flat);
        if (!this.isOnGround()) {
            this.leftGround = true;
        }
        if ((this.isOnGround() || this.isTouchingWater()) && this.airTicks > 2 && this.leftGround) {
            this.leaping = false;
            this.crashed = false;
            if (flat < 0.75) {
                ++this.step;
                this.stuck = 0;
                if (this.step >= this.route.size()) {
                    this.arrived();
                }
            } else {
                ++this.счёт.промахов;
                McFriend.LOGGER.info(this.ярлык() + "Ходок: промахнулся мимо {}, не долетел {} бл", move.to().toShortString(), String.format("%.1f", flat));
                this.missed = move;
                this.blame(move, "промахнулся мимо посадки");
                if (!this.rejoin()) {
                    this.carryOn("промахнулся мимо посадки");
                }
            }
            return;
        }
        if (this.airTicks > 40) {
            ++this.счёт.завис;
            this.leaping = false;
            McFriend.LOGGER.info(this.ярлык() + "Ходок: завис в воздухе, пересчитываю");
            this.carryOn("завис в воздухе");
            return;
        }
        if (this.horizontalCollision && !this.crashed) {
            this.crashed = true;
            this.crash(move);
            return;
        }
        if (this.crashed) {
            return;
        }
        double ahead = dx * this.leapX + dz * this.leapZ;
        if (ahead > 1.0E-4) {
            double speed = this.braking ? Math.min(this.launchSpeed, ahead / 2.0) : this.launchSpeed;
            Vec3d velocity = this.getVelocity();
            this.setVelocity(this.leapX * speed, velocity.y, this.leapZ * speed);
        }
    }

    public boolean damage(DamageSource source, float amount) {
        if (!this.getWorld().isClient) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: УРОН {} от «{}» | здоровье {} -> {} | стоял {} | ход {} из {} | в прыжке={}", new Object[]{String.format("%.1f", Float.valueOf(amount)), source.getName(), String.format("%.1f", Float.valueOf(this.getHealth())), String.format("%.1f", Float.valueOf(Math.max(0.0f, this.getHealth() - amount))), this.getBlockPos().toShortString(), this.step, this.route.size(), this.leaping});
        }
        return super.damage(source, amount);
    }

    protected boolean hasWaterDoor() {
        return false;
    }

    private boolean отдышаться() {
        boolean пора;
        boolean можноВверх;
        int вверх;
        boolean мало;
        World level = this.getWorld();
        if (this.пузырь != null) {
            boolean цела = level.getBlockState(this.пузырь).getBlock() instanceof DoorBlock;
            if (!цела || this.getAir() >= this.getMaxAir()) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: {} в {} — иду дальше", (цела ? "отдышался" : "пузыря нет"), this.пузырь.toShortString());
                this.пузырь = null;
                this.пузырьМокро = 0;
                this.carryOn("отдышался");
                return false;
            }
            if (this.isSubmergedIn(FluidTags.WATER)) {
                if (++this.пузырьМокро > 20) {
                    McFriend.LOGGER.info(this.ярлык() + "Ходок: в пузыре {} голова в воде (воздуха {}) — пузырь не вышел, решаю заново", this.пузырь.toShortString(), this.getAir());
                    this.пузырь = null;
                    this.пузырьМокро = 0;
                    return false;
                }
            } else {
                this.пузырьМокро = 0;
            }
            this.держаться();
            return true;
        }
        if (!this.hasWaterDoor()) {
            return false;
        }
        if (this.доПолного) {
            if (this.getAir() >= this.getMaxAir() || this.isOnGround() && !this.isTouchingWater()) {
                this.доПолного = false;
                McFriend.LOGGER.info(this.ярлык() + "Ходок: отдышался наверху ({} из {}) — снова в путь", this.getAir(), this.getMaxAir());
                if (this.goal != null) {
                    this.carryOn("отдышался наверху");
                }
                return false;
            }
            if (!this.упёрсяВверх()) {
                this.наверх();
                return true;
            }
        }
        if (!this.isSubmergedIn(FluidTags.WATER)) {
            this.ныряю = false;
            return false;
        }
        int воздух = this.getAir();
        BlockPos at = this.getBlockPos();
        int дно = this.доДна(at);
        boolean bl = мало = воздух < this.getMaxAir() / 3;
        if (!this.ныряю) {
            int поПути;
            int ходов = this.ходовДоПередышки();
            int n = поПути = ходов < 0 ? 1000000 : ходов * 10 + 30;
            if (дно == 0) {
                boolean впереди;
                boolean bl2 = впереди = this.step < this.route.size();
                if (мало || впереди && поПути > воздух && воздух < this.getMaxAir() - 20) {
                    return this.пузырьТут(at, воздух);
                }
                return false;
            }
            if (поПути <= воздух) {
                return false;
            }
        }
        int поверхность = level.getTime() < this.вверхЗакрыто ? -1 : this.доПоверхности(at);
        int вниз = дно < 0 ? 1000000 : this.воздухаНа(дно, 0.19);
        int n = вверх = поверхность < 0 ? 1000000 : this.воздухаНа(поверхность, 0.15);
        boolean можноВниз = вниз < 1000000 && вниз <= воздух + (this.ныряю ? 30 : 0);
        boolean bl3 = можноВверх = вверх <= воздух;
        boolean кДну = this.маршрутГлубже(at) ? можноВниз || !можноВверх && вниз < 1000000 && вниз <= вверх : вниз < вверх && (можноВниз || !можноВверх);
        int надо = кДну ? вниз : вверх;
        boolean bl4 = пора = this.ныряю || мало || надо < 1000000 && воздух <= надо + 20;
        if (!пора) {
            return false;
        }
        if (дно == 0) {
            return this.пузырьТут(at, воздух);
        }
        if (кДну) {
            if (!this.ныряю) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: воздуха {} из {}, до дна {} бл — {}, иду ко дну за пузырём", new Object[]{воздух, this.getMaxAir(), дно, можноВниз ? "успею" : "не успеть никуда, ко дну ближе"});
                this.ныряю = true;
            }
            this.кСередине();
            Vec3d v = this.getVelocity();
            this.setVelocity(v.x, Math.min(v.y, 0.0), v.z);
            this.knockDownwards();
            return true;
        }
        McFriend.LOGGER.info(this.ярлык() + "Ходок: воздуха {} из {}, до дна {}, до поверхности {} — {}, наверх и дышать до полного", new Object[]{воздух, this.getMaxAir(), дно < 0 ? "не найти" : дно + " бл", поверхность < 0 ? "не выплыть" : поверхность + " бл", можноВверх ? "ко дну не успею" : "не успеть никуда, наверх ближе"});
        this.ныряю = false;
        this.доПолного = true;
        this.всплылY = this.getY();
        this.всплылТиков = 0;
        this.наверх();
        return true;
    }

    private int воздухаНа(int блоков, double заТик) {
        return (int)Math.ceil((double)блоков / заТик) + 30;
    }

    private int ходовДоПередышки() {
        int last = Math.min(this.route.size(), this.step + 40);
        for (int i = this.step; i < last; ++i) {
            if (!this.передышка(this.route.move(i))) continue;
            return i - this.step + 1;
        }
        return -1;
    }

    private boolean маршрутГлубже(BlockPos at) {
        if (this.route.isEmpty() || this.step >= this.route.size()) {
            return this.goal != null && this.goal.getY() < at.getY();
        }
        int last = Math.min(this.route.size(), this.step + 40);
        for (int i = this.step; i < last; ++i) {
            Move move = this.route.move(i);
            if (move.to().getY() < at.getY()) {
                return true;
            }
            if (!this.передышка(move)) continue;
            return false;
        }
        return false;
    }

    private boolean передышка(Move move) {
        World level = this.getWorld();
        BlockPos head = move.to().up();
        boolean работа = switch (move.kind()) {
            case Move.Kind.DIG, Move.Kind.BRIDGE, Move.Kind.PILLAR, Move.Kind.DRY_SHAFT, Move.Kind.DOOR -> true;
            default -> false;
        };
        return работа || this.дверьСтанет(move.to()) || level.getFluidState(head).isEmpty() && level.getBlockState(head).getCollisionShape((BlockView)level, head).isEmpty();
    }

    private boolean пузырьТут(BlockPos at, int воздух) {
        if (this.getEyeY() > (double)at.getY() + 1.9) {
            this.кСередине();
            Vec3d v = this.getVelocity();
            this.setVelocity(v.x, Math.min(v.y, 0.0), v.z);
            this.knockDownwards();
            return true;
        }
        if (this.дверь(at)) {
            McFriend.LOGGER.info(this.ярлык() + "Ходок: воздуха {} из {} — дверь-пузырь в {}", new Object[]{воздух, this.getMaxAir(), at.toShortString()});
            this.ныряю = false;
            this.пузырь = at;
            this.держаться();
            return true;
        }
        this.кСередине();
        return true;
    }

    private boolean упёрсяВверх() {
        if (!this.isSubmergedIn(FluidTags.WATER) || this.getY() > this.всплылY + 0.3) {
            this.всплылY = this.getY();
            this.всплылТиков = 0;
            return false;
        }
        if (++this.всплылТиков <= 20) {
            return false;
        }
        McFriend.LOGGER.info(this.ярлык() + "Ходок: всплываю, а выше не поднимаюсь ({}, воздуха {}) — наверх тут не выплыть, ищу дно", this.getBlockPos().toShortString(), this.getAir());
        this.вверхЗакрыто = this.getWorld().getTime() + 200L;
        this.доПолного = false;
        this.всплылТиков = 0;
        return true;
    }

    private int доДна(BlockPos at) {
        World level = this.getWorld();
        for (int d = 0; d <= 64; ++d) {
            BlockPos cell = at.down(d);
            if (this.дверьСтанет(cell)) {
                return d;
            }
            if (!level.getFluidState(cell).isEmpty() || level.getBlockState(cell).isReplaceable()) continue;
            return -1;
        }
        return -1;
    }

    private int доПоверхности(BlockPos at) {
        World level = this.getWorld();
        for (int n = 0; n < 64; ++n) {
            BlockPos cell = at.up(1 + n);
            if (!level.getFluidState(cell).isEmpty()) continue;
            return level.getBlockState(cell).getCollisionShape((BlockView)level, cell).isEmpty() ? n : -1;
        }
        return -1;
    }

    private void кСередине() {
        BlockPos at = this.getBlockPos();
        this.getNavigation().stop();
        this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), 1.0);
        Vec3d v = this.getVelocity();
        this.setVelocity(MathHelper.clamp((double)(((double)at.getX() + 0.5 - this.getX()) * 0.5), (double)-0.1, (double)0.1), v.y, MathHelper.clamp((double)(((double)at.getZ() + 0.5 - this.getZ()) * 0.5), (double)-0.1, (double)0.1));
    }

    private void наверх() {
        this.кСередине();
        this.getJumpControl().setActive();
    }

    private void наПлаву() {
        if (this.isTouchingWater() && this.getFluidHeight(FluidTags.WATER) > this.getSwimHeight()) {
            this.getJumpControl().setActive();
        }
    }

    private void держаться() {
        this.getNavigation().stop();
        this.getMoveControl().moveTo(this.getX(), this.getY(), this.getZ(), 1.0);
        Vec3d v = this.getVelocity();
        this.setVelocity(0.0, Math.min(v.y, 0.0), 0.0);
    }

    private boolean дверьСтанет(BlockPos at) {
        BlockPos below;
        World level = this.getWorld();
        if (Compat.smartNpcОхраняемыйБлок(level, at) || Compat.smartNpcОхраняемыйБлок(level, at.up())) {
            return false;
        }
        return !(!level.getBlockState(below = at.down()).isSideSolidFullSquare((BlockView)level, below, Direction.UP) || !level.getBlockState(at).isReplaceable() && level.getFluidState(at).isEmpty() || !level.getBlockState(at.up()).isReplaceable() && level.getFluidState(at.up()).isEmpty());
    }

    private boolean дверь(BlockPos at) {
        World level = this.getWorld();
        if (Compat.smartNpcОхраняемыйБлок(level, at) || Compat.smartNpcОхраняемыйБлок(level, at.up())) {
            return false;
        }
        List<Box> выход = this.выходИзКлетки(at);
        for (int строго = 1; строго >= 0; --строго) {
            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockState низ = (BlockState)((BlockState)((BlockState)Blocks.OAK_DOOR.getDefaultState().with((Property)DoorBlock.FACING, (Comparable)side)).with((Property)DoorBlock.OPEN, (Comparable)Boolean.valueOf(true))).with((Property)DoorBlock.HALF, (Comparable)DoubleBlockHalf.LOWER);
                if (this.створкаЗадевает(низ, at, List.of(this.getBoundingBox().contract(0.01))) || строго == 1 && this.створкаЗадевает(низ, at, выход)) continue;
                level.setBlockState(at, низ, 3);
                level.setBlockState(at.up(), (BlockState)низ.with((Property)DoorBlock.HALF, (Comparable)DoubleBlockHalf.UPPER), 3);
                this.своиДвери.addLast(at.toImmutable());
                while (this.своиДвери.size() > 16) {
                    this.своиДвери.removeFirst();
                }
                this.swingHand(Hand.MAIN_HAND);
                level.playSound(null, at, низ.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0f, 1.0f);
                return true;
            }
        }
        return false;
    }

    private List<Box> выходИзКлетки(BlockPos at) {
        int dx = 0;
        int dz = 0;
        for (int i = this.step; i < Math.min(this.route.size(), this.step + 4) && dx == 0 && dz == 0; ++i) {
            BlockPos to = this.route.move(i).to();
            dx = Integer.signum(to.getX() - at.getX());
            dz = Integer.signum(to.getZ() - at.getZ());
        }
        if (dx == 0 && dz == 0 && this.goal != null) {
            dx = Integer.signum(this.goal.getX() - at.getX());
            dz = Integer.signum(this.goal.getZ() - at.getZ());
        }
        return this.полосыВыхода(at, dx, dz);
    }

    private List<Box> полосыВыхода(BlockPos at, int dx, int dz) {
        ArrayList<Box> зоны = new ArrayList<Box>();
        double x = at.getX();
        double y = at.getY();
        double z = at.getZ();
        double пол = (double)this.getWidth() / 2.0;
        if (dx != 0) {
            зоны.add(new Box(dx < 0 ? x : x + 1.0 - пол, y, z + 0.5 - пол, dx < 0 ? x + пол : x + 1.0, y + 2.0, z + 0.5 + пол));
        }
        if (dz != 0) {
            зоны.add(new Box(x + 0.5 - пол, y, dz < 0 ? z : z + 1.0 - пол, x + 0.5 + пол, y + 2.0, dz < 0 ? z + пол : z + 1.0));
        }
        return зоны;
    }

    private boolean створкаЗадевает(BlockState низ, BlockPos at, List<Box> коробки) {
        for (Box створка : низ.getCollisionShape((BlockView)this.getWorld(), at).offset((double)at.getX(), (double)at.getY(), (double)at.getZ()).getBoundingBoxes()) {
            Box верх = створка.offset(0.0, 1.0, 0.0);
            for (Box к : коробки) {
                if (!створка.intersects(к) && !верх.intersects(к)) continue;
                return true;
            }
        }
        return false;
    }

    private void створкуСДороги(Move move) {
        BlockPos at;
        World level = this.getWorld();
        BlockState тут = level.getBlockState(at = this.getBlockPos());
        if (!тут.isOf(Blocks.OAK_DOOR)) {
            return;
        }
        BlockPos низГде = тут.get((Property)DoorBlock.HALF) == DoubleBlockHalf.UPPER ? at.down() : at;
        BlockState низ = level.getBlockState(низГде);
        if (!низ.isOf(Blocks.OAK_DOOR) || !this.своиДвери.contains(низГде)) {
            return;
        }
        int dx = Integer.signum(move.to().getX() - at.getX());
        int dz = Integer.signum(move.to().getZ() - at.getZ());
        if (dx == 0 && dz == 0) {
            return;
        }
        List<Box> выход = this.полосыВыхода(низГде, dx, dz);
        if (!this.створкаЗадевает(низ, низГде, выход)) {
            return;
        }
        List<Box> тело = List.of(this.getBoundingBox().contract(0.01));
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockState другой = (BlockState)низ.with((Property)DoorBlock.FACING, (Comparable)side);
            if (this.створкаЗадевает(другой, низГде, выход) || this.створкаЗадевает(другой, низГде, тело)) continue;
            if (Compat.smartNpcОхраняемыйБлок(level, низГде) || Compat.smartNpcОхраняемыйБлок(level, низГде.up())) continue;
            level.setBlockState(низГде, другой, 3);
            level.setBlockState(низГде.up(), (BlockState)другой.with((Property)DoorBlock.HALF, (Comparable)DoubleBlockHalf.UPPER), 3);
            McFriend.LOGGER.info(this.ярлык() + "Ходок: створка двери в {} на дороге ({} {}) — повернул дверь", new Object[]{низГде.toShortString(), move.kind(), move.to().toShortString()});
            return;
        }
    }

    private boolean dryShaft(Move move) {
        BlockPos at = move.from();
        World level = this.getWorld();
        if (Compat.smartNpcОхраняемыйБлок(level, at) || Compat.smartNpcОхраняемыйБлок(level, at.up())) {
            this.carryOn("сухая шахта: блок соседа SmartNpc");
            return true;
        }
        if (!at.equals(this.шахтаГде)) {
            this.шахтаГде = at;
            this.шахтаШаг = 0;
            this.шахтаПауза = 0;
        }
        if (this.шахтаШаг == 0) {
            if (level.getBlockState(at).isAir() && level.getBlockState(at.up()).isAir()) {
                this.шахтаШаг = 3;
                return false;
            }
            Vec3d середина = Vec3d.ofBottomCenter((Vec3i)at);
            if (!this.дверьСтанет(at)) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: сухая шахта в {} — двери не на что встать, пересчитываю", at.toShortString());
                this.carryOn("сухая шахта: двери не на что встать");
                return true;
            }
            if (!this.дверь(at)) {
                this.getMoveControl().moveTo(середина.x, this.getY(), середина.z, 0.5);
                return true;
            }
            McFriend.LOGGER.info(this.ярлык() + "Ходок: сухая шахта в {} — дверь-пузырь, обкладываю землёй", at.toShortString());
            this.шахтаШаг = 1;
            this.шахтаПауза = 0;
            this.держаться();
            return true;
        }
        if (this.шахтаШаг == 1) {
            this.держаться();
            if (++this.шахтаПауза < Settings.get().layPause()) {
                return true;
            }
            this.шахтаПауза = 0;
            List<BlockPos> стенки = Moves.shaftWalls((BlockView)level, at);
            BlockPos стенка = null;
            for (BlockPos к : стенки) {
                if (!Compat.smartNpcОхраняемыйБлок(level, к)) {
                    стенка = к;
                    break;
                }
            }
            if (стенка != null) {
                BlockState земля = Blocks.DIRT.getDefaultState();
                level.setBlockState(стенка, земля, 3);
                this.swingHand(Hand.MAIN_HAND);
                level.playSound(null, стенка, земля.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0f, 0.8f);
                if (!this.глядетьГлазами(Vec3d.ofCenter((Vec3i)стенка), true)) {
                    this.getLookControl().lookAt(Vec3d.ofCenter((Vec3i)стенка));
                }
                return true;
            }
            level.removeBlock(at, false);
            if (level.getBlockState(at.up()).getBlock() instanceof DoorBlock) {
                level.removeBlock(at.up(), false);
            }
            this.шахтаШаг = 2;
            return true;
        }
        if (this.шахтаШаг == 2) {
            if (!level.getFluidState(at).isEmpty() || !level.getFluidState(at.up()).isEmpty()) {
                McFriend.LOGGER.info(this.ярлык() + "Ходок: сухая шахта в {} — натекло, ещё раз", at.toShortString());
                this.шахтаШаг = 0;
                return true;
            }
            McFriend.LOGGER.info(this.ярлык() + "Ходок: сухая шахта в {} — сухо, копаю дно", at.toShortString());
            this.шахтаШаг = 3;
        }
        return false;
    }

    private void report() {
        World world;
        if (++this.sinceReport < 20 || !((world = this.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld server = (ServerWorld)world;
        this.sinceReport = 0;
        RouteReport report = new RouteReport(this.getId(), this.route.positions(), WalkerEntity.kinds(this.route), this.step, this.goal, 0, this.searchMillis, this.searchCells);
        for (ServerPlayerEntity player : server.getPlayers()) {
            if (!(player.squaredDistanceTo((Entity)this) < 4096.0)) continue;
            ServerPlayNetworking.send((ServerPlayerEntity)player, (CustomPayload)report);
        }
    }

    private static List<Integer> kinds(Route route) {
        ArrayList<Integer> out = new ArrayList<Integer>(route.size());
        for (Move move : route.moves()) {
            out.add(move.kind().ordinal());
        }
        return out;
    }

    static {
        ПОСЛЕ_ПЕРЕНОСА_ИДЁТ = true;
        постоятьНаСтенде = new ConcurrentHashMap<UUID, Predicate<Move>>();
        СПОСОБ_ЗЛЫЕ = 6;
    }

    public static enum Mode {
        FULL("полный"),
        DIRECTION("по направлению");

        private final String name;

        private Mode(String name) {
            this.name = name;
        }

        public String label() {
            return this.name;
        }
    }

    public static final class Счёт {
        public int прыжков;
        public int сходов;
        public int промахов;
        public int врезался;
        public int завис;
        public final Map<String, Integer> пересчётов = new TreeMap<String, Integer>();
    }

    private record Tally(int times, long until) {
    }
}

