package net.fabricmc.fabric.api.object.builder.v1.entity;

import net.donila.friend.forge.Bridge;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;

public final class FabricDefaultAttributeRegistry {
    private FabricDefaultAttributeRegistry() {}

    public static void register(EntityType<? extends LivingEntity> type, AttributeSupplier.Builder builder) {
        Bridge.ATTRIBUTES.put(type, () -> builder);
    }
}
