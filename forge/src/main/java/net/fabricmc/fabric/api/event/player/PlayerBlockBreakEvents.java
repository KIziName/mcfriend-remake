package net.fabricmc.fabric.api.event.player;

import net.donila.friend.forge.Bridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;

public final class PlayerBlockBreakEvents {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<After> AFTER = Event.of((List) Bridge.BREAK_BLOCK);

    public interface After {
        void afterBlockBreak(Level world, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity);
    }
}
