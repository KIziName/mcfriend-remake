/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.compat.Compat;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;
import net.donila.friend.task.Wood;
import net.donila.friend.task.ЗапасБлоков;
import net.donila.friend.wood.Trees;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.state.property.Property;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.event.GameEvent;

public final class Роща {
    static final int КЛЕТОК = 5;
    static final int КЛЕТКА = 4;
    static final int СТОРОНА = 20;
    static final double ОТ_ДОМА = 32.0;
    static final double ДО_ДОМА = 64.0;
    public static final double У_ДОМА = 64.0;
    static final int ИДТИ_С = 10;
    static final long СОБРАТЬ_ПОСЛЕ = 1200L;
    static final long ПРОПАДУТ = 6000L;
    static final double ЗА_САЖЕНЦАМИ_ДО = 64.0;
    static final int СРУБЛЕННЫХ = 12;
    static final long ИСКАТЬ_СНОВА = 1200L;
    static final int ПЛОХИХ = 24;
    static final int КАНДИДАТОВ = 400;
    static final int СТАК = 64;
    static final double ТЕБЕ_СЛЫШНО = 16.0;
    static final int СУНДУКИ_ДО = 24;
    static final long ВТОРОЙ_НЕ_ПОЗЖЕ = 4800L;
    static final long ДЕРЖИТ = 60L;
    // Место, до которого дойти не вышло. Держим его в памяти, чтобы Боря не
    // выбирал ту же рощу снова и снова: иначе он бесконечно ходит к воде,
    // стоит там и возвращается.
    static final long ЗАБЫТЬ_ПЛОХОЕ = 24000L;
    static final int ПЛОХОЕ_РЯДОМ = 48;
    public static boolean наСтенде = Boolean.getBoolean("mcfriend.grove.stand");
    private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
    private BlockPos угол;
    private int[] верх;
    private boolean сажал;
    private boolean досадить;
    private final List<Срубленное> срубленные = new ArrayList<Срубленное>();
    private long держитДо = -4611686018427387904L;
    private long искалВ = -4611686018427387904L;
    private final List<Плохое> плохие = new ArrayList<Плохое>();
    private Object ответилНа;

    public static boolean выключена() {
        return СТЕНД && !наСтенде;
    }

    public boolean есть() {
        return this.угол != null && this.сажал;
    }

    boolean досадить() {
        return this.досадить;
    }

    void досадить(boolean да) {
        this.досадить = да;
    }

    public Set<String> метки() {
        return Set.of(this.есть() ? "роща есть" : "рощи нет");
    }

    public boolean вРоще(BlockPos p) {
        return this.угол != null && p.getX() >= this.угол.getX() && p.getX() < this.угол.getX() + 20 && p.getZ() >= this.угол.getZ() && p.getZ() < this.угол.getZ() + 20;
    }

    public boolean своё(Trees.Дерево д) {
        return д != null && !Роща.выключена() && this.вРоще(д.низ());
    }

    public boolean гигант(Trees.Дерево д) {
        return д != null && д.гигант() && !this.своё(д);
    }

    public static boolean уДома(BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        return дом != null && ЗапасБлоков.отКраяДома(дом, who.getX(), who.getZ()) <= 64.0;
    }

    public void срубил(ServerWorld мир, Trees.Дерево д) {
        if (д == null || Роща.выключена()) {
            return;
        }
        long сейчас = мир.getTime();
        this.срубленные.removeIf(с -> с.низ().equals(д.низ()) || сейчас - с.когда() >= 6000L || с.когда() > сейчас);
        this.срубленные.add(new Срубленное(д.низ().toImmutable(), д.рамка(), сейчас, this.вРоще(д.низ()), 0));
        while (this.срубленные.size() > 12) {
            this.срубленные.remove(0);
        }
        McFriend.LOGGER.info("Боря: роща — срубил дерево {}{}, через минуту за саженцами", д.низ().toShortString(), (this.вРоще(д.низ()) ? " (в роще)" : ""));
    }

