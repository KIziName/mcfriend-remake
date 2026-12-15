package net.fabricmc.fabric.api.networking.v1;

import net.donila.friend.forge.Bridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import java.util.List;

public final class ServerPlayConnectionEvents {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<Join> JOIN = Event.of((List) Bridge.PLAYER_JOIN);
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<Disconnect> DISCONNECT = Event.of((List) Bridge.PLAYER_QUIT);

    public interface Join {
        void onPlayReady(ServerGamePacketListenerImpl handler, PacketSender sender, MinecraftServer server);
    }

    public interface Disconnect {
        void onPlayDisconnect(ServerGamePacketListenerImpl handler, MinecraftServer server);
    }
}
