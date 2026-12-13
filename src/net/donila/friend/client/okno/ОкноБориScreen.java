/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.okno;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import net.donila.friend.McFriend;
import net.donila.friend.client.okno.КамераБори;
import net.donila.friend.client.okno.МирКопия;
import net.donila.friend.client.okno.ОкноБориКлиент;
import net.donila.friend.client.okno.СуществаВОкне;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.okno.КуклаБори;
import net.donila.friend.okno.ОкноБори;
import net.donila.friend.okno.ОкноБориСостояние;
import net.donila.friend.okno.ОкноБориФигура;
import net.donila.friend.task.ДеревянныеВещи;
import net.donila.friend.task.ДругойМир;
import net.donila.friend.task.ЖелезныеВещи;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.screen.ingame.ScreenHandlerProvider;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.Window;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.World;
import org.joml.Matrix4f;

@Environment(value=EnvType.CLIENT)
public final class ОкноБориScreen
extends Screen
implements ScreenHandlerProvider<ОкноБори> {
    static volatile ОкноБориСостояние состояние;
    private static КуклаБори кукла;
    private static int куклаЧья;
    private static final ArrayDeque<ОкноБориФигура> ждутКукле;
    static final int КУКЛЕ_ЗАПАС = 3;
    private static final int ШИР = 370;
    private static final int ВЫС = 244;
    private static final int КАРТ_Ш = 374;
    private static final int КАРТ_В = 253;
    private static final Identifier РАМКА;
    private static final Identifier ТАБЛИЧКА;
    private static final int ТАБЛ_Ш = 84;
    private static final int ТАБЛ_В = 26;
    private static final int ТАБЛ_X = 143;
    private static final int РАМКА_Ш = 374;
    private static final int РАМКА_В = 248;
    private static final int ПОЛОСА = 12;
    private static final int ПОЛОСА_НИЗ = 13;
    private static final int УГОЛОК = 26;
    private static final int ШАГ_РИСУНКА = 16;
    private static final int ЦX = 185;
    private static final int ЦY = 122;
    private static final int СЖАТО = 14;
    private static final double ФОН_МС = 150.0;
    private static final double УГОЛКИ_МС = 160.0;
    private static final double ПЕРЕЛЁТ = 1.4;
    private static final double ТАБЛ_С = 125.0;
    private static final double ТАБЛ_МС = 210.0;
    private static final double ВНУТРИ_С = 165.0;
    private static final double ВНУТРИ_МС = 150.0;
    private static final double УПРУГОСТЬ = 1.25;
    private static final double ПЕРИОД = 0.8;
    private static final double КОНЕЦ;
    private static final int ТЁМНЫЙ = -15527149;
    private static final long НАЧАТЬ = Long.MIN_VALUE;
    private long откр = Long.MIN_VALUE;
    private long закр = -1L;
    private double закрОт;
    private boolean звукТаблички;
    private SimpleFramebuffer резкий;
    private static final Identifier СЕРДЦЕ;
    private static final Identifier ЕДА;
    private static final Identifier МОЛНИЯ;
    private static final int БРОНЯ_X = 17;
    private static final int БРОНЯ_Y = 30;
    private static final int БРОНЯ_Я = 32;
    private static final int БРОНЯ_ШАГ = 38;
    private static final int БОРЯ_X1 = 53;
    private static final int БОРЯ_Y1 = 30;
    private static final int БОРЯ_X2 = 197;
    private static final int БОРЯ_Y2 = 176;
    private static final int ИНСТР_X = 17;
    private static final int ИНСТР_Y = 184;
    private static final int ИНСТР_Я = 22;
    private static final int ЩИТ_X = 175;
    private static final int П_X1 = 203;
    private static final int П_X2 = 353;
    private static final int ГДЕ_Y1 = 30;
    private static final int ГДЕ_Y2 = 58;
    private static final int ДЕЛО_Y1 = 62;
    private static final int ДЕЛО_Y2 = 104;
    private static final int ПОЛОСЫ_Y1 = 108;
    private static final int ПОЛОСЫ_Y2 = 170;
    private static final int НУЖНО_Y1 = 174;
    private static final int НУЖНО_Y2 = 206;
    private static final int ЧАСТЕЙ = 10;
    private static final int ЧАСТЬ = 12;
    private static final int ПОДПИСЬ = -4934476;
    private static final int БЕЛЫЙ = -1;
    private static final int РУКА = -1522361;
    private static final Identifier[] СИЛУЭТ;
    private final ОкноБори menu;
    private float k = 1.0f;
    private float x0;
    private float y0;
    private boolean тянем;

    static void фигура(ОкноБориФигура ф) {
        MinecraftClient игра = MinecraftClient.getInstance();
        if (игра.world == null || !(игра.currentScreen instanceof ОкноБориScreen)) {
            return;
        }
        if (кукла == null || кукла.getWorld() != игра.world || куклаЧья != ф.боря()) {
            кукла = new КуклаБори((World)игра.world);
            куклаЧья = ф.боря();
        }
        ждутКукле.add(ф);
        while (ждутКукле.size() > 3) {
            ждутКукле.poll();
        }
    }

    static void забытьКуклу() {
        ждутКукле.clear();
    }

    public ОкноБориScreen(ОкноБори menu, PlayerInventory твой, Text title) {
        super(title);
        this.menu = menu;
        МирКопия.ОН.очистить();
        СуществаВОкне.очистить();
        МирКопия.применитьОтложенный();
    }

    @Override
    public ОкноБори getScreenHandler() {
        return this.menu;
    }

    public boolean shouldPause() {
        return false;
    }

    private void раскладка() {
        Window окно = this.client.getWindow();
        int p = (int)Math.max(1.0, Math.floor(Math.min(0.6 * (double)окно.getFramebufferWidth() / 370.0, 0.75 * (double)окно.getFramebufferHeight() / 244.0)));
        double gs = окно.getScaleFactor();
        this.k = (float)((double)p / gs);
        this.x0 = (float)(Math.floor((double)(окно.getFramebufferWidth() - 370 * p) / 2.0) / gs);
        this.y0 = (float)(Math.floor((double)(окно.getFramebufferHeight() - 244 * p) / 2.0 + (double)(3 * p)) / gs);
    }

    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        double t = this.миг();
        if (this.закр >= 0L && t <= 0.0) {
            return;
        }
        this.фон(context, mouseX, mouseY, delta, ОкноБориScreen.плавно(ОкноБориScreen.зажать(t / 150.0, 0.0, 1.0)));
        this.раскладка();
        ОкноБориСостояние с = состояние;
        boolean раскрыта = t >= 160.0;
        MatrixStack pose = context.getMatrices();
        pose.push();
        pose.translate(this.x0, this.y0, 0.0f);
        pose.scale(this.k, this.k, 1.0f);
        RenderSystem.enableBlend();
        if (раскрыта) {
            context.drawTexture(РАМКА, -2, -7, 0.0f, 0.0f, 374, 253, 374, 253);
            this.ящик(context, 53, 30, 197, 176);
            this.броня(context);
            this.инструменты(context, с);
            this.справа(context, с);
        } else {
            this.рамка(context, t);
        }
        pose.pop();
        if (раскрыта) {
            this.боря(context, с, mouseX, mouseY);
            double а = 1.0 - ОкноБориScreen.плавно(ОкноБориScreen.зажать((t - 165.0) / 150.0, 0.0, 1.0));
            if (а > 0.002) {
                pose.push();
                pose.translate(this.x0, this.y0, 400.0f);
                pose.scale(this.k, this.k, 1.0f);
                context.fill(10, 10, 360, 233, (int)Math.round(а * 255.0) << 24 | 0x131313);
                pose.pop();
            }
        }
        this.табличка(context, t);
        if (t >= КОНЕЦ && this.закр < 0L) {
            this.подсказка(context, mouseX, mouseY);
        }
    }

    private double миг() {
        long сейчас = Util.getMeasuringTimeMs();
        if (this.откр == Long.MIN_VALUE) {
            this.откр = сейчас;
            ОкноБориScreen.звук(SoundEvents.BLOCK_VAULT_OPEN_SHUTTER, 0.25, 1.0);
        }
        double t = Math.min((double)(сейчас - this.откр), КОНЕЦ);
        if (this.закр >= 0L) {
            return Math.max(0.0, this.закрОт - (double)(сейчас - this.закр));
        }
        if (!this.звукТаблички && t >= 125.0) {
            this.звукТаблички = true;
            ОкноБориScreen.звук(SoundEvents.ENTITY_ITEM_PICKUP, 0.15, 0.8);
        }
        return t;
    }

    private static void звук(SoundEvent з, double громкость, double высота) {
        MinecraftClient.getInstance().getSoundManager().play((SoundInstance)PositionedSoundInstance.master((SoundEvent)з, (float)((float)высота), (float)((float)громкость)));
    }

    static double зажать(double x, double a, double b) {
        return Math.max(a, Math.min(b, x));
    }

    private static double плавно(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    private static double сПерелётом(double t, double c1) {
        double c3 = c1 + 1.0;
        return 1.0 + c3 * Math.pow(t - 1.0, 3.0) + c1 * Math.pow(t - 1.0, 2.0);
    }

    private static double упруго(double t, double a, double п) {
        if (t <= 0.0) {
            return 0.0;
        }
        if (t >= 1.0) {
            return 1.0;
        }
        a = Math.max(1.0, a);
        double s = п / (Math.PI * 2) * Math.asin(1.0 / a);
        return a * Math.pow(2.0, -10.0 * t) * Math.sin((t - s) * 2.0 * Math.PI / п) + 1.0;
    }

    private static double ход(double t, double t0, double t1) {
        double p = ОкноБориScreen.зажать((t - t0) / Math.max(1.0, t1 - t0), 0.0, 1.0);
        return p >= 1.0 ? 1.0 : ОкноБориScreen.сПерелётом(p, 1.4);
    }

    private static int[] размер(double t) {
        double ex = ОкноБориScreen.ход(t, 0.0, 96.0);
        double ey = ОкноБориScreen.ход(t, 64.0, 160.0);
        return new int[]{(int)Math.round(14.0 + 173.0 * ex), (int)Math.round(14.0 + 110.0 * ey)};
    }

    private void рамка(DrawContext g, double t) {
        int[] пол = ОкноБориScreen.размер(t);
        int x = 185 - пол[0];
        int y = 122 - пол[1];
        int w = 2 * пол[0];
        int h = 2 * пол[1];
        if (w > 24 && h > 25) {
            g.fill(x + 12, y + 12, x + w - 12, y + h - 13, -15527149);
        }
        this.вдоль(g, x, y, w, 5, 12);
        this.вдоль(g, x, y + h - 13, w, 240, 13);
        this.поперёк(g, x, y, h, 0, 12);
        this.поперёк(g, x + w - 12, y, h, 362, 12);
        g.drawTexture(РАМКА, x, y, 0.0f, 5.0f, 26, 26, 374, 253);
        g.drawTexture(РАМКА, x + w - 26, y, 348.0f, 5.0f, 26, 26, 374, 253);
        g.drawTexture(РАМКА, x, y + h - 26, 0.0f, 227.0f, 26, 26, 374, 253);
        g.drawTexture(РАМКА, x + w - 26, y + h - 26, 348.0f, 227.0f, 26, 26, 374, 253);
    }

    private void вдоль(DrawContext g, int x, int y, int w, int v, int tt) {
        int n;
        for (int d = x; d < x + w; d += n) {
            int s;
            for (s = d + 2; s < 26; s += 16) {
            }
            while (s >= 348) {
                s -= 16;
            }
            n = Math.min(x + w - d, 348 - s);
            g.drawTexture(РАМКА, d, y, (float)s, (float)v, n, tt, 374, 253);
        }
    }

    private void поперёк(DrawContext g, int x, int y, int h, int u, int tt) {
        int n;
        for (int d = y; d < y + h; d += n) {
            int s;
            for (s = d + 7; s < 31; s += 16) {
            }
            while (s >= 227) {
                s -= 16;
            }
            n = Math.min(y + h - d, 227 - s);
            g.drawTexture(РАМКА, x, d, (float)u, (float)s, tt, n, 374, 253);
        }
    }

    private void табличка(DrawContext g, double t) {
        double м;
        double pt = (t - 125.0) / 210.0;
        if (pt <= 0.0) {
            return;
        }
        double d = м = pt >= 1.0 ? 1.0 : ОкноБориScreen.упруго(pt, 1.25, 0.8);
        if (Math.abs(м - 1.0) < 0.005) {
            м = 1.0;
        }
        if (м <= 0.001) {
            return;
        }
        int верх = t >= 160.0 ? -2 : 122 - ОкноБориScreen.размер(t)[1];
        int тy = верх - 5;
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate(this.x0, this.y0, 500.0f);
        pose.scale(this.k, this.k, 1.0f);
        RenderSystem.enableBlend();
        if (м == 1.0) {
            g.drawTexture(ТАБЛИЧКА, 143, тy, 0.0f, 0.0f, 84, 26, 84, 26);
        } else {
            pose.translate(185.0, (double)тy + 13.0, 0.0);
            pose.scale((float)м, (float)м, 1.0f);
            g.drawTexture(ТАБЛИЧКА, -42, -13, 0.0f, 0.0f, 84, 26, 84, 26);
        }
        pose.pop();
    }

    private void фон(DrawContext g, int mouseX, int mouseY, float доля, double аф) {
        boolean таять;
        Framebuffer мир = this.client.getFramebuffer();
        boolean bl = таять = аф < 1.0;
        if (таять) {
            if (this.резкий == null || this.резкий.textureWidth != мир.textureWidth || this.резкий.textureHeight != мир.textureHeight) {
                if (this.резкий != null) {
                    this.резкий.delete();
                }
                this.резкий = new SimpleFramebuffer(мир.textureWidth, мир.textureHeight, false, MinecraftClient.IS_SYSTEM_MAC);
            }
            GlStateManager._glBindFramebuffer((int)36008, (int)мир.fbo);
            GlStateManager._glBindFramebuffer((int)36009, (int)this.резкий.fbo);
            GlStateManager._glBlitFrameBuffer((int)0, (int)0, (int)мир.textureWidth, (int)мир.textureHeight, (int)0, (int)0, (int)мир.textureWidth, (int)мир.textureHeight, (int)16384, (int)9728);
            this.резкий.beginWrite(false);
            RenderSystem.colorMask((boolean)false, (boolean)false, (boolean)false, (boolean)true);
            RenderSystem.clearColor((float)0.0f, (float)0.0f, (float)0.0f, (float)1.0f);
            RenderSystem.clear((int)16384, (boolean)MinecraftClient.IS_SYSTEM_MAC);
            RenderSystem.colorMask((boolean)true, (boolean)true, (boolean)true, (boolean)true);
            мир.beginWrite(false);
        } else if (this.резкий != null) {
            this.резкий.delete();
            this.резкий = null;
        }
        this.renderBackground(g, mouseX, mouseY, доля);
        g.draw();
        if (таять) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionTexColorProgram);
            RenderSystem.setShaderTexture((int)0, (int)this.резкий.getColorAttachment());
            Matrix4f м = g.getMatrices().peek().getPositionMatrix();
            float a = (float)(1.0 - аф);
            BufferBuilder bb = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
            bb.vertex(м, 0.0f, 0.0f, 0.0f).texture(0.0f, 1.0f).color(1.0f, 1.0f, 1.0f, a);
            bb.vertex(м, 0.0f, (float)this.height, 0.0f).texture(0.0f, 0.0f).color(1.0f, 1.0f, 1.0f, a);
            bb.vertex(м, (float)this.width, (float)this.height, 0.0f).texture(1.0f, 0.0f).color(1.0f, 1.0f, 1.0f, a);
            bb.vertex(м, (float)this.width, 0.0f, 0.0f).texture(1.0f, 1.0f).color(1.0f, 1.0f, 1.0f, a);
            BufferRenderer.drawWithGlobalProgram((BuiltBuffer)bb.end());
        }
    }

    public void tick() {
        super.tick();
        СуществаВОкне.тик();
        ОкноБориФигура ф = ждутКукле.poll();
        if (ф != null && кукла != null && кукла.getWorld() == this.client.world) {
            кукла.принять(ф);
        }
        if (this.закр >= 0L && this.миг() <= 0.0 && this.client.player != null) {
            this.client.player.closeHandledScreen();
        }
    }

    private void даль(DrawContext g, ОкноБориСостояние с, int x, int y) {
        if (this.client.player == null) {
            return;
        }
        double dx = (double)с.x() + 0.5 - this.client.player.getX();
        double dy = (double)с.y() - this.client.player.getY();
        double dz = (double)с.z() + 0.5 - this.client.player.getZ();
        String слова = ОкноБориScreen.далью(Math.sqrt(dx * dx + dy * dy + dz * dz));
        int влезет = 348 - x;
        int ширина = this.textRenderer.getWidth(слова);
        if (ширина <= влезет) {
            g.drawText(this.textRenderer, слова, x, y, -1, true);
            return;
        }
        float мельче = (float)влезет / (float)ширина;
        g.getMatrices().push();
        MatrixStack matrixStack = g.getMatrices();
        float f = x;
        float f2 = y;
        Objects.requireNonNull(this.textRenderer);
        matrixStack.translate(f, f2 + (1.0f - мельче) * 9.0f / 2.0f, 0.0f);
        g.getMatrices().scale(мельче, мельче, 1.0f);
        g.drawText(this.textRenderer, слова, 0, 0, -1, true);
        g.getMatrices().pop();
    }

    private boolean вКрае() {
        return this.client.world != null && ДругойМир.Мир.какой((World)this.client.world) == ДругойМир.Мир.КРАЙ;
    }

    private boolean вДругомМире() {
        return this.client.world != null && !ДругойМир.верхний((World)this.client.world);
    }

    private void шум(DrawContext g, int x1, int y1, int x2, int y2) {
        g.fill(x1, y1, x2, y2, -15198184);
        int шаг = Math.max(2, Math.round(this.k));
        Random жребий = new Random(Util.getMeasuringTimeMs() / 50L);
        for (int y = y1; y < y2; y += шаг) {
            for (int x = x1; x < x2; x += шаг) {
                int v = 40 + жребий.nextInt(200);
                g.fill(x, y, Math.min(x + шаг, x2), Math.min(y + шаг, y2), 0xFF000000 | v << 16 | v << 8 | v);
            }
        }
    }

    static String далью(double блоков) {
        long n = Math.round(блоков);
        if (блоков < 1.0) {
            return net.donila.friend.talk.Язык.т("рядом с тобой");
        }
        if (net.donila.friend.talk.Язык.английский()) {
            return "in " + n + (n == 1L ? " block" : " blocks") + " from you";
        }
        boolean одном = n % 10L == 1L && n % 100L != 11L;
        return "в " + n + (одном ? " блоке" : " блоках") + " от тебя";
    }

    private void ящик(DrawContext g, int x1, int y1, int x2, int y2) {
        g.fill(x1, y1, x2, y2, -10855846);
        g.fill(x1, y1, x2 - 1, y2 - 1, -16053493);
        g.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, -1072557550);
    }

    private void ячейка(DrawContext g, int x, int y, int я) {
        g.fill(x, y, x + я, y + я, -9539986);
        g.fill(x, y, x + я - 1, y + я - 1, -15066598);
        g.fill(x + 1, y + 1, x + я - 1, y + я - 1, -13750738);
    }

    private void вещь(DrawContext g, ItemStack что, int x, int y, float мас) {
        if (что.isEmpty()) {
            return;
        }
        MatrixStack pose = g.getMatrices();
        pose.push();
        pose.translate((float)x, (float)y, 0.0f);
        pose.scale(мас, мас, 1.0f);
        g.drawItem(что, 0, 0);
        g.drawItemInSlot(this.textRenderer, что, 0, 0);
        pose.pop();
    }

    private void броня(DrawContext g) {
        for (int i = 0; i < 4; ++i) {
            int x = 17;
            int y = 30 + i * 38;
            ItemStack что = this.menu.getSlot(8 + i).getStack();
            this.ячейка(g, x, y, 32);
            if (что.isEmpty()) {
                RenderSystem.enableBlend();
                g.drawSprite(x + 4, y + 4, 0, 24, 24, (Sprite)this.client.getSpriteAtlas(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE).apply(СИЛУЭТ[i]));
                continue;
            }
            this.вещь(g, что, x + 4, y + 4, 1.5f);
        }
    }

    private static int инструментX(int i) {
        return i < 7 ? 17 + i * 22 : 175;
    }

    private void инструменты(DrawContext g, ОкноБориСостояние с) {
        for (int i = 0; i < МешокБори.В_ОКНЕ.length; ++i) {
            ItemStack вРуке;
            int x = ОкноБориScreen.инструментX(i);
            int y = 184;
            ItemStack что = this.menu.getSlot(i).getStack();
            this.ячейка(g, x, y, 22);
            if (!что.isEmpty()) {
                this.вещь(g, что, x + 3, y + 3, 1.0f);
                continue;
            }
            ItemStack itemStack = вРуке = с == null ? ItemStack.EMPTY : ОкноБориScreen.вРукеДля(с, МешокБори.В_ОКНЕ[i]);
            if (!вРуке.isEmpty()) {
                g.drawBorder(x + 1, y + 1, 20, 20, -1522361);
                this.вещь(g, вРуке, x + 3, y + 3, 1.0f);
                continue;
            }
            RenderSystem.enableBlend();
            g.drawSprite(x + 3, y + 3, 0, 16, 16, (Sprite)this.client.getSpriteAtlas(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE).apply(МешокБори.контур(МешокБори.В_ОКНЕ[i])));
        }
    }

    private static ItemStack вРукеДля(ОкноБориСостояние с, int ячейка) {
        for (ItemStack что : new ItemStack[]{с.вРуке(), с.вЛевой()}) {
            int своя = МешокБори.своя(что);
            if (своя != ячейка || своя == 35) continue;
            return что;
        }
        return ItemStack.EMPTY;
    }

    private void справа(DrawContext g, ОкноБориСостояние с) {
        int x = 208;
        this.ящик(g, 203, 30, 353, 58);
        String где = net.donila.friend.talk.Язык.т("Где он:");
        String что = net.donila.friend.talk.Язык.т("Что делает:");
        String нужно = net.donila.friend.talk.Язык.т("Ему нужно:");
        g.drawText(this.textRenderer, где, x, 35, -4934476, true);
        this.ящик(g, 203, 62, 353, 104);
        g.drawText(this.textRenderer, что, x, 67, -4934476, true);
        this.ящик(g, 203, 108, 353, 170);
        this.ящик(g, 203, 174, 353, 206);
        g.drawText(this.textRenderer, нужно, x, 179, -4934476, true);
        if (с == null) {
            return;
        }
        if (this.вКрае()) {
            g.drawText(this.textRenderer, "X: ?   Y: ?   Z: ?", x, 47, -1, true);
        } else {
            g.drawText(this.textRenderer, "X: " + с.x() + "   Y: " + с.y() + "   Z: " + с.z(), x, 47, -1, true);
        }
        if (!this.вДругомМире()) {
            this.даль(g, с, x + this.textRenderer.getWidth(где + " "), 35);
        }
        int ty = 80;
        int тx = x + 20;
        this.значокДела(g, с, x, ty);
        List строки = this.textRenderer.wrapLines((StringVisitable)Text.literal((String)net.donila.friend.talk.Язык.т(с.дело())), 348 - тx);
        if (строки.size() == 1) {
            g.drawText(this.textRenderer, (OrderedText)строки.get(0), тx, ty + 4, -1, true);
        } else {
            for (int i = 0; i < Math.min(2, строки.size()); ++i) {
                g.drawText(this.textRenderer, (OrderedText)строки.get(i), тx, ty + i * 10, -1, true);
            }
        }
        // Здоровье — по одному квадратику на 2 HP: с «Долгожителем» (+4 сердца)
        // шкала становится длиннее, а не остаётся теми же 10 квадратиками.
        int сердца = Math.max(10, Math.round(с.здоровьеИз() / 2.0f));
        this.полоса(g, СЕРДЦЕ, 112, ОкноБориScreen.доля(с.здоровье(), с.здоровьеИз()), -2086872, -38310, -7466992, сердца);
        this.полоса(g, ЕДА, 131, ОкноБориScreen.доля(с.сытость(), с.сытостьИз()), -1010146, -15254, -6663672, 10);
        this.полоса(g, МОЛНИЯ, 150, ОкноБориScreen.доля(с.силы(), с.силыИз()), -13719312, -7415553, -15442278, 10);
        if (с.блоки() >= 0.0f) {
            int ny = 188;
            this.вещь(g, new ItemStack((ItemConvertible)Items.DIRT), x, ny, 1.0f);
            g.drawText(this.textRenderer, net.donila.friend.talk.Язык.т("Блоки"), x + 20, ny + 4, -1, true);
            int полных = с.блоки() <= 0.0f ? 0 : Math.max(1, Math.round(с.блоки() * 10.0f));
            int px = x + 22 + this.textRenderer.getWidth(net.donila.friend.talk.Язык.т("Блоки")) + 6;
            int py = ny + 3;
            int часть = Math.max(4, Math.min(12, (348 - px) / 10));
            for (int i = 0; i < 10; ++i) {
                int x1 = px + i * часть;
                int x2 = x1 + часть - 1;
                g.fill(x1, py, x2, py + 10, -16119286);
                if (i < полных) {
                    g.fill(x1 + 1, py + 1, x2 - 1, py + 9, -7644629);
                    g.fill(x1 + 1, py + 1, x2 - 1, py + 3, -4617643);
                    g.fill(x1 + 1, py + 7, x2 - 1, py + 9, -10864616);
                    continue;
                }
                g.fill(x1 + 1, py + 1, x2 - 1, py + 9, -14277082);
            }
        }
        if (с.вещи() != 0) {
            boolean мелко = с.блоки() >= 0.0f;
            float мас = мелко ? 0.75f : 1.0f;
            int шаг = мелко ? 13 : 18;
            int vx = мелко ? x + this.textRenderer.getWidth(нужно) + 6 : x;
            int vy = мелко ? 176 : 188;
            for (ДеревянныеВещи.Вещь вещь : ДеревянныеВещи.Вещь.values()) {
                for (ДеревянныеВещи.Ступень ст : ДеревянныеВещи.Ступень.values()) {
                    ДеревянныеВещи.Заказ з = new ДеревянныеВещи.Заказ(вещь, ст);
                    if ((с.вещи() & з.бит()) == 0 || vx + шаг > 351) continue;
                    this.вещь(g, new ItemStack((ItemConvertible)з.предмет()), vx, vy, мас);
                    vx += шаг;
                }
            }
            for (Enum enum_ : ЖелезныеВещи.Доспех.values()) {
                if ((с.вещи() & ((ЖелезныеВещи.Доспех)enum_).бит()) == 0 || vx + шаг > 351) continue;
                this.вещь(g, new ItemStack((ItemConvertible)((ЖелезныеВещи.Доспех)enum_).предмет()), vx, vy, мас);
                vx += шаг;
            }
        }
    }

    private void значокДела(DrawContext g, ОкноБориСостояние с, int x, int y) {
        if (с.значокОсобый() == 1 || с.значокОсобый() == 2) {
            RenderSystem.enableBlend();
            g.drawGuiTexture(с.значокОсобый() == 1 ? СЕРДЦЕ : МОЛНИЯ, x - 1, y - 1, 18, 18);
        } else {
            this.вещь(g, с.значок(), x, y, 1.0f);
        }
    }

    private static float доля(float сколько, float из) {
        return из <= 0.0f ? 0.0f : Math.max(0.0f, Math.min(1.0f, сколько / из));
    }

    private void полоса(DrawContext g, Identifier значок, int y, float доля, int цвет, int свет, int тень, int сегментов) {
        int x = 208;
        RenderSystem.enableBlend();
        g.drawGuiTexture(значок, x, y, 18, 18);
        int n = Math.max(1, сегментов);
        int полных = доля <= 0.0f ? 0 : Math.max(1, Math.round(доля * (float)n));
        int px = x + 24;
        int py = y + 4;
        int часть = Math.max(4, Math.min(12, (348 - px) / n));
        for (int i = 0; i < n; ++i) {
            int x1 = px + i * часть;
            int x2 = x1 + часть - 1;
            g.fill(x1, py, x2, py + 10, -16119286);
            if (i < полных) {
                g.fill(x1 + 1, py + 1, x2 - 1, py + 9, цвет);
                g.fill(x1 + 1, py + 1, x2 - 1, py + 3, свет);
                g.fill(x1 + 1, py + 7, x2 - 1, py + 9, тень);
                continue;
            }
            g.fill(x1 + 1, py + 1, x2 - 1, py + 9, -14277082);
        }
    }

    private void боря(DrawContext g, ОкноБориСостояние с, int mouseX, int mouseY) {
        КуклаБори копия = кукла;
        int чей = с != null ? с.боря() : (копия != null ? куклаЧья : -1);
        Entity найден = чей < 0 || this.client.world == null ? null : this.client.world.getEntityById(чей);
        КуклаБори кого = найден instanceof КуклаБори ? (КуклаБори)найден : копия;
        if (this.вКрае()) {
            this.шум(g, Math.round(this.x0 + 54.0f * this.k), Math.round(this.y0 + 31.0f * this.k), Math.round(this.x0 + 196.0f * this.k), Math.round(this.y0 + 175.0f * this.k));
            return;
        }
        if (кого == null) {
            return;
        }
        if (КамераБори.можно()) {
            double gs = this.client.getWindow().getScaleFactor();
            КамераБори.рисовать(g, (LivingEntity)кого, (int)Math.round((double)(this.x0 + 54.0f * this.k) * gs), (int)Math.round((double)(this.y0 + 31.0f * this.k) * gs), (int)Math.round((double)(this.x0 + 196.0f * this.k) * gs), (int)Math.round((double)(this.y0 + 175.0f * this.k) * gs), this.client.getRenderTickCounter().getTickDelta(false));
            return;
        }
        int x1 = Math.round(this.x0 + 55.0f * this.k);
        int y1 = Math.round(this.y0 + 32.0f * this.k);
        int x2 = Math.round(this.x0 + 195.0f * this.k);
        int y2 = Math.round(this.y0 + 174.0f * this.k);
        int мас = Math.round((float)(y2 - y1) * 0.42f);
        InventoryScreen.drawEntity((DrawContext)g, (int)x1, (int)y1, (int)x2, (int)y2, (int)мас, (float)0.0625f, (float)mouseX, (float)mouseY, (LivingEntity)кого);
    }

    private void подсказка(DrawContext g, int mouseX, int mouseY) {
        int x;
        int i;
        float mx = ((float)mouseX - this.x0) / this.k;
        float my = ((float)mouseY - this.y0) / this.k;
        ItemStack над = ItemStack.EMPTY;
        for (i = 0; i < 4; ++i) {
            x = 17;
            int y = 30 + i * 38;
            if (!(mx >= (float)x) || !(mx < (float)(x + 32)) || !(my >= (float)y) || !(my < (float)(y + 32))) continue;
            над = this.menu.getSlot(8 + i).getStack();
        }
        for (i = 0; i < МешокБори.В_ОКНЕ.length; ++i) {
            x = ОкноБориScreen.инструментX(i);
            if (!(mx >= (float)x) || !(mx < (float)(x + 22)) || !(my >= 184.0f) || !(my < 206.0f)) continue;
            над = this.menu.getSlot(i).getStack();
            ОкноБориСостояние с = состояние;
            if (!над.isEmpty() || с == null) continue;
            над = ОкноБориScreen.вРукеДля(с, МешокБори.В_ОКНЕ[i]);
        }
        if (!над.isEmpty()) {
            g.drawItemTooltip(this.textRenderer, над, mouseX, mouseY);
        }
    }

    private boolean вКамере(double mouseX, double mouseY) {
        double mx = (mouseX - (double)this.x0) / (double)this.k;
        double my = (mouseY - (double)this.y0) / (double)this.k;
        return mx >= 54.0 && mx < 196.0 && my >= 31.0 && my < 175.0;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.закр >= 0L) {
            return true;
        }
        if (button == 0 && КамераБори.можно() && this.вКамере(mouseX, mouseY)) {
            this.тянем = true;
            КамераБори.взять();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (this.тянем) {
            КамераБори.тянуть(deltaX / (double)(144.0f * this.k), deltaY / (double)(146.0f * this.k));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.тянем) {
            this.тянем = false;
            КамераБори.отпустить();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.закр >= 0L) {
            return true;
        }
        if (ОкноБориКлиент.клавиша != null && ОкноБориКлиент.клавиша.matchesKey(keyCode, scanCode)) {
            if (!ОкноБориКлиент.зажатаБыла) {
                this.close();
            }
            return true;
        }
        if (this.client.options.inventoryKey.matchesKey(keyCode, scanCode)) {
            this.close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public void close() {
        if (this.закр >= 0L) {
            return;
        }
        if (this.откр == Long.MIN_VALUE) {
            this.client.player.closeHandledScreen();
            return;
        }
        this.закр = Util.getMeasuringTimeMs();
        this.закрОт = Math.min((double)(this.закр - this.откр), КОНЕЦ);
        this.тянем = false;
        КамераБори.отпустить();
        ОкноБориScreen.звук(SoundEvents.BLOCK_VAULT_CLOSE_SHUTTER, 0.25, 1.0);
    }

    public void removed() {
        if (this.client.player != null) {
            this.menu.onClosed((PlayerEntity)this.client.player);
        }
        кукла = null;
        состояние = null;
        МирКопия.ОН.очистить();
        СуществаВОкне.очистить();
        КамераБори.закрыть();
        if (this.резкий != null) {
            this.резкий.delete();
            this.резкий = null;
        }
    }

    static {
        ждутКукле = new ArrayDeque();
        РАМКА = McFriend.id("textures/gui/okno/borya_window_frame.png");
        ТАБЛИЧКА = McFriend.id("textures/gui/okno/borya_window_plaque.png");
        КОНЕЦ = Math.max(335.0, 315.0);
        СЕРДЦЕ = Identifier.ofVanilla((String)"hud/heart/full");
        ЕДА = Identifier.ofVanilla((String)"hud/food_full");
        МОЛНИЯ = McFriend.id("okno/energy");
        СИЛУЭТ = new Identifier[]{PlayerScreenHandler.EMPTY_HELMET_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_CHESTPLATE_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_LEGGINGS_SLOT_TEXTURE, PlayerScreenHandler.EMPTY_BOOTS_SLOT_TEXTURE};
    }
}

