/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Task;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.Посылка;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.BedItem;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class ПослеСна
implements Task {
    static final int RANK = 12;
    static final double БЛИЖЕ = 3.0;
    static final int ПЕШКОМ = 300;
    static final long ЖИВЁТ = 2400L;
    static final double ЗА_СПИНОЙ = 6.0;
    private PlayerEntity ты;
    private int с;
    private final Посылка посылка = new Посылка();
    private int trip = -1;
    private boolean кончил;
    private boolean вРуке;
    private ItemStack былоВЛевой = ItemStack.EMPTY;
    private boolean помнюРуку;

    @Override
    public String name() {
        return "после сна в шахте";
    }

    @Override
    public String doing() {
        return "несёт тебе кровать";
    }

    @Override
    public int rank() {
        return 12;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        boolean проснулся;
        World world;
        if (who.tasks().current() == this) {
            return !this.кончил;
        }
        if (who.isSleeping() || who.вОбмороке() || !((world = who.getWorld()) instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        Кирка к = who.кирка();
        boolean bl = проснулся = к.проснулсяВ >= 0L && мир.getTime() - к.проснулсяВ <= 2400L;
        if (!проснулся && к.проснулсяВ >= 0L) {
            к.проснулсяВ = -1L;
        }
        return (к.несётКровать && ПослеСна.естьКровать(who) || проснулся) && Кирка.ты(мир, who, 512.0) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.с = who.age;
        this.посылка.сброс();
        this.trip = -1;
        this.вРуке = false;
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            this.кончил = true;
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        Кирка к = who.кирка();
        this.ты = Кирка.ты(мир, who, 512.0);
        if (!к.несётКровать) {
            к.проснулсяВ = -1L;
            if (к.тыБылТут || this.ты == null) {
                if (this.ты != null) {
                    Remark.сказать(who, Lines.СОН_ТЫ_ТУТ, null);
                }
                McFriend.LOGGER.info("Боря: сон в шахте — проснулся, ты рядом: кровать оставил");
                this.кончил = true;
                return;
            }
            if (!this.снять(who, мир, к.кроватьПослеСна)) {
                McFriend.LOGGER.info("Боря: сон в шахте — проснулся, тебя нет, а кровати уже нет: иду к тебе");
                this.кончил = true;
                return;
            }
            к.несётКровать = true;
        }
        this.показать(who);
        McFriend.LOGGER.info("Боря: сон в шахте — несу тебе кровать, ты в {} бл", String.format(Locale.ROOT, "%.0f", Float.valueOf(who.distanceTo((Entity)this.ты))));
        if ((double)who.distanceTo((Entity)this.ты) > 60.0) {
            this.перенестись(who);
        }
    }

    static boolean естьКровать(BoryaEntity who) {
        for (int i = 0; i < who.bag().size(); ++i) {
            if (!(who.bag().getStack(i).getItem() instanceof BedItem)) continue;
            return true;
        }
        return false;
    }

    static BlockPos изголовье(BlockPos где, BlockState s) {
        return s.get((Property)BedBlock.PART) == BedPart.HEAD ? где.toImmutable() : где.offset((Direction)s.get((Property)BedBlock.FACING)).toImmutable();
    }

    private boolean снять(BoryaEntity who, ServerWorld мир, BlockPos где) {
        SimpleInventory мешок;
        if (где == null || !(мир.getBlockState(где).getBlock() instanceof BedBlock)) {
            return false;
        }
        BlockState s = мир.getBlockState(где);
        BlockPos голова = ПослеСна.изголовье(где, s);
        BlockState г = мир.getBlockState(голова);
        if (!(г.getBlock() instanceof BedBlock) || голова.equals(who.кровать().где())) {
            return false;
        }
        if (Compat.smartNpcНельзя(who, где) || Compat.smartNpcОхраняемыйБлок(мир, голова)) {
            return false;
        }
        ItemStack кровать = new ItemStack((ItemConvertible)г.getBlock());
        Inventory inventory = who.bag();
        if (!(inventory instanceof SimpleInventory) || !(мешок = (SimpleInventory)inventory).canInsert(кровать)) {
            return false;
        }
        BlockPos ноги = голова.offset(((Direction)г.get((Property)BedBlock.FACING)).getOpposite());
        BlockState н = мир.getBlockState(ноги);
        who.swingHand(Hand.MAIN_HAND);
        мир.breakBlock(голова, false, (Entity)who);
        if (н.getBlock() instanceof BedBlock) {
            мир.syncWorldEvent(2001, ноги, Block.getRawIdFromState((BlockState)н));
            if (мир.getBlockState(ноги).getBlock() instanceof BedBlock) {
                мир.removeBlock(ноги, false);
            }
        }
        мешок.addStack(кровать);
        McFriend.LOGGER.info("Боря: сон в шахте — снял кровать {}, несу тебе", голова.toShortString());
        return true;
    }

    private void показать(BoryaEntity who) {
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack s = who.bag().getStack(i);
            if (!(s.getItem() instanceof BedItem)) continue;
            if (!this.помнюРуку) {
                this.былоВЛевой = who.getOffHandStack().copy();
                this.помнюРуку = true;
            }
            who.equipStack(EquipmentSlot.OFFHAND, s.copyWithCount(1));
            who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.0f);
            this.вРуке = true;
            return;
        }
    }

    private void убрать(BoryaEntity who) {
        if (this.вРуке && who.getOffHandStack().getItem() instanceof BedItem) {
            who.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.085f);
        }
        this.вРуке = false;
        if (this.помнюРуку) {
            who.equipStack(EquipmentSlot.OFFHAND, this.былоВЛевой);
            who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.085f);
            this.былоВЛевой = ItemStack.EMPTY;
            this.помнюРуку = false;
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил || this.ты == null) {
            return;
        }
        if (!this.ты.isAlive()) {
            this.кончил = true;
            return;
        }
        if ((double)who.distanceTo((Entity)this.ты) <= 3.0) {
            who.stop();
            Gaze.at((MobEntity)who, this.ты.getEyePos());
            Remark.сказать(who, Lines.СОН_ТЫ_НЕДАЛЕКО, null);
            this.кинуть(who);
            return;
        }
        if ((who.age - this.с > 300 || (double)who.distanceTo((Entity)this.ты) > 60.0) && this.перенестись(who)) {
            return;
        }
        if (this.посылка.пора(who, this.ты.getPos(), 2.0)) {
            BlockPos к = Spots.near((BlockView)who.getWorld(), Spots.of(who.getWorld()), this.ты.getBlockPos(), 1, 2, 2, 2, who.getBlockPos(), who.getHeight());
            this.посылка.кТебе(who, к != null ? к : this.ты.getBlockPos(), this.ты.getPos(), 2.0);
            this.trip = who.trip();
        }
    }

    private boolean перенестись(BoryaEntity who) {
        if (!Teleport.заСпину(who, this.ты, 6.0) && !Teleport.поближе(who, this.ты)) {
            return false;
        }
        Gaze.at((MobEntity)who, this.ты.getEyePos());
        Remark.сказать(who, Lines.СОН_ОДИН_ДАЛЕКО, null);
        this.кинуть(who);
        McFriend.LOGGER.info("Боря: сон в шахте — проснулся один, ты далеко: перенёсся к тебе с кроватью");
        return true;
    }

    private void кинуть(BoryaEntity who) {
        this.убрать(who);
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack s = who.bag().getStack(i);
            if (!(s.getItem() instanceof BedItem)) continue;
            ItemStack одна = s.split(1);
            who.bag().setStack(i, s.isEmpty() ? ItemStack.EMPTY : s);
            ItemEntity лежит = Toss.подНоги((LivingEntity)who, одна, this.ты.getPos());
            McFriend.LOGGER.info("Боря: сон в шахте — кинул тебе кровать {}", (лежит == null ? "(не вышло)" : лежит.getBlockPos().toShortString()));
            break;
        }
        who.кирка().несётКровать = false;
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        this.убрать(who);
        Gaze.отпустить(who, this.ты != null ? this.ты.getEyePos() : null);
        this.ты = null;
        this.trip = -1;
    }
}

