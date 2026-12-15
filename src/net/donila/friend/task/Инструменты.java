/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Drops;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.mind.Settings;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Grumble;
import net.donila.friend.task.Pickup;
import net.donila.friend.task.Task;
import net.donila.friend.task.Блоки;
import net.donila.friend.task.Вернуть;
import net.donila.friend.task.ДержитРыбу;
import net.donila.friend.task.Инструмент;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.Получил;
import net.donila.friend.task.Уступает;
import net.donila.friend.task.Цветы;
import net.donila.friend.wood.Request;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

public final class Инструменты {
    public static final long ПЕРЕРЫВ = 1200L;
    static final int ВМЕСТЕ = 30;
    static final int СОБРАТЬ = 12;
    static final int ЖДЁТ_РУКИ = 60;
    static final double ПОЧТИ = 0.1;
    static final double ЗЛЫЕ_БЛИЖЕ = 16.0;
    private final List<Подарок> ждут = new ArrayList<Подарок>();
    private final List<ItemStack> некуда = new ArrayList<ItemStack>();
    private final List<ItemStack> послеЗагрузки = new ArrayList<ItemStack>();
    private NbtList сырые;
    private final Map<Род, Long> фразаВ = new EnumMap<Род, Long>(Род.class);
    private RegistryWrapper.WrapperLookup реестры;
    static final int ЗАНЯТ_НЕДАВНО = 200;
    private long занятВ = -4611686018427387904L;
    public static volatile String последняяПодсказка;

    public static Род род(ItemStack s) {
        if (s.isEmpty()) {
            return null;
        }
        if (s.isIn(ItemTags.PICKAXES)) {
            return Род.КИРКА;
        }
        if (s.isIn(ItemTags.AXES)) {
            return Род.ТОПОР;
        }
        if (s.isIn(ItemTags.SHOVELS)) {
            return Род.ЛОПАТА;
        }
        if (s.isIn(ItemTags.HOES)) {
            return Род.МОТЫГА;
        }
        return s.isOf(Items.FISHING_ROD) ? Род.УДОЧКА : null;
    }

    public static boolean судить(BoryaEntity who, ItemStack s) {
        Род р = Инструменты.род(s);
        return р != null && (р != Род.ТОПОР || !Инструменты.ждётТопор(who));
    }

    static boolean ждётТопор(BoryaEntity who) {
        Request р = who.дрова();
        return р != null && р.шаг == Request.Шаг.ТОПОР && "топор".equals(р.вопрос);
    }

    static boolean молча(BoryaEntity who) {
        return Цветы.беда(who) || who.враги().рядом(who, 16.0);
    }

    boolean свободен(BoryaEntity who) {
        return !(!Цветы.свободен(who) && !Follow.самСтоит(who) || who.tasks().current() instanceof Блоки || who.tasks().current() instanceof Pickup && who.getWorld().getTime() - this.занятВ <= 200L);
    }

    private void делоЗапомнить(BoryaEntity who) {
        Task дело = who.tasks().current();
        if (дело == null || Цветы.свободен(who) && !(дело instanceof Блоки) || дело instanceof Pickup || дело instanceof Инструмент || дело instanceof Получил || дело instanceof Вернуть || дело instanceof ДержитРыбу || дело instanceof Follow || Инструменты.переждать(who) || Инструменты.молча(who)) {
            return;
        }
        this.занятВ = who.getWorld().getTime();
    }

    private static boolean наХоду(BoryaEntity who) {
        return who.tasks().current() instanceof Follow && !Follow.стоитСТобой(who);
    }

    private static boolean переждать(BoryaEntity who) {
        Task дело = who.tasks().current();
        return дело instanceof Grumble || дело instanceof Уступает;
    }

    private boolean наПерерыве(Род род, long сейчас) {
        Long было = this.фразаВ.get(род);
        return было != null && сейчас - было < 1200L;
    }

    public void безПерерыва() {
        this.фразаВ.clear();
    }

