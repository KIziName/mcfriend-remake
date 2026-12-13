package net.donila.friend.task;

import java.util.HashMap;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.diary.Where;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Structures;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * По просьбе через колесо Боря обыскивает ближайший сундук в данже и несёт
 * найденное игроку. Свои вещи из мешка не отдаёт — только то, что взял из ящика.
 */
public final class ЛутаетДанж implements Task {
    static final int RANK = 13;
    private BlockPos сундук;
    private final Map<Item, Integer> взятое = new HashMap<Item, Integer>();
    private PlayerEntity кому;
    private int конец;
    private boolean сказал;

    @Override
    public String name() {
        return "обыскивает данж";
    }

    @Override
    public int rank() {
        return RANK;
    }

    private static boolean вДанже(ServerWorld мир, BlockPos где) {
        return Where.вШахте(мир, где) || Structures.какая(мир, где) != null;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!who.лутатьДанж() || who.isSleeping() || who.вОбмороке() || who.злится()) {
            return false;
        }
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        PlayerEntity ты = мир.getClosestPlayer((net.minecraft.entity.Entity)who, 24.0);
        return ты != null && !ты.isSpectator() && вДанже(мир, ты.getBlockPos());
    }

    @Override
    public void begin(BoryaEntity who) {
        this.сундук = null;
        this.взятое.clear();
        this.конец = who.age + 2400;
        this.сказал = false;
        ServerWorld мир = (ServerWorld)who.getWorld();
        this.кому = мир.getClosestPlayer((net.minecraft.entity.Entity)who, 24.0);
        this.сундук = this.найтиСундук(мир, this.кому == null ? who.getBlockPos() : this.кому.getBlockPos());
        if (this.сундук == null) {
            this.конец = who.age;
        }
    }

    private BlockPos найтиСундук(ServerWorld мир, BlockPos центр) {
        BlockPos.Mutable к = new BlockPos.Mutable();
        for (int dx = -10; dx <= 10; ++dx) {
            for (int dz = -10; dz <= 10; ++dz) {
                for (int dy = -4; dy <= 3; ++dy) {
                    к.set(центр.getX() + dx, центр.getY() + dy, центр.getZ() + dz);
                    BlockState s = мир.getBlockState((BlockPos)к);
                    if (s.getBlock() instanceof ChestBlock && Box.at((World)мир, (BlockPos)к) != null) {
                        return к.toImmutable();
                    }
                }
            }
        }
        return null;
    }

    private static Map<Item, Integer> содержимое(Inventory инв) {
        HashMap<Item, Integer> карта = new HashMap<Item, Integer>();
        for (int i = 0; i < инв.size(); ++i) {
            ItemStack s = инв.getStack(i);
            if (s.isEmpty()) {
                continue;
            }
            карта.merge(s.getItem(), Integer.valueOf(s.getCount()), Integer::sum);
        }
        return карта;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.сказал) {
            this.сказал = Remark.сказать(who, Lines.ДАНЖ_ЛУТ, this);
        }
        ServerWorld мир = (ServerWorld)who.getWorld();
        if (this.взятое.isEmpty()) {
            if (this.сундук == null) {
                return;
            }
            if (who.squaredDistanceTo(Vec3d.ofCenter(this.сундук)) > 16.0) {
                who.WalkTo(this.сундук);
                return;
            }
            Inventory ящик = Box.at((World)мир, this.сундук);
            if (ящик == null) {
                return;
            }
            Map<Item, Integer> до = ЛутаетДанж.содержимое(who.bag());
            Box.open((World)мир, this.сундук);
            while (Box.move(ящик, who.bag(), s -> !s.isEmpty(), 16) > 0) {
                // Берём всё, пока мешок принимает (move сам останавливается на полном).
            }
            Box.close((World)мир, this.сундук);
            Map<Item, Integer> после = ЛутаетДанж.содержимое(who.bag());
            for (Map.Entry<Item, Integer> e : после.entrySet()) {
                int прибавилось = e.getValue().intValue() - до.getOrDefault(e.getKey(), Integer.valueOf(0)).intValue();
                if (прибавилось > 0) {
                    this.взятое.put(e.getKey(), Integer.valueOf(прибавилось));
                }
            }
            if (this.взятое.isEmpty()) {
                this.сундук = null;
                // Пустой/чужой сундук — больше нечего делать, не стоять до таймаута.
                who.закончитьЛутать();
            }
            return;
        }
        if (this.кому == null || !this.кому.isAlive()) {
            return;
        }
        if (who.squaredDistanceTo(this.кому) > 16.0) {
            who.WalkTo(this.кому.getBlockPos());
            return;
        }
        for (Map.Entry<Item, Integer> e : this.взятое.entrySet()) {
            ItemStack снято = Toss.take(who.bag(), new ItemStack(e.getKey()), e.getValue().intValue());
            if (!снято.isEmpty()) {
                Toss.подНоги(who, снято, this.кому.getEyePos());
            }
        }
        who.уважить(0.5f);
        McFriend.LOGGER.info("Боря: принёс лут из данжа — {} видов", this.взятое.size());
        who.закончитьЛутать();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !who.лутатьДанж() || who.age >= this.конец || who.isSleeping() || who.вОбмороке();
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        who.закончитьЛутать();
    }
}
