package net.fabricmc.fabric.api.client.rendering.v1;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;

/**
 * В настоящей Fabric API это интерфейс. Класс здесь ронял все рендереры
 * AFTER_ENTITIES на портах IncompatibleClassChangeError (issue #57);
 * реализацию даёт мост порта (как Context в ServerPlayNetworking, issue #25).
 */
public interface WorldRenderContext {
    PoseStack matrixStack();
    MultiBufferSource consumers();
    ClientLevel world();
    Camera camera();
    float tickDelta();
    Matrix4f projectionMatrix();
    Matrix4f positionMatrix();
}