    public void подобрал(BoryaEntity who, Drops.Taken взято) {
        Род род = Инструменты.род(взято.what());
        if (род == null || взято.from() == null || Инструменты.ждётТопор(who)) {
            return;
        }
        long сейчас = who.getWorld().getTime();
        this.ждут.add(new Подарок(взято.what().copyWithCount(1), род, взято.from(), сейчас - (long)взято.возраст(), сейчас, false));
        McFriend.LOGGER.info("Боря: инструмент {} от тебя — поднял", взято.what().getItem());
    }

    public void тик(BoryaEntity who) {
        this.реестры = who.getRegistryManager();
        if (this.сырые != null) {
            for (int i = 0; i < this.сырые.size(); ++i) {
                ItemStack.fromNbt((RegistryWrapper.WrapperLookup)this.реестры, (NbtElement)this.сырые.getCompound(i)).ifPresent(this.послеЗагрузки::add);
            }
            this.сырые = null;
        }
        if (!this.послеЗагрузки.isEmpty()) {
            PlayerEntity ты = who.getWorld().getClosestPlayer((Entity)who, 32.0);
            for (ItemStack s : this.послеЗагрузки) {
                Toss.подНоги((LivingEntity)who, s, ты != null ? ты.getPos() : who.getPos());
            }
            McFriend.LOGGER.info("Боря: инструменты — вышел из игры, не кинув {} шт., кинул сейчас", this.послеЗагрузки.size());
            this.послеЗагрузки.clear();
        }
        this.делоЗапомнить(who);
        if (who.age % 10 == 5) {
            this.некудаИскать(who);
        }
        if (this.ждут.isEmpty() || who.tasks().current() instanceof Инструмент) {
            return;
        }
        long сейчас = who.getWorld().getTime();
        Подарок первый = this.ждут.get(0);
        if (Инструменты.молча(who)) {
            this.безРуки(who, Режим.МОЛЧА);
            return;
        }
        if (this.всеНаПерерыве(сейчас)) {
            this.безРуки(who, Режим.БЕЗ_РУКИ);
            return;
        }
        if (this.свободен(who) || Инструменты.переждать(who)) {
            if (сейчас - первый.взял() > 60L) {
                this.безРуки(who, Режим.БЕЗ_РУКИ);
            }
            return;
        }
        if (сейчас - первый.взял() >= 12L) {
            this.безРуки(who, Инструменты.наХоду(who) ? Режим.НА_ХОДУ : Режим.ЗАНЯТ);
        }
    }

    boolean ждётРуку(BoryaEntity who) {
        if (this.ждут.isEmpty() || Инструменты.молча(who) || Инструменты.ждётТопор(who)) {
            return false;
        }
        long сейчас = who.getWorld().getTime();
        return сейчас - this.ждут.get(0).взял() <= 60L && !this.всеНаПерерыве(сейчас);
    }

    private boolean всеНаПерерыве(long сейчас) {
        for (Подарок п : this.пачка()) {
            if (this.наПерерыве(п.род(), сейчас)) continue;
            return false;
        }
        return true;
    }

    private List<Подарок> пачка() {
        Подарок первый = this.ждут.get(0);
        ArrayList<Подарок> пачка = new ArrayList<Подарок>();
        for (Подарок п : this.ждут) {
            if (Math.abs(п.брошен() - первый.брошен()) > 30L) continue;
            пачка.add(п);
        }
        return пачка;
    }

    void безРуки(BoryaEntity who, Режим режим) {
        Выбор выбор = this.выбрать(who, режим);
        if (выбор == null) {
            // Очередь не выбрана — но «удерживаемые» подарки существуют только
            // в памяти (мешок полон, предмет с земли уже забран): вернуть их
            // под ноги дарителю, а не терять вместе с очередью (issue #68).
            for (Подарок п : List.copyOf(this.ждут)) {
                this.кинуть(who, new Возврат(п.что(), п.некуда()), п.от());
            }
            this.ждут.clear();
            return;
        }
        this.принять(who, выбор, режим);
        this.кинуть(who, выбор);
        if (выбор.вид() != null) {
            who.ответить(выбор.вид(), выбор.от(), выбор.метки());
        }
    }