    List<Срубленное> заход(ServerWorld мир, BoryaEntity who) {
        boolean второй;
        long сейчас = мир.getTime();
        this.срубленные.removeIf(с -> сейчас - с.когда() >= 6000L || с.когда() > сейчас);
        long последняя = Long.MIN_VALUE;
        long раннийВторой = Long.MAX_VALUE;
        for (Срубленное с2 : this.срубленные) {
            последняя = Math.max(последняя, с2.когда());
            if (с2.заходов() <= 0) continue;
            раннийВторой = Math.min(раннийВторой, с2.когда());
        }
        boolean первый = последняя != Long.MIN_VALUE && сейчас - последняя >= 1200L;
        boolean bl = второй = раннийВторой != Long.MAX_VALUE && (сейчас - раннийВторой >= 4800L || !this.листваВисит(мир));
        if (второй) {
            this.срубленные.removeIf(с -> с.заходов() > 0 && мир.canSetBlock(с.низ()) && !Роща.саженцыЛежат(мир, с));
        }
        ArrayList<Срубленное> куда = new ArrayList<Срубленное>();
        for (Срубленное с3 : this.срубленные) {
            if (!(с3.заходов() == 0 ? первый : второй) || !мир.canSetBlock(с3.низ()) || Math.sqrt(who.squaredDistanceTo(Vec3d.ofBottomCenter((Vec3i)с3.низ()))) > 64.0) continue;
            куда.add(с3);
        }
        if (куда.stream().noneMatch(с -> Роща.саженцыЛежат(мир, с))) {
            return List.of();
        }
        куда.sort(Comparator.comparingDouble(с -> who.squaredDistanceTo(Vec3d.ofBottomCenter((Vec3i)с.низ()))));
        return куда;
    }

    private boolean листваВисит(ServerWorld мир) {
        for (Срубленное с : this.срубленные) {
            if (с.заходов() == 0 || !мир.canSetBlock(с.низ())) continue;
            Box р = с.рамка();
            for (BlockPos p : BlockPos.iterate((int)MathHelper.floor((double)р.minX), (int)MathHelper.floor((double)р.minY), (int)MathHelper.floor((double)р.minZ), (int)(MathHelper.ceil((double)р.maxX) - 1), (int)(MathHelper.ceil((double)р.maxY) - 1), (int)(MathHelper.ceil((double)р.maxZ) - 1))) {
                BlockState s = мир.getBlockState(p);
                if (!(s.getBlock() instanceof LeavesBlock) || ((Boolean)s.get((Property)LeavesBlock.PERSISTENT)).booleanValue() || (Integer)s.get((Property)LeavesBlock.DISTANCE) < 7) continue;
                return true;
            }
        }
        return false;
    }

    static List<ItemEntity> лежит(ServerWorld мир, Срубленное с) {
        return мир.getEntitiesByClass(ItemEntity.class, с.рамка(), e -> e.isAlive() && Wood.упавшееСДерева(e.getStack()) && !(e.getOwner() instanceof PlayerEntity) && Роща.наЗемле(мир, e, с));
    }

    private static boolean наЗемле(ServerWorld мир, ItemEntity e, Срубленное с) {
        if (e.getY() > (double)с.низ().getY() + 1.5) {
            return false;
        }
        BlockPos под = BlockPos.ofFloored((double)e.getX(), (double)(e.getY() - 0.2), (double)e.getZ());
        return !мир.getBlockState(под).isIn(BlockTags.LEAVES);
    }

    static boolean саженцыЛежат(ServerWorld мир, Срубленное с) {
        return Роща.лежит(мир, с).stream().anyMatch(e -> e.getStack().isIn(ItemTags.SAPLINGS));
    }

    void собрал(List<Срубленное> какие) {
        for (Срубленное с : какие) {
            int i = this.срубленные.indexOf(с);
            if (i < 0) continue;
            if (с.заходов() == 0) {
                this.срубленные.set(i, new Срубленное(с.низ(), с.рамка(), с.когда(), с.вРоще(), 1));
                continue;
            }
            this.срубленные.remove(i);
        }
    }

    public boolean держит(long сейчас) {
        return сейчас < this.держитДо;
    }

    void держать(long сейчас) {
        this.держитДо = сейчас + 60L;
    }

    void отпустить() {
        this.держитДо = -4611686018427387904L;
    }

