package net.fabricmc.fabric.api.event.lifecycle.v1;

import net.donila.friend.forge.Bridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import java.util.List;

public final class ServerEntityEvents {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<Load> ENTITY_LOAD = Event.of((List) Bridge.ENTITY_LOAD);
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<Unload> ENTITY_UNLOAD = Event.of((List) Bridge.ENTITY_UNLOAD);

    public interface Load { void onLoad(Entity entity, ServerLevel world); }
    public interface Unload { void onUnload(Entity entity, ServerLevel world); }
}
