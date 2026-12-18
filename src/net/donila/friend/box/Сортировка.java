package net.donila.friend.box;

import net.donila.friend.compat.Compat;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.ItemTags;

/**
 * Простая сортировка склада: руда отдельно от семян, дерево отдельно, еда отдельно.
 * Категории: 0 — руда/минералы, 1 — семена/еда, 2 — дерево, 3 — инструменты, 4 — прочее.
 *
 * Совместимо с 1.20.5–1.20.6: теги брони (HEAD_ARMOR и др.) появились в 1.21,
 * поэтому броня определяется через instanceof ArmorItem.
 */
public final class Сортировка {
    public static final int РУДА = 0;
    public static final int ЕДА = 1;
    public static final int ДЕРЕВО = 2;
    public static final int ИНСТРУМЕНТЫ = 3;
    public static final int ПРОЧЕЕ = 4;

    private Сортировка() {
    }

    public static int категория(ItemStack s) {
        if (s.isEmpty()) {
            return -1;
        }

        // Инструменты и броня. Теги оружия/инструментов — с 1.19.3, есть в 1.20.5.
        // Броня — через instanceof ArmorItem (теги *_ARMOR только в 1.21).
        if (s.getItem() instanceof ToolItem || s.getItem() instanceof SwordItem || s.isIn(ItemTags.PICKAXES) || s.isIn(ItemTags.AXES) || s.isIn(ItemTags.SHOVELS)
                || s.isIn(ItemTags.HOES) || s.isIn(ItemTags.SWORDS)
                || s.getItem() instanceof ArmorItem
                || Compat.createОборудование(s)
                || s.isOf(Items.SHIELD) || s.isOf(Items.BOW) || s.isOf(Items.CROSSBOW)
                || s.isOf(Items.TRIDENT) || s.isOf(Items.ARROW) || s.isOf(Items.SPECTRAL_ARROW)) {
            return ИНСТРУМЕНТЫ;
        }

        // Дерево — по тегам. WOODEN_* — с 1.19.3, BAMBOO_BLOCKS — с 1.20.
        if (s.isIn(ItemTags.LOGS) || s.isIn(ItemTags.PLANKS)
                || s.isIn(ItemTags.WOODEN_SLABS) || s.isIn(ItemTags.WOODEN_STAIRS)
                || s.isIn(ItemTags.WOODEN_FENCES) || s.isIn(ItemTags.WOODEN_DOORS)
                || s.isIn(ItemTags.WOODEN_TRAPDOORS) || s.isIn(ItemTags.WOODEN_PRESSURE_PLATES)
                || s.isIn(ItemTags.WOODEN_BUTTONS) || s.isIn(ItemTags.BAMBOO_BLOCKS)
                || s.isOf(Items.STICK) || s.isOf(Items.BAMBOO)
                || s.isOf(Items.CHEST) || s.isOf(Items.TRAPPED_CHEST)) {
            return ДЕРЕВО;
        }

        // Еда — по компоненту FOOD (есть с 1.20.5) или тегам семян/саженцев.
        if (s.contains(DataComponentTypes.FOOD)
                || s.isIn(ItemTags.SAPLINGS) || s.isIn(ItemTags.VILLAGER_PLANTABLE_SEEDS)) {
            return ЕДА;
        }

        // Руды и минералы — по точным суффиксам и списку.
        String путь = Registries.ITEM.getId(s.getItem()).getPath();
        if (путь.startsWith("crushed_raw_")
                || путь.endsWith("_ore") || путь.startsWith("raw_")
                || путь.endsWith("_ingot") || путь.endsWith("_nugget")
                || s.isOf(Items.DIAMOND) || s.isOf(Items.EMERALD) || s.isOf(Items.COAL)
                || s.isOf(Items.CHARCOAL) || s.isOf(Items.LAPIS_LAZULI) || s.isOf(Items.QUARTZ)
                || s.isOf(Items.AMETHYST_SHARD) || s.isOf(Items.NETHERITE_SCRAP)
                || s.isOf(Items.ANCIENT_DEBRIS)
                || s.isOf(Items.REDSTONE) || s.isOf(Items.GLOWSTONE_DUST)
                || s.isOf(Items.IRON_BLOCK) || s.isOf(Items.GOLD_BLOCK)
                || s.isOf(Items.DIAMOND_BLOCK) || s.isOf(Items.EMERALD_BLOCK)
                || s.isOf(Items.COPPER_BLOCK) || s.isOf(Items.REDSTONE_BLOCK)
                || s.isOf(Items.COAL_BLOCK) || s.isOf(Items.LAPIS_BLOCK)
                || s.isOf(Items.QUARTZ_BLOCK) || s.isOf(Items.NETHERITE_BLOCK)
                || s.isOf(Items.AMETHYST_BLOCK)) {
            return РУДА;
        }

        return ПРОЧЕЕ;
    }

    /** Преобладающая категория содержимого сундука; -1 — пустой. */
    public static int категорияСундука(Inventory ящик) {
        int[] счёт = new int[5];
        int всего = 0;
        for (int i = 0; i < ящик.size(); ++i) {
            int к = категория(ящик.getStack(i));
            if (к < 0) {
                continue;
            }
            ++счёт[к];
            ++всего;
        }
        if (всего == 0) {
            return -1;
        }
        int лучший = 0;
        for (int i = 1; i < счёт.length; ++i) {
            if (счёт[i] > счёт[лучший]) {
                лучший = i;
            }
        }
        return счёт[лучший] * 2 >= всего ? лучший : ПРОЧЕЕ;
    }
}