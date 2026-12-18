/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.box.Box;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.ДеревянныеВещи;
import net.donila.friend.task.ЖелезныеВещи;
import net.donila.friend.task.ЗапасЖелеза;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.AbstractFurnaceScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.Property;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.event.GameEvent;

public final class Печка {
    public static final int ДАЛЬ = 32;
    public static final int БУЛЫЖНИКА = 8;
    static final int ВХОД = 0;
    static final int ТОПЛИВО = 1;
    static final int ВЫХОД = 2;
    static final int УГОЛЬ_ГОРИТ = 1600;
    static final int ДОСКА_ГОРИТ = 300;
    private static final Map<BlockPos, Сломал> СЛОМАЛ = new HashMap<BlockPos, Сломал>();

    private Печка() {
    }

    static AbstractFurnaceBlockEntity тут(ServerWorld мир, BlockPos p) {
        AbstractFurnaceBlockEntity печь;
        if (p == null || !мир.getBlockState(p).isOf(Blocks.FURNACE) || Compat.smartNpcОхраняемыйБлок(мир, p)) {
            return null;
        }
        BlockEntity be = мир.getBlockEntity(p);
        return be instanceof AbstractFurnaceBlockEntity ? (печь = (AbstractFurnaceBlockEntity)be) : null;
    }

    /** Для еды годится и печка, и коптильня: в коптильне мясо жарится вдвое быстрее. */
    static boolean дляЕды(BlockState s) {
        return s.isOf(Blocks.FURNACE) || s.isOf(Blocks.SMOKER);
    }

    static AbstractFurnaceBlockEntity тутЕда(ServerWorld мир, BlockPos p) {
        if (p == null || !Печка.дляЕды(мир.getBlockState(p)) || Compat.smartNpcОхраняемыйБлок(мир, p)) {
            return null;
        }
        BlockEntity be = мир.getBlockEntity(p);
        return be instanceof AbstractFurnaceBlockEntity ? (AbstractFurnaceBlockEntity)be : null;
    }

    static boolean свободнаЕда(ServerWorld мир, BlockPos p) {
        AbstractFurnaceBlockEntity печь = Печка.тутЕда(мир, p);
        if (печь == null || !печь.getStack(0).isEmpty() || !печь.getStack(2).isEmpty()) {
            return false;
        }
        for (Direction d : Direction.values()) {
            if (!мир.getBlockState(p.offset(d)).isOf(Blocks.HOPPER)) continue;
            return false;
        }
        return true;
    }

    static BlockPos свободнаяРядомЕда(ServerWorld мир, BlockPos где, BlockPos кроме) {
        BlockPos лучшая = null;
        double ближе = 1024.0;
        for (int кx = ChunkSectionPos.getSectionCoord((int)(где.getX() - 32)); кx <= ChunkSectionPos.getSectionCoord((int)(где.getX() + 32)); ++кx) {
            for (int кz = ChunkSectionPos.getSectionCoord((int)(где.getZ() - 32)); кz <= ChunkSectionPos.getSectionCoord((int)(где.getZ() + 32)); ++кz) {
                WorldChunk кусок = мир.getChunkManager().getWorldChunk(кx, кz);
                if (кусок == null) continue;
                ChunkSection[] части = кусок.getSectionArray();
                for (int ч = 0; ч < части.length; ++ч) {
                    ChunkSection часть = части[ч];
                    int низЧасти = ChunkSectionPos.getBlockCoord((int)(кусок.getBottomSectionCoord() + ч));
                    if (часть == null || часть.isEmpty() || Math.abs(низЧасти + 8 - где.getY()) > 24 || !часть.hasAny(Печка::дляЕды)) continue;
                    for (int x = 0; x < 16; ++x) {
                        for (int y = 0; y < 16; ++y) {
                            for (int z = 0; z < 16; ++z) {
                                BlockPos p;
                                double д;
                                if (!Печка.дляЕды(часть.getBlockState(x, y, z)) || !((д = (p = new BlockPos(ChunkSectionPos.getBlockCoord((int)кx) + x, низЧасти + y, ChunkSectionPos.getBlockCoord((int)кz) + z)).getSquaredDistance((Vec3i)где)) <= ближе) || p.equals(кроме) || !Печка.свободнаЕда(мир, p)) continue;
                                ближе = д;
                                лучшая = p;
                            }
                        }
                    }
                }
            }
        }
        return лучшая;
    }

