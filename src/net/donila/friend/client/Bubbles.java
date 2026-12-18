/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.Sounds;
import net.donila.friend.talk.Speaks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;

@Environment(value=EnvType.CLIENT)
public final class Bubbles {
    private static final float ВЫШЕ = 0.5f;
    private static final double ДАЛЕКО = 24.0;
    private static final double СЛЫШНО = 32.0;
    private static final int ШИРИНА = 140;
    private static final int СТРОК = 3;
    private static final int ФОН = Integer.MIN_VALUE;
    private static final int БЕЛЫЙ = -1;
    private static final int ПУСТО = 0;
    private static final int ЯРКО = 0xF000F0;
    private static final Map<Integer, Integer> СКАЗАННОЕ = new HashMap<Integer, Integer>();

    private Bubbles() {
    }

    public static void draw(Entity who, MatrixStack pose, VertexConsumerProvider buffers, int light) {
        Speaks говорящий;
        block8: {
            block7: {
                if (!(who instanceof Speaks)) break block7;
                говорящий = (Speaks)who;
                if (!who.isInvisible()) break block8;
            }
            return;
        }
        MinecraftClient игра = MinecraftClient.getInstance();
        // Реплики чужого Бори не показываем (issue #73).
        if (игра.player != null && who instanceof BoryaEntity && !((BoryaEntity)who).мой(игра.player)) {
            return;
        }
        Bubble облако = говорящий.bubble();
        String текст = облако.текст();
        if (текст == null || текст.isEmpty()) {
            return;
        }
        EntityRenderDispatcher рисует = игра.getEntityRenderDispatcher();
        if (рисует.getSquaredDistanceToCamera(who) > 576.0) {
            return;
        }
        TextRenderer шрифт = игра.textRenderer;
        List строки = шрифт.wrapLines((StringVisitable)Text.literal((String)текст), 140);
        if (строки.isEmpty()) {
            return;
        }
        int всего = Math.min(3, строки.size());
        pose.push();
        pose.translate(0.0f, who.getHeight() + 0.5f, 0.0f);
        pose.multiply(рисует.getRotation());
        pose.scale(0.025f, -0.025f, 0.025f);
        Objects.requireNonNull(шрифт);
        int высота = всего * 9;
        for (int i = 0; i < всего; ++i) {
            OrderedText строка = (OrderedText)строки.get(i);
            float слева = (float)(-шрифт.getWidth(строка)) / 2.0f;
            Objects.requireNonNull(шрифт);
            float сверху = i * 9 - высота;
            шрифт.draw(строка, слева, сверху, 0, false, pose.peek().getPositionMatrix(), buffers, TextRenderer.TextLayerType.NORMAL, Integer.MIN_VALUE, 0xF000F0);
            шрифт.draw(строка, слева, сверху, -1, true, pose.peek().getPositionMatrix(), buffers, TextRenderer.TextLayerType.NORMAL, 0, 0xF000F0);
        }
        pose.pop();
    }

    public static void слушать(MinecraftClient игра) {
        if (игра.player == null || игра.world == null) {
            return;
        }
        // Раньше перебирались ВСЕ загруженные сущности мира каждый клиентский
        // тик. Достаточно тех, кто в радиусе слышимости вокруг игрока.
        // Карту пересобираем из сейчас видимых: раньше в неё только клали,
        // она росла всю жизнь JVM, а после смены мира старый id мог совпасть
        // с новым говорящим и глушил его звук.
        java.util.Map<Integer, Integer> сейчас = new java.util.HashMap<Integer, Integer>();
        for (Entity рядом : игра.world.getOtherEntities(игра.player, игра.player.getBoundingBox().expand(32.0))) {
            if (!(рядом instanceof Speaks)) continue;
            if (рядом instanceof BoryaEntity && !((BoryaEntity)рядом).мой(игра.player)) continue;
            Speaks говорит = (Speaks)рядом;
            if (рядом.squaredDistanceTo((Entity)игра.player) > 1024.0) continue;
            Bubble облако = говорит.bubble();
            int номер = облако.номер();
            Integer было = СКАЗАННОЕ.get(рядом.getId());
            сейчас.put(рядом.getId(), номер);
            if (было == null || было == номер || облако.текст().isEmpty() && !"мурчит".equals(облако.настроение())) continue;
            Sounds.мяу(рядом, облако.настроение());
        }
        СКАЗАННОЕ.clear();
        СКАЗАННОЕ.putAll(сейчас);
    }
}

