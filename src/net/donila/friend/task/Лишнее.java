/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.donila.friend.box.Box;
import net.donila.friend.compat.Compat;
import net.donila.friend.box.Сортировка;
import net.donila.friend.box.Сундуки;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.food.Food;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.task.ДеревянныеВещи;
import net.donila.friend.task.ЖелезныеВещи;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.Поесть;
import net.donila.friend.task.Ценности;
import net.minecraft.block.ChestBlock;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

public final class Лишнее {
    public static final int РЯД = 9;
    static final double ЕДЫ_СЕБЕ = 10.0;
    static final int ПРОСТОЕ = 0;
    static final int С_ЗВЕРЯ = 1;
    static final int ЗАПАСНОЕ = 2;
    static final int ПРОЧЕЕ = 3;
    static final int НИКОГДА = -1;

    private Лишнее() {
    }

    public static int[] своё(BoryaEntity who) {
        Inventory мешок = who.bag();
        int[] своё = new int[27];
        ArrayList<Integer> еда = new ArrayList<Integer>();
        for (int i = 0; i < 27; ++i) {
            ItemStack s = мешок.getStack(i);
            if (s.isEmpty()) continue;
            if (Лишнее.твоёИлиНужное(who, s)) {
                своё[i] = s.getCount();
                continue;
            }
            if (!Поесть.можноСамому(s)) continue;
            еда.add(i);
        }
        // Сначала самая ценная еда остаётся себе; слабую уносим лишним (issue #56).
        еда.sort((a, b) -> Double.compare(Food.restores(мешок.getStack(b.intValue())), Food.restores(мешок.getStack(a.intValue()))));
        double набрано = 0.0;
        Iterator iterator = еда.iterator();
        while (iterator.hasNext()) {
            int надо;
            int i = (Integer)iterator.next();
            if (набрано >= 10.0) break;
            ItemStack s = мешок.getStack(i);
            double даёт = Math.max(0.1, Food.restores(s));
            своё[i] = надо = Math.min(s.getCount(), (int)Math.ceil((10.0 - набрано) / даёт));
            набрано += (double)надо * даёт;
        }
        return своё;
    }

    static boolean твоёИлиНужное(BoryaEntity who, ItemStack s) {
        if (Compat.защищено(s)) {
            return true;
        }
        if (s.isIn(ItemTags.BEDS)) {
            return true;
        }
        if (who.дрова() != null && s.isIn(ItemTags.LOGS)) {
            return true;
        }
        if (ДеревянныеВещи.добыча() && (ДеревянныеВещи.своёДерево(s) || ЖелезныеВещи.своё(who, s))) {
            return true;
        }
        return who.подЗемлёй().естьТвоя() && ПодЗемлёй.рудное(s);
    }

    public static int мест(BoryaEntity who) {
        int[] своё = Лишнее.своё(who);
        int n = 0;
        for (int i = 0; i < 27; ++i) {
            if (who.bag().getStack(i).getCount() <= своё[i]) continue;
            ++n;
        }
        return n;
    }

    public static boolean забит(BoryaEntity who) {
        for (int i = 0; i < 27; ++i) {
            if (!who.bag().getStack(i).isEmpty()) continue;
            return false;
        }
        return true;
    }