    static int руды(AbstractFurnaceBlockEntity печь) {
        ItemStack s = печь.getStack(0);
        return ЖелезныеВещи.сырьё(s) ? s.getCount() : 0;
    }

    static int слитков(AbstractFurnaceBlockEntity печь) {
        ItemStack s = печь.getStack(2);
        return ЖелезныеВещи.слиток(s) ? s.getCount() : 0;
    }

    static int горит(ServerWorld мир, AbstractFurnaceBlockEntity печь) {
        return печь.createNbt((RegistryWrapper.WrapperLookup)мир.getRegistryManager()).getShort("BurnTime");
    }

    static int огня(ServerWorld мир, AbstractFurnaceBlockEntity печь) {
        ItemStack s = печь.getStack(1);
        return Печка.горит(мир, печь) + s.getCount() * AbstractFurnaceBlockEntity.createFuelTimeMap().getOrDefault(s.getItem(), 0);
    }

    static boolean свободна(ServerWorld мир, BlockPos p) {
        AbstractFurnaceBlockEntity печь = Печка.тут(мир, p);
        if (печь == null || !печь.getStack(0).isEmpty() || !печь.getStack(2).isEmpty()) {
            return false;
        }
        for (Direction d : Direction.values()) {
            if (!мир.getBlockState(p.offset(d)).isOf(Blocks.HOPPER)) continue;
            return false;
        }
        return true;
    }

    static BlockPos свободнаяРядом(ServerWorld мир, BlockPos где, BlockPos кроме) {
        BlockPos лучшая = null;
        double ближе = 1024.0;
        for (int кx = ChunkSectionPos.getSectionCoord((int)(где.getX() - 32)); кx <= ChunkSectionPos.getSectionCoord((int)(где.getX() + 32)); ++кx) {
            for (int кz = ChunkSectionPos.getSectionCoord((int)(где.getZ() - 32)); кz <= ChunkSectionPos.getSectionCoord((int)(где.getZ() + 32)); ++кz) {
                WorldChunk кусок = мир.getChunkManager().getWorldChunk(кx, кz);
                if (кусок == null) continue;
                ChunkSection[] части = кусок.getSectionArray();
                for (int ч = 0; ч < части.length; ++ч) {
                    ChunkSection часть = части[ч];
                    int низЧасти = ChunkSectionPos.getBlockCoord((int)(кусок.getBottomSectionCoord() + ч));
                    if (часть == null || часть.isEmpty() || Math.abs(низЧасти + 8 - где.getY()) > 24 || !часть.hasAny(s -> s.isOf(Blocks.FURNACE))) continue;
                    for (int x = 0; x < 16; ++x) {
                        for (int y = 0; y < 16; ++y) {
                            for (int z = 0; z < 16; ++z) {
                                BlockPos p;
                                double д;
                                if (!часть.getBlockState(x, y, z).isOf(Blocks.FURNACE) || !((д = (p = new BlockPos(ChunkSectionPos.getBlockCoord((int)кx) + x, низЧасти + y, ChunkSectionPos.getBlockCoord((int)кz) + z)).getSquaredDistance((Vec3i)где)) <= ближе) || p.equals(кроме) || !Печка.свободна(мир, p)) continue;
                                ближе = д;
                                лучшая = p;
                            }
                        }
                    }
                }
            }
        }
        return лучшая;
    }

    static BlockPos выбрать(BoryaEntity who, ServerWorld мир, BlockPos уДома) {
        ЗапасЖелеза ж = who.запасЖелеза();
        if (ж.плавит() != null) {
            if (Печка.тут(мир, ж.плавит()) != null) {
                return ж.плавит();
            }
            // Печь исчезла — забываем её и ищем дальше, а не возвращаем null вечно.
            ж.плавит(null);
        }
        BlockPos своя = ж.печка();
        if (своя != null && мир.canSetBlock(своя)) {
            if (Печка.тут(мир, своя) == null) {
                ж.печка(null, false);
            } else if (Печка.свободна(мир, своя)) {
                return своя;
            }
        }
        return Печка.свободнаяРядом(мир, уДома, null);
    }

