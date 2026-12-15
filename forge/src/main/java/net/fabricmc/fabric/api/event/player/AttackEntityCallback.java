package net.fabricmc.fabric.api.event.player;

import net.donila.friend.forge.Bridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import java.util.List;

@FunctionalInterface
public interface AttackEntityCallback {
    @SuppressWarnings({"unchecked", "rawtypes"})
    Event<AttackEntityCallback> EVENT = Event.of((List) Bridge.ATTACK_ENTITY);

    InteractionResult interact(Player player, Level world, InteractionHand hand, Entity entity, EntityHitResult hitResult);
}
