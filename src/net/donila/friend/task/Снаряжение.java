/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.item.Чары;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Follow;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Вернуть;
import net.donila.friend.task.ДеревянныеВещи;
import net.donila.friend.task.ЖелезныеВещи;
import net.donila.friend.task.Инструменты;
import net.donila.friend.task.Получил;
import net.donila.friend.task.Цветы;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterials;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

public final class Снаряжение {
    public static int умеетНаСтенде;
    static final int ЖДЁТ = 600;
    static final double ПРОСИТ_БЛИЖЕ = 8.0;
    static final int УБРАТЬ_ПОСЛЕ = 40;
    private BoryaEntity.Подобрал виделПодарок;
    private long дракаВ = -4611686018427387904L;
    private long лукВзялВ = -4611686018427387904L;
    private long щитВзялВ = -4611686018427387904L;
    private int просилМеч;
    private int просилБроню;
    private long ждётС = -1L;
    private boolean ждётБроню;
    public static boolean размахНаСтенде;
    public static boolean прыжокНаСтенде;
    public static boolean лукНаСтенде;
    public static boolean щитНаСтенде;
    public static boolean скелетыНаСтенде;
    public static boolean криперНаСтенде;
    private ItemStack мечДраки = ItemStack.EMPTY;
    private final Инструменты инструменты = new Инструменты();
    private Получено получено;
    private Обратно обратно;

    boolean лукТолькоВзял(BoryaEntity who) {
        return who.getWorld().getTime() == this.лукВзялВ;
    }

    public boolean щитТолькоВзял(BoryaEntity who) {
        return who.getWorld().getTime() == this.щитВзялВ;
    }

    private boolean можно() {
        return умеетНаСтенде > 0 || OpenSkills.бой();
    }

    public static int ступеньМеча(ItemStack чем) {
        Item item;
        if (Compat.этоПушка(чем)) {
            return 3;
        }
        if (!чем.isEmpty() && чем.getItem() instanceof net.minecraft.item.MaceItem) {
            return 5;
        }
        if (чем.isEmpty() || !(чем.getItem() instanceof SwordItem) || !((item = чем.getItem()) instanceof ToolItem)) {
            return 0;
        }
        ToolItem t = (ToolItem)item;
        if (t.getMaterial() == ToolMaterials.WOOD) {
            return 1;
        }
        if (t.getMaterial() == ToolMaterials.STONE) {
            return 2;
        }
        if (t.getMaterial() == ToolMaterials.IRON || t.getMaterial() == ToolMaterials.GOLD) {
            return 3;
        }
        return t.getMaterial() == ToolMaterials.DIAMOND ? 4 : 5;
    }

    public static int ступеньБрони(ItemStack чем) {
        Item item;
        if (чем.isEmpty() || !((item = чем.getItem()) instanceof ArmorItem)) {
            return 0;
        }
        ArmorItem броня = (ArmorItem)item;
        RegistryEntry материал = броня.getMaterial();
        if (материал.equals(ArmorMaterials.LEATHER) || материал.equals(ArmorMaterials.CHAIN) || материал.equals(ArmorMaterials.TURTLE)) {
            return 1;
        }
        if (материал.equals(ArmorMaterials.IRON) || материал.equals(ArmorMaterials.GOLD)) {
            return 2;
        }
        return материал.equals(ArmorMaterials.DIAMOND) ? 3 : 4;
    }

    private static boolean умеетМеч(int ступень) {
        return ступень > 0 && (умеетНаСтенде >= ступень || OpenSkills.открыт("fight", "м" + ступень));
    }

    public static boolean умеетОружие(ItemStack оружие) {
        if (Compat.этоПушка(оружие)) {
            return true;
        }
        if (оружие.getItem() instanceof net.minecraft.item.MaceItem) {
            return умеетНаСтенде >= 5 || OpenSkills.открыт("fight", "булава");
        }
        return Снаряжение.умеетМеч(Снаряжение.ступеньМеча(оружие));
    }

    static boolean умеетМечом(ItemStack меч) {
        return Снаряжение.умеетОружие(меч);
    }

    static boolean умеетРазмах(BoryaEntity who) {
        return (размахНаСтенде || OpenSkills.открыт("fight", "размах")) && !Снаряжение.лучшийМеч(who).isEmpty();
    }

