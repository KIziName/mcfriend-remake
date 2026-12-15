package net.fabricmc.fabric.api.client.rendering.v1;

import net.donila.friend.forge.ClientBridge;
import net.fabricmc.fabric.api.event.Event;
import java.util.List;

public final class WorldRenderEvents {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<AfterEntities> AFTER_ENTITIES = Event.of((List) ClientBridge.WORLD_RENDER);

    public interface AfterEntities { void afterEntities(WorldRenderContext context); }
}
