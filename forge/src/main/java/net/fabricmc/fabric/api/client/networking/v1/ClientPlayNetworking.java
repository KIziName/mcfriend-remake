package net.fabricmc.fabric.api.client.networking.v1;

import net.donila.friend.forge.Bridge;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.event.network.CustomPayloadEvent;

public final class ClientPlayNetworking {
    private ClientPlayNetworking() {}

    public interface PlayPayloadHandler<T extends CustomPacketPayload> {
        void receive(T payload, Context context);
    }

    /**
     * В настоящей Fabric API это интерфейс, и код мода скомпилирован под
     * интерфейс. Класс здесь давал IncompatibleClassChangeError на каждом
     * пакете (issue #25), поэтому Context — интерфейс, а реализация скрыта.
     */
    public interface Context {
        Minecraft client();
        CustomPayloadEvent.Context delegate();
    }

    private record Контекст(CustomPayloadEvent.Context delegate) implements Context {
        @Override
        public Minecraft client() { return Minecraft.getInstance(); }
    }

    public static <T extends CustomPacketPayload> boolean registerGlobalReceiver(CustomPacketPayload.Type<T> type, PlayPayloadHandler<T> handler) {
        Bridge.registerHandler(type, h -> handler.receive(h.payload, new Контекст(h.context)), true);
        return true;
    }

    public static void send(CustomPacketPayload payload) {
        Bridge.sendToServer(payload);
    }

    public static boolean canSend(CustomPacketPayload.Type<?> type) {
        return Bridge.PAYLOADS.containsKey(type.id());
    }
}