    boolean пораСажать(ServerWorld мир, BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || !Роща.можноИдти(мир, who)) {
            return false;
        }
        int есть = Роща.вСундуках(мир, дом) + Роща.вМешке(who);
        if (!(есть >= 10 || this.досадить && есть > 0)) {
            return false;
        }
        return this.место(мир, who) && !Роща.льёт(мир, this.середина()) && this.надо(мир) > 0;
    }

    boolean досадитьЕщё(ServerWorld мир) {
        return this.досадить && this.угол != null && this.надо(мир) > 0;
    }

    boolean рядом(BoryaEntity who) {
        if (who.запасБлоков().уСвоегоДома(who)) {
            return true;
        }
        BlockPos ц = this.угол == null ? null : this.середина();
        return ц != null && Math.hypot(who.getX() - ((double)ц.getX() + 0.5), who.getZ() - ((double)ц.getZ() + 0.5)) <= 20.0;
    }

    static int клетокВМешке(BoryaEntity who) {
        int тёмных = net.donila.friend.box.Box.count(who.bag(), s -> s.isOf(Items.DARK_OAK_SAPLING));
        return Роща.вМешке(who) - тёмных + тёмных / 4;
    }

    static List<BlockPos> сундуки(ServerWorld мир, HomeMemory.Дом дом) {
        ArrayList<BlockPos> все = new ArrayList<BlockPos>();
        int cx = MathHelper.floor((double)дом.x());
        int cz = MathHelper.floor((double)дом.z());
        for (BlockPos p : BlockPos.iterate((int)(cx - 24), (int)(дом.низ() - 1), (int)(cz - 24), (int)(cx + 24), (int)(дом.верх() + 1), (int)(cz + 24))) {
            BlockState s;
            if (!мир.canSetBlock(p) || !((s = мир.getBlockState(p)).getBlock() instanceof ChestBlock) || net.donila.friend.box.Box.trapped((World)мир, p) || !BoryaBed.вДоме(дом, p) || s.contains((Property)ChestBlock.CHEST_TYPE) && s.get((Property)ChestBlock.CHEST_TYPE) == ChestType.LEFT || net.donila.friend.box.Box.at((World)мир, p) == null) continue;
            все.add(p.toImmutable());
        }
        return все;
    }

    static boolean саженец(ItemStack s) {
        return !s.isEmpty() && s.isIn(ItemTags.SAPLINGS) && s.getItem() instanceof BlockItem;
    }

    static int вСундуках(ServerWorld мир, HomeMemory.Дом дом) {
        int n = 0;
        for (BlockPos p : Роща.сундуки(мир, дом)) {
            n += net.donila.friend.box.Box.count(net.donila.friend.box.Box.at((World)мир, p), Роща::саженец);
        }
        return n;
    }

    static int вМешке(BoryaEntity who) {
        return net.donila.friend.box.Box.count(who.bag(), Роща::саженец);
    }

    static boolean местоЕсть(Inventory ящик) {
        if (ящик == null) {
            return false;
        }
        for (int i = 0; i < ящик.size(); ++i) {
            ItemStack s = ящик.getStack(i);
            if (!s.isEmpty() && (!Роща.саженец(s) || s.getCount() >= s.getMaxCount())) continue;
            return true;
        }
        return false;
    }

    static BlockPos сундукСМестом(ServerWorld мир, BoryaEntity who, HomeMemory.Дом дом) {
        BlockPos ближе = null;
        double даль = Double.MAX_VALUE;
        for (BlockPos p : Роща.сундуки(мир, дом)) {
            double d = who.squaredDistanceTo(Vec3d.ofCenter((Vec3i)p));
            if (!(d < даль) || !Роща.местоЕсть(net.donila.friend.box.Box.at((World)мир, p))) continue;
            ближе = p;
            даль = d;
        }
        return ближе;
    }

    static BlockPos сундукССаженцами(ServerWorld мир, HomeMemory.Дом дом) {
        BlockPos лучше = null;
        int больше = 0;
        for (BlockPos p : Роща.сундуки(мир, дом)) {
            int n = net.donila.friend.box.Box.count(net.donila.friend.box.Box.at((World)мир, p), Роща::саженец);
            if (n <= больше) continue;
            лучше = p;
            больше = n;
        }
        return лучше;
    }

    static int взять(BoryaEntity who, Inventory ящик, int клеток) {
        int взял = 0;
        int осталось = клеток;
        for (int i = 0; i < ящик.size() && осталось > 0; ++i) {
            int надо;
            ItemStack s = ящик.getStack(i);
            if (!Роща.саженец(s)) continue;
            Item что = s.getItem();
            int n = надо = что == Items.DARK_OAK_SAPLING ? Math.min(s.getCount() / 4, осталось) * 4 : Math.min(s.getCount(), осталось);
            if (надо <= 0) continue;
            int n2 = net.donila.friend.box.Box.move(ящик, who.bag(), x -> x.isOf(что), надо);
            взял += n2;
            осталось -= что == Items.DARK_OAK_SAPLING ? n2 / 4 : n2;
        }
        ящик.markDirty();
        who.bag().markDirty();
        return взял;
    }

    /**
     * До выбранного места не дойти. Забываем его и запоминаем, чтобы поиск
     * не предложил то же самое снова.
     */
    void неДойти(ServerWorld мир) {
        if (this.угол == null) {
            return;
        }
        long сейчас = мир.getTime();
        this.плохие.removeIf(п -> сейчас - п.когда() >= ЗАБЫТЬ_ПЛОХОЕ);
        this.плохие.add(new Плохое(this.угол.toImmutable(), сейчас));
        while (this.плохие.size() > 6) {
            this.плохие.remove(0);
        }
        McFriend.LOGGER.info("Боря: роща — до {} не дойти, место больше не беру", this.угол.toShortString());
        this.угол = null;
        this.верх = null;
        this.сажал = false;
        this.досадить = false;
    }

    private boolean плохое(BlockPos к, long сейчас) {
        for (Плохое п : this.плохие) {
            if (сейчас - п.когда() >= ЗАБЫТЬ_ПЛОХОЕ) continue;
            if (Math.abs(к.getX() - п.место().getX()) < ПЛОХОЕ_РЯДОМ
                    && Math.abs(к.getZ() - п.место().getZ()) < ПЛОХОЕ_РЯДОМ) {
                return true;
            }
        }
        return false;
    }

    boolean место(ServerWorld мир, BoryaEntity who) {
        long сейчас;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null) {
            return false;
        }
        if (this.угол != null) {
            double от = ЗапасБлоков.отКраяДома(дом, (double)this.угол.getX() + 10.0, (double)this.угол.getZ() + 10.0);
            if (от > 32.0 && от <= 104.0) {
                return true;
            }
            McFriend.LOGGER.info("Боря: роща — дом теперь в {} блоках от неё, ищу новое место", Math.round(от));
            this.угол = null;
            this.верх = null;
            this.сажал = false;
            this.досадить = false;
        }
        if ((сейчас = мир.getTime()) - this.искалВ < 1200L) {
            return false;
        }
        this.искалВ = сейчас;
        return this.найти(мир, who, дом);
    }

    private boolean найти(ServerWorld мир, BoryaEntity who, HomeMemory.Дом дом) {
        double minX = дом.x();
        double maxX = дом.x();
        double minZ = дом.z();
        double maxZ = дом.z();
        for (float x : дом.углыX()) {
            minX = Math.min(minX, (double)x);
            maxX = Math.max(maxX, (double)x);
        }
        for (float z : дом.углыZ()) {
            minZ = Math.min(minZ, (double)z);
            maxZ = Math.max(maxZ, (double)z);
        }
        ArrayList<double[]> кандидаты = new ArrayList<double[]>();
        for (int x = MathHelper.floor((double)(minX - 64.0 - 20.0)); x <= MathHelper.ceil((double)(maxX + 64.0)); x += 4) {
            for (int z = MathHelper.floor((double)(minZ - 64.0 - 20.0)); z <= MathHelper.ceil((double)(maxZ + 64.0)); z += 4) {
                double ц = ЗапасБлоков.отКраяДома(дом, (double)x + 10.0, (double)z + 10.0);
                if (ц > 64.0 || ЗапасБлоков.отКраяДома(дом, x, z) < 32.0 || ЗапасБлоков.отКраяДома(дом, x + 20, z) < 32.0 || ЗапасБлоков.отКраяДома(дом, x, z + 20) < 32.0 || ЗапасБлоков.отКраяДома(дом, x + 20, z + 20) < 32.0 || ЗапасБлоков.отКраяДома(дом, (double)x + 10.0, z) < 32.0 || ЗапасБлоков.отКраяДома(дом, (double)x + 10.0, z + 20) < 32.0 || ЗапасБлоков.отКраяДома(дом, x, (double)z + 10.0) < 32.0 || ЗапасБлоков.отКраяДома(дом, x + 20, (double)z + 10.0) < 32.0) continue;
                кандидаты.add(new double[]{x, z, ц});
            }
        }
        кандидаты.sort((a, b) -> Double.compare(a[2], b[2]));
        ЗапасБлоков.Яма яма = who.запасБлоков().место();
        long сейчас = мир.getTime();
        int проверено = 0;
        for (double[] к : кандидаты) {
            int[] высоты;
            if (проверено++ >= 400) break;
            int x = (int)к[0];
            int z = (int)к[1];
            if (this.плохое(new BlockPos(x, 0, z), сейчас)) continue;
            if (яма != null && яма.центр.getX() > x - 12 && яма.центр.getX() < x + 20 + 12 && яма.центр.getZ() > z - 12 && яма.центр.getZ() < z + 20 + 12 || (высоты = Роща.снять(мир, x, z)) == null) continue;
            this.угол = new BlockPos(x, высоты[0], z);
            this.верх = высоты;
            this.сажал = false;
            McFriend.LOGGER.info("Боря: роща — место {} … {}, середина в {} блоках от края дома", new Object[]{this.угол.toShortString(), new BlockPos(x + 20 - 1, высоты[высоты.length - 1], z + 20 - 1).toShortString(), Math.round(к[2])});
            return true;
        }
        McFriend.LOGGER.info("Боря: роща — места нет (кандидатов {}, проверил {})", кандидаты.size(), Math.min(проверено, кандидаты.size()));
        return false;
    }

    private static int[] снять(ServerWorld мир, int x0, int z0) {
        for (int i = 0; i < 5; ++i) {
            for (int j = 0; j < 5; ++j) {
                if (Роща.столбГоден(мир, x0 + i * 4 + 1, z0 + j * 4 + 1)) continue;
                return null;
            }
        }
        int[] верх = new int[400];
        int плохих = 0;
        int низ = Integer.MAX_VALUE;
        int выс = Integer.MIN_VALUE;
        for (int dx = 0; dx < 20; ++dx) {
            for (int dz = 0; dz < 20; ++dz) {
                int y;
                int x = x0 + dx;
                int z = z0 + dz;
                if (!мир.canSetBlock(new BlockPos(x, 0, z))) {
                    return null;
                }
                верх[dx * 20 + dz] = y = ЗапасБлоков.Яма.верхСтолба(мир, x, z);
                if (!Роща.столбГоден(мир, x, z)) {
                    if (++плохих <= 24) continue;
                    return null;
                }
                низ = Math.min(низ, y);
                выс = Math.max(выс, y);
            }
        }
        BlockPos ц = new BlockPos(x0 + 10, (низ + выс) / 2, z0 + 10);
        if (Placed.of(мир).естьРядом(ц, 16)) {
            return null;
        }
        for (BlockPos p : BlockPos.iterate((int)(x0 - 4), (int)(низ - 1), (int)(z0 - 4), (int)(x0 + 20 + 3), (int)(выс + 1), (int)(z0 + 20 + 3))) {
            if (!мир.getBlockState(p).isOf(Blocks.FARMLAND)) continue;
            return null;
        }
        return верх;
    }

    private static boolean столбГоден(ServerWorld мир, int x, int z) {
        if (!мир.canSetBlock(new BlockPos(x, 0, z))) {
            return false;
        }
        BlockPos земля = new BlockPos(x, ЗапасБлоков.Яма.верхСтолба(мир, x, z), z);
        if (!ЗапасБлоков.Яма.земля(мир.getBlockState(земля))) {
            return false;
        }
        BlockPos над = земля.up();
        return ЗапасБлоков.Яма.сверхуМожно(мир.getBlockState(над)) && мир.getFluidState(над).isEmpty() && мир.isSkyVisible(над.up());
    }

    private int верх(int x, int z) {
        return this.верх[(x - this.угол.getX()) * 20 + z - this.угол.getZ()];
    }

    BlockPos середина() {
        if (this.угол == null) {
            return null;
        }
        int x = this.угол.getX() + 10;
        int z = this.угол.getZ() + 10;
        return new BlockPos(x, this.верх(x, z) + 1, z);
    }

    Клетка клетка(ServerWorld мир, int i, int j) {
        for (int dx = 0; dx < 4; ++dx) {
            for (int dz = 0; dz < 4; ++dz) {
                int z;
                int x = this.угол.getX() + i * 4 + dx;
                BlockPos над = new BlockPos(x, this.верх(x, z = this.угол.getZ() + j * 4 + dz) + 1, z);
                if (!мир.canSetBlock(над)) {
                    return Клетка.НЕЛЬЗЯ;
                }
                BlockState s = мир.getBlockState(над);
                if (!s.isIn(BlockTags.SAPLINGS) && !s.isOf(Blocks.MANGROVE_PROPAGULE) && !s.isIn(BlockTags.LOGS)) continue;
                return Клетка.ЗАНЯТО;
            }
        }
        return Клетка.ПУСТО;
    }

    int надо(ServerWorld мир) {
        if (this.угол == null) {
            return 25;
        }
        int n = 0;
        for (int i = 0; i < 5; ++i) {
            for (int j = 0; j < 5; ++j) {
                if (this.клетка(мир, i, j) != Клетка.ПУСТО) continue;
                ++n;
            }
        }
        return n;
    }

    List<Лунка> план(ServerWorld мир, BoryaEntity who, Random случай) {
        ArrayList<Лунка> план = new ArrayList<Лунка>();
        if (this.угол == null) {
            return план;
        }
        ArrayList<int[]> свободные = new ArrayList<int[]>();
        for (int i = 0; i < 5; ++i) {
            for (int j = 0; j < 5; ++j) {
                if (this.клетка(мир, i, j) != Клетка.ПУСТО) continue;
                свободные.add(new int[]{i, j});
            }
        }
        Роща.перемешать(свободные, случай);
        ArrayList<Item> одиночки = new ArrayList<Item>();
        int тёмных = 0;
        Inventory мешок = who.bag();
        for (int k = 0; k < мешок.size(); ++k) {
            ItemStack s = мешок.getStack(k);
            if (!Роща.саженец(s)) continue;
            if (s.isOf(Items.DARK_OAK_SAPLING)) {
                тёмных += s.getCount();
                continue;
            }
            for (int c = 0; c < s.getCount(); ++c) {
                одиночки.add(s.getItem());
            }
        }
        Роща.перемешать(одиночки, случай);
        int квадратов = тёмных / 4;
        ArrayList<int[]> тёмныеКлетки = new ArrayList<int[]>();
        for (int[] к : свободные) {
            Item что;
            BlockPos p;
            BlockPos p2;
            if (квадратов == 0 && одиночки.isEmpty()) break;
            if (квадратов > 0 && (одиночки.isEmpty() || случай.nextInt(квадратов + одиночки.size()) < квадратов) && !this.тёмныйРядом(мир, к[0], к[1], тёмныеКлетки) && (p2 = this.лунка(мир, к[0], к[1], true, Blocks.DARK_OAK_SAPLING.getDefaultState(), случай)) != null) {
                план.add(new Лунка(List.of(p2, p2.east(), p2.south(), p2.south().east()), Items.DARK_OAK_SAPLING));
                тёмныеКлетки.add(к);
                --квадратов;
                continue;
            }
            if (одиночки.isEmpty() || (p = this.лунка(мир, к[0], к[1], false, ((BlockItem)(что = (Item)одиночки.get(одиночки.size() - 1))).getBlock().getDefaultState(), случай)) == null) continue;
            план.add(new Лунка(List.of(p), что));
            одиночки.remove(одиночки.size() - 1);
        }
        return план;
    }

    private boolean тёмныйРядом(ServerWorld мир, int i, int j, List<int[]> вПлане) {
        for (int[] к : вПлане) {
            if (Math.abs(к[0] - i) > 1 || Math.abs(к[1] - j) > 1) continue;
            return true;
        }
        for (int di = -1; di <= 1; ++di) {
            for (int dj = -1; dj <= 1; ++dj) {
                int ci = i + di;
                int cj = j + dj;
                if (di == 0 && dj == 0 || ci < 0 || cj < 0 || ci >= 5 || cj >= 5) continue;
                for (int dx = 0; dx < 4; ++dx) {
                    for (int dz = 0; dz < 4; ++dz) {
                        int z;
                        int x = this.угол.getX() + ci * 4 + dx;
                        BlockState s = мир.getBlockState(new BlockPos(x, this.верх(x, z = this.угол.getZ() + cj * 4 + dz) + 1, z));
                        if (!s.isOf(Blocks.DARK_OAK_SAPLING) && !s.isOf(Blocks.DARK_OAK_LOG)) continue;
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private BlockPos лунка(ServerWorld мир, int i, int j, boolean квадрат, BlockState саженец, Random случай) {
        ArrayList<int[]> сдвиги = new ArrayList<int[]>(квадрат ? List.of(new int[]{0, 0}) : List.of(new int[]{0, 0}, new int[]{0, 1}, new int[]{1, 0}, new int[]{1, 1}));
        Роща.перемешать(сдвиги, случай);
        for (int[] с : сдвиги) {
            int z;
            int x = this.угол.getX() + i * 4 + с[0];
            BlockPos p = new BlockPos(x, this.верх(x, z = this.угол.getZ() + j * 4 + с[1]) + 1, z);
            if (!Роща.годно(мир, p, саженец)) continue;
            if (квадрат) {
                boolean все = true;
                for (BlockPos q : List.of(p.east(), p.south(), p.south().east())) {
                    if (this.верх(q.getX(), q.getZ()) + 1 == p.getY() && Роща.годно(мир, q, саженец)) continue;
                    все = false;
                    break;
                }
                if (!все) continue;
            }
            return p;
        }
        return null;
    }

    static boolean годно(ServerWorld мир, BlockPos p, BlockState саженец) {
        return !Compat.smartNpcОхраняемыйБлок(мир, p) && !Compat.smartNpcОхраняемыйБлок(мир, p.up()) && мир.canSetBlock(p) && ЗапасБлоков.Яма.сверхуМожно(мир.getBlockState(p)) && мир.getFluidState(p).isEmpty() && саженец.canPlaceAt((WorldView)мир, p) && мир.getBlockState(p.up()).getCollisionShape((BlockView)мир, p.up()).isEmpty();
    }

    boolean посадить(ServerWorld мир, BoryaEntity who, Лунка л) {
        BlockState s = ((BlockItem)л.что()).getBlock().getDefaultState();
        for (BlockPos p : л.где()) {
            if (Роща.годно(мир, p, s)) continue;
            return false;
        }
        if (net.donila.friend.box.Box.count(who.bag(), x -> x.isOf(л.что())) < л.где().size()) {
            return false;
        }
        Toss.take(who.bag(), new ItemStack((ItemConvertible)л.что()), л.где().size());
        who.bag().markDirty();
        for (BlockPos p : л.где()) {
            мир.setBlockState(p, s, 3);
            мир.emitGameEvent((RegistryEntry)GameEvent.BLOCK_PLACE, p, GameEvent.Emitter.of((Entity)who, (BlockState)s));
        }
        мир.playSound(null, л.где().get(0), s.getSoundGroup().getPlaceSound(), SoundCategory.BLOCKS, 1.0f, 0.8f);
        who.swingHand(Hand.MAIN_HAND);
        Gaze.глазами(who, Vec3d.ofCenter((Vec3i)((Vec3i)л.где().get(0))));
        this.сажал = true;
        McFriend.LOGGER.info("Боря: роща — посадил {} в {}", Registries.ITEM.getId(л.что()).getPath(), л.где().get(0).toShortString());
        return true;
    }

    private static <T> void перемешать(List<T> что, Random случай) {
        for (int i = что.size() - 1; i > 0; --i) {
            int j = случай.nextInt(i + 1);
            T t = что.get(i);
            что.set(i, что.get(j));
            что.set(j, t);
        }
    }

    public void тик(BoryaEntity who) {
        int надо;
        ServerWorld мир;
        block10: {
            block9: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block9;
                мир = (ServerWorld)world;
                if (who.age % 5 == 0 && !Роща.выключена()) break block10;
            }
            return;
        }
        BoryaEntity.Подобрал п = who.подобрал();
        if (п == null || п == this.ответилНа) {
            return;
        }
        this.ответилНа = п;
        if (п.от() == null || !Роща.саженец(п.что())) {
            return;
        }
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null) {
            return;
        }
        int было = Роща.вМешке(who) - п.что().getCount() + Роща.вСундуках(мир, дом);
        if (было < (надо = this.надо(мир))) {
            who.ответить(Lines.САЖЕНЦЫ_СПАСИБО, п.от(), this.метки());
        } else if (было >= надо + 64) {
            who.ответить(Lines.САЖЕНЦЫ_МНОГО, п.от(), this.метки());
        }
    }

    static boolean свободен(BoryaEntity who) {
        if (Роща.выключена() || who.ordered() || who.isSleeping() || who.isTouchingWater() || who.вОбмороке()) {
            return false;
        }
        Task дело = who.tasks().current();
        return дело == null || дело instanceof NothingToDo || дело instanceof HomeIdle;
    }

    static boolean можноИдти(ServerWorld мир, BoryaEntity who) {
        return ЗапасБлоков.днём(мир) && !Sleep.тыЛёг(мир, who) && who.meters().value("энергия") >= 5.0;
    }

    static boolean пораБросить(ServerWorld мир, BoryaEntity who) {
        return ЗапасБлоков.закат(мир) || Sleep.тыЛёг(мир, who) || who.meters().value("энергия") < 3.0;
    }

    static boolean льёт(ServerWorld мир, BlockPos где) {
        return где != null && мир.isRaining() && мир.hasRain(где.up(2));
    }

    static boolean тыРядом(BoryaEntity who) {
        PlayerEntity ты = who.getWorld().getClosestPlayer((Entity)who, 16.0);
        return ты != null && !ты.isSpectator();
    }

    public void сохранить(NbtCompound tag) {
        if (this.угол != null && this.верх != null) {
            tag.putLong("РощаУгол", this.угол.asLong());
            tag.putIntArray("РощаВерх", this.верх);
        }
        tag.putBoolean("РощаСажал", this.сажал);
        tag.putBoolean("РощаДосадить", this.досадить);
        NbtList плохие = new NbtList();
        for (Плохое п : this.плохие) {
            NbtCompound t = new NbtCompound();
            t.putLong("Место", п.место().asLong());
            t.putLong("Когда", п.когда());
            плохие.add(t);
        }
        tag.put("РощаПлохие", (NbtElement)плохие);
        NbtList список = new NbtList();
        for (Срубленное с : this.срубленные) {
            NbtCompound t = new NbtCompound();
            t.putLong("Низ", с.низ().asLong());
            t.putLong("Когда", с.когда());
            t.putBoolean("ВРоще", с.вРоще());
            t.putInt("Заходов", с.заходов());
            Box р = с.рамка();
            t.putDouble("X0", р.minX);
            t.putDouble("Y0", р.minY);
            t.putDouble("Z0", р.minZ);
            t.putDouble("X1", р.maxX);
            t.putDouble("Y1", р.maxY);
            t.putDouble("Z1", р.maxZ);
            список.add(t);
        }
        tag.put("РощаСрубленные", (NbtElement)список);
    }

    public void прочитать(NbtCompound tag, long сейчас) {
        int[] в;
        this.угол = null;
        this.верх = null;
        if (tag.contains("РощаУгол") && tag.contains("РощаВерх") && (в = tag.getIntArray("РощаВерх")).length == 400) {
            this.угол = BlockPos.fromLong((long)tag.getLong("РощаУгол"));
            this.верх = в;
        }
        this.сажал = tag.getBoolean("РощаСажал");
        this.досадить = tag.getBoolean("РощаДосадить");
        this.плохие.clear();
        NbtList плохие = tag.getList("РощаПлохие", 10);
        for (int i = 0; i < плохие.size(); ++i) {
            NbtCompound t = плохие.getCompound(i);
            this.плохие.add(new Плохое(BlockPos.fromLong((long)t.getLong("Место")), Math.min(t.getLong("Когда"), сейчас)));
        }
        this.срубленные.clear();
        NbtList список = tag.getList("РощаСрубленные", 10);
        for (int i = 0; i < список.size(); ++i) {
            NbtCompound t = список.getCompound(i);
            Box р = new Box(t.getDouble("X0"), t.getDouble("Y0"), t.getDouble("Z0"), t.getDouble("X1"), t.getDouble("Y1"), t.getDouble("Z1"));
            this.срубленные.add(new Срубленное(BlockPos.fromLong((long)t.getLong("Низ")), р, Math.min(t.getLong("Когда"), сейчас), t.getBoolean("ВРоще"), t.getInt("Заходов")));
        }
    }

    public void поставитьДляПроверки(ServerWorld мир, BlockPos угол, boolean сажал) {
        int[] в = new int[400];
        for (int dx = 0; dx < 20; ++dx) {
            for (int dz = 0; dz < 20; ++dz) {
                в[dx * 20 + dz] = ЗапасБлоков.Яма.верхСтолба(мир, угол.getX() + dx, угол.getZ() + dz);
            }
        }
        this.угол = new BlockPos(угол.getX(), в[0], угол.getZ());
        this.верх = в;
        this.сажал = сажал;
    }

    public void срубленоДляПроверки(ServerWorld мир, BlockPos низ) {
        Box рамка = new Box(низ).stretch(0.0, 6.0, 0.0).expand(4.0, 3.0, 4.0);
        this.срубленные.add(new Срубленное(низ.toImmutable(), рамка, мир.getTime() - 1200L, this.вРоще(низ), 0));
    }

    public BlockPos клеткаДляПроверки(int i, int j) {
        if (this.угол == null) {
            return null;
        }
        int x = this.угол.getX() + i * 4;
        int z = this.угол.getZ() + j * 4;
        return new BlockPos(x, this.верх(x, z) + 1, z);
    }

    public BlockPos угол() {
        return this.угол;
    }

    public boolean найтиДляПроверки(ServerWorld мир, BoryaEntity who) {
        this.искалВ = -4611686018427387904L;
        return this.место(мир, who);
    }

    public static int сторона() {
        return 20;
    }

    public String дляОтметки(ServerWorld мир, BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        long искал = мир.getTime() - this.искалВ;
        String поиск = this.угол != null ? "" : (this.искалВ <= -2305843009213693952L ? ", место ещё не искал" : ", места нет (искал " + искал / 20L + " с назад)");
        String неДойти = "";
        long сейчас = мир.getTime();
        for (Плохое п : this.плохие) {
            if (сейчас - п.когда() >= ЗАБЫТЬ_ПЛОХОЕ) continue;
            неДойти = "; не дойти до " + п.место().toShortString() + " (" + (сейчас - п.когда()) / 20L + " с назад)";
            break;
        }
        return this.кратко() + поиск + неДойти + "; саженцев в сундуках дома " + String.valueOf(дом == null ? "— (дома нет)" : Integer.valueOf(Роща.вСундуках(мир, дом))) + ", с собой " + Роща.вМешке(who) + (Роща.выключена() ? "; роща выключена (стенд)" : "");
    }

    public String кратко() {
        return this.угол == null ? "рощи нет" : "роща " + this.угол.toShortString() + (this.сажал ? ", сажал" : ", ещё не сажал") + ", срубленных " + this.срубленные.size();
    }

    record Срубленное(BlockPos низ, Box рамка, long когда, boolean вРоще, int заходов) {
    }

    record Плохое(BlockPos место, long когда) {
    }

    static enum Клетка {
        ПУСТО,
        ЗАНЯТО,
        НЕЛЬЗЯ;

    }

    record Лунка(List<BlockPos> где, Item что) {
    }
}