    static boolean вМешке(BoryaEntity who) {
        return Box.has(who.bag(), s -> s.isOf(Items.FURNACE));
    }

    static boolean сделать(BoryaEntity who, ServerWorld мир) {
        if (!ДеревянныеВещи.вынутьКамень(who, 8)) {
            return false;
        }
        ItemStack остаток = who.stow(new ItemStack((ItemConvertible)Items.FURNACE));
        if (!остаток.isEmpty()) {
            who.dropStack(остаток);
        }
        McFriend.LOGGER.info("Боря: железо — сделал печку из {} булыжника", 8);
        return true;
    }

    static boolean поставить(BoryaEntity who, ServerWorld мир, BlockPos где) {
        // Порядок важен: сначала место и освобождение — и только потом
        // берём печку из мешка. И ломаем стоящее с дропом, чтобы не потерять.
        if (!ДеревянныеВещи.можноПоставить(мир, who, где)) {
            return false;
        }
        if (Compat.createОхраняемыйБлок(мир.getBlockState(где))) {
            return false;
        }
        if (Compat.smartNpcНельзя(who, где)) {
            return false;
        }
        if (!мир.getBlockState(где).isAir() && !мир.breakBlock(где, true, who)) {
            return false;
        }
        if (Toss.take(who.bag(), new ItemStack((ItemConvertible)Items.FURNACE), 1).isEmpty()) {
            return false;
        }
        Direction к = Direction.getFacing((double)(who.getX() - ((double)где.getX() + 0.5)), (double)0.0, (double)(who.getZ() - ((double)где.getZ() + 0.5)));
        BlockState s = (BlockState)Blocks.FURNACE.getDefaultState().with((Property)AbstractFurnaceBlock.FACING, (Comparable)(к.getAxis().isHorizontal() ? к : Direction.NORTH));
        мир.setBlockState(где, s, 3);
        мир.playSound(null, где, s.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0f, 0.8f);
        мир.emitGameEvent((RegistryEntry)GameEvent.BLOCK_PLACE, где, GameEvent.Emitter.of((Entity)who, (BlockState)s));
        who.swingHand(Hand.MAIN_HAND);
        return true;
    }

    static boolean забрать(BoryaEntity who, ServerWorld мир, BlockPos где) {
        if (Compat.smartNpcНельзя(who, где)) {
            return false;
        }
        AbstractFurnaceBlockEntity печь = Печка.тут(мир, где);
        if (печь == null || !печь.isEmpty()) {
            return false;
        }
        who.swingHand(Hand.MAIN_HAND);
        мир.breakBlock(где, false, (Entity)who);
        ItemStack остаток = who.stow(new ItemStack((ItemConvertible)Items.FURNACE));
        if (!остаток.isEmpty()) {
            who.dropStack(остаток);
        }
        return true;
    }

    static int положитьРуду(BoryaEntity who, AbstractFurnaceBlockEntity печь, int сколько) {
        Item вид;
        ItemStack вход = печь.getStack(0);
        if (!вход.isEmpty() && !ЖелезныеВещи.сырьё(вход)) {
            return 0;
        }
        Inventory мешок = who.bag();
        Item item = вид = вход.isEmpty() ? Печка.чегоБольше(мешок, ЖелезныеВещи::сырьё) : вход.getItem();
        if (вид == null) {
            return 0;
        }
        int место = вход.isEmpty() ? new ItemStack((ItemConvertible)вид).getMaxCount() : вход.getMaxCount() - вход.getCount();
        ItemStack взял = Toss.take(мешок, new ItemStack((ItemConvertible)вид), Math.min(сколько, место));
        if (взял.isEmpty()) {
            return 0;
        }
        if (вход.isEmpty()) {
            печь.setStack(0, взял);
        } else {
            вход.increment(взял.getCount());
            печь.markDirty();
        }
        return взял.getCount();
    }

