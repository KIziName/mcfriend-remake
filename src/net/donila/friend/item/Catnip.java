package net.donila.friend.item;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Meter;
import net.donila.friend.meter.Meters;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

/** Кошачья мята: ПКМ по Боре — плюс две полоски энергии (issue #60). */
public class Catnip
extends Item {
    public Catnip(Item.Settings properties) {
        super(properties);
    }

    @Override
    public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
        if (!(entity instanceof BoryaEntity боря)) {
            return ActionResult.PASS;
        }
        if (user.getWorld().isClient) {
            return ActionResult.SUCCESS;
        }
        Meter энергия = боря.meters().get(Meters.ЭНЕРГИЯ);
        if (энергия == null) {
            return ActionResult.PASS;
        }
        if (энергия.value() >= энергия.max()) {
            user.sendMessage(Text.literal("Боря и так бодр"), true);
            return ActionResult.FAIL;
        }
        энергия.add(2.0);
        if (!user.isCreative()) {
            stack.decrement(1);
        }
        user.getItemCooldownManager().set(this, 20);
        if (user.getWorld() instanceof ServerWorld мир) {
            мир.spawnParticles(ParticleTypes.HEART, боря.getX(), боря.getY() + 1.2, боря.getZ(), 6, 0.3, 0.3, 0.3, 0.0);
        }
        return ActionResult.SUCCESS;
    }
}
