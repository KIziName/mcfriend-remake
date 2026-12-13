/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.ДелаетВещи;
import net.donila.friend.task.ДеревянныеВещи;
import net.donila.friend.task.ЖелезныеВещи;
import net.donila.friend.task.ЗапасДерева;
import net.donila.friend.task.Печка;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

public final class ЗапасЖелеза {
    static final int СЧИТАТЬ = 20;
    static final int ВЕРНИ_ЖДЁТ = 200;
    static final long ДУЕТСЯ = 1200L;
    private ЖелезныеВещи.Расклад расклад = new ЖелезныеВещи.Расклад();
    private long раскладВ = -4611686018427387904L;
    private int вОкне;
    private boolean просил;
    private int просилНужно;
    private boolean просилКамень;
    private BlockPos печка;
    private boolean уличная;
    boolean ставитПечку;
    private BlockPos плавит;
    private int положил;
    private int забрал;
    private int чужого;
    private Item топливо = Items.AIR;
    private int былоРуды = -1;
    private int былоСлитков;
    private int былоТоплива;
    private Item былоТопливо = Items.AIR;
    private boolean сказалУПечки;
    private int долг;
    private Что долгЧто = Что.СЛИТКИ;
    private UUID долгКто;
    private Item долгВещь = Items.AIR;
    private int топливаЗабрали;
    private UUID топливоКто;
    private BlockPos сломана;
    private boolean сломанаСвоя;
    private UUID сломалКто;
    private int сЗемли;
    private int сЗемлиТоплива;
    private int сЗемлиБыло;
    private long виделДо = Long.MIN_VALUE;

    public ЖелезныеВещи.Расклад расклад(BoryaEntity who, ServerWorld мир) {
        long сейчас = мир.getTime();
        if (сейчас - this.раскладВ >= 20L || сейчас < this.раскладВ) {
            this.раскладВ = сейчас;
            this.расклад = ЖелезныеВещи.посчитать(who, мир);
        }
        return this.расклад;
    }

    public void пересчитать() {
        this.раскладВ = -4611686018427387904L;
    }

    public boolean нужноЖелезное() {
        return this.расклад.нужно > 0;
    }

    public int вОкне() {
        return this.вОкне;
    }

    boolean просил() {
        return this.просил && this.расклад.нужно <= this.просилНужно;
    }

    void попросил() {
        this.просил = true;
        this.просилНужно = this.расклад.нужно;
    }

    boolean просилКамень() {
        return this.просилКамень;
    }

    void попросилКамень() {
        this.просилКамень = true;
    }

    boolean каменьНаПечку(BoryaEntity who, ServerWorld мир, BoryaEntity.Подобрал п) {
        if (!this.просилКамень || п == null || п.от() == null || !ДеревянныеВещи.камень(п.что()) || Печка.вМешке(who)) {
            return false;
        }
        if (ЗапасДерева.камняНеХватало(who, п, who.запасДерева().нужны())) {
            return false;
        }
        int разом = 0;
        for (BoryaEntity.Подобрал д : who.подобрано()) {
            if (д.когда() != п.когда() || д.от() == null || !ДеревянныеВещи.камень(д.что())) continue;
            разом += д.что().getCount();
        }
        return Math.max(0, ДеревянныеВещи.камняУНего(who) - разом) < 8 && this.печкуДелать(who, мир);
    }

