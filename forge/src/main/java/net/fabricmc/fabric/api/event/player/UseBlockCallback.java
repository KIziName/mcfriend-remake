package net.fabricmc.fabric.api.event.player;

import net.donila.friend.forge.Bridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import java.util.List;

@FunctionalInterface
public interface UseBlockCallback {
    @SuppressWarnings({"unchecked", "rawtypes"})
    Event<UseBlockCallback> EVENT = Event.of((List) Bridge.USE_BLOCK);

    InteractionResult interact(Player player, Level world, InteractionHand hand, BlockHitResult hitResult);
}
