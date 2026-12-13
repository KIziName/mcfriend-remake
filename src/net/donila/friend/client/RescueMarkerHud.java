package net.donila.friend.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.donila.friend.net.RescueMarkers;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** Project the emergency world point into the HUD, so terrain depth never hides it. */
@Environment(EnvType.CLIENT)
public final class RescueMarkerHud {
    private static ClientPlayerEntity sessionPlayer;
    private static ClientWorld sessionWorld;
    private static List<RescueMarkers.Marker> markers = List.of();
    private static List<Projected> projected = List.of();
    private static int ttl;
    private record Projected(float x, float y, double distance, boolean faint) {}

    private RescueMarkerHud() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(RescueMarkers.TYPE, (packet, context) -> {
            var client = context.client();
            ClientPlayerEntity игрок = client.player;
            ClientWorld мир = client.world;
            client.execute(() -> {
                if (игрок == null || мир == null || client.player != игрок || client.world != мир
                        || !packet.dimension().equals(client.world.getRegistryKey().getValue())) return;
                sessionPlayer = игрок;
                sessionWorld = мир;
                markers = packet.markers();
                projected = List.of();
                ttl = 40;
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!live(client) || --ttl <= 0) clear();
        });
        // AFTER_ENTITIES, не LAST: в стабах портов Forge/NeoForge поля LAST
        // нет, и NoSuchFieldError на этой строке ронял всю дальнейшую
        // инициализацию клиента — клавиши R/K/B/G умирали (issue #53).
        WorldRenderEvents.AFTER_ENTITIES.register(RescueMarkerHud::project);
        HudRenderCallback.EVENT.register((draw, tick) -> render(draw));
    }

    private static boolean live(MinecraftClient client) {
        return sessionPlayer != null && ttl > 0 && client.player == sessionPlayer && client.world == sessionWorld;
    }

    private static void clear() {
        sessionPlayer = null;
        sessionWorld = null;
        markers = List.of();
        projected = List.of();
        ttl = 0;
    }

    private static void project(WorldRenderContext context) {
        var client = MinecraftClient.getInstance();
        projected = List.of();
        if (!live(client) || context.world() != client.world || markers.isEmpty()
                || client.options.hudHidden) return;
        Vec3d camera = context.camera().getPos();
        Matrix4f matrix = new Matrix4f(context.projectionMatrix()).mul(context.positionMatrix());
        var result = new ArrayList<Projected>(markers.size());
        for (var marker : markers) {
            Vec3d point = Vec3d.ofBottomCenter(marker.pos()).add(0, marker.faint() ? 0.6 : 1.65, 0);
            Vec3d delta = point.subtract(camera);
            Vector4f clip = matrix.transform(new Vector4f((float)delta.x, (float)delta.y, (float)delta.z, 1));
            if (!Float.isFinite(clip.w) || clip.w <= 0.01f) continue;
            float x = clip.x / clip.w, y = clip.y / clip.w;
            if (!Float.isFinite(x) || !Float.isFinite(y) || Math.abs(x) > 1 || Math.abs(y) > 1) continue;
            result.add(new Projected(x, y, client.player.getPos().distanceTo(Vec3d.ofBottomCenter(marker.pos())), marker.faint()));
        }
        projected = result;
    }

    private static void render(DrawContext draw) {
        var client = MinecraftClient.getInstance();
        if (!live(client) || client.options.hudHidden || client.currentScreen != null || projected.isEmpty()) return;
        int w = client.getWindow().getScaledWidth(), h = client.getWindow().getScaledHeight();
        var font = client.textRenderer;
        String name = Text.translatable("entity.mcfriend.borya").getString();
        for (Projected p : projected) {
            String distance = String.format(Locale.ROOT, "%.1f m", p.distance());
            int half = Math.max(font.getWidth(name), font.getWidth(distance))/2 + 3;
            int x = Math.max(half, Math.min(w-half, Math.round((p.x()+1)*w/2)));
            int y = Math.max(3, Math.min(h-32, Math.round((1-p.y())*h/2)-10));
            int accent = p.faint() ? 0xFFE55757 : 0xFFF4C94D;
            // Small pixel-art locator: black outline, colored diamond, white glyph.
            for (int dy=-6;dy<=6;dy++) {
                int radius = 6-Math.abs(dy);
                draw.fill(x-radius,y+6+dy,x+radius+1,y+7+dy,0xED15151A);
                if (radius>0) draw.fill(x-radius+1,y+6+dy,x+radius,y+7+dy,accent);
            }
            draw.fill(x,y+3,x+1,y+7,0xFF202026);
            draw.fill(x,y+8,x+1,y+9,0xFF202026);
            draw.fill(x-half,y+14,x+half+1,y+34,0xB0101015);
            draw.drawText(font,name,x-font.getWidth(name)/2,y+15,0xFFFFFFFF,true);
            draw.drawText(font,distance,x-font.getWidth(distance)/2,y+25,0xFFE5E5E5,true);
        }
    }
}
