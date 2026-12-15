package net.fabricmc.fabric.api.event.lifecycle.v1;

import net.donila.friend.forge.Bridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import java.util.List;

public final class ServerTickEvents {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<StartTick> START_SERVER_TICK = Event.of((List) Bridge.SERVER_TICK_PRE);
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<EndTick> END_SERVER_TICK = Event.of((List) Bridge.SERVER_TICK_POST);
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<EndWorldTick> END_WORLD_TICK = Event.of((List) Bridge.WORLD_TICK_POST);

    public interface StartTick { void onStartTick(MinecraftServer server); }
    public interface EndTick { void onEndTick(MinecraftServer server); }
    public interface EndWorldTick { void onEndTick(ServerLevel world); }
}