    static boolean умеетПрыжок(BoryaEntity who) {
        return прыжокНаСтенде || OpenSkills.открыт("fight", "прыжок");
    }

    private static boolean навыкЛука() {
        return лукНаСтенде || OpenSkills.открыт("fight", "лук");
    }

    private static boolean навыкАрбалета() {
        return OpenSkills.открыт("fight", "арбалет");
    }

    private static boolean естьДальнееОружие() {
        return Снаряжение.навыкЛука() || Снаряжение.навыкАрбалета();
    }

    static boolean умеетЛук(BoryaEntity who) {
        boolean лук = Снаряжение.навыкЛука() && !Снаряжение.найти(who, Items.BOW, true).isEmpty();
        boolean арбалет = Снаряжение.навыкАрбалета() && !Снаряжение.найти(who, Items.CROSSBOW, true).isEmpty();
        return (лук || арбалет) && !Снаряжение.найти(who, Items.ARROW, false).isEmpty();
    }

    private static boolean навыкЩита() {
        return щитНаСтенде || OpenSkills.открыт("fight", "щит");
    }

    static boolean умеетЩит() {
        return Снаряжение.навыкЩита();
    }

    static boolean навыкКрипера() {
        return криперНаСтенде || OpenSkills.открыт("fight", "крипер");
    }

    static boolean навыкСкелетов() {
        return скелетыНаСтенде || OpenSkills.открыт("fight", "скелеты");
    }

    static boolean умеетЩит(BoryaEntity who) {
        return Снаряжение.навыкЩита() && (who.getOffHandStack().isOf(Items.SHIELD) || !Снаряжение.найти(who, Items.SHIELD, false).isEmpty()) && who.щитМожно();
    }

    boolean достатьЩит(BoryaEntity who) {
        this.дракаВ = who.getWorld().getTime();
        if (who.getOffHandStack().isOf(Items.SHIELD)) {
            return true;
        }
        ItemStack щит = Снаряжение.найти(who, Items.SHIELD, false);
        Inventory мешок = who.bag();
        for (int i = 0; i < мешок.size() && !щит.isEmpty(); ++i) {
            if (мешок.getStack(i) != щит) continue;
            мешок.setStack(i, who.getOffHandStack());
            who.setStackInHand(Hand.OFF_HAND, щит);
            this.щитВзялВ = who.getWorld().getTime();
            return true;
        }
        return false;
    }

    private static ItemStack найти(BoryaEntity who, Item что, boolean рука) {
        if (рука && who.getMainHandStack().isOf(что)) {
            return who.getMainHandStack();
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            if (!who.bag().getStack(i).isOf(что)) continue;
            return who.bag().getStack(i);
        }
        return ItemStack.EMPTY;
    }

    static boolean естьСтрелы(BoryaEntity who) {
        return !Снаряжение.найти(who, Items.ARROW, false).isEmpty();
    }

    static void минусСтрела(BoryaEntity who, ItemStack лук) {
        if (!Снаряжение.бесконечный(лук)) {
            Снаряжение.найти(who, Items.ARROW, false).decrement(1);
        }
    }

    static boolean бесконечный(ItemStack лук) {
        return Чары.уровень(лук, (RegistryKey<Enchantment>)Enchantments.INFINITY) > 0;
    }

