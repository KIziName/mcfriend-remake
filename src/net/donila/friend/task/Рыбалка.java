package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Навык «Рыбалка»: Боря идёт к берегу, держит удочку в руке, забрасывает её
 * и приносит рыбу игроку.
 *
 * <p>Раньше удочка искалась только в мешке, а в руке/на берегу не находилась:
 * Боря «рыбачил» стоя на месте без анимации, а игрок думал, что он удочку
 * потерял (issue #26, #30). Теперь:
 * <ul>
 * <li>удочка видна в левой руке всё время ловли;</li>
 * <li>он встаёт на берег рядом с водой, а не пытается зайти в воду;</li>
 * <li>заброс, ожидание и всплеск — по времени, а не раз в 6 секунд;</li>
 * <li>после ловли удочка возвращается в мешок.</li>
 * </ul>
 */
public final class Рыбалка implements Task {
    static final int RANK = 2;
    private static final int ЛОВИТЬ_ДО = 1400;
    // Баланс как у ванильной удочки (поклёвка через 100–600 тиков):
    // раньше рыба была каждые 3–6 секунд — по 5+ стаков за 5–10 минут (#50).
    private static final int ДО_ПЕРВОГО = 200;
    private static final int МЕЖДУ_РЫБАМИ = 300;
    private static final int РАЗБРОС_РЫБЫ = 400;
    private static final double ДО_ВОДЫ = 4.0;

    private BlockPos вода;
    private BlockPos берег;
    private int конец;
    private int поймал;
    private boolean сказал;
    private int следующийУлов;
    private boolean забросил;
    private ItemStack былоВЛевой = ItemStack.EMPTY;
    private boolean держуУдочку;
    private long следующая;

    @Override
    public String name() {
        return "ловит рыбу";
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean держит(BoryaEntity who) {
        // Пока в руке удочка, другие дела не отбирают её (раньше «Инструмент»
        // мог перебить рыбалку и унести снасть).
        return this.держуУдочку;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!BoryaSkills.есть(BoryaSkills.РЫБАЛКА) || who.isSleeping() || who.вОбмороке() || who.ordered() || who.age < this.следующая) {
            return false;
        }
        // Без удочки рыбу не ловим: раньше Боря «доставал» её из воздуха,
        // даже когда игрок просто разлил ведро воды.
        if (!Рыбалка.естьУдочка(who)) {
            return false;
        }
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return false;
        }
        PlayerEntity ты = Рыбалка.свой(who, 12.0);
        BlockPos центр = ты != null ? ты.getBlockPos() : who.getBlockPos();
        if (ты == null && !who.уДома() && !who.рыбачитьПросили()) {
            return false;
        }
        return this.найтиВоду((ServerWorld)world, центр) != null;
    }

    /** Ближайший игрок, но только свой: чужому рыбу не отдаём. */
    private static PlayerEntity свой(BoryaEntity who, double радиус) {
        PlayerEntity ты = who.getWorld().getClosestPlayer((Entity)who, радиус);
        return ты != null && !ты.isSpectator() && ты.isAlive() && who.мой(ты) ? ты : null;
    }

    private BlockPos найтиВоду(ServerWorld мир, BlockPos центр) {
        BlockPos.Mutable к = new BlockPos.Mutable();
        BlockPos лучшее = null;
        double ближе = Double.MAX_VALUE;
        // Ищем воду не только на уровне ног: пруд может быть на берегу выше
        // или ниже, а раньше такой Боря не видел и «ловил» без воды.
        for (int dy = -3; dy <= 2; ++dy) {
            for (int dx = -8; dx <= 8; ++dx) {
                for (int dz = -8; dz <= 8; ++dz) {
                    к.set(центр.getX() + dx, центр.getY() + dy, центр.getZ() + dz);
                    if (!мир.getFluidState((BlockPos)к).isIn(FluidTags.WATER)) {
                        continue;
                    }
                    // Вода в шахте/пещере под камнем — не для рыбалки: сверху
                    // пустота и открытое небо (issue #50: «ловил в шахте»).
                    BlockPos над = к.up();
                    if (!мир.getFluidState(над).isEmpty() || !мир.getBlockState(над).getCollisionShape(мир, над).isEmpty()) {
                        continue;
                    }
                    if (мир.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, к.getX(), к.getZ()) > к.getY() + 1) {
                        continue;
                    }
                    double д = к.getSquaredDistance(центр);
                    if (д < ближе) {
                        ближе = д;
                        лучшее = к.toImmutable();
                    }
                }
            }
        }
        return лучшее;
    }

    /** Берег рядом с водой: на него можно встать и с него добросить до воды. */
    private BlockPos найтиБерег(ServerWorld мир, BlockPos вода) {
        BlockPos лучшее = null;
        double ближе = Double.MAX_VALUE;
        double рост = 1.8;
        for (int dy = -1; dy <= 1; ++dy) {
            for (int dx = -3; dx <= 3; ++dx) {
                for (int dz = -3; dz <= 3; ++dz) {
                    BlockPos ноги = Spots.ground(мир, вода.getX() + dx, вода.getZ() + dz, вода.getY() + dy, 1, 1, рост);
                    if (ноги == null) {
                        continue;
                    }
                    if (!мир.getFluidState(ноги).isEmpty() || !мир.getFluidState(ноги.up()).isEmpty()) {
                        continue;
                    }
                    double д = Vec3d.ofCenter(ноги).squaredDistanceTo(Vec3d.ofCenter(вода));
                    if (д > 9.0 || д >= ближе) {
                        continue;
                    }
                    ближе = д;
                    лучшее = ноги.toImmutable();
                }
            }
        }
        return лучшее;
    }

    /** Удочка в любой руке или в мешке. */
    static boolean естьУдочка(BoryaEntity who) {
        if (who.getMainHandStack().isOf(Items.FISHING_ROD) || who.getOffHandStack().isOf(Items.FISHING_ROD)) {
            return true;
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack стек = who.bag().getStack(i);
            if (!стек.isEmpty() && стек.isOf(Items.FISHING_ROD)) {
                return true;
            }
        }
        return false;
    }

    /** Достаёт удочку из мешка в левую руку. */
    private boolean взятьУдочку(BoryaEntity who) {
        if (who.getMainHandStack().isOf(Items.FISHING_ROD) || who.getOffHandStack().isOf(Items.FISHING_ROD)) {
            return true;
        }
        for (int i = 0; i < who.bag().size(); ++i) {
            ItemStack стек = who.bag().getStack(i);
            if (стек.isEmpty() || !стек.isOf(Items.FISHING_ROD)) {
                continue;
            }
            ItemStack одна = стек.copyWithCount(1);
            ItemStack остаток = стек.copy();
            остаток.decrement(1);
            who.bag().setStack(i, остаток.isEmpty() ? ItemStack.EMPTY : остаток);
            this.былоВЛевой = who.getOffHandStack();
            who.equipStack(EquipmentSlot.OFFHAND, одна);
            who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.0f);
            this.держуУдочку = true;
            return true;
        }
        return false;
    }

    /** Возвращает удочку в мешок (или прежнюю вещь в левую руку). */
    private void убратьУдочку(BoryaEntity who) {
        if (!this.держуУдочку) {
            return;
        }
        this.держуУдочку = false;
        ItemStack вРуке = who.getOffHandStack();
        who.equipStack(EquipmentSlot.OFFHAND, this.былоВЛевой);
        who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.085f);
        this.былоВЛевой = ItemStack.EMPTY;
        if (вРуке.isOf(Items.FISHING_ROD)) {
            ItemStack остаток = who.stow(вРуке.copy());
            if (!остаток.isEmpty()) {
                // Мешок полон — снасть не теряем, кладём на землю рядом.
                who.dropStack(остаток);
            }
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        ServerWorld мир = (ServerWorld)who.getWorld();
        PlayerEntity ты = Рыбалка.свой(who, 12.0);
        BlockPos центр = ты != null ? ты.getBlockPos() : who.getBlockPos();
        this.вода = this.найтиВоду(мир, центр);
        this.берег = this.вода == null ? null : this.найтиБерег(мир, this.вода);
        if (this.берег == null) {
            // Без берега ловить негде: в воду ногами не идём (issue #50).
            this.вода = null;
        }
        this.конец = who.age + ЛОВИТЬ_ДО;
        this.поймал = 0;
        this.сказал = false;
        this.забросил = false;
        this.следующийУлов = who.age + ДО_ПЕРВОГО;
        this.былоВЛевой = ItemStack.EMPTY;
        this.держуУдочку = false;
        this.взятьУдочку(who);
        if (this.берег != null) {
            who.WalkTo(this.берег);
        } else if (this.вода != null) {
            who.WalkTo(this.вода);
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!this.сказал) {
            this.сказал = Remark.сказать(who, Lines.РЫБАЛКА, this);
        }
        if (this.вода == null) {
            return;
        }
        BlockPos место = this.берег != null ? this.берег : this.вода;
        // Готовую рыбу отдаём сразу; сырую сперва жарит задача «Готовит».
        PlayerEntity ты = Рыбалка.свой(who, 12.0);
        if (ты != null) {
            ItemStack готовое = Рыбалка.взятьГотовое(who);
            if (!готовое.isEmpty()) {
                Toss.подНоги(who, готовое, ты.getEyePos());
                return;
            }
        }
        if (who.squaredDistanceTo(Vec3d.ofCenter(место)) > ДО_ВОДЫ * ДО_ВОДЫ) {
            who.WalkTo(место);
            return;
        }
        // Смотрим на воду, а не по сторонам.
        who.getLookControl().lookAt(Vec3d.ofCenter(this.вода));
        if (!this.забросил) {
            this.забросил = true;
            who.swingHand(Hand.OFF_HAND);
            if (who.getWorld() instanceof ServerWorld мир) {
                мир.playSound(null, who.getX(), who.getY(), who.getZ(),
                    SoundEvents.ENTITY_FISHING_BOBBER_THROW, SoundCategory.NEUTRAL, 0.5f, 1.0f);
                // Настоящий FishingBobberEntity упирается в проверку
                // владельца-игрока и самоликвидируется за тик, поэтому
                // крючок показываем частицами на воде (issue #50).
                мир.spawnParticles(net.minecraft.particle.ParticleTypes.FISHING,
                    this.вода.getX() + 0.5, this.вода.getY() + 0.92, this.вода.getZ() + 0.5,
                    3, 0.15, 0.02, 0.15, 0.0);
            }
            return;
        }
        if (who.age < this.следующийУлов) {
            // Крючок на воде виден частицами; взмах руки — раз в полторы секунды.
            if (who.age % 20 == 0 && who.getWorld() instanceof ServerWorld мир) {
                мир.spawnParticles(net.minecraft.particle.ParticleTypes.FISHING,
                    this.вода.getX() + 0.5, this.вода.getY() + 0.92, this.вода.getZ() + 0.5,
                    1, 0.08, 0.01, 0.08, 0.0);
            }
            if (who.age % 30 == 0) {
                who.swingHand(Hand.OFF_HAND);
            }
            return;
        }
        this.поймать(who);
        this.следующийУлов = who.age + МЕЖДУ_РЫБАМИ + who.getRandom().nextInt(РАЗБРОС_РЫБЫ + 1);
        this.забросил = false;
    }

    private void поймать(BoryaEntity who) {
        int сколько = BoryaSkills.есть(BoryaSkills.УЛОВ) ? 2 : 1;
        ItemStack рыба = new ItemStack(who.getRandom().nextBoolean() ? Items.COD : Items.SALMON, сколько);
        ItemStack остаток = who.stow(рыба);
        if (!остаток.isEmpty()) {
            McFriend.LOGGER.info("Боря: поймал рыбу, но мешок полон — улов пропал");
        }
        if (who.getWorld() instanceof ServerWorld мир) {
            мир.playSound(null, who.getX(), who.getY(), who.getZ(),
                SoundEvents.ENTITY_FISHING_BOBBER_SPLASH, SoundCategory.NEUTRAL, 0.6f, 1.0f);
        }
        who.swingHand(Hand.OFF_HAND);
        ++this.поймал;
        McFriend.LOGGER.info("Боря: поймал рыбу — {}", рыба.getItem().getName().getString());
    }

    private static ItemStack взятьГотовое(BoryaEntity who) {
        ItemStack взял = Toss.take(who.bag(), new ItemStack(Items.COOKED_COD), 1);
        if (!взял.isEmpty()) {
            return взял;
        }
        return Toss.take(who.bag(), new ItemStack(Items.COOKED_SALMON), 1);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.вода == null || who.age >= this.конец || this.поймал >= 4 || who.isSleeping() || who.вОбмороке();
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        // Пауза между сессиями: без неё Боря ловил по кругу без передышки.
        this.следующая = who.age + 1800;
        this.убратьУдочку(who);
    }
}