    private boolean печкуДелать(BoryaEntity who, ServerWorld мир) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null) {
            return false;
        }
        return ДелаетВещи.плавить(ЖелезныеВещи.посчитать(who, мир)) > 0 && Печка.выбрать(who, мир, BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z())) == null;
    }

    public BlockPos печка() {
        return this.печка;
    }

    void печка(BlockPos где, boolean наУлице) {
        this.печка = где == null ? null : где.toImmutable();
        this.уличная = где != null && наУлице;
    }

    boolean уличная() {
        return this.печка != null && this.уличная;
    }

    public BlockPos плавит() {
        return this.плавит;
    }

    void плавит(BlockPos где) {
        this.плавит = где;
    }

    public int моёВПечке() {
        return this.плавит == null ? 0 : Math.max(0, this.положил - this.забрал);
    }

    boolean сказалУПечки() {
        return this.сказалУПечки;
    }

    void сказалУПечки(boolean да) {
        this.сказалУПечки = да;
    }

    void начать(ServerWorld мир, BlockPos где) {
        this.плавит = где.toImmutable();
        this.положил = 0;
        this.забрал = 0;
        this.чужого = 0;
        this.сказалУПечки = false;
        this.топливаЗабрали = 0;
        this.снять(мир);
        McFriend.LOGGER.info("Боря: железо — плавлю в печке {}", где.toShortString());
    }

    void положилРуды(ServerWorld мир, int сколько) {
        this.положил += сколько;
        this.снять(мир);
        this.пересчитать();
    }

    void положилТопливо(ServerWorld мир, Item что) {
        this.топливо = что;
        this.снять(мир);
    }

    void забралСлитки(ServerWorld мир, int сколько) {
        this.забрал += сколько;
        this.снять(мир);
        this.пересчитать();
        if (this.моёВПечке() <= 0 && this.долг <= 0) {
            this.кончить();
        }
    }

    void кончить() {
        if (this.плавит != null) {
            McFriend.LOGGER.info("Боря: железо — плавка в {} кончена (положил {}, забрал {})", new Object[]{this.плавит.toShortString(), this.положил, this.забрал});
        }
        this.плавит = null;
        this.положил = 0;
        this.забрал = 0;
        this.чужого = 0;
        this.былоРуды = -1;
        this.сказалУПечки = false;
        this.топливаЗабрали = 0;
        this.пересчитать();
    }

    private void снять(ServerWorld мир) {
        AbstractFurnaceBlockEntity печь;
        AbstractFurnaceBlockEntity abstractFurnaceBlockEntity = печь = this.плавит == null ? null : Печка.тут(мир, this.плавит);
        if (печь == null) {
            this.былоРуды = -1;
            return;
        }
        this.былоРуды = Печка.руды(печь);
        this.былоСлитков = Печка.слитков(печь);
        this.былоТоплива = печь.getStack(1).getCount();
        this.былоТопливо = печь.getStack(1).getItem();
    }

    public int долг() {
        return this.долг;
    }

    Что долгЧто() {
        return this.долгЧто;
    }

    PlayerEntity должник(ServerWorld мир) {
        return this.долгКто == null ? null : мир.getPlayerByUuid(this.долгКто);
    }

    Identifier фразаВерни() {
        return switch (this.долгЧто.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> Lines.ПЕЧКА_ВЕРНИ_СЛИТКИ;
            case 1 -> Lines.ПЕЧКА_ВЕРНИ_РУДУ;
            case 2 -> Lines.ПЕЧКА_ВЕРНИ_ТОПЛИВО;
        };
    }

    private boolean подходитДолгу(ItemStack s) {
        if (this.долгЧто == Что.ТОПЛИВО) {
            return s.isOf(this.долгВещь) || AbstractFurnaceBlockEntity.canUseAsFuel((ItemStack)s);
        }
        return ЖелезныеВещи.железо(s);
    }

    int топливаЗабрали() {
        return this.топливаЗабрали;
    }

    void топливоПодложил() {
        this.топливаЗабрали = 0;
    }

    void долгЗаТопливо() {
        if (this.топливаЗабрали <= 0 || this.топливоКто == null) {
            return;
        }
        this.долг = this.топливаЗабрали;
        this.долгЧто = Что.ТОПЛИВО;
        this.долгКто = this.топливоКто;
        this.долгВещь = this.былоТопливо != Items.AIR ? this.былоТопливо : this.топливо;
        this.топливаЗабрали = 0;
        McFriend.LOGGER.info("Боря: железо — топить нечем, прошу вернуть топливо: {} шт.", this.долг);
    }

    BlockPos сломана() {
        return this.сломана;
    }

    PlayerEntity сломалКто(ServerWorld мир) {
        return this.сломалКто == null ? null : мир.getPlayerByUuid(this.сломалКто);
    }

    void сломануЗабыть() {
        this.сломана = null;
        this.сЗемли = 0;
        this.сЗемлиТоплива = 0;
        this.сломалКто = null;
    }

    private void печкуСломали(BoryaEntity who, ServerWorld мир) {
        this.сломана = this.плавит;
        this.сЗемлиБыло = ЖелезныеВещи.слитковУНего(who) + ЖелезныеВещи.сырьяУНего(who);
        this.сломанаСвоя = this.плавит.equals(this.печка);
        this.сЗемли = this.моёВПечке();
        this.сЗемлиТоплива = Math.max(0, this.былоТоплива);
        this.сломалКто = Печка.ктоСломал(мир, this.плавит);
        if (this.сломанаСвоя) {
            this.печка = null;
        }
        McFriend.LOGGER.info("Боря: железо — печки {} больше нет ({}), моего было: железа {}, топлива {}; сломал {}", new Object[]{this.плавит.toShortString(), this.сломанаСвоя ? "моя" : "не моя", this.сЗемли, this.сЗемлиТоплива, this.сломалКто == null ? "не игрок" : "игрок"});
        Item чем = this.былоТопливо;
        this.кончить();
        this.былоТопливо = чем;
    }

    void подобратьСЗемли(BoryaEntity who, ServerWorld мир) {
        if (this.сломана == null) {
            return;
        }
        List<ItemEntity> лежит = мир.getEntitiesByClass(ItemEntity.class, new Box(this.сломана).expand(5.0), Entity::isAlive);
        int сам = Math.max(0, ЖелезныеВещи.слитковУНего(who) + ЖелезныеВещи.сырьяУНего(who) - this.сЗемлиБыло);
        int железа = Math.max(0, this.сЗемли - сам);
        int топлива = this.сЗемлиТоплива;
        boolean печка = false;
        for (ItemEntity е : лежит) {
            ItemStack s = е.getStack();
            int беру = 0;
            if (железа > 0 && ЖелезныеВещи.железо(s)) {
                беру = Math.min(железа, s.getCount());
            } else if (топлива > 0 && this.былоТопливо != Items.AIR && s.isOf(this.былоТопливо)) {
                беру = Math.min(топлива, s.getCount());
            } else if (this.сломанаСвоя && !печка && s.isOf(Items.FURNACE)) {
                беру = 1;
            }
            if (беру <= 0) continue;
            ItemStack взял = s.split(беру);
            ItemStack остаток = who.stow(взял.copy());
            int легло = беру - остаток.getCount();
            if (!остаток.isEmpty()) {
                s.increment(остаток.getCount());
            }
            if (ЖелезныеВещи.железо(взял)) {
                железа -= легло;
            } else if (взял.isOf(Items.FURNACE)) {
                печка = легло > 0;
            } else {
                топлива -= легло;
            }
            if (s.isEmpty()) {
                е.discard();
                continue;
            }
            е.setStack(s);
        }
        McFriend.LOGGER.info("Боря: железо — подобрал у сломанной печки: железа {} из {} (сам по дороге {}), топлива {} из {}, печку {}", new Object[]{this.сЗемли - железа, this.сЗемли, сам, this.сЗемлиТоплива - топлива, this.сЗемлиТоплива, печка});
        PlayerEntity кто = this.сломалКто(мир);
        if (железа > 0 && кто != null && кто.isAlive()) {
            this.долг = железа;
            this.долгЧто = Что.РУДА;
            this.долгКто = кто.getUuid();
            this.долгВещь = Items.RAW_IRON;
            McFriend.LOGGER.info("Боря: железо — {} моего железа с земли подобрал ты: прошу вернуть", железа);
        }
        if (this.сломанаСвоя && Печка.вМешке(who)) {
            BlockPos куда;
            BlockPos blockPos = куда = ДеревянныеВещи.можноПоставить(мир, who, this.сломана) ? this.сломана : ДеревянныеВещи.гдеПоставить(мир, who, this.сломана);
            if (куда != null && Печка.поставить(who, мир, куда)) {
                this.печка = куда.toImmutable();
                McFriend.LOGGER.info("Боря: железо — поставил свою печку снова {}", куда.toShortString());
            }
        }
        this.сломануЗабыть();
        this.пересчитать();
    }

    void наказать(BoryaEntity who, ServerWorld мир, ServerPlayerEntity кто) {
        int n;
        int отнял = кто == null ? 0 : Печка.отнять(кто, this.долгЧто, this.долгВещь, this.долг);
        int моё = this.моёВПечке();
        int слитков = моё + (this.долгЧто == Что.ТОПЛИВО ? 0 : this.долг);
        if (this.плавит != null && моё > 0) {
            Печка.убратьМоё(мир, this.плавит, моё);
        }
        McFriend.LOGGER.info("Боря: железо — не вернул: долг {} {}, отнял у тебя {}, беру всё сплавленное: {} слитков", new Object[]{this.долг, this.долгЧто, отнял, слитков});
        for (int осталось = слитков; осталось > 0; осталось -= n) {
            n = Math.min(осталось, 64);
            ItemStack остаток = who.stow(new ItemStack((ItemConvertible)Items.IRON_INGOT, n));
            if (остаток.isEmpty()) continue;
            who.dropStack(остаток);
        }
        this.долг = 0;
        this.долгКто = null;
        this.кончить();
        if (кто != null) {
            кто.sendMessage((Text)Text.translatable((String)"mcfriend.furnace.jerk"), false);
            long до = мир.getTime() + 1200L;
            who.дуться((PlayerEntity)кто, до);
            who.обиделсяЗаПечку(до);
        }
    }

    public boolean просит(BoryaEntity who, ItemStack s) {
        if (this.долг > 0 && this.подходитДолгу(s)) {
            return true;
        }
        return ЖелезныеВещи.делает() && ЖелезныеВещи.железо(s) && this.расклад.нужно > this.расклад.слитков + this.расклад.сырья + this.расклад.вПечке;
    }

    private void подобрал(BoryaEntity who, ServerWorld мир, List<BoryaEntity.Подобрал> новое) {
        int дали = 0;
        PlayerEntity кто = null;
        BoryaEntity.Подобрал камень = null;
        for (BoryaEntity.Подобрал п : новое) {
            ItemStack что = п.что();
            if (п.от() == null) continue;
            if (this.долг > 0 && this.долгКто != null && this.долгКто.equals(п.от().getUuid()) && this.подходитДолгу(что)) {
                int n = Math.min(this.долг, что.getCount());
                this.долг -= n;
                this.пересчитать();
                McFriend.LOGGER.info("Боря: железо — ты вернул броском {} {}, долг теперь {}", new Object[]{n, что.getItem(), this.долг});
                continue;
            }
            if (ЖелезныеВещи.делает() && ЖелезныеВещи.железо(что)) {
                дали += что.getCount();
                кто = п.от();
                continue;
            }
            if (!ДеревянныеВещи.камень(что)) continue;
            камень = п;
        }
        if (камень != null && this.каменьНаПечку(who, мир, камень)) {
            boolean мало = ДеревянныеВещи.камняУНего(who) < 8;
            who.ответить(мало ? Lines.ПЕЧКА_КАМЕНЬ_МАЛО : Lines.ПЕЧКА_КАМЕНЬ_СПАСИБО, камень.от());
            McFriend.LOGGER.info("Боря: железо — ты дал булыжника на печку, у него теперь {} из {}, он просил: {}", new Object[]{ДеревянныеВещи.камняУНего(who), 8, мало ? "спасибо, но мало" : "спасибо"});
        }
        if (дали <= 0) {
            return;
        }
        ЖелезныеВещи.Расклад р = ЖелезныеВещи.посчитать(who, мир);
        int было = Math.max(0, р.всего() - дали);
        if (было < р.нужно) {
            who.ответить(this.просил ? Lines.ЖЕЛЕЗО_СПАСИБО : Lines.ЖЕЛЕЗО_БЕЗ_ПРОСЬБЫ, кто);
        }
        this.пересчитать();
        McFriend.LOGGER.info("Боря: железо — ты дал железа {}, было {}, нужно {}, {}", new Object[]{дали, было, р.нужно, this.просил ? "он просил" : "он не просил"});
    }

    public void тик(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        BoryaEntity.Подобрал последнее = who.подобрал();
        if (последнее != null && последнее.когда() > this.виделДо) {
            ArrayList<BoryaEntity.Подобрал> новое = new ArrayList<BoryaEntity.Подобрал>();
            for (BoryaEntity.Подобрал п : who.подобрано()) {
                if (п.когда() <= this.виделДо) continue;
                новое.add(п);
            }
            this.виделДо = последнее.когда();
            this.подобрал(who, мир, новое);
        }
        if (who.age % 20 == 0) {
            ЖелезныеВещи.Расклад р = this.расклад(who, мир);
            this.вОкне = ЖелезныеВещи.маска(р);
            if (р.неХватает() <= 0) {
                this.просил = false;
            }
            if (ДеревянныеВещи.камняУНего(who) >= 8 || Печка.вМешке(who)) {
                this.просилКамень = false;
            }
        }
        this.следить(who, мир);
    }

    void проверить(BoryaEntity who, ServerWorld мир) {
        this.следить(who, мир);
    }

    private void следить(BoryaEntity who, ServerWorld мир) {
        int ушло;
        if (this.плавит == null || !мир.canSetBlock(this.плавит)) {
            return;
        }
        AbstractFurnaceBlockEntity печь = Печка.тут(мир, this.плавит);
        if (печь == null) {
            this.печкуСломали(who, мир);
            return;
        }
        if (this.былоРуды < 0) {
            this.снять(мир);
            return;
        }
        int руды = Печка.руды(печь);
        int слитков = Печка.слитков(печь);
        ItemStack вТопке = печь.getStack(1);
        int дельта = руды + слитков - this.былоРуды - this.былоСлитков;
        if (дельта > 0) {
            int вернул = this.долг > 0 && this.долгЧто != Что.ТОПЛИВО ? Math.min(this.долг, дельта) : 0;
            this.долг -= вернул;
            this.положил += вернул;
            this.чужого += дельта - вернул;
            this.пересчитать();
            McFriend.LOGGER.info("Боря: железо — в мою печку подложили {}: вернул долг {}, твоего теперь {}", new Object[]{дельта, вернул, this.чужого});
        } else if (дельта < 0) {
            ушло = -дельта;
            int твоё = Math.min(this.чужого, ушло);
            this.чужого -= твоё;
            if ((ушло -= твоё) > 0) {
                ServerPlayerEntity кто = Печка.ктоУПечки(мир, this.плавит);
                ушло = Math.min(ушло, this.моёВПечке());
                this.положил -= ушло;
                if (кто != null && ушло > 0) {
                    boolean слитки = слитков < this.былоСлитков;
                    this.долг = (this.долгЧто == Что.ТОПЛИВО ? 0 : this.долг) + ушло;
                    this.долгЧто = слитки ? Что.СЛИТКИ : Что.РУДА;
                    this.долгКто = кто.getUuid();
                    this.долгВещь = слитки ? Items.IRON_INGOT : Items.RAW_IRON;
                    McFriend.LOGGER.info("Боря: железо — ты забрал из моей печки {} {}, долг {}", new Object[]{ушло, this.долгЧто, this.долг});
                } else {
                    McFriend.LOGGER.info("Боря: железо — из моей печки пропало {} железа, рядом никого", ушло);
                }
                this.пересчитать();
            }
        }
        if (вТопке.getCount() < this.былоТоплива) {
            ServerPlayerEntity кто;
            ушло = this.былоТоплива - вТопке.getCount();
            int полный = AbstractFurnaceBlockEntity.createFuelTimeMap().getOrDefault(this.былоТопливо, 0);
            int горит = Печка.горит(мир, печь);
            if (полный > 0 && горит >= полный - 2) {
                --ушло;
            }
            ServerPlayerEntity serverPlayerEntity = кто = ушло > 0 ? Печка.ктоУПечки(мир, this.плавит) : null;
            if (кто != null) {
                this.топливаЗабрали += ушло;
                this.топливоКто = кто.getUuid();
                McFriend.LOGGER.info("Боря: железо — ты забрал из моей печки топливо: {} шт.", ушло);
            }
        } else if (вТопке.getCount() > this.былоТоплива && this.долг > 0 && this.долгЧто == Что.ТОПЛИВО) {
            this.долг = Math.max(0, this.долг - (вТопке.getCount() - this.былоТоплива));
            McFriend.LOGGER.info("Боря: железо — топливо вернули в печку, долг {}", this.долг);
        }
        this.былоРуды = руды;
        this.былоСлитков = слитков;
        this.былоТоплива = вТопке.getCount();
        if (!вТопке.isEmpty()) {
            this.былоТопливо = вТопке.getItem();
        }
    }

    public void сброс() {
        this.кончить();
        this.печка = null;
        this.уличная = false;
        this.просил = false;
        this.просилНужно = 0;
        this.просилКамень = false;
        this.долг = 0;
        this.долгКто = null;
        this.топливаЗабрали = 0;
        this.топливоКто = null;
        this.сломануЗабыть();
        this.ставитПечку = false;
        this.пересчитать();
    }

    public void назначитьПечку(BlockPos где) {
        this.печка(где, false);
    }

    public void сохранить(NbtCompound t) {
        t.putBoolean("ЖелезоПросил", this.просил);
        t.putInt("ЖелезоПросилНужно", this.просилНужно);
        t.putBoolean("ЖелезоПросилКамень", this.просилКамень);
        if (this.печка != null) {
            t.putLong("ЖелезоПечка", this.печка.asLong());
            t.putBoolean("ЖелезоПечкаНаУлице", this.уличная);
        }
        if (this.плавит != null) {
            t.putLong("ЖелезоПлавит", this.плавит.asLong());
            t.putInt("ЖелезоПоложил", this.положил);
            t.putInt("ЖелезоЗабрал", this.забрал);
            t.putInt("ЖелезоЧужого", this.чужого);
            t.putBoolean("ЖелезоСказалУПечки", this.сказалУПечки);
        }
        if (this.долг > 0 && this.долгКто != null) {
            t.putInt("ЖелезоДолг", this.долг);
            t.putInt("ЖелезоДолгЧто", this.долгЧто.ordinal());
            t.putUuid("ЖелезоДолгКто", this.долгКто);
            t.putString("ЖелезоДолгВещь", Registries.ITEM.getId(this.долгВещь).toString());
        }
        if (this.сломана != null) {
            t.putLong("ЖелезоСломана", this.сломана.asLong());
            t.putBoolean("ЖелезоСломанаСвоя", this.сломанаСвоя);
            t.putInt("ЖелезоСЗемли", this.сЗемли);
            t.putInt("ЖелезоСЗемлиТоплива", this.сЗемлиТоплива);
            t.putString("ЖелезоТопливо", Registries.ITEM.getId(this.былоТопливо).toString());
            if (this.сломалКто != null) {
                t.putUuid("ЖелезоСломалКто", this.сломалКто);
            }
        }
    }

    public void прочитать(NbtCompound t) {
        this.просил = t.getBoolean("ЖелезоПросил");
        this.просилНужно = t.getInt("ЖелезоПросилНужно");
        this.просилКамень = t.getBoolean("ЖелезоПросилКамень");
        this.печка = t.contains("ЖелезоПечка") ? BlockPos.fromLong((long)t.getLong("ЖелезоПечка")) : null;
        this.уличная = t.getBoolean("ЖелезоПечкаНаУлице");
        this.плавит = t.contains("ЖелезоПлавит") ? BlockPos.fromLong((long)t.getLong("ЖелезоПлавит")) : null;
        this.положил = t.getInt("ЖелезоПоложил");
        this.забрал = t.getInt("ЖелезоЗабрал");
        this.чужого = t.getInt("ЖелезоЧужого");
        this.сказалУПечки = t.getBoolean("ЖелезоСказалУПечки");
        this.былоРуды = -1;
        this.долг = t.containsUuid("ЖелезоДолгКто") ? t.getInt("ЖелезоДолг") : 0;
        this.долгЧто = Что.values()[Math.floorMod(t.getInt("ЖелезоДолгЧто"), Что.values().length)];
        this.долгКто = t.containsUuid("ЖелезоДолгКто") ? t.getUuid("ЖелезоДолгКто") : null;
        this.долгВещь = ЗапасЖелеза.вещь(t.getString("ЖелезоДолгВещь"));
        this.сломана = t.contains("ЖелезоСломана") ? BlockPos.fromLong((long)t.getLong("ЖелезоСломана")) : null;
        this.сломанаСвоя = t.getBoolean("ЖелезоСломанаСвоя");
        this.сЗемли = t.getInt("ЖелезоСЗемли");
        this.сЗемлиТоплива = t.getInt("ЖелезоСЗемлиТоплива");
        this.былоТопливо = ЗапасЖелеза.вещь(t.getString("ЖелезоТопливо"));
        this.сломалКто = t.containsUuid("ЖелезоСломалКто") ? t.getUuid("ЖелезоСломалКто") : null;
        this.пересчитать();
    }

    private static Item вещь(String имя) {
        Identifier id = имя.isEmpty() ? null : Identifier.tryParse((String)имя);
        return id == null ? Items.AIR : (Item)Registries.ITEM.get(id);
    }

    public static enum Что {
        СЛИТКИ,
        РУДА,
        ТОПЛИВО;

    }
}