    static int ступень(ItemStack s) {
        if (s.contains(DataComponentTypes.FOOD) || Ценности.метка(s) != null || s.isIn(ItemTags.BEDS)) {
            return -1;
        }
        if (s.isOf(Items.GRAVEL) || s.isOf(Items.SAND) || s.isOf(Items.RED_SAND) || s.isOf(Items.FLINT) || s.isIn(ItemTags.SAPLINGS) || s.isOf(Items.STICK) || s.isIn(ItemTags.VILLAGER_PLANTABLE_SEEDS) || s.isOf(Items.WHEAT_SEEDS) || МешокБори.блок(s) || s.isOf(Items.COBBLED_DEEPSLATE) || s.isOf(Items.ANDESITE) || s.isOf(Items.DIORITE) || s.isOf(Items.GRANITE) || s.isOf(Items.TUFF) || s.isOf(Items.NETHERRACK) || s.isOf(Items.DEAD_BUSH) || s.isOf(Items.SHORT_GRASS) || s.isOf(Items.FERN) || s.isOf(Items.CLAY_BALL) || s.isOf(Items.STONE)) {
            return 0;
        }
        if (s.isOf(Items.LEATHER) || s.isOf(Items.FEATHER) || s.isIn(ItemTags.WOOL)) {
            return 1;
        }
        if (s.getItem() instanceof ArmorItem || МешокБори.своя(s) >= 0 || s.isIn(ItemTags.SHOVELS)) {
            return 2;
        }
        return 3;
    }

    public static ItemStack выкинуть(BoryaEntity who) {
        Inventory мешок = who.bag();
        int[] своё = Лишнее.своё(who);
        int лучшее = -1;
        int ступеньЛучшего = Integer.MAX_VALUE;
        for (int i = 0; i < 27; ++i) {
            int с;
            ItemStack s = мешок.getStack(i);
            if (s.isEmpty() || своё[i] > 0 || (с = Лишнее.ступень(s)) == -1 || с >= ступеньЛучшего && (с != ступеньЛучшего || s.getCount() >= мешок.getStack(лучшее).getCount())) continue;
            лучшее = i;
            ступеньЛучшего = с;
        }
        if (лучшее < 0) {
            return ItemStack.EMPTY;
        }
        ItemStack что = мешок.getStack(лучшее).copy();
        мешок.setStack(лучшее, ItemStack.EMPTY);
        мешок.markDirty();
        Vec3d взгляд = who.getRotationVector();
        Vec3d вбок = new Vec3d(-взгляд.z, 0.0, взгляд.x);
        Vec3d куда = вбок.lengthSquared() < 1.0E-4 ? who.getPos().add(1.3, 0.0, 0.0) : who.getPos().add(вбок.normalize().multiply(1.3));
        Toss.подНоги((LivingEntity)who, что, куда);
        return что;
    }

    /** Преобладающая категория лишнего по количеству предметов, а не по первому слоту. */
    private static int главнаяКатегория(List<ItemStack> лишнее) {
        int[] счёт = new int[5];
        for (ItemStack s : лишнее) {
            int к = Сортировка.категория(s);
            if (к < 0) continue;
            счёт[к] += s.getCount();
        }
        int лучший = 0;
        for (int i = 1; i < счёт.length; ++i) {
            if (счёт[i] > счёт[лучший]) лучший = i;
        }
        return лучший;
    }

