/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import java.util.List;
import java.util.Objects;
import net.donila.friend.client.mixin.GuiTexts;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Bubble;
import net.donila.friend.talk.Speaks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

@Environment(value=EnvType.CLIENT)
public final class BubbleHud {
    private static Где где = Где.НАД_ИНВЕНТАРЁМ;
    private static final double ДАЛЕКО = 24.0;
    private static final double МИМО = 40.0;
    private static final int НАД_НИЗОМ = 62;
    private static final int ШИРИНА = 220;
    private static final int БЕЛЫЙ = -1;
    private static final int ФОН = Integer.MIN_VALUE;
    private static double поднята;
    private static long поднятаВ;
    // Наклейка текста на экран считается каждый кадр, а сам текст меняется
    // редко — запоминаем последнюю разбивку по строкам.
    private static String последнийТекст = "";
    private static List<OrderedText> последниеСтроки = List.of();

    private BubbleHud() {
    }

    public static Где где() {
        return где;
    }

    public static void где(Где выбор) {
        где = выбор;
    }

    public static boolean надГоловой() {
        return где != Где.НАД_ИНВЕНТАРЁМ;
    }

    public static void draw(DrawContext холст) {
        MinecraftClient игра = MinecraftClient.getInstance();
        if (игра.player == null || игра.world == null || игра.options.hudHidden) {
            return;
        }
        Entity говорящий = BubbleHud.найти((PlayerEntity)игра.player);
        if (говорящий == null) {
            return;
        }
        TextRenderer шрифт = игра.textRenderer;
        String текст = ((Speaks)говорящий).bubble().текст();
        List<OrderedText> строки;
        if (текст.equals(последнийТекст) && !последниеСтроки.isEmpty()) {
            строки = последниеСтроки;
        } else {
            строки = шрифт.wrapLines((StringVisitable)Text.literal((String)текст), 220);
            последнийТекст = текст;
            последниеСтроки = строки;
        }
        if (строки.isEmpty()) {
            return;
        }
        int середина = холст.getScaledWindowWidth() / 2;
        int n = холст.getScaledWindowHeight() - 62;
        int n2 = холст.getScaledWindowHeight();
        Objects.requireNonNull(шрифт);
        int низ = n - (int)Math.round(BubbleHud.подъём(игра, n2, 9));
        for (int i = строки.size() - 1; i >= 0; --i) {
            OrderedText строка = (OrderedText)строки.get(i);
            int ширина = шрифт.getWidth(строка);
            int x = середина - ширина / 2;
            int n3 = строки.size() - 1 - i;
            Objects.requireNonNull(шрифт);
            int y = низ - n3 * (9 + 2);
            Objects.requireNonNull(шрифт);
            холст.fill(x - 3, y - 2, x + ширина + 3, y + 9, Integer.MIN_VALUE);
            холст.drawText(шрифт, строка, x, y, -1, true);
        }
    }

    private static double подъём(MinecraftClient игра, int высота, int строка) {
        int строкаДействия;
        int имя;
        double нужно = 0.0;
        int верх = высота - 62 - 2;
        int низПлашки = высота - 62 + строка;
        if (!(игра.inGameHud instanceof GuiTexts)) {
            // Клиентский миксин GuiTexts не подключён (порты без него) —
            // не читаем поля интерфейса напрямую, иначе краш (issue #20).
            return 0.0;
        }
        GuiTexts гуи = (GuiTexts)игра.inGameHud;
        if (гуи.mcfriend$таймерИмени() > 0 && !гуи.mcfriend$предметИмени().isEmpty() && низПлашки > (имя = высота - 59 + (игра.interactionManager != null && !игра.interactionManager.hasStatusBars() ? 14 : 0)) - 3 && верх < имя + строка + 2) {
            нужно = Math.max(нужно, (double)(низПлашки - (имя - 3)));
        }
        if (гуи.mcfriend$таймерСтроки() > 0 && (double)низПлашки - нужно > (double)((строкаДействия = высота - 68 - 4) - 4) && (double)верх - нужно < (double)(строкаДействия + строка + 2)) {
            нужно = низПлашки - (строкаДействия - 4);
        }
        long сейчас = Util.getMeasuringTimeMs();
        double шаг = Math.min(1.0, (double)(сейчас - поднятаВ) / 1000.0);
        поднятаВ = сейчас;
        if (Math.abs(нужно - (поднята += (нужно - поднята) * (1.0 - Math.exp(-шаг / 0.08)))) < 0.3) {
            поднята = нужно;
        }
        return поднята;
    }

    private static Entity найти(PlayerEntity игрок) {
        Entity лучший = null;
        double ближе = 576.0;
        for (Entity рядом : игрок.getWorld().getOtherEntities((Entity)игрок, игрок.getBoundingBox().expand(24.0))) {
            double даль;
            Bubble облако;
            String текст;
            if (!(рядом instanceof Speaks)) continue;
            // В мультиплеере над инвентарём должны быть реплики своего Бори,
            // а не ближайшего чужого (issue #73).
            if (рядом instanceof BoryaEntity && !((BoryaEntity)рядом).мой(игрок)) continue;
            Speaks говорит = (Speaks)рядом;
            if (!(рядом instanceof LivingEntity) || (текст = (облако = говорит.bubble()).текст()) == null || текст.isEmpty() || где == Где.НАД_ГОЛОВОЙ && BubbleHud.смотрит(игрок, рядом) || !((даль = игрок.squaredDistanceTo(рядом)) < ближе)) continue;
            ближе = даль;
            лучший = рядом;
        }
        return лучший;
    }

    private static boolean смотрит(PlayerEntity игрок, Entity кто) {
        Vec3d куда = игрок.getRotationVec(1.0f).normalize();
        Vec3d туда = кто.getEyePos().subtract(игрок.getEyePos());
        double длина = туда.length();
        if (длина < 1.0E-4) {
            return true;
        }
        double косинус = куда.dotProduct(туда.multiply(1.0 / длина));
        double угол = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, косинус))));
        if (угол > 40.0) {
            return false;
        }
        return игрок.canSee(кто);
    }

    @Environment(value=EnvType.CLIENT)
    public static enum Где {
        НАД_ГОЛОВОЙ,
        НАД_ИНВЕНТАРЁМ,
        И_ТАМ_И_ТАМ;

    }
}

