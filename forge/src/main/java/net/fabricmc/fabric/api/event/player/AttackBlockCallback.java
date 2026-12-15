package net.fabricmc.fabric.api.event.player;

import net.donila.friend.forge.Bridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import java.util.List;

@FunctionalInterface
public interface AttackBlockCallback {
    @SuppressWarnings({"unchecked", "rawtypes"})
    Event<AttackBlockCallback> EVENT = Event.of((List) Bridge.ATTACK_BLOCK);

    InteractionResult interact(Player player, Level world, InteractionHand hand, BlockPos pos, Direction face);
}