    private void некудаИскать(BoryaEntity who) {
        if (Инструменты.ждётТопор(who) || Инструменты.молча(who)) {
            return;
        }
        long сейчас = who.getWorld().getTime();
        double рука = Settings.get().pickupReach();
        for (ItemEntity e : who.getWorld().getEntitiesByClass(ItemEntity.class, who.getBoundingBox().expand(рука, 0.5, рука), в -> в.isAlive() && Drops.ОТЛЕЖАВШЕЕСЯ.test((ItemEntity)в) && Drops.notFrom((Entity)who).test((ItemEntity)в) && в.getOwner() instanceof PlayerEntity && Инструменты.род(в.getStack()) != null && !who.цветокМусор((ItemEntity)в))) {
            SimpleInventory мешок;
            ItemStack лежит = e.getStack();
            Род род = Инструменты.род(лежит);
            Inventory inventory = who.bag();
            boolean влезет = !(inventory instanceof SimpleInventory) || (мешок = (SimpleInventory)inventory).canInsert(лежит);
            Entity владелец = e.getOwner();
            if (влезет || this.наПерерыве(род, сейчас) || !(владелец instanceof PlayerEntity)) continue;
            PlayerEntity от = (PlayerEntity)владелец;
            ItemStack взял = лежит.copy();
            who.sendPickup((Entity)e, взял.getCount());
            e.discard();
            this.некуда.add(взял);
            this.ждут.add(new Подарок(взял, род, от, сейчас - (long)e.getItemAge(), сейчас, true));
            McFriend.LOGGER.info("Боря: инструмент {} от тебя — класть некуда, мешок полон: подержу и верну", взял.getItem());
        }
    }

    private static List<ItemStack> есть(BoryaEntity who, Род род) {
        ArrayList<ItemStack> все = new ArrayList<ItemStack>();
        if (Инструменты.род(who.getMainHandStack()) == род) {
            все.add(who.getMainHandStack());
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack s = who.bag().getStack(i);
            if (Инструменты.род(s) != род) continue;
            все.add(s);
        }
        return все;
    }

    private static int вес(ItemStack s) {
        return МешокБори.весИнструмента(s);
    }

    /** Доля оставшейся прочности — тай-брейкер при равном весе (issue #68). */
    private static double прочность(ItemStack s) {
        if (s.isEmpty() || !s.isDamageable()) {
            return 1.0;
        }
        int максимум = s.getMaxDamage();
        if (максимум <= 0) {
            return 1.0;
        }
        return Math.max(0.0, (double)(максимум - s.getDamage()) / (double)максимум);
    }

    static boolean почти(ItemStack s) {
        return s.isDamageable() && s.getMaxDamage() > 0 && (double)(s.getMaxDamage() - s.getDamage()) < 0.1 * (double)s.getMaxDamage();
    }

