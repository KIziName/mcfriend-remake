package net.fabricmc.fabric.api.entity.event.v1;

import net.donila.friend.forge.Bridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;

public final class ServerEntityWorldChangeEvents {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<AfterPlayerChange> AFTER_PLAYER_CHANGE_WORLD = Event.of((List) Bridge.PLAYER_CHANGED_WORLD);

    public interface AfterPlayerChange {
        void afterChangeWorld(ServerPlayer player, ServerLevel origin, ServerLevel destination);
    }
}
