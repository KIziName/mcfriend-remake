/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.compat.Compat;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.task.ЖелезныеВещи;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.Снаряжение;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.recipe.input.RecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.event.GameEvent;

public final class ДеревянныеВещи {
    public static final int ВЕРСТАК_ДАЛЬ = 32;
    public static final int ПОЧТИ = 10;
    public static final int ЗАПАС = 8;
    public static final int ДОСОК_В_БРЕВНЕ = 4;
    public static final int ДОСОК_НА_ВЕРСТАК = 4;
    public static boolean добычаНаСтенде;
    public static boolean каменьНаСтенде;
    private static final boolean СТЕНД;
    public static boolean железоНаСтенде;
    public static final int НАБОР_ПАЛОК = 2;
    public static final int НАБОР_ДОСОК = 3;
    public static final double ТЫ_РЯДОМ = 16.0;

    private ДеревянныеВещи() {
    }

    public static List<Заказ> деревянные(List<Вещь> вещи) {
        return вещи.stream().map(Заказ::дерево).toList();
    }

    public static boolean добыча() {
        return добычаНаСтенде || OpenSkills.добыча();
    }

    public static boolean умеет(Вещь в) {
        return ДеревянныеВещи.умеет(в, Ступень.ДЕРЕВО);
    }

    public static boolean умеет(Вещь в, Ступень с) {
        if (с == Ступень.КАМЕНЬ && !ДеревянныеВещи.каменьКакВИгре() || с == Ступень.ЖЕЛЕЗО && !ДеревянныеВещи.железоКакВИгре()) {
            return false;
        }
        ItemStack s = new ItemStack((ItemConvertible)в.предмет(с));
        return в == Вещь.МЕЧ ? Снаряжение.умеетМечом(s) : МешокБори.поСилам(s);
    }

    public static boolean каменьКакВИгре() {
        return !СТЕНД || каменьНаСтенде;
    }

    public static boolean железоКакВИгре() {
        return !СТЕНД || железоНаСтенде;
    }

    public static Ступень лучшая(Вещь в) {
        if (ДеревянныеВещи.умеет(в, Ступень.КАМЕНЬ)) {
            return Ступень.КАМЕНЬ;
        }
        return ДеревянныеВещи.умеет(в, Ступень.ДЕРЕВО) ? Ступень.ДЕРЕВО : null;
    }

    public static boolean годна(Вещь в, ItemStack s) {
        if (!в.этоОна(s) || КиркаХозяйки.спрятана(s)) {
            return false;
        }
        return в == Вещь.МЕЧ ? Снаряжение.умеетМечом(s) : МешокБори.поСилам(s);
    }

    public static List<ItemStack> мои(BoryaEntity who, Вещь в) {
        ArrayList<ItemStack> мои = new ArrayList<ItemStack>();
        for (ItemStack s : new ItemStack[]{who.getMainHandStack(), who.getOffHandStack()}) {
            if (!ДеревянныеВещи.годна(в, s)) continue;
            мои.add(s);
        }
        Inventory мешок = who.bag();
        for (int i = 0; i < мешок.size(); ++i) {
            ItemStack s = мешок.getStack(i);
            if (!ДеревянныеВещи.годна(в, s)) continue;
            мои.add(s);
        }
        return мои;
    }

    static int вес(Вещь в, ItemStack s) {
        return в == Вещь.МЕЧ ? Снаряжение.ступеньМеча(s) : МешокБори.весИнструмента(s);
    }

    public static boolean хужеДеревянной(Вещь в, List<ItemStack> мои) {
        return ДеревянныеВещи.хуже(в, мои, Ступень.ДЕРЕВО);
    }

    public static boolean хуже(Вещь в, List<ItemStack> мои, Ступень с) {
        ItemStack новая = new ItemStack((ItemConvertible)в.предмет(с));
        if (в == Вещь.МЕЧ) {
            int лучший = мои.stream().mapToInt(Снаряжение::ступеньМеча).max().orElse(Integer.MIN_VALUE);
            return лучший < Снаряжение.ступеньМеча(новая);
        }
        int лучшая = мои.stream().mapToInt(s -> ДеревянныеВещи.вес(в, s)).max().orElse(Integer.MIN_VALUE);
        return лучшая < ДеревянныеВещи.вес(в, новая);
    }

    public static boolean почтиСломана(ItemStack s) {
        return s.isDamageable() && s.getMaxDamage() - s.getDamage() < 10;
    }

    public static boolean нужна(BoryaEntity who, Вещь в) {
        return ДеревянныеВещи.какаяНужна(who, в) != null;
    }

