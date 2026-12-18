/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Zones;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Moves;
import net.donila.friend.task.Bunker;
import net.donila.friend.task.Enemies;
import net.donila.friend.task.Gaze;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.event.GameEvent;

public final class Burrow {
    static final double ДОМ_БЛИЖЕ = 16.0;
    static final int СТЕНА_БЛИЖЕ = 4;
    static final int ВНИЗ_БЛИЖЕ = 2;
    static final double КОПАТЬ_ДОЛЬШЕ = 60.0;
    static final int ИДТИ_ДОЛЬШЕ = 400;
    static final int СТАВИТЬ = 5;
    static final int ВЗМАХ = 6;
    final Вид вид;
    final BlockPos стоять;
    final List<BlockPos> копать;
    final BlockPos лечь;
    final Direction вдоль;
    final List<BlockPos> закрыть;
    final List<BlockPos> открыть;
    Шаг шаг = Шаг.ИДЁТ;
    private int trip = -1;
    private int шёл;
    private int номер;
    private int пауза;
    static final double ЗЛОЙ_РЯДОМ = 5.0;
    private int толкнул;
    private long толкнутьВ;
    boolean лёг;
    private static final double ДОМ_НЕ_КОПАТЬ = 48.0;
    private static final Map<Object, Ход> ХОДЫ = new WeakHashMap<Object, Ход>();

    private Burrow(Вид вид, BlockPos стоять, List<BlockPos> копать, BlockPos лечь, Direction вдоль, List<BlockPos> закрыть, List<BlockPos> открыть) {
        this.вид = вид;
        this.стоять = стоять;
        this.копать = копать;
        this.лечь = лечь;
        this.вдоль = вдоль;
        this.закрыть = закрыть;
        this.открыть = открыть;
    }

    public String toString() {
        return switch (this.вид.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> "в дом, " + this.лечь.toShortString();
            case 1 -> "ниша в стене у " + this.стоять.toShortString();
            case 2 -> "канава у " + this.стоять.toShortString();
        };
    }

    static Burrow найти(BoryaEntity who, ServerWorld мир) {
        Burrow дом = Burrow.вДом(who, мир);
        if (дом != null) {
            return дом;
        }
        return Burrow.найтиБезДома(who, мир);
    }

    static Burrow найтиБезДома(BoryaEntity who, ServerWorld мир) {
        Burrow стена = Burrow.вСтену(who, мир);
        Burrow нора = стена != null ? стена : Burrow.вниз(who, мир);
        return нора != null && нора.копаетДом(Burrow.местаДома(who, мир, 48.0)) ? null : нора;
    }

    private boolean копаетДом(Set<BlockPos> дом) {
        if (дом.isEmpty()) {
            return false;
        }
        if (дом.contains(this.стоять)) {
            return true;
        }
        for (BlockPos к : this.копать) {
            if (дом.contains(к)) {
                return true;
            }
            for (Direction сторона : Direction.values()) {
                if (!дом.contains(к.offset(сторона))) continue;
                return true;
            }
        }
        return false;
    }