    public static BlockPos сундук(BoryaEntity who, ServerWorld мир, double даль) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z()) > даль + 24.0) {
            return null;
        }
        List<ItemStack> лишнее = Лишнее.лишнее(who);
        if (лишнее.isEmpty()) {
            return null;
        }
        int cx = MathHelper.floor((double)дом.x());
        int cz = MathHelper.floor((double)дом.z());
        int нужная = Лишнее.главнаяКатегория(лишнее);
        BlockPos лучший = null;
        double ближе = Double.MAX_VALUE;
        int лучшийСчёт = Integer.MAX_VALUE;
        // Раньше перебирались все клетки дома (десятки тысяч), и на каждой
        // читался блок. Теперь — только блок-сущности загруженных кусков.
        for (BlockPos p : Сундуки.вРядом(мир, cx, cz, 24, дом.низ() - 1, дом.верх() + 1)) {
            Inventory ящик;
            double d;
            if (Box.trapped((World)мир, p) || !BoryaBed.вДоме(дом, p)
                || (d = who.squaredDistanceTo(Vec3d.ofCenter(p))) > даль * даль
                || (ящик = Box.at((World)мир, p)) == null || !Лишнее.местоЕсть(ящик, лишнее)) {
                continue;
            }
            int cat = Сортировка.категорияСундука(ящик);
            int счёт = cat == нужная ? 0 : (cat < 0 ? 1 : 2);
            if (счёт > лучшийСчёт || счёт == лучшийСчёт && d >= ближе) {
                continue;
            }
            лучший = p.toImmutable();
            ближе = d;
            лучшийСчёт = счёт;
        }
        return лучший;
    }

    static List<ItemStack> лишнее(BoryaEntity who) {
        Inventory мешок = who.bag();
        int[] своё = Лишнее.своё(who);
        ArrayList<ItemStack> всё = new ArrayList<ItemStack>();
        for (int i = 0; i < 27; ++i) {
            ItemStack s = мешок.getStack(i);
            if (s.getCount() <= своё[i]) continue;
            всё.add(s.copyWithCount(s.getCount() - своё[i]));
        }
        return всё;
    }

    static boolean местоЕсть(Inventory ящик, List<ItemStack> что) {
        for (int i = 0; i < ящик.size(); ++i) {
            ItemStack там = ящик.getStack(i);
            for (ItemStack s : что) {
                if (!(там.isEmpty() ? ящик.isValid(i, s) : ItemStack.areItemsAndComponentsEqual((ItemStack)там, (ItemStack)s) && там.getCount() < там.getMaxCount() && ящик.isValid(i, s))) continue;
                return true;
            }
        }
        return false;
    }

    public static int положить(BoryaEntity who, Inventory ящик) {
        Inventory мешок = who.bag();
        int[] своё = Лишнее.своё(who);
        int положил = 0;
        for (int i = 0; i < 27; ++i) {
            ItemStack часть;
            int легло;
            ItemStack s = мешок.getStack(i);
            int лишнего = s.getCount() - своё[i];
            if (лишнего <= 0 || (легло = лишнего - Лишнее.вЯщик(ящик, часть = s.copyWithCount(лишнего)).getCount()) <= 0) continue;
            s.decrement(легло);
            положил += легло;
            if (!s.isEmpty()) continue;
            мешок.setStack(i, ItemStack.EMPTY);
        }
        мешок.markDirty();
        ящик.markDirty();
        return положил;
    }

    static ItemStack вЯщик(Inventory ящик, ItemStack s) {
        int i;
        for (i = 0; i < ящик.size() && !s.isEmpty(); ++i) {
            ItemStack там = ящик.getStack(i);
            if (там.isEmpty() || !ItemStack.areItemsAndComponentsEqual((ItemStack)там, (ItemStack)s) || там.getCount() >= там.getMaxCount() || !ящик.isValid(i, s)) continue;
            int n = Math.min(там.getMaxCount() - там.getCount(), s.getCount());
            там.increment(n);
            s.decrement(n);
        }
        for (i = 0; i < ящик.size() && !s.isEmpty(); ++i) {
            if (!ящик.getStack(i).isEmpty() || !ящик.isValid(i, s)) continue;
            int n = Math.min(s.getCount(), Math.min(s.getMaxCount(), ящик.getMaxCountPerStack()));
            ящик.setStack(i, s.copyWithCount(n));
            s.decrement(n);
        }
        return s;
    }

    static boolean цел(ServerWorld мир, BlockPos p) {
        if (p == null || !мир.canSetBlock(p)) {
            return false;
        }
        if (Compat.smartNpcОхраняемыйБлок(мир, p)) {
            return false;
        }
        net.minecraft.block.BlockState s = мир.getBlockState(p);
        return s.getBlock() instanceof ChestBlock || Compat.createХранилищеБлок(s);
    }

    static boolean нужнаДелу(BoryaEntity who, ItemEntity e) {
        ItemStack s = e.getStack();
        return s.contains(DataComponentTypes.FOOD) || s.isIn(ItemTags.LOGS) || ПодЗемлёй.рудное(s) || e.getOwner() == who;
    }
}