    public static Ступень какаяНужна(BoryaEntity who, Вещь в) {
        Ступень лучшая = ДеревянныеВещи.лучшая(в);
        if (ЖелезныеВещи.нужнаЖелезная(who, в) && ЖелезныеВещи.цель(who, в)) {
            return Ступень.ЖЕЛЕЗО;
        }
        if (лучшая == null) {
            return null;
        }
        List<ItemStack> мои = ДеревянныеВещи.мои(who, в);
        if (мои.isEmpty()) {
            return лучшая;
        }
        return ДеревянныеВещи.хуже(в, мои, лучшая) || мои.stream().allMatch(ДеревянныеВещи::почтиСломана) ? лучшая : null;
    }

    public static List<Заказ> нужны(BoryaEntity who) {
        return ДеревянныеВещи.добыча() ? ДеревянныеВещи.нужныВсегда(who) : new ArrayList<Заказ>();
    }

    public static List<Заказ> нужныВсегда(BoryaEntity who) {
        ArrayList<Заказ> список = new ArrayList<Заказ>();
        for (Вещь в : Вещь.values()) {
            Ступень с = ДеревянныеВещи.какаяНужна(who, в);
            if (с == null) continue;
            список.add(new Заказ(в, с));
        }
        return список;
    }

    public static boolean камень(ItemStack s) {
        return s.isIn(ItemTags.STONE_TOOL_MATERIALS);
    }

    public static int камняУНего(BoryaEntity who) {
        ItemStack рука = who.getMainHandStack();
        return net.donila.friend.box.Box.count(who.bag(), ДеревянныеВещи::камень) + (ДеревянныеВещи.камень(рука) ? рука.getCount() : 0);
    }

    public static int камняВСундуках(BoryaEntity who, ServerWorld мир) {
        int всего = 0;
        for (BlockPos p : ДеревянныеВещи.сундукиДома(who, мир)) {
            Inventory ящик = net.donila.friend.box.Box.at((World)мир, p);
            if (ящик == null) continue;
            всего += net.donila.friend.box.Box.count(ящик, ДеревянныеВещи::камень);
        }
        return всего;
    }

    public static int камняНа(List<Заказ> заказы) {
        return заказы.stream().mapToInt(Заказ::камня).sum();
    }

    public static List<Заказ> каменные(List<Заказ> заказы) {
        return заказы.stream().filter(з -> з.ступень() == Ступень.КАМЕНЬ).toList();
    }

    public static boolean добудетСам(BoryaEntity who, ServerWorld мир, Ступень с) {
        return с != Ступень.КАМЕНЬ || Кирка.ступеньКирки() >= 1 && !who.запасДерева().камняНет(мир);
    }

    public static Заказ сейчас(BoryaEntity who, ServerWorld мир, Заказ цель, int камняЕсть) {
        if (цель.ступень() == Ступень.ЖЕЛЕЗО) {
            return ЖелезныеВещи.сейчас(who, мир, цель.вещь()) ? цель : null;
        }
        if (цель.ступень() == Ступень.ДЕРЕВО || камняЕсть >= цель.камня()) {
            return цель;
        }
        if (!ДеревянныеВещи.мои(who, цель.вещь()).isEmpty() || !ДеревянныеВещи.умеет(цель.вещь(), Ступень.ДЕРЕВО)) {
            return null;
        }
        boolean средство = цель.вещь() == цель.ступень().средство;
        return средство || !ДеревянныеВещи.добудетСам(who, мир, цель.ступень()) ? Заказ.дерево(цель.вещь()) : null;
    }

    public static List<Заказ> сделаетИз(BoryaEntity who, ServerWorld мир, List<Заказ> нужны, int камняЕсть) {
        ArrayList<Заказ> сделает = new ArrayList<Заказ>();
        int камня = камняЕсть;
        for (Заказ з : нужны) {
            Заказ с = ДеревянныеВещи.сейчас(who, мир, з, камня);
            if (с == null) continue;
            камня -= с.камня();
            сделает.add(с);
        }
        return сделает;
    }

    public static Заказ топорСейчас(BoryaEntity who, ServerWorld мир) {
        Ступень с = ДеревянныеВещи.лучшая(Вещь.ТОПОР);
        return с == null ? null : ДеревянныеВещи.сейчас(who, мир, new Заказ(Вещь.ТОПОР, с), ДеревянныеВещи.камняУНего(who));
    }

    public static List<Заказ> ждутКамня(List<Заказ> нужны, int камняЕсть) {
        ArrayList<Заказ> ждут = new ArrayList<Заказ>();
        int камня = камняЕсть;
        for (Заказ з : нужны) {
            if (з.ступень() != Ступень.КАМЕНЬ) continue;
            if (камня >= з.камня()) {
                камня -= з.камня();
                continue;
            }
            ждут.add(з);
        }
        return ждут;
    }

