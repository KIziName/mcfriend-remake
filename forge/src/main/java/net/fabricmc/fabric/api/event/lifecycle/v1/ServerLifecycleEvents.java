package net.fabricmc.fabric.api.event.lifecycle.v1;

import net.donila.friend.forge.Bridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.server.MinecraftServer;
import java.util.List;

public final class ServerLifecycleEvents {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<ServerStarted> SERVER_STARTED = Event.of((List) Bridge.SERVER_STARTED);
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<ServerStopping> SERVER_STOPPING = Event.of((List) Bridge.SERVER_STOPPING);
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<ServerStopped> SERVER_STOPPED = Event.of((List) Bridge.SERVER_STOPPED);

    // Имена методов повторяют настоящий Fabric API: лямбды в скомпилированном
    // моде реализуют именно их, и любое расхождение даёт AbstractMethodError.
    public interface ServerStarted { void onServerStarted(MinecraftServer server); }
    public interface ServerStopping { void onServerStopping(MinecraftServer server); }
    public interface ServerStopped { void onServerStopped(MinecraftServer server); }
}
