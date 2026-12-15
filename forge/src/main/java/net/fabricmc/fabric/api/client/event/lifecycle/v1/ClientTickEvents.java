package net.fabricmc.fabric.api.client.event.lifecycle.v1;

import net.donila.friend.forge.ClientBridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Minecraft;
import java.util.List;

public final class ClientTickEvents {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<EndTick> END_CLIENT_TICK = Event.of((List) ClientBridge.CLIENT_TICK_POST);

    public interface EndTick { void onEndTick(Minecraft client); }
}
