/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Task;
import net.donila.friend.task.Лишнее;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

public final class Инвентарь {
    public static final double С_КНОПКОЙ = 32.0;
    public static final double БЕЗ_КНОПКИ = 64.0;
    public static final double ТЫ_БЛИЖЕ = 10.0;
    static final long ВЫКИНУЛ_ПЕРЕРЫВ = 1200L;
    static final long НЕ_ДОШЁЛ_ПЕРЕРЫВ = 2400L;
    static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
    private Запрос запрос;
    private boolean предупредил;
    private long выкинулФразаВ = -4611686018427387904L;
    private long неДошёлДо = -4611686018427387904L;
    private long смотрелВ = -4611686018427387904L;
    private ItemEntity некудаПро;
    private long некудаДо;
    private ItemEntity залогированПро;
    static final int НЕКУДА_ПЕРЕРЫВ = 100;

    public Запрос запрос() {
        return this.запрос;
    }

    void снятьЗапрос() {
        this.запрос = null;
    }

    void разгрузился() {
        this.предупредил = false;
    }

    void неДошёл(long сейчас) {
        this.неДошёлДо = сейчас + 2400L;
    }

    BlockPos сундук(BoryaEntity who, ServerWorld мир, double даль) {
        return мир.getTime() < this.неДошёлДо ? null : Лишнее.сундук(who, мир, даль);
    }

    public static PlayerEntity ты(BoryaEntity who) {
        // Только хозяин: чужой игрок рядом не должен разгружать Борю «себе».
        return who.свойРядом(10.0);
    }

    public void подбор(BoryaEntity who, Box коробка, Predicate<ItemEntity> берёт) {
        SimpleInventory мешок;
        ServerWorld мир;
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        мир = (ServerWorld)world;
        Inventory bag = who.bag();
        if (!(bag instanceof SimpleInventory)) {
            return;
        }
        мешок = (SimpleInventory)bag;
        // A free ordinary slot can accept any new item; reserved tool slots
        // do not determine whether the general bag is full.
        if (!Лишнее.забит(who)) {
            this.предупредил = false;
            this.запрос = null;
            this.залогированПро = null;
            return;
        }
        long сейчас = мир.getTime();
        this.предупредить(who, мир, сейчас);
        if (this.запрос != null) {
            if (актуален(who, this.запрос, сейчас)) return;
            this.запрос = null;
        }
        for (ItemEntity e2 : мир.getEntitiesByClass(ItemEntity.class, коробка, e -> e.isAlive() && берёт.test((ItemEntity)e) && !мешок.canInsert(e.getStack()))) {
            boolean подарок;
            if (e2 == this.некудаПро && сейчас < this.некудаДо || !(подарок = e2.getOwner() instanceof PlayerEntity) && !Лишнее.нужнаДелу(who, e2)) continue;
            this.неВлезло(who, мир, e2, подарок, сейчас);
            return;
        }
    }

    static boolean актуален(BoryaEntity who, Запрос запрос, long сейчас) {
        return запрос != null && сейчас >= запрос.когда() && сейчас - запрос.когда() <= 40L
                && запрос.вещь().isAlive() && запрос.вещь().getWorld() == who.getWorld()
                && who.bag() instanceof SimpleInventory мешок && !мешок.canInsert(запрос.вещь().getStack());
    }

    private void неВлезло(BoryaEntity who, ServerWorld мир, ItemEntity e, boolean подарок, long сейчас) {
        boolean кнопка = who.switched("ходить за мной");
        double даль = кнопка ? 32.0 : 64.0;
        BlockPos сундук = this.сундук(who, мир, даль);
        String что = e.getStack().getName().getString();
        if (сундук != null && (кнопка || !подарок)) {
            this.запрос = new Запрос(e, сейчас, даль, кнопка);
            // Не спамим лог каждые 40 тиков про тот же предмет (issue #54).
            if (e != this.залогированПро) {
                this.залогированПро = e;
                McFriend.LOGGER.info("Боря: инвентарь забит, {} не влезает — схожу разгрузиться в сундук {}{}", new Object[]{что, сундук.toShortString(), кнопка ? " (с «Иди за мной», догоню)" : ""});
            }
            return;
        }
        if (сундук != null) {
            this.некудаПро = e;
            this.некудаДо = сейчас + 100L;
            return;
        }
        ItemStack выкинул = Лишнее.выкинуть(who);
        if (выкинул.isEmpty()) {
            McFriend.LOGGER.info("Боря: инвентарь забит, {} не влезает, выкинуть нечего — лежит", что);
            this.некудаПро = e;
            this.некудаДо = сейчас + 100L;
            return;
        }
        McFriend.LOGGER.info("Боря: инвентарь забит, до сундука не дойти — выкинул {} ×{}, беру {}", new Object[]{выкинул.getName().getString(), выкинул.getCount(), что});
        who.притянуть(e);
        PlayerEntity ты = Инвентарь.ты(who);
        if (ты != null && сейчас - this.выкинулФразаВ >= 1200L && !who.злится() && who.ответить(Lines.ИНВ_ВЫКИНУЛ, ты)) {
            this.выкинулФразаВ = сейчас;
        }
    }

    private void предупредить(BoryaEntity who, ServerWorld мир, long сейчас) {
        if (!Лишнее.забит(who) || this.предупредил || !who.switched("ходить за мной") || сейчас - this.смотрелВ < 40L || who.злится()) {
            return;
        }
        Task дело = who.tasks().current();
        if (дело != null && !(дело instanceof Follow)) {
            return;
        }
        this.смотрелВ = сейчас;
        PlayerEntity ты = Инвентарь.ты(who);
        if (ты == null || Лишнее.мест(who) == 0 || this.сундук(who, мир, 32.0) != null) {
            return;
        }
        if (who.ответить(Lines.ИНВ_ЗАБИТ, ты)) {
            this.предупредил = true;
            McFriend.LOGGER.info("Боря: инвентарь забит, дом далеко — сказал тебе, что неплохо бы домой разгрузиться");
        }
    }

    public NbtCompound save() {
        NbtCompound t = new NbtCompound();
        t.putBoolean("Предупредил", this.предупредил);
        t.putLong("ВыкинулФраза", this.выкинулФразаВ);
        t.putLong("НеДошёлДо", this.неДошёлДо);
        return t;
    }

    public void load(NbtCompound t) {
        this.предупредил = t.getBoolean("Предупредил");
        this.выкинулФразаВ = t.contains("ВыкинулФраза") ? t.getLong("ВыкинулФраза") : -4611686018427387904L;
        this.неДошёлДо = t.contains("НеДошёлДо") ? t.getLong("НеДошёлДо") : -4611686018427387904L;
    }

    public record Запрос(ItemEntity вещь, long когда, double даль, boolean кнопка) {
    }
}