    private static Item чегоБольше(Inventory мешок, Predicate<ItemStack> что) {
        HashMap<Item, Integer> счёт = new HashMap<Item, Integer>();
        for (int i = 0; i < мешок.size(); ++i) {
            ItemStack s = мешок.getStack(i);
            if (s.isEmpty() || !что.test(s)) continue;
            счёт.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        return счёт.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
    }

    static boolean топить(BoryaEntity who, ServerWorld мир, AbstractFurnaceBlockEntity печь, int руды) {
        Item уголь;
        int надо = руды * 200 - Печка.огня(мир, печь);
        if (надо <= 0) {
            return true;
        }
        Inventory мешок = who.bag();
        ItemStack топка = печь.getStack(1);
        уголь = топка.isEmpty() ? Печка.чегоБольше(мешок, ЖелезныеВещи::уголь) : (ЖелезныеВещи.уголь(топка) ? топка.getItem() : null);
        if (уголь != null) {
            надо -= Печка.доложить(who, мир, печь, уголь, (надо + 1600 - 1) / 1600) * 1600;
            топка = печь.getStack(1);
        }
        if (надо <= 0) {
            return true;
        }
        if (надо > 0 && (топка.isEmpty() || ДеревянныеВещи.доска(топка))) {
            Item доска;
            int досок = (надо + 300 - 1) / 300;
            ДеревянныеВещи.вДоски(who, мир, досок);
            Item item = доска = топка.isEmpty() ? Печка.чегоБольше(мешок, ДеревянныеВещи::доска) : топка.getItem();
            if (доска != null) {
                надо -= Печка.доложить(who, мир, печь, доска, досок) * 300;
            }
        }
        // Палки тоже горят (по 100 тиков): раньше без угля и досок Боря
        // отказывался жарить мясо, хотя палок у него полный мешок.
        if (надо > 0 && (топка.isEmpty() || топка.isOf(Items.STICK))) {
            int палок = (надо + 100 - 1) / 100;
            Item палка = топка.isEmpty() ? Печка.чегоБольше(мешок, s -> s.isOf(Items.STICK)) : топка.getItem();
            if (палка != null) {
                надо -= Печка.доложить(who, мир, печь, палка, палок) * 100;
            }
        }
        return надо <= 0;
    }

    private static int доложить(BoryaEntity who, ServerWorld мир, AbstractFurnaceBlockEntity печь, Item что, int сколько) {
        ItemStack топка = печь.getStack(1);
        if (!топка.isEmpty() && !топка.isOf(что)) {
            return 0;
        }
        int место = топка.isEmpty() ? new ItemStack((ItemConvertible)что).getMaxCount() : топка.getMaxCount() - топка.getCount();
        ItemStack взял = Toss.take(who.bag(), new ItemStack((ItemConvertible)что), Math.min(сколько, место));
        if (взял.isEmpty()) {
            return 0;
        }
        if (топка.isEmpty()) {
            печь.setStack(1, взял);
        } else {
            топка.increment(взял.getCount());
            печь.markDirty();
        }
        who.запасЖелеза().положилТопливо(мир, что);
        McFriend.LOGGER.info("Боря: железо — положил в печку топливо: {} × {}", взял.getCount(), что);
        return взял.getCount();
    }

    static boolean естьЧемТопить(BoryaEntity who) {
        return ЖелезныеВещи.угляУНего(who) > 0
            || ДеревянныеВещи.вМешке(who).вДосках() > 0
            || net.donila.friend.box.Box.count(who.bag(), s -> s.isOf(Items.STICK)) > 0;
    }

    static int взятьСлитки(BoryaEntity who, AbstractFurnaceBlockEntity печь, int сколько) {
        ItemStack выход = печь.getStack(2);
        if (!ЖелезныеВещи.слиток(выход) || сколько <= 0) {
            return 0;
        }
        int n = Math.min(сколько, выход.getCount());
        ItemStack остаток = who.stow(выход.split(n));
        if (!остаток.isEmpty()) {
            выход.increment(остаток.getCount());
        }
        печь.markDirty();
        return n - остаток.getCount();
    }

    static void убратьМоё(ServerWorld мир, BlockPos где, int сколько) {
        AbstractFurnaceBlockEntity печь = Печка.тут(мир, где);
        if (печь == null) {
            return;
        }
        int осталось = сколько;
        ItemStack выход = печь.getStack(2);
        if (ЖелезныеВещи.слиток(выход)) {
            int n = Math.min(осталось, выход.getCount());
            выход.decrement(n);
            осталось -= n;
        }
        ItemStack вход = печь.getStack(0);
        if (осталось > 0 && ЖелезныеВещи.сырьё(вход)) {
            вход.decrement(Math.min(осталось, вход.getCount()));
        }
        печь.markDirty();
    }

    static ServerPlayerEntity ктоУПечки(ServerWorld мир, BlockPos p) {
        Vec3d центр = Vec3d.ofCenter((Vec3i)p);
        ServerPlayerEntity сМеню = null;
        ServerPlayerEntity ближний = null;
        double ближеМеню = 64.0;
        double ближе = 36.0;
        for (ServerPlayerEntity игрок : мир.getPlayers()) {
            if (игрок.isSpectator() || !игрок.isAlive()) continue;
            double д = игрок.squaredDistanceTo(центр);
            // Важен именно этот BlockEntity печи, а не любой открытый furnace-меню:
            // с другом рядом можно ошибиться, чья печка открыта.
            if (игрок.currentScreenHandler instanceof AbstractFurnaceScreenHandler меню
                    && меню.getSlot(0).inventory == мир.getBlockEntity(p) && д <= ближеМеню) {
                ближеМеню = д;
                сМеню = игрок;
            }
            if (!(д <= ближе)) continue;
            ближе = д;
            ближний = игрок;
        }
        return сМеню != null ? сМеню : ближний;
    }

    static int отнять(ServerPlayerEntity игрок, ЗапасЖелеза.Что что, Item вещь, int сколько) {
        int осталось = сколько;
        ItemStack вРуке = игрок.currentScreenHandler.getCursorStack();
        if (Печка.подходит(вРуке, что, вещь)) {
            int n = Math.min(осталось, вРуке.getCount());
            вРуке.decrement(n);
            осталось -= n;
        }
        PlayerInventory инвентарь = игрок.getInventory();
        for (int круг = 0; круг < 2 && осталось > 0; ++круг) {
            for (int i = 0; i < инвентарь.size() && осталось > 0; ++i) {
                boolean годится;
                ItemStack s = инвентарь.getStack(i);
                годится = круг == 0 ? Печка.подходит(s, что, вещь) : (что != ЗапасЖелеза.Что.ТОПЛИВО && ЖелезныеВещи.железо(s));
                if (s.isEmpty() || !годится) continue;
                int n = Math.min(осталось, s.getCount());
                s.decrement(n);
                осталось -= n;
            }
        }
        инвентарь.markDirty();
        игрок.currentScreenHandler.sendContentUpdates();
        игрок.playerScreenHandler.sendContentUpdates();
        return сколько - осталось;
    }

    private static boolean подходит(ItemStack s, ЗапасЖелеза.Что что, Item вещь) {
        if (s.isEmpty()) {
            return false;
        }
        return switch (что) {
            default -> throw new MatchException(null, null);
            case ЗапасЖелеза.Что.СЛИТКИ -> ЖелезныеВещи.слиток(s);
            case ЗапасЖелеза.Что.РУДА -> ЖелезныеВещи.сырьё(s);
            case ЗапасЖелеза.Что.ТОПЛИВО -> s.isOf(вещь);
        };
    }

    public static void сломал(World level, PlayerEntity игрок, BlockPos где, BlockState что) {
        ServerWorld мир;
        block3: {
            block2: {
                if (!(level instanceof ServerWorld)) break block2;
                мир = (ServerWorld)level;
                if (что.isOf(Blocks.FURNACE)) break block3;
            }
            return;
        }
        long сейчас = мир.getTime();
        СЛОМАЛ.values().removeIf(с -> сейчас - с.когда() > 200L || сейчас < с.когда());
        СЛОМАЛ.put(где.toImmutable(), new Сломал(игрок.getUuid(), сейчас));
    }

    static UUID ктоСломал(ServerWorld мир, BlockPos где) {
        Сломал с = СЛОМАЛ.remove(где);
        return с != null && мир.getTime() - с.когда() <= 200L && мир.getTime() >= с.когда() ? с.кто() : null;
    }

    private record Сломал(UUID кто, long когда) {
    }
}