    public static List<Заказ> наДерево(BoryaEntity who, ServerWorld мир) {
        List<Заказ> нужны = ДеревянныеВещи.нужны(who);
        if (ДеревянныеВещи.каменные(нужны).isEmpty()) {
            return нужны;
        }
        int камня = ДеревянныеВещи.камняУНего(who) + (who.дом().дом() == null ? 0 : ДеревянныеВещи.камняВСундуках(who, мир));
        ArrayList<Заказ> всё = new ArrayList<Заказ>(ДеревянныеВещи.сделаетИз(who, мир, нужны, камня));
        for (Заказ з : ДеревянныеВещи.ждутКамня(нужны, камня)) {
            if (всё.contains(з)) continue;
            всё.add(з);
        }
        return всё;
    }

    static boolean вынутьКамень(BoryaEntity who, int сколько) {
        if (ДеревянныеВещи.камняУНего(who) < сколько) {
            return false;
        }
        Inventory мешок = who.bag();
        int осталось = сколько;
        for (int i = 0; i < мешок.size() && осталось > 0; ++i) {
            ItemStack s = мешок.getStack(i);
            if (!ДеревянныеВещи.камень(s)) continue;
            int взял = Math.min(осталось, s.getCount());
            s.decrement(взял);
            осталось -= взял;
            if (!s.isEmpty()) continue;
            мешок.setStack(i, ItemStack.EMPTY);
        }
        мешок.markDirty();
        ItemStack рука = who.getMainHandStack();
        if (осталось > 0 && ДеревянныеВещи.камень(рука)) {
            рука.decrement(Math.min(осталось, рука.getCount()));
        }
        return true;
    }

    public static boolean наборНужен() {
        return ДеревянныеВещи.добыча() && ДеревянныеВещи.каменьКакВИгре() && Кирка.ступеньКирки() >= 1;
    }

    public static boolean наборСДосками() {
        return ДеревянныеВещи.наборНужен() && Кирка.ступеньКирки() < 2;
    }

    public static boolean наборПолон(BoryaEntity who) {
        return !ДеревянныеВещи.наборНужен() || ДеревянныеВещи.верстакВМешке(who) && net.donila.friend.box.Box.count(who.bag(), ДеревянныеВещи::палка) >= 2 && (!ДеревянныеВещи.наборСДосками() || net.donila.friend.box.Box.count(who.bag(), ДеревянныеВещи::доска) >= 3);
    }

    public static int досокНаНабор(BoryaEntity who) {
        int досок;
        if (!ДеревянныеВещи.наборНужен()) {
            return 0;
        }
        int n = досок = ДеревянныеВещи.верстакВМешке(who) ? 0 : 4;
        if (net.donila.friend.box.Box.count(who.bag(), ДеревянныеВещи::палка) < 2) {
            досок += 2;
        }
        if (ДеревянныеВещи.наборСДосками()) {
            досок += Math.max(0, 3 - net.donila.friend.box.Box.count(who.bag(), ДеревянныеВещи::доска));
        }
        return досок;
    }

    public static boolean собратьНабор(BoryaEntity who, ServerWorld мир) {
        if (!ДеревянныеВещи.наборНужен()) {
            return true;
        }
        if (!ДеревянныеВещи.верстакВМешке(who) && !ДеревянныеВещи.сделатьВерстак(who, мир)) {
            return false;
        }
        if (!ДеревянныеВещи.вПалки(who, мир, 2, ДеревянныеВещи.наборСДосками() ? 3 : 0)) {
            return false;
        }
        if (ДеревянныеВещи.наборСДосками()) {
            ДеревянныеВещи.вДоски(who, мир, 3);
        }
        return ДеревянныеВещи.наборПолон(who);
    }

    public static boolean бревно(ItemStack s) {
        return s.isIn(ItemTags.LOGS);
    }

    public static boolean доска(ItemStack s) {
        return s.isIn(ItemTags.PLANKS);
    }

    public static boolean палка(ItemStack s) {
        return s.isOf(Items.STICK);
    }

    public static boolean дерево(ItemStack s) {
        return ДеревянныеВещи.бревно(s) || ДеревянныеВещи.доска(s) || ДеревянныеВещи.палка(s);
    }

    public static boolean своёДерево(ItemStack s) {
        return ДеревянныеВещи.дерево(s) || s.isOf(Items.CRAFTING_TABLE);
    }

    public static Дерево вЯщике(Inventory ящик) {
        return new Дерево(net.donila.friend.box.Box.count(ящик, ДеревянныеВещи::бревно), net.donila.friend.box.Box.count(ящик, ДеревянныеВещи::доска), net.donila.friend.box.Box.count(ящик, ДеревянныеВещи::палка));
    }

    public static Дерево вМешке(BoryaEntity who) {
        return ДеревянныеВещи.вЯщике(who.bag());
    }

    public static int досокНа(List<Заказ> вещи, boolean верстак, int палокЕсть) {
        int досок = 0;
        int палок = 0;
        for (Заказ з : вещи) {
            досок += з.досок();
            палок += з.палок();
        }
        int палокДелать = Math.max(0, палок - палокЕсть);
        return (досок += 2 * ((палокДелать + 3) / 4)) + (верстак ? 4 : 0);
    }