    public static Set<BlockPos> местаДома(BoryaEntity who, ServerWorld мир, double радиус) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || дом.углыX().length < 3 || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > радиус) {
            return Set.of();
        }
        double[] x = new double[дом.углыX().length];
        double[] z = new double[дом.углыZ().length];
        for (int i = 0; i < x.length; ++i) {
            x[i] = дом.углыX()[i];
            z[i] = дом.углыZ()[i];
        }
        LinkedHashSet<BlockPos> места = new LinkedHashSet<BlockPos>();
        for (BlockPos p : HomeGuess.места(мир, new Zones.Зона(x, z, дом.низ(), дом.верх(), 0), who.getHeight())) {
            if (мир.getBlockState(p).getBlock() instanceof DoorBlock || мир.getBlockState(p.up()).getBlock() instanceof DoorBlock) continue;
            места.add(p.toImmutable());
        }
        return места;
    }

    static BlockPos серединаДома(Set<BlockPos> места) {
        if (места.isEmpty()) {
            return null;
        }
        double сx = 0.0;
        double сz = 0.0;
        for (BlockPos p : места) {
            сx += (double)p.getX() + 0.5;
            сz += (double)p.getZ() + 0.5;
        }
        сx /= (double)места.size();
        сz /= (double)места.size();
        BlockPos лучше = null;
        double ближе = Double.MAX_VALUE;
        for (BlockPos p : места) {
            double даль = Math.pow((double)p.getX() + 0.5 - сx, 2.0) + Math.pow((double)p.getZ() + 0.5 - сz, 2.0);
            if (!(даль < ближе)) continue;
            ближе = даль;
            лучше = p;
        }
        return лучше;
    }

    private static Burrow вДом(BoryaEntity who, ServerWorld мир) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || дом.углыX().length < 3 || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > 32.0) {
            return null;
        }
        double[] x = new double[дом.углыX().length];
        double[] z = new double[дом.углыZ().length];
        for (int i = 0; i < x.length; ++i) {
            x[i] = дом.углыX()[i];
            z[i] = дом.углыZ()[i];
        }
        List<BlockPos> места = HomeGuess.места(мир, new Zones.Зона(x, z, дом.низ(), дом.верх(), 0), who.getHeight());
        BlockPos лучше = null;
        double ближе = 256.0;
        for (BlockPos p : места) {
            if (Compat.smartNpcОхраняемыйБлок(мир, p)) continue;
            double даль = p.getSquaredDistance((Position)who.getPos());
            if (!(даль < ближе)) continue;
            ближе = даль;
            лучше = p;
        }
        if (лучше == null) {
            return null;
        }
        Direction вдоль = Direction.NORTH;
        for (Direction d : Direction.Type.HORIZONTAL) {
            if (!места.contains(лучше.offset(d))) continue;
            вдоль = d;
            break;
        }
        return new Burrow(Вид.ДОМ, лучше.toImmutable(), List.of(), лучше.toImmutable(), вдоль, List.of(), List.of());
    }

    private static Burrow вСтену(BoryaEntity who, ServerWorld мир) {
        BlockPos у = who.getBlockPos();
        Burrow лучше = null;
        double дешевле = Double.MAX_VALUE;
        int есть = Burrow.блоков(who);
        for (int dx = -4; dx <= 4; ++dx) {
            for (int dz = -4; dz <= 4; ++dz) {
                for (int dy = -1; dy <= 1; ++dy) {
                    BlockPos ф1 = у.add(dx, dy, dz);
                    if (!Burrow.стоятьМожно(мир, ф1)) continue;
                    for (Direction вглубь : Direction.Type.HORIZONTAL) {
                        double цена;
                        List<BlockPos> вокруг;
                        List<BlockPos> копать;
                        double время;
                        Direction вбок = вглубь.rotateYClockwise();
                        BlockPos ф2 = ф1.offset(вбок);
                        BlockPos н1 = ф1.offset(вглубь);
                        BlockPos н2 = н1.offset(вбок);
                        if (!Burrow.стоятьМожно(мир, ф2) || !Burrow.никого(мир, who, List.of(ф1, ф2, ф1.up(), ф2.up())) || (время = Burrow.время(who, мир, копать = List.of(н1.up(), н1, н2.up(), н2))) < 0.0 || !Burrow.твёрдое(мир, вокруг = List.of(н1.offset(вглубь), н1.up().offset(вглубь), н2.offset(вглубь), н2.up().offset(вглубь), н1.offset(вбок.getOpposite()), н1.up().offset(вбок.getOpposite()), н2.offset(вбок), н2.up().offset(вбок), н1.up(2), н2.up(2), н1.down(), н2.down())) || !Burrow.сухо(мир, копать) || есть + Burrow.выпадет(who, мир, копать) < 4 || !((цена = время + Math.sqrt(ф1.getSquaredDistance((Vec3i)у)) * 5.0) < дешевле)) continue;
                        дешевле = цена;
                        лучше = new Burrow(Вид.СТЕНА, ф1.toImmutable(), копать, н1.toImmutable(), вбок, List.of(ф1, ф2, ф1.up(), ф2.up()), List.of(ф1.up(), ф1));
                    }
                }
            }
        }
        return лучше;
    }

    private static Burrow вниз(BoryaEntity who, ServerWorld мир) {
        BlockPos у = who.getBlockPos();
        Burrow лучше = null;
        double дешевле = Double.MAX_VALUE;
        int есть = Burrow.блоков(who);
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                for (int dy = -1; dy <= 1; ++dy) {
                    BlockPos р1 = у.add(dx, dy, dz);
                    if (!Burrow.стоятьМожно(мир, р1)) continue;
                    for (Direction вдоль : Direction.Type.HORIZONTAL) {
                        double цена;
                        List<BlockPos> вокруг;
                        List<BlockPos> копать;
                        double время;
                        Direction вбок = вдоль.rotateYClockwise();
                        BlockPos р2 = р1.offset(вдоль);
                        BlockPos т1 = р1.down();
                        BlockPos т2 = р2.down();
                        if (!Burrow.пусто(мир, р2) || !Burrow.пусто(мир, р2.up()) || !Burrow.никого(мир, who, List.of(р1, р2)) || (время = Burrow.время(who, мир, копать = List.of(т1, т2))) < 0.0 || !Burrow.твёрдое(мир, вокруг = List.of(т1.offset(вдоль.getOpposite()), т2.offset(вдоль), т1.offset(вбок), т1.offset(вбок.getOpposite()), т2.offset(вбок), т2.offset(вбок.getOpposite()), т1.down(), т2.down())) || !Burrow.сухо(мир, копать) || есть + Burrow.выпадет(who, мир, копать) < 2 || !((цена = время + Math.sqrt(р1.getSquaredDistance((Vec3i)у)) * 5.0) < дешевле)) continue;
                        дешевле = цена;
                        лучше = new Burrow(Вид.ВНИЗ, р1.toImmutable(), копать, т1.toImmutable(), вдоль, List.of(р1, р2), List.of(р1, р2));
                    }
                }
            }
        }
        return лучше;
    }

    boolean ниша() {
        return this.вид == Вид.СТЕНА;
    }

    static boolean вРост(BoryaEntity who) {
        BlockPos ноги = who.getBlockPos();
        return who.getWorld().getBlockState(ноги).getCollisionShape((BlockView)who.getWorld(), ноги).isEmpty() && who.getWorld().getBlockState(ноги.up()).getCollisionShape((BlockView)who.getWorld(), ноги.up()).isEmpty();
    }

    void лицомКВыходу(BoryaEntity who) {
        for (Direction к : Direction.Type.HORIZONTAL) {
            if (!this.лечь.offset(к).equals(this.стоять)) continue;
            Burrow.уложить(who, this.лечь, к);
            return;
        }
    }

    private static boolean стоятьМожно(ServerWorld мир, BlockPos p) {
        return Burrow.пусто(мир, p) && Burrow.пусто(мир, p.up()) && мир.getBlockState(p.down()).isSideSolidFullSquare((BlockView)мир, p.down(), Direction.UP);
    }

    private static boolean никого(ServerWorld мир, BoryaEntity who, List<BlockPos> где) {
        for (BlockPos p : где) {
            if (мир.getEntitiesByClass(LivingEntity.class, new Box(p), е -> е != who).isEmpty()) continue;
            return false;
        }
        return true;
    }

    private static MobEntity злойВ(ServerWorld мир, BlockPos где) {
        List злые = мир.getEntitiesByClass(MobEntity.class, new Box(где), кто -> кто.isAlive() && Enemies.злой(кто));
        return злые.isEmpty() ? null : (MobEntity)злые.get(0);
    }

    private static boolean пусто(ServerWorld мир, BlockPos p) {
        if (Compat.smartNpcОхраняемыйБлок(мир, p)) {
            return false;
        }
        BlockState s = мир.getBlockState(p);
        return s.getFluidState().isEmpty() && (s.isAir() || s.isReplaceable());
    }

    private static boolean твёрдое(ServerWorld мир, List<BlockPos> где) {
        for (BlockPos p : где) {
            BlockState s = мир.getBlockState(p);
            if (s.getFluidState().isEmpty() && s.isFullCube((BlockView)мир, p)) continue;
            return false;
        }
        return true;
    }

    private static boolean сухо(ServerWorld мир, List<BlockPos> где) {
        for (BlockPos p : где) {
            for (Direction d : Direction.values()) {
                if (мир.getFluidState(p.offset(d)).isEmpty()) continue;
                return false;
            }
        }
        return true;
    }

    private static double время(BoryaEntity who, ServerWorld мир, List<BlockPos> где) {
        double всего = 0.0;
        for (BlockPos p : где) {
            BlockState s = мир.getBlockState(p);
            if (Compat.smartNpcОхраняемыйБлок(мир, p) || s.isAir() || мир.getBlockEntity(p) != null || !s.isFullCube((BlockView)мир, p)) {
                return -1.0;
            }
            double тиков = Breaking.ticks((BlockView)мир, p, s, Burrow.лучшийДля(who, s));
            if (тиков > 60.0) {
                return -1.0;
            }
            всего += тиков;
        }
        return всего;
    }

    static ItemStack лучшийДля(BoryaEntity who, BlockState s) {
        ItemStack лучше = who.getMainHandStack();
        double дешевле = Breaking.perHardness(s, лучше, 0.0, 1.0, true);
        boolean добыча = Breaking.сДобычей(s, лучше);
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack с = who.bag().getStack(i);
            double цена = Breaking.perHardness(s, с, 0.0, 1.0, true);
            boolean сДобычей = Breaking.сДобычей(s, с);
            if (!Breaking.лучшеДляДобычи(сДобычей, цена, добыча, дешевле)) continue;
            дешевле = цена;
            лучше = с;
            добыча = сДобычей;
        }
        return лучше;
    }

    private static int выпадет(BoryaEntity who, ServerWorld мир, List<BlockPos> где) {
        int всего = 0;
        for (BlockPos p : где) {
            BlockState s = мир.getBlockState(p);
            ItemStack чем = Burrow.лучшийДля(who, s);
            if (s.isToolRequired() && !чем.isSuitableFor(s) || !Moves.canLayWith(new ItemStack((ItemConvertible)s.getBlock().asItem()))) continue;
            ++всего;
        }
        return всего;
    }

    static int блоков(BoryaEntity who) {
        int всего = Moves.canLayWith(who.getMainHandStack()) ? who.getMainHandStack().getCount() : 0;
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack с = who.bag().getStack(i);
            if (!Moves.canLayWith(с)) continue;
            всего += с.getCount();
        }
        return всего;
    }

    boolean tick(BoryaEntity who, ServerWorld мир) {
        switch (this.шаг.ordinal()) {
            case 0: {
                return this.идёт(who);
            }
            case 1: {
                return this.копает(who, мир);
            }
            case 2: {
                return this.заходит(who);
            }
            case 3: {
                return this.закрывает(who, мир);
            }
        }
        return true;
    }

    private boolean идёт(BoryaEntity who) {
        if (Burrow.дошёл(who, this.стоять)) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            this.шаг = this.вид == Вид.ДОМ ? Шаг.ЗАХОДИТ : Шаг.КОПАЕТ;
            this.номер = 0;
            return true;
        }
        if (this.trip < 0 || who.trip() != this.trip) {
            if (this.trip >= 0 || !who.WalkTo(this.стоять)) {
                McFriend.LOGGER.info("Боря: прячусь — до {} не дойти", this);
                return false;
            }
            this.trip = who.trip();
        }
        if (++this.шёл > 400) {
            who.stop();
            McFriend.LOGGER.info("Боря: прячусь — до {} не дошёл за {} с", this, 20);
            return false;
        }
        return true;
    }

    private boolean копает(BoryaEntity who, ServerWorld мир) {
        while (this.номер < this.копать.size() && мир.getBlockState(this.копать.get(this.номер)).isAir()) {
            ++this.номер;
        }
        if (this.номер >= this.копать.size()) {
            this.шаг = this.вид == Вид.ВНИЗ ? Шаг.ЗАКРЫВАЕТ : Шаг.ЗАХОДИТ;
            this.номер = 0;
            this.trip = -1;
            this.шёл = 0;
            if (this.вид == Вид.ВНИЗ) {
                Burrow.уложить(who, this.лечь, this.вдоль);
                this.лёг = true;
            }
            return true;
        }
        BlockPos где = this.копать.get(this.номер);
        if (Burrow.выкопать(who, мир, где, this)) {
            ++this.номер;
        }
        return true;
    }

    private boolean заходит(BoryaEntity who) {
        if (Burrow.дошёл(who, this.лечь)) {
            if (this.trip >= 0 && who.trip() == this.trip) {
                who.stop();
            }
            who.refreshPositionAndAngles((double)this.лечь.getX() + 0.5, this.лечь.getY(), (double)this.лечь.getZ() + 0.5, who.getYaw(), who.getPitch());
            who.setVelocity(Vec3d.ZERO);
            if (this.вид == Вид.ДОМ) {
                Burrow.уложить(who, this.лечь, this.вдоль);
                this.лёг = true;
                this.шаг = Шаг.ЛЕЖИТ;
            } else {
                this.шаг = Шаг.ЗАКРЫВАЕТ;
                this.номер = 0;
            }
            return true;
        }
        if (this.trip < 0 || who.trip() != this.trip) {
            if (this.trip >= 0 || !who.WalkTo(this.лечь)) {
                McFriend.LOGGER.info("Боря: прячусь — в {} не зайти", this);
                return false;
            }
            this.trip = who.trip();
        }
        if (++this.шёл > 400) {
            who.stop();
            return false;
        }
        return true;
    }

    private boolean закрывает(BoryaEntity who, ServerWorld мир) {
        if (this.пауза > 0) {
            --this.пауза;
            return true;
        }
        while (this.номер < this.закрыть.size() && !Burrow.пусто(мир, this.закрыть.get(this.номер))) {
            ++this.номер;
        }
        if (this.номер >= this.закрыть.size()) {
            who.нораОткрыть(this.открыть);
            who.нораВход(this.закрыть);
            if (!this.лёг) {
                Burrow.уложить(who, this.лечь, this.вдоль);
                this.лёг = true;
            }
            this.шаг = Шаг.ЛЕЖИТ;
            McFriend.LOGGER.info("Боря: спрятался — {}", this);
            return true;
        }
        BlockPos куда = null;
        for (int i = this.номер; i < this.закрыть.size() && куда == null; ++i) {
            BlockPos где = this.закрыть.get(i);
            if (!Burrow.пусто(мир, где) || Burrow.злойВ(мир, где) != null) continue;
            куда = где;
        }
        if (куда == null) {
            long сейчас = мир.getTime();
            if (this.толкнул < 2 && сейчас >= this.толкнутьВ) {
                for (int i = this.номер; i < this.закрыть.size(); ++i) {
                    MobEntity злой = Burrow.злойВ(мир, this.закрыть.get(i));
                    if (злой == null) continue;
                    ++this.толкнул;
                    this.толкнутьВ = сейчас + 12L;
                    Bunker.оттолкнуть(who, злой);
                    break;
                }
            }
            return true;
        }
        if (who.getBoundingBox().intersects(new Box(куда))) {
            BlockPos своя = who.getBlockPos();
            who.refreshPositionAndAngles((double)своя.getX() + 0.5, who.getY(), (double)своя.getZ() + 0.5, who.getYaw(), who.getPitch());
            if (who.getBoundingBox().intersects(new Box(куда))) {
                McFriend.LOGGER.info("Боря: прячусь — блок встал бы в меня, {}", this);
                return false;
            }
        }
        if (!Burrow.поставить(who, мир, куда)) {
            McFriend.LOGGER.info("Боря: закрыться нечем — лежу как есть, {}", this);
            who.нораОткрыть(this.открыть);
            who.нораВход(this.закрыть);
            // Ложимся и в аварийной ветке: иначе Foe.прячется() ждёт
            // this.лёг == true и задача висит в норе бесконечно.
            if (!this.лёг) {
                Burrow.уложить(who, this.лечь, this.вдоль);
                this.лёг = true;
            }
            this.шаг = Шаг.ЛЕЖИТ;
            return true;
        }
        this.пауза = who.hurtTime > 0 || who.враги().рядом(who, 5.0) ? 0 : 5;
        return true;
    }

    static boolean выкопать(BoryaEntity who, ServerWorld мир, BlockPos где, Object чей) {
        BlockState s = мир.getBlockState(где);
        if (Compat.createОхраняемыйБлок(s)) {
            // Механизм или постройку Create Боря не разбирает.
            мир.setBlockBreakingInfo(who.getId(), где, -1);
            return false;
        }
        if (Compat.smartNpcНельзя(who, где)) {
            мир.setBlockBreakingInfo(who.getId(), где, -1);
            return false;
        }
        if (s.isAir() || s.getHardness((BlockView)мир, где) < 0.0f) {
            мир.setBlockBreakingInfo(who.getId(), где, -1);
            return true;
        }
        Ход ход = Burrow.ходы(чей);
        if (!где.equals(ход.где)) {
            ход.где = где;
            ход.сделано = 0.0;
            ход.взмах = 0;
            who.инструментДля(s);
        }
        Vec3d середина = Vec3d.ofCenter((Vec3i)где);
        Gaze.глазами(who, середина);
        if (ход.взмах++ % 6 == 0) {
            who.swingHand(Hand.MAIN_HAND);
            BlockSoundGroup звук = s.getSoundGroup();
            мир.playSound(null, где, звук.getHitSound(), SoundCategory.BLOCKS, (звук.getVolume() + 1.0f) / 8.0f, звук.getPitch() * 0.5f);
            мир.spawnParticles((ParticleEffect)new BlockStateParticleEffect(ParticleTypes.BLOCK, s), середина.x, середина.y, середина.z, 6, 0.3, 0.3, 0.3, 0.02);
        }
        double тиков = Math.max(1.0, Breaking.ticksКакНаЗемле((BlockView)мир, где, s, (LivingEntity)who));
        ход.сделано += 1.0 / тиков;
        мир.setBlockBreakingInfo(who.getId(), где, Math.min(9, (int)(ход.сделано * 10.0)));
        if (ход.сделано < 1.0) {
            return false;
        }
        мир.setBlockBreakingInfo(who.getId(), где, -1);
        мир.breakBlock(где, true, (Entity)who);
        who.подобрать(где);
        ход.где = null;
        return true;
    }

    private static Ход ходы(Object чей) {
        return ХОДЫ.computeIfAbsent(чей, к -> new Ход());
    }

    static boolean поставить(BoryaEntity who, ServerWorld мир, BlockPos где) {
        if (Compat.smartNpcНельзя(who, где)) {
            return false;
        }
        Inventory object;
        ItemStack чем;
        ItemStack itemStack = чем = Moves.canLayWith(who.getMainHandStack()) ? who.getMainHandStack() : ItemStack.EMPTY;
        if (чем.isEmpty() && (object = who.bag()) instanceof МешокБори) {
            МешокБори мешок = (МешокБори)object;
            мешок.дополнитьБлоки();
            for (int i : МешокБори.БЛОКИ) {
                if (!чем.isEmpty() || !Moves.canLayWith(мешок.getStack(i))) continue;
                чем = мешок.getStack(i);
            }
        }
        for (int i = 0; чем.isEmpty() && i < who.bag().size(); ++i) {
            if (!Moves.canLayWith(who.bag().getStack(i))) continue;
            чем = who.bag().getStack(i);
        }
        if (чем.isEmpty()) {
            return false;
        }
        BlockState s = ((BlockItem)чем.getItem()).getBlock().getDefaultState();
        мир.setBlockState(где, s, 3);
        мир.playSound(null, где, s.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0f, 0.8f);
        мир.emitGameEvent((RegistryEntry)GameEvent.BLOCK_PLACE, где, GameEvent.Emitter.of((Entity)who, (BlockState)s));
        who.swingHand(Hand.MAIN_HAND);
        Gaze.глазами(who, Vec3d.ofCenter((Vec3i)где));
        чем.decrement(1);
        return true;
    }

    static void уложить(BoryaEntity who, BlockPos где, Direction вдоль) {
        who.stop();
        who.setVelocity(Vec3d.ZERO);
        who.refreshPositionAndAngles((double)где.getX() + 0.5, где.getY(), (double)где.getZ() + 0.5, вдоль.asRotation(), 0.0f);
        who.setBodyYaw(вдоль.asRotation());
        who.setHeadYaw(вдоль.asRotation());
    }

    private static boolean дошёл(BoryaEntity who, BlockPos где) {
        double dz;
        double dx = who.getX() - ((double)где.getX() + 0.5);
        return dx * dx + (dz = who.getZ() - ((double)где.getZ() + 0.5)) * dz <= 0.2025 && Math.abs(who.getY() - (double)где.getY()) < 1.0;
    }

    static boolean открыть(BoryaEntity who, ServerWorld мир, Object чей) {
        ArrayList<BlockPos> что = new ArrayList<BlockPos>(who.нораОткрыть());
        while (!что.isEmpty() && мир.getBlockState((BlockPos)что.get(0)).isAir()) {
            что.remove(0);
        }
        who.нораОткрыть(что);
        if (что.isEmpty()) {
            return true;
        }
        if (Burrow.выкопать(who, мир, (BlockPos)что.get(0), чей)) {
            что.remove(0);
            who.нораОткрыть(что);
        }
        return что.isEmpty();
    }

    static enum Шаг {
        ИДЁТ,
        КОПАЕТ,
        ЗАХОДИТ,
        ЗАКРЫВАЕТ,
        ЛЕЖИТ;

    }

    static enum Вид {
        ДОМ,
        СТЕНА,
        ВНИЗ;

    }

    private static final class Ход {
        BlockPos где;
        double сделано;
        int взмах;

        private Ход() {
        }
    }
}

