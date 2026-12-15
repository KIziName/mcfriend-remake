package net.fabricmc.fabric.api.entity.event.v1;

import net.donila.friend.forge.Bridge;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import java.util.List;

public final class ServerLivingEntityEvents {
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<AfterDamage> AFTER_DAMAGE = Event.of((List) Bridge.AFTER_DAMAGE);
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final Event<AfterDeath> AFTER_DEATH = Event.of((List) Bridge.AFTER_DEATH);

    public interface AfterDamage {
        void afterDamage(LivingEntity entity, DamageSource source, float baseDamageTaken, float damageTaken, boolean blocked);
    }

    public interface AfterDeath { void afterDeath(LivingEntity entity, DamageSource source); }
}
