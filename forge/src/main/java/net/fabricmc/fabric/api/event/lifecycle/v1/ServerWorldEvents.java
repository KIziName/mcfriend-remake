package net.fabricmc.fabric.api.event.lifecycle.v1;

import net.donila.friend.forge.Bridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import java.util.List;

public final class ServerWorldEvents {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<Load> LOAD = Event.of((List) Bridge.WORLD_LOAD);

    public interface Load { void onWorldLoad(MinecraftServer server, ServerLevel world); }
}