    public static boolean хватит(Дерево есть, List<Заказ> вещи, boolean верстак) {
        return есть.вДосках() >= ДеревянныеВещи.досокНа(вещи, верстак, есть.палок());
    }

    public static int брёвенНеХватает(Дерево есть, List<Заказ> вещи, boolean верстак) {
        int нет = ДеревянныеВещи.досокНа(вещи, верстак, есть.палок()) - есть.вДосках();
        return нет <= 0 ? 0 : (нет + 4 - 1) / 4;
    }

    public static Дерево своё(BoryaEntity who, ServerWorld мир, int неЕго) {
        Дерево мешок = ДеревянныеВещи.вМешке(who);
        Дерево есть = new Дерево(Math.max(0, мешок.брёвен() - неЕго), мешок.досок(), мешок.палок());
        return who.дом().дом() == null ? есть : есть.плюс(ДеревянныеВещи.вСундуках(who, мир));
    }

    public static boolean верстакЕсть(BoryaEntity who, ServerWorld мир) {
        HomeMemory.Дом дом = who.дом().дом();
        BlockPos где = дом == null ? who.getBlockPos() : BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z());
        return ДеревянныеВещи.верстакРядом(мир, где) != null || ДеревянныеВещи.верстакВМешке(who);
    }

    public static int брёвенСебе(BoryaEntity who, ServerWorld мир, List<Заказ> нужны, int неЕго) {
        Дерево есть = ДеревянныеВещи.своё(who, мир, неЕго);
        int нет = ДеревянныеВещи.досокНа(нужны, !ДеревянныеВещи.верстакЕсть(who, мир), есть.палок()) + ДеревянныеВещи.досокНаНабор(who) + 32 - есть.вДосках();
        return нет <= 0 ? 0 : (нет + 4 - 1) / 4;
    }

    public static List<BlockPos> сундукиДома(BoryaEntity who, ServerWorld мир) {
        HomeMemory.Дом дом = who.дом().дом();
        ArrayList<BlockPos> сундуки = new ArrayList<BlockPos>();
        if (дом == null) {
            return сундуки;
        }
        int cx = (int)Math.floor(дом.x());
        int cz = (int)Math.floor(дом.z());
        for (int кx = ChunkSectionPos.getSectionCoord((int)(cx - 24)); кx <= ChunkSectionPos.getSectionCoord((int)(cx + 24)); ++кx) {
            for (int кz = ChunkSectionPos.getSectionCoord((int)(cz - 24)); кz <= ChunkSectionPos.getSectionCoord((int)(cz + 24)); ++кz) {
                WorldChunk кусок = мир.getChunkManager().getWorldChunk(кx, кz);
                if (кусок == null) continue;
                for (BlockEntity be : кусок.getBlockEntities().values()) {
                    BlockPos p2 = be.getPos();
                    if (!(be instanceof ChestBlockEntity) || Math.abs(p2.getX() - cx) > 24 || Math.abs(p2.getZ() - cz) > 24 || p2.getY() < дом.низ() - 1 || p2.getY() > дом.верх() + 1 || !BoryaBed.вДоме(дом, p2) || Compat.smartNpcОхраняемыйБлок(мир, p2) || net.donila.friend.box.Box.trapped((World)мир, p2)) continue;
                    сундуки.add(p2.toImmutable());
                }
            }
        }
        сундуки.sort(Comparator.comparingDouble(p -> p.getSquaredDistance((Position)who.getPos())));
        return сундуки;
    }

    public static Дерево вСундуках(BoryaEntity who, ServerWorld мир) {
        Дерево всего = new Дерево(0, 0, 0);
        for (BlockPos p : ДеревянныеВещи.сундукиДома(who, мир)) {
            Inventory ящик = net.donila.friend.box.Box.at((World)мир, p);
            if (ящик == null) continue;
            всего = всего.плюс(ДеревянныеВещи.вЯщике(ящик));
        }
        return всего;
    }

    public static BlockPos сундукС(BoryaEntity who, ServerWorld мир, Predicate<ItemStack> что) {
        for (BlockPos p : ДеревянныеВещи.сундукиДома(who, мир)) {
            Inventory ящик = net.donila.friend.box.Box.at((World)мир, p);
            if (ящик == null || !net.donila.friend.box.Box.has(ящик, что)) continue;
            return p;
        }
        return null;
    }

    public static BlockPos сундукКуда(BoryaEntity who, ServerWorld мир, Predicate<ItemStack> что) {
        Inventory мешок = who.bag();
        for (BlockPos p : ДеревянныеВещи.сундукиДома(who, мир)) {
            Inventory ящик = net.donila.friend.box.Box.at((World)мир, p);
            if (ящик == null) continue;
            for (int i = 0; i < мешок.size(); ++i) {
                ItemStack s = мешок.getStack(i);
                if (!что.test(s) || !ДеревянныеВещи.влезет(ящик, s)) continue;
                return p;
            }
        }
        return null;
    }

    private static boolean влезет(Inventory ящик, ItemStack s) {
        for (int i = 0; i < ящик.size(); ++i) {
            ItemStack там = ящик.getStack(i);
            if ((!там.isEmpty() || !ящик.isValid(i, s)) && (!ItemStack.areItemsAndComponentsEqual((ItemStack)там, (ItemStack)s) || там.getCount() >= там.getMaxCount())) continue;
            return true;
        }
        return false;
    }

    public static ItemStack готоваяВ(Inventory ящик, Вещь в, List<ItemStack> мои, Ступень нужна) {
        ItemStack лучшая = ДеревянныеВещи.готоваяВ(ящик, в, мои);
        if (нужна == null || лучшая.isEmpty()) {
            return лучшая;
        }
        return ДеревянныеВещи.хуже(в, List.of(лучшая), нужна) ? ItemStack.EMPTY : лучшая;
    }

    public static ItemStack готоваяВ(Inventory ящик, Вещь в, List<ItemStack> мои) {
        int лучшаяМоя = мои.stream().filter(s -> !ДеревянныеВещи.почтиСломана(s)).mapToInt(s -> ДеревянныеВещи.вес(в, s)).max().orElse(Integer.MIN_VALUE);
        ItemStack лучшая = ItemStack.EMPTY;
        for (int i = 0; i < ящик.size(); ++i) {
            ItemStack s2 = ящик.getStack(i);
            if (!ДеревянныеВещи.годна(в, s2) || ДеревянныеВещи.почтиСломана(s2) || ДеревянныеВещи.вес(в, s2) <= лучшаяМоя || !лучшая.isEmpty() && ДеревянныеВещи.вес(в, s2) <= ДеревянныеВещи.вес(в, лучшая)) continue;
            лучшая = s2;
        }
        return лучшая;
    }

    public static BlockPos верстакРядом(ServerWorld мир, BlockPos где) {
        BlockPos лучший = null;
        double ближе = 1024.0;
        int даль = 32;
        for (int кx = ChunkSectionPos.getSectionCoord((int)(где.getX() - даль)); кx <= ChunkSectionPos.getSectionCoord((int)(где.getX() + даль)); ++кx) {
            for (int кz = ChunkSectionPos.getSectionCoord((int)(где.getZ() - даль)); кz <= ChunkSectionPos.getSectionCoord((int)(где.getZ() + даль)); ++кz) {
                WorldChunk кусок = мир.getChunkManager().getWorldChunk(кx, кz);
                if (кусок == null) continue;
                ChunkSection[] части = кусок.getSectionArray();
                for (int ч = 0; ч < части.length; ++ч) {
                    ChunkSection часть = части[ч];
                    int низЧасти = ChunkSectionPos.getBlockCoord((int)(кусок.getBottomSectionCoord() + ч));
                    if (часть == null || часть.isEmpty() || Math.abs(низЧасти + 8 - где.getY()) > 24 || !часть.hasAny(s -> s.isOf(Blocks.CRAFTING_TABLE))) continue;
                    for (int x = 0; x < 16; ++x) {
                        for (int y = 0; y < 16; ++y) {
                            for (int z = 0; z < 16; ++z) {
                                BlockPos p;
                                double д;
                                if (!часть.getBlockState(x, y, z).isOf(Blocks.CRAFTING_TABLE) || !((д = (p = new BlockPos(ChunkSectionPos.getBlockCoord((int)кx) + x, низЧасти + y, ChunkSectionPos.getBlockCoord((int)кz) + z)).getSquaredDistance((Vec3i)где)) <= ближе) || Compat.smartNpcОхраняемыйБлок(мир, p)) continue;
                                ближе = д;
                                лучший = p;
                            }
                        }
                    }
                }
            }
        }
        return лучший;
    }

    public static boolean верстакВМешке(BoryaEntity who) {
        return net.donila.friend.box.Box.has(who.bag(), s -> s.isOf(Items.CRAFTING_TABLE));
    }

    public static BlockPos гдеПоставить(ServerWorld мир, BoryaEntity who, BlockPos около) {
        BlockPos лучшее = null;
        double лучше = Double.MAX_VALUE;
        for (int dy = -1; dy <= 1; ++dy) {
            for (int dx = -2; dx <= 2; ++dx) {
                for (int dz = -2; dz <= 2; ++dz) {
                    BlockPos p = около.add(dx, dy, dz);
                    double д = Math.abs(Math.hypot(dx, dz) - 1.5) + (double)Math.abs(dy) * 0.7;
                    if (д >= лучше || !ДеревянныеВещи.можноПоставить(мир, who, p)) continue;
                    лучше = д;
                    лучшее = p.toImmutable();
                }
            }
        }
        return лучшее;
    }

    public static boolean можноПоставить(ServerWorld мир, BoryaEntity who, BlockPos p) {
        if (Compat.smartNpcОхраняемыйБлок(мир, p)) {
            return false;
        }
        BlockState там = мир.getBlockState(p);
        if (!(там.isReplaceable() && там.getFluidState().isEmpty() && мир.getBlockState(p.down()).isSideSolidFullSquare((BlockView)мир, p.down(), Direction.UP))) {
            return false;
        }
        Box клетка = new Box(p);
        if (who.getBoundingBox().intersects(клетка)) {
            return false;
        }
        for (PlayerEntity игрок : мир.getPlayers()) {
            if (!игрок.getBoundingBox().intersects(клетка)) continue;
            return false;
        }
        return true;
    }

    public static BlockPos гдеВстать(ServerWorld мир, BoryaEntity who, BlockPos верстак) {
        BlockPos лучшее = null;
        double лучше = Double.MAX_VALUE;
        for (Direction сторона : Direction.Type.HORIZONTAL) {
            for (int dy = -1; dy <= 1; ++dy) {
                double д;
                BlockPos p = верстак.offset(сторона).up(dy);
                if (!мир.getBlockState(p).getCollisionShape((BlockView)мир, p).isEmpty() || !мир.getBlockState(p.up()).getCollisionShape((BlockView)мир, p.up()).isEmpty() || !мир.getBlockState(p).getFluidState().isEmpty() || !мир.getBlockState(p.down()).isSideSolidFullSquare((BlockView)мир, p.down(), Direction.UP) || !((д = p.getSquaredDistance((Position)who.getPos())) < лучше)) continue;
                лучше = д;
                лучшее = p.toImmutable();
            }
        }
        return лучшее != null ? лучшее : верстак;
    }

    public static boolean поставитьВерстак(BoryaEntity who, ServerWorld мир, BlockPos где) {
        if (!ДеревянныеВещи.можноПоставить(мир, who, где) || Toss.take(who.bag(), new ItemStack((ItemConvertible)Items.CRAFTING_TABLE), 1).isEmpty()) {
            return false;
        }
        if (!мир.getBlockState(где).isAir()) {
            мир.breakBlock(где, false, (Entity)who);
        }
        BlockState s = Blocks.CRAFTING_TABLE.getDefaultState();
        мир.setBlockState(где, s, 3);
        мир.playSound(null, где, s.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0f, 0.8f);
        мир.emitGameEvent((RegistryEntry)GameEvent.BLOCK_PLACE, где, GameEvent.Emitter.of((Entity)who, (BlockState)s));
        who.swingHand(Hand.MAIN_HAND);
        return true;
    }

    public static boolean забратьВерстак(BoryaEntity who, ServerWorld мир, BlockPos где) {
        if (где == null || !мир.getBlockState(где).isOf(Blocks.CRAFTING_TABLE)) {
            return false;
        }
        if (Compat.smartNpcНельзя(who, где)) {
            return false;
        }
        who.swingHand(Hand.MAIN_HAND);
        мир.breakBlock(где, false, (Entity)who);
        ItemStack остаток = who.stow(new ItemStack((ItemConvertible)Items.CRAFTING_TABLE));
        if (!остаток.isEmpty()) {
            who.dropStack(остаток);
        }
        return true;
    }

    static ItemStack доскиИз(ServerWorld мир, ItemStack бревно) {
        CraftingRecipeInput вход = CraftingRecipeInput.create((int)1, (int)1, List.of(бревно.copyWithCount(1)));
        return мир.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, вход, (World)мир).map(р -> ((CraftingRecipe)р.value()).craft(вход, (RegistryWrapper.WrapperLookup)мир.getRegistryManager())).filter(ДеревянныеВещи::доска).orElse(ItemStack.EMPTY);
    }

    static int вДоски(BoryaEntity who, ServerWorld мир, int надо) {
        Inventory мешок = who.bag();
        int ушло = 0;
        for (int i = 0; i < мешок.size() && net.donila.friend.box.Box.count(мешок, ДеревянныеВещи::доска) < надо; ++i) {
            ItemStack доски;
            ItemStack s = мешок.getStack(i);
            while (ДеревянныеВещи.бревно(s) && net.donila.friend.box.Box.count(мешок, ДеревянныеВещи::доска) < надо && !(доски = ДеревянныеВещи.доскиИз(мир, s)).isEmpty()) {
                s.decrement(1);
                if (s.isEmpty()) {
                    мешок.setStack(i, ItemStack.EMPTY);
                }
                мешок.markDirty();
                ItemStack остаток = who.stow(доски);
                if (!остаток.isEmpty()) {
                    who.dropStack(остаток);
                }
                ++ушло;
            }
        }
        return ушло;
    }

    static boolean вынуть(BoryaEntity who, Predicate<ItemStack> что, int сколько) {
        Inventory мешок = who.bag();
        if (net.donila.friend.box.Box.count(мешок, что) < сколько) {
            return false;
        }
        int осталось = сколько;
        for (int i = 0; i < мешок.size() && осталось > 0; ++i) {
            ItemStack s = мешок.getStack(i);
            if (!что.test(s)) continue;
            int взял = Math.min(осталось, s.getCount());
            s.decrement(взял);
            осталось -= взял;
            if (!s.isEmpty()) continue;
            мешок.setStack(i, ItemStack.EMPTY);
        }
        мешок.markDirty();
        return true;
    }

    static boolean вПалки(BoryaEntity who, ServerWorld мир, int надо, int досокОставить) {
        while (net.donila.friend.box.Box.count(who.bag(), ДеревянныеВещи::палка) < надо) {
            ДеревянныеВещи.вДоски(who, мир, досокОставить + 2);
            if (!ДеревянныеВещи.вынуть(who, ДеревянныеВещи::доска, 2)) {
                return false;
            }
            ItemStack остаток = who.stow(new ItemStack((ItemConvertible)Items.STICK, 4));
            if (остаток.isEmpty()) continue;
            who.dropStack(остаток);
        }
        return true;
    }

    public static ItemStack сделать(BoryaEntity who, ServerWorld мир, Заказ з) {
        Вещь в = з.вещь();
        if (!ДеревянныеВещи.хватит(ДеревянныеВещи.вМешке(who), List.of(з), false) || ДеревянныеВещи.камняУНего(who) < з.камня()) {
            return ItemStack.EMPTY;
        }
        if (!ДеревянныеВещи.вПалки(who, мир, з.палок(), з.досок())) {
            return ItemStack.EMPTY;
        }
        if (з.ступень() == Ступень.ЖЕЛЕЗО) {
            if (ЖелезныеВещи.слитковУНего(who) < з.железа() || !ДеревянныеВещи.вынуть(who, ДеревянныеВещи::палка, з.палок())) {
                return ItemStack.EMPTY;
            }
            if (!ЖелезныеВещи.вынутьСлитки(who, з.железа())) {
                who.stow(new ItemStack((ItemConvertible)Items.STICK, з.палок()));
                return ItemStack.EMPTY;
            }
            return new ItemStack((ItemConvertible)в.железная);
        }
        if (з.ступень() == Ступень.КАМЕНЬ) {
            if (!ДеревянныеВещи.вынуть(who, ДеревянныеВещи::палка, з.палок())) {
                return ItemStack.EMPTY;
            }
            if (!ДеревянныеВещи.вынутьКамень(who, з.камня())) {
                who.stow(new ItemStack((ItemConvertible)Items.STICK, з.палок()));
                return ItemStack.EMPTY;
            }
            return new ItemStack((ItemConvertible)в.каменная);
        }
        ДеревянныеВещи.вДоски(who, мир, в.досок);
        if (!ДеревянныеВещи.вынуть(who, ДеревянныеВещи::палка, в.палок)) {
            return ItemStack.EMPTY;
        }
        if (!ДеревянныеВещи.вынуть(who, ДеревянныеВещи::доска, в.досок)) {
            who.stow(new ItemStack((ItemConvertible)Items.STICK, в.палок));
            return ItemStack.EMPTY;
        }
        return new ItemStack((ItemConvertible)в.деревянная);
    }

    public static boolean сделатьВерстак(BoryaEntity who, ServerWorld мир) {
        ДеревянныеВещи.вДоски(who, мир, 4);
        if (!ДеревянныеВещи.вынуть(who, ДеревянныеВещи::доска, 4)) {
            return false;
        }
        ItemStack остаток = who.stow(new ItemStack((ItemConvertible)Items.CRAFTING_TABLE));
        if (!остаток.isEmpty()) {
            who.dropStack(остаток);
        }
        return true;
    }

    public static int брёвенВМешке(BoryaEntity who) {
        return net.donila.friend.box.Box.count(who.bag(), ДеревянныеВещи::бревно);
    }

    public static PlayerEntity тыРядом(BoryaEntity who) {
        PlayerEntity ты = who.getWorld().getClosestPlayer((Entity)who, 16.0);
        return ты != null && !ты.isSpectator() && ты.isAlive() ? ты : null;
    }

    static {
        СТЕНД = System.getProperty("fabric-api.gametest") != null;
    }

    public static enum Ступень {
        ДЕРЕВО(null),
        КАМЕНЬ(Вещь.КИРКА),
        ЖЕЛЕЗО(Вещь.КИРКА);

        public final Вещь средство;

        private Ступень(Вещь средство) {
            this.средство = средство;
        }
    }

    public static enum Вещь {
        МЕЧ(Items.WOODEN_SWORD, Items.STONE_SWORD, Items.IRON_SWORD, 31, 2, 1, "деревянный меч", "каменный меч", "железный меч", "делает меч"),
        КИРКА(Items.WOODEN_PICKAXE, Items.STONE_PICKAXE, Items.IRON_PICKAXE, 27, 3, 2, "деревянная кирка", "каменная кирка", "железная кирка", "делает кирку"),
        ТОПОР(Items.WOODEN_AXE, Items.STONE_AXE, Items.IRON_AXE, 28, 3, 2, "деревянный топор", "каменный топор", "железный топор", "делает топор"),
        ЛОПАТА(Items.WOODEN_SHOVEL, Items.STONE_SHOVEL, Items.IRON_SHOVEL, 29, 1, 2, "деревянная лопата", "каменная лопата", "железная лопата", "делает лопату"),
        МОТЫГА(Items.WOODEN_HOE, Items.STONE_HOE, Items.IRON_HOE, 30, 2, 2, "деревянная мотыга", "каменная мотыга", "железная мотыга", "делает мотыгу");

        public final Item деревянная;
        public final Item каменная;
        public final Item железная;
        public final int ячейка;
        public final int досок;
        public final int палок;
        public final String имя;
        public final String имяКаменной;
        public final String имяЖелезной;
        public final String дело;

        private Вещь(Item деревянная, Item каменная, Item железная, int ячейка, int досок, int палок, String имя, String имяКаменной, String имяЖелезной, String дело) {
            this.деревянная = деревянная;
            this.каменная = каменная;
            this.железная = железная;
            this.имяЖелезной = имяЖелезной;
            this.ячейка = ячейка;
            this.досок = досок;
            this.палок = палок;
            this.имя = имя;
            this.имяКаменной = имяКаменной;
            this.дело = дело;
        }

        public Item предмет(Ступень с) {
            return с == Ступень.ЖЕЛЕЗО ? this.железная : (с == Ступень.КАМЕНЬ ? this.каменная : this.деревянная);
        }

        public String имя(Ступень с) {
            return с == Ступень.ЖЕЛЕЗО ? this.имяЖелезной : (с == Ступень.КАМЕНЬ ? this.имяКаменной : this.имя);
        }

        public int камня() {
            return this.досок;
        }

        public boolean этоОна(ItemStack s) {
            if (s.isEmpty()) {
                return false;
            }
            return switch (this.ordinal()) {
                default -> throw new MatchException(null, null);
                case 0 -> s.getItem() instanceof SwordItem;
                case 1 -> s.isIn(ItemTags.PICKAXES);
                case 2 -> s.isIn(ItemTags.AXES);
                case 3 -> s.isIn(ItemTags.SHOVELS);
                case 4 -> s.isIn(ItemTags.HOES);
            };
        }

        public int бит() {
            return 1 << this.ordinal();
        }

        public static Вещь из(ItemStack s) {
            for (Вещь в : Вещь.values()) {
                if (!s.isOf(в.деревянная) && !s.isOf(в.каменная)) continue;
                return в;
            }
            return null;
        }
    }

    public record Заказ(Вещь вещь, Ступень ступень) implements Изделие
    {
        public static Заказ дерево(Вещь в) {
            return new Заказ(в, Ступень.ДЕРЕВО);
        }

        @Override
        public Item предмет() {
            return this.вещь.предмет(this.ступень);
        }

        @Override
        public String имя() {
            return this.вещь.имя(this.ступень);
        }

        @Override
        public String дело() {
            return this.вещь.дело;
        }

        @Override
        public int железа() {
            return this.ступень == Ступень.ЖЕЛЕЗО ? this.вещь.досок : 0;
        }

        @Override
        public int досокСверх() {
            return 0;
        }

        public int досок() {
            return this.ступень == Ступень.ДЕРЕВО ? this.вещь.досок : 0;
        }

        public int палок() {
            return this.вещь.палок;
        }

        public int камня() {
            return this.ступень == Ступень.КАМЕНЬ ? this.вещь.камня() : 0;
        }

        public int бит() {
            return 1 << this.вещь.ordinal() + this.ступень.ordinal() * Вещь.values().length;
        }

        @Override
        public String toString() {
            return this.имя();
        }
    }

    public record Дерево(int брёвен, int досок, int палок) {
        public int вДосках() {
            return this.брёвен * 4 + this.досок;
        }

        Дерево плюс(Дерево д) {
            return new Дерево(this.брёвен + д.брёвен, this.досок + д.досок, this.палок + д.палок);
        }
    }

    public static interface Изделие {
        public Item предмет();

        public String имя();

        public String дело();

        public Ступень ступень();

        public int железа();

        public int досокСверх();
    }
}

