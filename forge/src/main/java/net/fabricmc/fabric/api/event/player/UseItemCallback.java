package net.fabricmc.fabric.api.event.player;

import net.donila.friend.forge.Bridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.List;

@FunctionalInterface
public interface UseItemCallback {
    @SuppressWarnings({"unchecked", "rawtypes"})
    Event<UseItemCallback> EVENT = Event.of((List) Bridge.USE_ITEM);

    InteractionResultHolder<ItemStack> interact(Player player, Level world, InteractionHand hand);
}