    static ItemStack лучшийЛук(BoryaEntity who) {
        boolean вРуке = who.getMainHandStack().isOf(Items.BOW) || who.getMainHandStack().isOf(Items.CROSSBOW);
        ItemStack лучший = вРуке ? who.getMainHandStack() : ItemStack.EMPTY;
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack s = who.bag().getStack(i);
            if (!s.isOf(Items.BOW) && !s.isOf(Items.CROSSBOW)) {
                continue;
            }
            if (!лучший.isEmpty() && Чары.уровень(s, (RegistryKey<Enchantment>)Enchantments.POWER) <= Чары.уровень(лучший, (RegistryKey<Enchantment>)Enchantments.POWER)) {
                continue;
            }
            лучший = s;
        }
        return лучший;
    }

    void достатьЛук(BoryaEntity who) {
        this.дракаВ = who.getWorld().getTime();
        ItemStack лук = Снаряжение.лучшийЛук(who);
        if (лук.isEmpty() || лук == who.getMainHandStack()) {
            return;
        }
        Inventory мешок = who.bag();
        for (int i = 0; i < мешок.size(); ++i) {
            if (мешок.getStack(i) != лук) continue;
            мешок.setStack(i, who.getMainHandStack());
            who.setStackInHand(Hand.MAIN_HAND, лук);
            this.лукВзялВ = who.getWorld().getTime();
            return;
        }
    }

    void убратьЛук(BoryaEntity who, Entity цель) {
        ItemStack вРуке = who.getMainHandStack();
        if (!вРуке.isOf(Items.BOW) && !вРуке.isOf(Items.CROSSBOW)) {
            return;
        }
        this.вернутьМеч(who, цель);
        if (who.getMainHandStack() != вРуке) {
            return;
        }
        Inventory мешок = who.bag();
        for (int i = 0; i < мешок.size(); ++i) {
            if (!мешок.getStack(i).isEmpty()) continue;
            мешок.setStack(i, вРуке);
            who.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            return;
        }
    }

    private static boolean умеетБроню(int ступень) {
        return ступень > 0 && (умеетНаСтенде >= ступень || OpenSkills.открыт("fight", "б" + ступень));
    }

    /** Проверка по предмету — нужна слотам инвентаря, где броню кладут руками. */
    public static boolean умеетБроню(ItemStack что) {
        int ступень = Снаряжение.ступеньБрони(что);
        return ступень > 0 && Снаряжение.умеетБроню(ступень);
    }

    static boolean умеетЖелезнуюБроню() {
        return Снаряжение.умеетБроню(2);
    }

    public void ужеПросил() {
        this.просилМеч = Снаряжение.умеетМечДо();
        this.просилБроню = Снаряжение.умеетБронюДо();
    }

    private static int умеетМечДо() {
        for (int с = 5; с >= 1; --с) {
            if (!Снаряжение.умеетМеч(с)) continue;
            return с;
        }
        return 0;
    }

    private static int умеетБронюДо() {
        for (int с = 4; с >= 1; --с) {
            if (!Снаряжение.умеетБроню(с)) continue;
            return с;
        }
        return 0;
    }

    static float уронБезЧар(ItemStack меч) {
        float f;
        Item item = меч.getItem();
        if (Compat.этоПушка(меч)) {
            return 7.0f;
        }
        if (item instanceof net.minecraft.item.MaceItem) {
            return 12.0f;
        }
        if (item instanceof ToolItem) {
            ToolItem t = (ToolItem)item;
            f = t.getMaterial().getAttackDamage() + 4.0f;
        } else {
            f = 2.0f;
        }
        return f;
    }

    public static float урон(ItemStack меч, Entity цель) {
        float урон = Снаряжение.уронБезЧар(меч);
        int острота = Чары.уровень(меч, (RegistryKey<Enchantment>)Enchantments.SHARPNESS);
        if (острота > 0) {
            урон += 0.5f * (float)острота + 0.5f;
        }
        if (цель != null && цель.getType().isIn(EntityTypeTags.SENSITIVE_TO_SMITE)) {
            урон += 2.5f * (float)Чары.уровень(меч, (RegistryKey<Enchantment>)Enchantments.SMITE);
        }
        if (цель != null && цель.getType().isIn(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)) {
            урон += 2.5f * (float)Чары.уровень(меч, (RegistryKey<Enchantment>)Enchantments.BANE_OF_ARTHROPODS);
        }
        return урон;
    }

    public static float силаМеча(ItemStack меч) {
        return Снаряжение.урон(меч, null);
    }

    static double очкиМеча(ItemStack меч, Entity цель) {
        return Снаряжение.ступеньМеча(меч) > 0 ? 3.0 * (double)(Снаряжение.урон(меч, цель) - 3.0f) : 0.0;
    }

    static ItemStack лучшийМеч(BoryaEntity who, Entity цель) {
        ItemStack вРуке = who.getMainHandStack();
        ItemStack лучший = Снаряжение.умеетОружие(вРуке) ? вРуке : ItemStack.EMPTY;
        float сила = лучший.isEmpty() ? 0.0f : Снаряжение.урон(лучший, цель);
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack s = who.bag().getStack(i);
            if (!Снаряжение.умеетОружие(s)) continue;
            float с = Снаряжение.урон(s, цель);
            if (!лучший.isEmpty() && !(с > сила)) continue;
            лучший = s;
            сила = с;
        }
        return лучший;
    }

    static ItemStack лучшийМеч(BoryaEntity who) {
        return Снаряжение.лучшийМеч(who, null);
    }

    static boolean незеритВесь(BoryaEntity who) {
        if (!Снаряжение.естьМеч(who, 5)) {
            return false;
        }
        for (EquipmentSlot место : EquipmentSlot.values()) {
            if (место.getType() != EquipmentSlot.Type.HUMANOID_ARMOR || Снаряжение.ступеньБрони(who.getEquippedStack(место)) >= 4) continue;
            return false;
        }
        return true;
    }

    private static boolean естьМеч(BoryaEntity who, int ступень) {
        if (!Снаряжение.умеетМеч(ступень)) {
            return false;
        }
        if (Снаряжение.умеетОружие(who.getMainHandStack()) && Снаряжение.ступеньМеча(who.getMainHandStack()) == ступень) {
            return true;
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack s = who.bag().getStack(i);
            if (!Снаряжение.умеетОружие(s) || Снаряжение.ступеньМеча(s) != ступень) continue;
            return true;
        }
        return false;
    }

    static double очкиБрони(ItemStack часть) {
        Item item = часть.getItem();
        if (!(item instanceof ArmorItem)) {
            return 0.0;
        }
        ArmorItem броня = (ArmorItem)item;
        return (double)броня.getProtection() / 2.0 + (double)броня.getToughness() / 2.0 + 0.5 * (double)Чары.уровень(часть, (RegistryKey<Enchantment>)Enchantments.PROTECTION);
    }

    static double бонус(BoryaEntity who, boolean стрелки, Entity цель) {
        double бонус = Снаряжение.очкиМеча(who.снаряжение().мечДляДраки(who, цель), цель);
        if (Снаряжение.умеетЛук(who)) {
            бонус += стрелки ? 1.0 : 3.0;
        }
        if (Снаряжение.умеетЩит(who)) {
            бонус += стрелки ? 8.0 : 6.0;
        }
        for (EquipmentSlot место : EquipmentSlot.values()) {
            if (место.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) continue;
            бонус += Снаряжение.очкиБрони(who.getEquippedStack(место));
        }
        return бонус;
    }

    void достатьМеч(BoryaEntity who, Entity цель) {
        this.дракаВ = who.getWorld().getTime();
        this.мечДраки = Снаряжение.лучшийМеч(who, цель);
        this.вРуку(who, this.мечДраки);
    }

    void вернутьМеч(BoryaEntity who, Entity цель) {
        if (!Снаряжение.есть(who, this.мечДраки)) {
            this.достатьМеч(who, цель);
            return;
        }
        this.дракаВ = who.getWorld().getTime();
        this.вРуку(who, this.мечДраки);
    }

    ItemStack мечДляДраки(BoryaEntity who, Entity цель) {
        return who.tasks().current() instanceof Fight && Снаряжение.есть(who, this.мечДраки) ? this.мечДраки : Снаряжение.лучшийМеч(who, цель);
    }

    private static boolean есть(BoryaEntity who, ItemStack вещь) {
        if (вещь.isEmpty()) {
            return false;
        }
        if (who.getMainHandStack() == вещь) {
            return true;
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            if (who.bag().getStack(i) != вещь) continue;
            return true;
        }
        return false;
    }

    private void вРуку(BoryaEntity who, ItemStack вещь) {
        if (вещь.isEmpty() || вещь == who.getMainHandStack()) {
            return;
        }
        Inventory мешок = who.bag();
        for (int i = 0; i < мешок.size(); ++i) {
            if (мешок.getStack(i) != вещь) continue;
            мешок.setStack(i, who.getMainHandStack());
            who.setStackInHand(Hand.MAIN_HAND, вещь);
            return;
        }
    }

    void дерётся(BoryaEntity who) {
        this.дракаВ = who.getWorld().getTime();
    }

    public boolean ждёт() {
        return this.ждётС >= 0L;
    }

    public boolean ждётБроню() {
        return this.ждётБроню;
    }

    public void покаТак(BoryaEntity who, PlayerEntity ты) {
        this.ждётС = -1L;
        who.ответить(Lines.БОЙ_КУЛАКАМИ, ты, Set.of(this.ждётБроню ? "броня" : "меч"));
    }

    public Инструменты инструменты() {
        return this.инструменты;
    }

    public void тик(BoryaEntity who) {
        BoryaEntity.Подобрал п;
        ItemStack вЛевой;
        this.инструменты.тик(who);
        if (!this.можно()) {
            return;
        }
        long сейчас = who.getWorld().getTime();
        ItemStack вРуке = who.getMainHandStack();
        if ((Снаряжение.ступеньМеча(вРуке) > 0 || вРуке.isOf(Items.BOW)) && сейчас - this.дракаВ > 40L && !(who.tasks().current() instanceof Fight)) {
            this.мечДраки = ItemStack.EMPTY;
            Inventory мешок = who.bag();
            for (int i = 0; i < мешок.size(); ++i) {
                if (!мешок.getStack(i).isEmpty()) continue;
                мешок.setStack(i, вРуке);
                who.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
                break;
            }
        }
        if ((вЛевой = who.getOffHandStack()).isOf(Items.SHIELD) && сейчас - this.дракаВ > 40L && !(who.tasks().current() instanceof Fight) && !(who.tasks().current() instanceof Вернуть) && !who.щитПоднят()) {
            Inventory мешок = who.bag();
            for (int i = 0; i < мешок.size(); ++i) {
                if (!мешок.getStack(i).isEmpty()) continue;
                мешок.setStack(i, вЛевой);
                who.setStackInHand(Hand.OFF_HAND, ItemStack.EMPTY);
                break;
            }
        }
        if ((п = who.подобрал()) != null && п != this.виделПодарок) {
            this.виделПодарок = п;
            if (п.от() != null) {
                this.подарок(who, п.что(), п.от());
            }
        }
        this.просить(who, сейчас);
    }

    Получено получено() {
        return this.получено;
    }

    void забытьПолученное() {
        this.получено = null;
    }

    public boolean показать(BoryaEntity who, ItemStack что, PlayerEntity от, Identifier вид, Set<String> метки) {
        if (!Получил.можно(who)) {
            return false;
        }
        this.получено = new Получено(что, от, вид, метки, who.getWorld().getTime());
        return true;
    }

    static Identifier неУмею(ItemStack что) {
        return что.isIn(ItemTags.SHOVELS) ? Lines.ЛОПАТА_НЕ_УМЕЮ : (что.isIn(ItemTags.AXES) ? Lines.ДРОВА_НЕ_УМЕЮ : Lines.БОЙ_НЕ_УМЕЮ);
    }

    public void подарок(BoryaEntity who, ItemStack что, PlayerEntity от) {
        boolean умеет;
        if (МешокБори.лопатаНеПоСилам(что)) {
            return;
        }
        if (что.isOf(Items.BOW) || что.isOf(Items.CROSSBOW) || что.isOf(Items.ARROW) || что.isOf(Items.SHIELD)) {
            this.подарокЛук(who, что, от);
            return;
        }
        int меч = Снаряжение.ступеньМеча(что);
        int броня = Снаряжение.ступеньБрони(что);
        if (меч == 0 && броня == 0) {
            if (this.ждётС >= 0L) {
                this.ждётС = who.getWorld().getTime();
                if (Цветы.вид(что) == null && !МешокБори.блок(что) && Инструменты.род(что) == null) {
                    who.ответить(Lines.БОЙ_ДРУГОЕ, от, Set.of(this.ждётБроню ? "броня" : "меч"));
                }
            }
            return;
        }
        HashSet<String> метки = new HashSet<String>();
        метки.add(меч > 0 ? "меч" : "броня");
        метки.add(меч > 0 ? Снаряжение.видМеча(что) : Снаряжение.видБрони(что));
        if (Снаряжение.умеетМеч(4)) {
            метки.add("умеет алмазный");
        }
        boolean bl = умеет = меч > 0 ? Снаряжение.умеетОружие(что) : Снаряжение.умеетБроню(броня);
        if (!умеет) {
            this.отдатьОбратно(who, что, от, метки);
            String ключ = броня > 0 ? "mcfriend.gear.no_armor" : (что.getItem() instanceof net.minecraft.item.MaceItem ? "mcfriend.gear.no_mace" : "mcfriend.gear.no_sword");
            от.sendMessage((Text)Text.translatable(ключ).formatted(Formatting.GRAY), false);
            McFriend.LOGGER.info("Боря: снаряжение — {}, таким не умею, вернул", что.getItem());
            return;
        }
        boolean просил = this.ждётС >= 0L && !this.ждётБроню;
        this.ждётС = -1L;
        if (броня > 0) {
            Снаряжение.надеть(who);
        }
        if (!просил || меч == 0 || !this.показать(who, что, от, Lines.БОЙ_ВЗЯЛ, метки)) {
            who.ответить(Lines.БОЙ_ВЗЯЛ, от, метки);
        }
        McFriend.LOGGER.info("Боря: снаряжение — ты дал {}", что.getItem());
    }

    private void подарокЛук(BoryaEntity who, ItemStack что, PlayerEntity от) {
        boolean умеет;
        boolean щит = что.isOf(Items.SHIELD);
        boolean стрелы = что.isOf(Items.ARROW);
        boolean bl = умеет = щит ? Снаряжение.навыкЩита() : Снаряжение.навыкЛука();
        Set<String> метки = Set.of(щит ? "щит" : (стрелы ? "стрелы" : "лук"));
        if (!стрелы && !умеет) {
            this.отдатьОбратно(who, что, от, метки);
            от.sendMessage((Text)Text.translatable((String)(щит ? "mcfriend.gear.no_shield" : "mcfriend.gear.no_bow")).formatted(Formatting.GRAY), false);
            McFriend.LOGGER.info("Боря: снаряжение — {}, таким не умею, вернул", что.getItem());
            return;
        }
        if (!(!умеет || стрелы && Снаряжение.найти(who, Items.BOW, true).isEmpty())) {
            who.ответить(Lines.БОЙ_ВЗЯЛ, от, метки);
        }
        McFriend.LOGGER.info("Боря: снаряжение — ты дал {}", что.getItem());
    }

    private static String видМеча(ItemStack чем) {
        Item item = чем.getItem();
        if (item instanceof net.minecraft.item.MaceItem) {
            return "булава";
        }
        if (!(item instanceof ToolItem)) {
            return "";
        }
        ToolItem t = (ToolItem)item;
        return t.getMaterial() == ToolMaterials.WOOD ? "деревянный" : (t.getMaterial() == ToolMaterials.STONE ? "каменный" : (t.getMaterial() == ToolMaterials.IRON ? "железный" : (t.getMaterial() == ToolMaterials.GOLD ? "золотой" : (t.getMaterial() == ToolMaterials.DIAMOND ? "алмазный" : "незеритовый"))));
    }

    private static String видБрони(ItemStack чем) {
        Item item = чем.getItem();
        if (!(item instanceof ArmorItem)) {
            return "";
        }
        ArmorItem броня = (ArmorItem)item;
        RegistryEntry материал = броня.getMaterial();
        return материал.equals(ArmorMaterials.LEATHER) ? "кожаная" : (материал.equals(ArmorMaterials.CHAIN) ? "кольчужная" : (материал.equals(ArmorMaterials.IRON) ? "железная" : (материал.equals(ArmorMaterials.GOLD) ? "золотая" : (материал.equals(ArmorMaterials.DIAMOND) ? "алмазная" : (материал.equals(ArmorMaterials.NETHERITE) ? "незеритовая" : "")))));
    }

    Обратно обратно() {
        return this.обратно;
    }

    private void отдатьОбратно(BoryaEntity who, ItemStack что, PlayerEntity от, Set<String> метки) {
        if (this.обратно != null) {
            this.вернутьСейчас(who);
        }
        if (Вернуть.можно(who)) {
            this.обратно = new Обратно(что.copy(), от, метки, who.getWorld().getTime());
            return;
        }
        this.вернуть(who, что, от);
        who.ответить(Снаряжение.неУмею(что), от, метки);
    }

    boolean подержатьИВернуть(BoryaEntity who, ItemStack что, PlayerEntity от) {
        if (!Вернуть.можно(who)) {
            return false;
        }
        if (this.обратно != null) {
            this.вернутьСейчас(who);
        }
        this.обратно = new Обратно(что.copy(), от, Set.of(), who.getWorld().getTime());
        return true;
    }

    void вернутьСейчас(BoryaEntity who) {
        if (this.обратно != null) {
            this.вернуть(who, this.обратно.что(), this.обратно.от());
            this.обратно = null;
        }
    }

    void вернутьПоСтарому(BoryaEntity who) {
        Обратно о = this.обратно;
        if (о != null) {
            this.вернутьСейчас(who);
            who.ответить(Снаряжение.неУмею(о.что()), о.от(), о.метки());
        }
    }

    private void вернуть(BoryaEntity who, ItemStack что, PlayerEntity от) {
        Inventory мешок = who.bag();
        for (int i = 0; i < мешок.size(); ++i) {
            ItemStack s = мешок.getStack(i);
            if (!ItemStack.areItemsEqual((ItemStack)s, (ItemStack)что)) continue;
            мешок.setStack(i, ItemStack.EMPTY);
            Toss.подНоги((LivingEntity)who, s, от.getPos());
            return;
        }
        ItemStack вРуке = who.getMainHandStack();
        if (ItemStack.areItemsEqual((ItemStack)вРуке, (ItemStack)что)) {
            who.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            Toss.подНоги((LivingEntity)who, вРуке, от.getPos());
        }
    }

    public static void надеть(BoryaEntity who) {
        Inventory мешок = who.bag();
        for (int i = 0; i < мешок.size(); ++i) {
            Item item;
            ItemStack s = мешок.getStack(i);
            int с = Снаряжение.ступеньБрони(s);
            if (с == 0 || !Снаряжение.умеетБроню(с) || !((item = s.getItem()) instanceof ArmorItem)) continue;
            ArmorItem броня = (ArmorItem)item;
            EquipmentSlot место = броня.getSlotType();
            ItemStack надето = who.getEquippedStack(место);
            if (!(Снаряжение.очкиБрони(s) > Снаряжение.очкиБрони(надето))) continue;
            мешок.setStack(i, надето);
            who.equipStack(место, s);
            who.setEquipmentDropChance(место, 2.0f);
        }
    }

    private void просить(BoryaEntity who, long сейчас) {
        if (this.ждётС >= 0L) {
            if (сейчас - this.ждётС >= 600L) {
                this.ждётС = -1L;
                PlayerEntity ты = who.getWorld().getClosestPlayer((Entity)who, -1.0);
                if (!this.ждётБроню && ты != null && who.canSee((Entity)ты)) {
                    Remark.сказать(who, Lines.БОЙ_КУЛАКАМИ, null, Set.of("меч"));
                }
            }
            return;
        }
        if (who.age % 40 != 0 || !(who.tasks().current() instanceof NothingToDo) && !(who.tasks().current() instanceof Follow)) {
            return;
        }
        PlayerEntity ты = who.getWorld().getClosestPlayer((Entity)who, 8.0);
        if (!(ты instanceof ServerPlayerEntity) || ты.isSpectator() || !who.canSee((Entity)ты)) {
            return;
        }
        int меч = Снаряжение.умеетМечДо();
        if (меч > this.просилМеч && Снаряжение.лучшийМеч(who).isEmpty() && !ДеревянныеВещи.добыча()) {
            this.просилМеч = меч;
            this.ждётС = сейчас;
            this.ждётБроню = false;
            who.ответить(Lines.БОЙ_ДАЙ, ты, Set.of("меч"));
            return;
        }
        int броня = Снаряжение.умеетБронюДо();
        if (броня >= 2 && броня > this.просилБроню && !Снаряжение.естьБроня(who) && !ЖелезныеВещи.делает()) {
            this.просилБроню = броня;
            this.ждётС = сейчас;
            this.ждётБроню = true;
            who.ответить(Lines.БОЙ_ДАЙ, ты, Set.of("броня"));
        }
    }

    private static boolean естьБроня(BoryaEntity who) {
        for (EquipmentSlot место : EquipmentSlot.values()) {
            if (место.getType() != EquipmentSlot.Type.HUMANOID_ARMOR || who.getEquippedStack(место).isEmpty()) continue;
            return true;
        }
        return false;
    }

    public void сохранить(NbtCompound тег) {
        тег.putInt("ПросилМеч", this.просилМеч);
        тег.putInt("ПросилБроню", this.просилБроню);
        this.инструменты.сохранить(тег);
    }

    public void прочитать(NbtCompound тег) {
        this.просилМеч = тег.getInt("ПросилМеч");
        this.просилБроню = тег.getInt("ПросилБроню");
        this.инструменты.прочитать(тег);
    }

    record Получено(ItemStack что, PlayerEntity от, Identifier вид, Set<String> метки, long когда) {
    }

    record Обратно(ItemStack что, PlayerEntity от, Set<String> метки, long когда) {
    }
}

