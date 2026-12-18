package net.donila.friend.item;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.Появление;
import net.donila.friend.task.ДругойМир;
import net.donila.friend.task.Уход;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Яйцо Бори: использовать, чтобы призвать Борю (или не использовать). */
public final class BoryaEggItem extends Item {
    public BoryaEggItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack egg = user.getStackInHand(hand);
        if (world.isClient) {
            return TypedActionResult.success(egg);
        }
        if (!(user instanceof ServerPlayerEntity) || !(world instanceof ServerWorld)) {
            return TypedActionResult.fail(egg);
        }
        ServerPlayerEntity игрок = (ServerPlayerEntity)user;
        ServerWorld серверныйМир = (ServerWorld)world;

        // В аду и Крае Боря не живёт: без этой проверки яйцо тратилось,
        // Боря удалялся в первом же тике, а запись о хозяине оставалась.
        if (!ДругойМир.верхний((World)серверныйМир)) {
            игрок.sendMessage((Text)Text.literal(net.donila.friend.talk.Язык.т("Боря не может появиться здесь — только в обычном мире.")), false);
            return TypedActionResult.fail(egg);
        }
        if (Уход.ушёл((World)серверныйМир)) {
            игрок.sendMessage((Text)Text.literal(net.donila.friend.talk.Язык.т("Боря ушёл навсегда. Верни его командой /боря верни.")), false);
            return TypedActionResult.fail(egg);
        }

        // Повторное использование яйца не создаёт второго Борю. Проверяем все
        // измерения и сохранение мира: Боря мог остаться в верхнем мире, пока
        // игрок в аду или Крае, и его чанк может быть не загружен.
        if (Появление.ужеЕсть(игрок)) {
            игрок.sendMessage((Text)Text.literal(net.donila.friend.talk.Язык.т("Боря уже с тобой.")), false);
            return TypedActionResult.fail(egg);
        }

        BoryaEntity боря = Появление.появиться(игрок);
        if (боря == null) {
            игрок.sendMessage((Text)Text.literal(net.donila.friend.talk.Язык.т("Не смог призвать Борю — попробуй ещё раз.")), false);
            return TypedActionResult.fail(egg);
        }
        Появление.закрепить(боря, игрок);
        боря.поздороваться(true);
        egg.decrementUnlessCreative(1, user);
        world.playSound(null, user.getX(), user.getY(), user.getZ(),
            SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.NEUTRAL, 0.5f, 1.0f);
        игрок.sendMessage((Text)Text.literal(net.donila.friend.talk.Язык.т("Боря: ну всё, я здесь!")), false);
        return TypedActionResult.success(egg);
    }

    /**
     * Пара к обычному яйцу спавна: при клике по блоку сервер сначала зовёт
     * {@code useOnBlock}, и без этого метода яйцо Бори полагалось только на
     * запасной вызов {@code use}. Сообщения и расход яйца — в одном месте.
     */
    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity user = context.getPlayer();
        if (user == null) {
            return ActionResult.PASS;
        }
        TypedActionResult<ItemStack> result = this.use(context.getWorld(), user, context.getHand());
        if (result.getResult().isAccepted()) {
            return ActionResult.CONSUME;
        }
        return result.getResult() == ActionResult.FAIL ? ActionResult.FAIL : ActionResult.PASS;
    }
}
