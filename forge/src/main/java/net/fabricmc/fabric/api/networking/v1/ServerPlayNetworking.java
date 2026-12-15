package net.fabricmc.fabric.api.networking.v1;

import net.donila.friend.forge.Bridge;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

public final class ServerPlayNetworking {
    private ServerPlayNetworking() {}

    public interface PlayPayloadHandler<T extends CustomPacketPayload> {
        void receive(T payload, Context context);
    }

    /**
     * В настоящей Fabric API это интерфейс; класс ломал все серверные
     * обработчики с IncompatibleClassChangeError (как в NeoForge, issue #25).
     */
    public interface Context {
        MinecraftServer server();
        ServerPlayer player();
        CustomPayloadEvent.Context delegate();
    }

    private record Контекст(CustomPayloadEvent.Context delegate) implements Context {
        @Override
        public MinecraftServer server() { return ((ServerPlayer) delegate.getSender()).server; }
        @Override
        public ServerPlayer player() { return (ServerPlayer) delegate.getSender(); }
    }

    public static <T extends CustomPacketPayload> boolean registerGlobalReceiver(CustomPacketPayload.Type<T> type, PlayPayloadHandler<T> handler) {
        Bridge.registerHandler(type, h -> handler.receive(h.payload, new Контекст(h.context)), false);
        return true;
    }

    public static void send(ServerPlayer player, CustomPacketPayload payload) {
        Bridge.sendToPlayer(player, payload);
    }

    public static boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return Bridge.PAYLOADS.containsKey(type.id());
    }
}