    Выбор выбрать(BoryaEntity who, Режим режим) {
        if (this.ждут.isEmpty()) {
            return null;
        }
        long сейчас = who.getWorld().getTime();
        List<Подарок> пачка = this.пачка();
        EnumMap<Род, List<ItemStack>> было = new EnumMap<Род, List<ItemStack>>(Род.class);
        IdentityHashMap<Подарок, ItemStack> чьё = new IdentityHashMap<Подарок, ItemStack>();
        Set поднято = Collections.newSetFromMap(new IdentityHashMap());
        block0: for (Подарок п : пачка) {
            if (п.некуда()) {
                for (ItemStack s : this.некуда) {
                    if (s != п.что()) continue;
                    чьё.put(п, s);
                }
                continue;
            }
            for (ItemStack s : было.computeIfAbsent(п.род(), р -> Инструменты.есть(who, р))) {
                if (поднято.contains(s) || !ItemStack.areItemsAndComponentsEqual((ItemStack)s, (ItemStack)п.что())) continue;
                поднято.add(s);
                чьё.put(п, s);
                continue block0;
            }
        }
        for (List все : было.values()) {
            все.removeIf(поднято::contains);
        }
        IdentityHashMap<Подарок, Итог> итоги = new IdentityHashMap<Подарок, Итог>();
        ArrayList<Возврат> обратно = new ArrayList<Возврат>();
        ArrayList<ItemStack> неПоСилам = new ArrayList<ItemStack>();
        StringBuilder словами = new StringBuilder();
        for (Подарок п : пачка) {
            Итог итог;
            ItemStack s = (ItemStack)чьё.get(п);
            if (s == null) continue;
            if (п.род() == Род.УДОЧКА && !BoryaSkills.есть(BoryaSkills.РЫБАЛКА)) {
                // Удочку без навыка не берём: он и правда не умеет ловить.
                итог = Итог.УДОЧКА;
            } else if (!МешокБори.поСилам(s)) {
                итог = Итог.НЕ_ПО_СИЛАМ;
                неПоСилам.add(s);
            } else if (п.некуда()) {
                итог = Итог.НЕКУДА;
            } else {
                List свои = (List)было.get(п.род());
                свои.sort(Comparator.comparingInt(Инструменты::вес).thenComparingDouble(Инструменты::прочность).reversed());
                int n = свои.size();
                int в2 = Инструменты.вес(s);
                итог = n == 0 ? Итог.СПАСИБО : (в2 > Инструменты.вес((ItemStack)свои.get(0)) ? Итог.ЛУЧШЕ_В_ДЕЛЕ : (n == 1 ? Итог.ЗАПАС : (в2 > Инструменты.вес((ItemStack)свои.get(1)) ? Итог.ЛУЧШЕ_ЗАПАСНОГО : Итог.ТРЕТИЙ)));
                if (итог == Итог.ТРЕТИЙ) {
                    обратно.add(new Возврат(s, false));
                } else {
                    if (n >= 2) {
                        int худший;
                        for (худший = n - 1; худший >= 0 && КиркаХозяйки.она((ItemStack)свои.get(худший)); --худший) {
                        }
                        if (худший >= 0) {
                            обратно.add(new Возврат((ItemStack)свои.remove(худший), false));
                        }
                    }
                    свои.add(s);
                }
            }
            if (итог == Итог.УДОЧКА || итог == Итог.НЕ_ПО_СИЛАМ || итог == Итог.НЕКУДА) {
                обратно.add(new Возврат(s, п.некуда()));
            }
            итоги.put(п, итог);
            словами.append(s.getItem()).append(' ').append(итог).append(this.наПерерыве(п.род(), сейчас) ? " (перерыв)" : "").append("; ");
        }
        PlayerEntity от = пачка.get(0).от();
        if (режим == Режим.МОЛЧА) {
            обратно.removeIf(в -> !в.некуда());
            неПоСилам.clear();
            return new Выбор(null, Set.of(), ItemStack.EMPTY, false, false, обратно, пачка, Set.of(), от, неПоСилам, словами.toString());
        }
        ArrayList<Подарок> громкие = new ArrayList<Подарок>();
        for (Подарок п : пачка) {
            if (!итоги.containsKey(п) || this.наПерерыве(п.род(), сейчас)) continue;
            громкие.add(п);
        }
        if (громкие.isEmpty()) {
            return new Выбор(null, Set.of(), ItemStack.EMPTY, false, false, обратно, пачка, Set.of(), от, неПоСилам, словами.toString());
        }
        LinkedHashSet<Род> роды = new LinkedHashSet<Род>();
        boolean оставил = false;
        for (Подарок п : громкие) {
            роды.add(п.род());
            оставил |= ((Итог)(итоги.get(п))).оставил();
        }
        Подарок г = (Подарок)громкие.get(0);
        ItemStack его = (ItemStack)чьё.get(г);
        Итог итог = (Итог)(итоги.get(г));
        if (громкие.size() >= 2 && оставил) {
            return new Выбор(режим == Режим.ЗАНЯТ ? Lines.ПОДАРОК_ЗАНЯТ : Lines.ПОДАРОК_МНОГО, Set.of(), его, false, false, обратно, пачка, роды, от, неПоСилам, словами.toString());
        }
        if (режим == Режим.ЗАНЯТ && итог.оставил()) {
            return new Выбор(Lines.ПОДАРОК_ЗАНЯТ, Set.of(), его, false, false, обратно, пачка, роды, от, неПоСилам, словами.toString());
        }
        if (итог.оставил() && Инструменты.почти(его)) {
            return new Выбор(Lines.ПОДАРОК_ПОЧТИ, Set.of(), его, false, false, обратно, пачка, роды, от, неПоСилам, словами.toString());
        }
        boolean наВещь = итог.держи() && итог != Итог.ЛУЧШЕ_ЗАПАСНОГО;
        return new Выбор(Инструменты.вид(г.род(), итог), Инструменты.метки(г.род(), итог, его), его, наВещь, итог.держи(), обратно, пачка, роды, от, неПоСилам, словами.toString());
    }

