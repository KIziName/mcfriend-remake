package net.fabricmc.fabric.api.entity.event.v1;

import net.donila.friend.forge.Bridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;

/** Из настоящего API воспроизведён только AFTER_RESPAWN — его использует мод. */
public final class ServerPlayerEvents {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<AfterRespawn> AFTER_RESPAWN = Event.of((List) Bridge.PLAYER_RESPAWN);

    public interface AfterRespawn {
        void afterRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive);
    }
}
