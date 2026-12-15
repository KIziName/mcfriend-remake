/*
 * Атрибуты мобов: на Fabric создаются сразу, на NeoForge/Forge — лениво.
 *
 * Fabric-код собирает DefaultAttributeContainer.Builder прямо в
 * onInitialize, а NeoForge и Forge привязывают свои держатели атрибутов
 * (neoforge:swim_speed, forge:swim_speed и т.п.) уже после конструктора мода. Ранний вызов
 * LivingEntity.createLivingAttributes() падает с
 * «Trying to access unbound value: ResourceKey[minecraft:attribute / neoforge:swim_speed]»,
 * поэтому конструктор атрибутов откладывается до EntityAttributeCreationEvent.
 */
package net.donila.friend.entity;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;

public final class Атрибуты {
    public interface Приёмник {
        void принять(EntityType<? extends LivingEntity> тип, Supplier<DefaultAttributeContainer.Builder> поставщик);
    }

    /** Fabric: реестр атрибутов готов, строим сразу — как раньше. */
    private static final Приёмник СРАЗУ = (тип, поставщик) ->
        FabricDefaultAttributeRegistry.register(тип, поставщик.get());

    public static volatile Приёмник приёмник = СРАЗУ;

    private Атрибуты() {
    }

    public static void зарегистрировать(EntityType<? extends LivingEntity> тип,
                                        Supplier<DefaultAttributeContainer.Builder> поставщик) {
        Атрибуты.приёмник.принять(тип, поставщик);
    }
}