    private static Identifier вид(Род род, Итог итог) {
        return switch (итог.ordinal()) {
            default -> throw new MatchException(null, null);
            case 6 -> Lines.ПОДАРОК_УДОЧКА;
            case 7 -> Lines.ПОДАРОК_НЕКУДА;
            case 5 -> {
                if (род == Род.ЛОПАТА) {
                    yield Lines.ЛОПАТА_НЕ_УМЕЮ;
                }
                yield Lines.подарок(род.имя, "too_good");
            }
            case 0 -> Lines.подарок(род.имя, "thanks");
            case 1 -> Lines.подарок(род.имя, "spare");
            case 2 -> Lines.подарок(род.имя, "third");
            case 3 -> Lines.подарок(род.имя, "better_spare");
            case 4 -> Lines.подарок(род.имя, "better_main");
        };
    }

    private static Set<String> метки(Род род, Итог итог, ItemStack что) {
        boolean он;
        Item item;
        if (итог != Итог.НЕ_ПО_СИЛАМ || !((item = что.getItem()) instanceof ToolItem)) {
            return Set.of();
        }
        ToolItem t = (ToolItem)item;
        boolean bl = он = род == Род.ТОПОР;
        String материал = t.getMaterial() == ToolMaterials.WOOD ? (он ? "деревянный" : "деревянная") : (t.getMaterial() == ToolMaterials.STONE ? (он ? "каменный" : "каменная") : (t.getMaterial() == ToolMaterials.IRON ? (он ? "железный" : "железная") : (t.getMaterial() == ToolMaterials.GOLD ? (он ? "золотой" : "золотая") : (t.getMaterial() == ToolMaterials.DIAMOND ? (он ? "алмазный" : "алмазная") : (он ? "незеритовый" : "незеритовая")))));
        return род == Род.ЛОПАТА ? Set.of("лопата", материал) : Set.of(материал);
    }

    void принять(BoryaEntity who, Выбор выбор, Режим режим) {
        long сейчас = who.getWorld().getTime();
        this.ждут.removeAll(выбор.пачка());
        for (Род р : выбор.роды()) {
            this.фразаВ.put(р, сейчас);
        }
        if (выбор.вид() == null && режим != Режим.МОЛЧА) {
            who.eyes().выходка(9, 1.5f);
        }
        for (ItemStack s : выбор.неПоСилам()) {
            String ключ;
            Род р = Инструменты.род(s);
            последняяПодсказка = ключ = р == Род.ЛОПАТА ? "mcfriend.gear.no_shovel" : (р == Род.МОТЫГА ? "mcfriend.gear.no_hoe" : (р == Род.КИРКА ? (!OpenSkills.шахта() ? "mcfriend.gear.no_pickaxe_branch" : (!Кирка.умеет() ? "mcfriend.gear.no_pickaxe_learn" : "mcfriend.gear.no_pickaxe")) : "mcfriend.gear.no_axe"));
            выбор.от().sendMessage((Text)Text.translatable((String)ключ).formatted(Formatting.GRAY), false);
        }
        McFriend.LOGGER.info("Боря: инструменты, {} — {}фраза {}, обратно {} шт.", new Object[]{режим, выбор.словами(), выбор.вид() == null ? "молча" : выбор.вид().getPath(), выбор.обратно().size()});
    }

    void кинуть(BoryaEntity who, Выбор выбор) {
        for (Возврат в : выбор.обратно()) {
            this.кинуть(who, в, выбор.от());
        }
    }

    private void кинуть(BoryaEntity who, Возврат в, PlayerEntity от) {
        Vec3d куда;
        ItemStack s = в.что();
        Vec3d vec3d = куда = от != null ? от.getPos() : who.getPos();
        if (в.некуда()) {
            if (this.некуда.removeIf(x -> x == s)) {
                Toss.подНоги((LivingEntity)who, s, куда);
            }
            return;
        }
        ItemStack взял = this.вынуть(who, s, true);
        if (взял.isEmpty()) {
            взял = this.вынуть(who, s, false);
        }
        if (!взял.isEmpty()) {
            Toss.подНоги((LivingEntity)who, взял, куда);
        }
    }

    private ItemStack вынуть(BoryaEntity who, ItemStack s, boolean та) {
        ItemStack вРуке = who.getMainHandStack();
        if (та ? вРуке == s : ItemStack.areItemsAndComponentsEqual((ItemStack)вРуке, (ItemStack)s)) {
            who.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            return вРуке;
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack там = who.bag().getStack(i);
            if (там.isEmpty() || !(та ? там == s : ItemStack.areItemsAndComponentsEqual((ItemStack)там, (ItemStack)s))) continue;
            who.bag().setStack(i, ItemStack.EMPTY);
            return там;
        }
        return ItemStack.EMPTY;
    }

    public void сохранить(NbtCompound тег) {
        NbtList вещи;
        NbtCompound и = new NbtCompound();
        NbtCompound когда = new NbtCompound();
        for (Map.Entry<Род, Long> одно : this.фразаВ.entrySet()) {
            когда.putLong(одно.getKey().имя, одно.getValue().longValue());
        }
        и.put("Фраза", (NbtElement)когда);
        NbtList nbtList = вещи = this.сырые != null ? this.сырые.copy() : new NbtList();
        if (this.реестры != null) {
            for (ItemStack s : this.некуда) {
                if (s.isEmpty()) continue;
                вещи.add(s.encode(this.реестры));
            }
            for (ItemStack s : this.послеЗагрузки) {
                if (s.isEmpty()) continue;
                вещи.add(s.encode(this.реестры));
            }
        }
        if (!вещи.isEmpty()) {
            и.put("Некуда", (NbtElement)вещи);
        }
        тег.put("Инструменты", (NbtElement)и);
    }

    public void прочитать(NbtCompound тег) {
        NbtCompound и = тег.getCompound("Инструменты");
        NbtCompound когда = и.getCompound("Фраза");
        this.фразаВ.clear();
        for (Род р : Род.values()) {
            if (!когда.contains(р.имя)) continue;
            this.фразаВ.put(р, когда.getLong(р.имя));
        }
        this.ждут.clear();
        this.некуда.clear();
        this.послеЗагрузки.clear();
        this.сырые = и.contains("Некуда") ? и.getList("Некуда", 10).copy() : null;
    }

    public static enum Род {
        КИРКА("pickaxe"),
        ТОПОР("axe"),
        ЛОПАТА("shovel"),
        МОТЫГА("hoe"),
        УДОЧКА("rod");

        final String имя;

        private Род(String имя) {
            this.имя = имя;
        }
    }

    record Подарок(ItemStack что, Род род, PlayerEntity от, long брошен, long взял, boolean некуда) {
    }

    static enum Режим {
        РУКА,
        ЗАНЯТ,
        НА_ХОДУ,
        БЕЗ_РУКИ,
        МОЛЧА;

    }

    record Выбор(Identifier вид, Set<String> метки, ItemStack вРуке, boolean смотретьНаВещь, boolean держи, List<Возврат> обратно, List<Подарок> пачка, Set<Род> роды, PlayerEntity от, List<ItemStack> неПоСилам, String словами) {
    }

    static enum Итог {
        СПАСИБО,
        ЗАПАС,
        ТРЕТИЙ,
        ЛУЧШЕ_ЗАПАСНОГО,
        ЛУЧШЕ_В_ДЕЛЕ,
        НЕ_ПО_СИЛАМ,
        УДОЧКА,
        НЕКУДА;


        boolean оставил() {
            return this == СПАСИБО || this == ЗАПАС || this == ЛУЧШЕ_ЗАПАСНОГО || this == ЛУЧШЕ_В_ДЕЛЕ;
        }

        boolean держи() {
            return this == ТРЕТИЙ || this == ЛУЧШЕ_ЗАПАСНОГО || this == НЕ_ПО_СИЛАМ || this == УДОЧКА || this == НЕКУДА;
        }
    }

    record Возврат(ItemStack что, boolean некуда) {
    }
}

