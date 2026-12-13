package net.donila.friend.neoforge;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Client-only half of the compatibility bridge. Loaded only when Dist.CLIENT. */
public final class ClientBridge {
    private ClientBridge() {}

    // Реализация WorldRenderContext: в настоящей Fabric API это интерфейс,
    // класс-стаб ронял рендереры IncompatibleClassChangeError (issue #57).
    private record КонтекстРендера(PoseStack matrixStack, MultiBufferSource consumers, ClientLevel world, Camera camera, float tickDelta)
            implements net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext {
        @Override public Matrix4f projectionMatrix() { return RenderSystem.getProjectionMatrix(); }
        @Override public Matrix4f positionMatrix() { return matrixStack.last().pose(); }
    }

    public static final List<net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.StartTick> CLIENT_TICK_PRE = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick> CLIENT_TICK_POST = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback> HUD_RENDER = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AfterEntities> WORLD_RENDER = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect> CLIENT_DISCONNECT = new ArrayList<>();
    public static final List<KeyMapping> KEY_MAPPINGS = new ArrayList<>();
    public static final List<RendererRegistration> RENDERERS = new ArrayList<>();
    public static final List<Consumer<RegisterMenuScreensEvent>> SCREENS = new ArrayList<>();

    /**
     * Клиентские команды мода собираются в отдельный диспетчер (Fabric-типы),
     * а в диспетчер NeoForge попадают тонкие переадресаторы. Так общий код
     * /ии, /отметка и /показать_навыки работает без переписывания.
     */
    private static final CommandDispatcher<FabricClientCommandSource> CLIENT_COMMANDS = new CommandDispatcher<>();
    private static boolean командыПодключены;

    public interface RendererRegistration {
        void register(EntityRenderersEvent.RegisterRenderers event);
    }

    /**
     * Экраны контейнеров. На Fabric они идут через публичный
     * {@code HandledScreens.register}, а в Mojang-маппингах этот метод
     * приватный, поэтому NeoForge-порт переводит вызов сюда (ref-redirects.tsv)
     * и регистрирует экраны событием {@link RegisterMenuScreensEvent}.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void registerScreen(MenuType type, MenuScreens.ScreenConstructor factory) {
        SCREENS.add(event -> event.register(type, factory));
    }

    public static void init() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(ClientTickEvent.Pre.class, e -> {
            for (var c : CLIENT_TICK_PRE) {
                try { c.onStartTick(Minecraft.getInstance()); }
                catch (Throwable t) { McFriendNeoForge.LOGGER.error("mcfriend client tick failed", t); }
            }
        });
        bus.addListener(ClientTickEvent.Post.class, e -> {
            for (var c : CLIENT_TICK_POST) {
                try { c.onEndTick(Minecraft.getInstance()); }
                catch (Throwable t) { McFriendNeoForge.LOGGER.error("mcfriend client tick failed", t); }
            }
        });
        bus.addListener(RenderGuiEvent.Post.class, e -> {
            for (var c : HUD_RENDER) {
                try { c.onHudRender(e.getGuiGraphics(), e.getPartialTick()); }
                catch (Throwable t) { McFriendNeoForge.LOGGER.error("mcfriend hud render failed", t); }
            }
        });
        bus.addListener(RenderLevelStageEvent.class, e -> {
            if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
            var ctx = new КонтекстРендера(e.getPoseStack(),
                    Minecraft.getInstance().renderBuffers().bufferSource(), Minecraft.getInstance().level,
                    e.getCamera(), 0.0f);
            for (var c : WORLD_RENDER) {
                try { c.afterEntities(ctx); }
                catch (Throwable t) { McFriendNeoForge.LOGGER.error("mcfriend world render failed", t); }
            }
        });
        bus.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            for (var c : CLIENT_DISCONNECT) {
                try { c.onPlayDisconnect(connection, Minecraft.getInstance()); }
                catch (Throwable t) { McFriendNeoForge.LOGGER.error("mcfriend client disconnect failed", t); }
            }
        });

        // Fabric-событие регистрации клиентских команд никто не вызывал, поэтому
        // /ии и /отметка на NeoForge были неизвестны (issue #32).
        bus.addListener(RegisterClientCommandsEvent.class, e -> {
            if (!командыПодключены) {
                командыПодключены = true;
                for (var listener : ClientCommandRegistrationCallback.EVENT.invokers()) {
                    try { listener.register(CLIENT_COMMANDS, e.getBuildContext()); }
                    catch (Throwable t) { McFriendNeoForge.LOGGER.error("mcfriend client command registration failed", t); }
                }
            }
            подключитьПереадресаторы(e.getDispatcher());
        });

        var modBus = ModLoadingContext.get().getActiveContainer().getEventBus();
        modBus.addListener(RegisterKeyMappingsEvent.class, e -> KEY_MAPPINGS.forEach(e::register));
        modBus.addListener(RegisterMenuScreensEvent.class, e -> {
            for (var s : SCREENS) {
                try { s.accept(e); }
                catch (Throwable t) { McFriendNeoForge.LOGGER.error("mcfriend screen registration failed", t); }
            }
        });
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, e -> {
            for (var r : RENDERERS) {
                try { r.register(e); }
                catch (Throwable t) { McFriendNeoForge.LOGGER.error("mcfriend renderer registration failed", t); }
            }
        });
    }

    public static <T extends Entity> void addRenderer(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
        RENDERERS.add(e -> e.registerEntityRenderer(type, provider));
    }

    /** Переносит корневые узлы собранных клиентских команд в диспетчер NeoForge. */
    private static void подключитьПереадресаторы(CommandDispatcher<CommandSourceStack> диспетчер) {
        for (var узел : CLIENT_COMMANDS.getRoot().getChildren()) {
            String имя = узел.getName();
            if (диспетчер.getRoot().getChild(имя) != null) continue;
            диспетчер.register(Commands.literal(имя)
                .executes(с -> выполнить(с, имя, ""))
                .then(Commands.argument("аргументы", StringArgumentType.greedyString())
                    .executes(с -> выполнить(с, имя, StringArgumentType.getString(с, "аргументы")))));
        }
    }

    private static int выполнить(CommandContext<CommandSourceStack> с, String имя, String аргументы) {
        String вход = аргументы.isEmpty() ? имя : имя + " " + аргументы;
        try {
            return CLIENT_COMMANDS.execute(вход, new ИсточникКоманды(с.getSource()));
        } catch (CommandSyntaxException ошибка) {
            с.getSource().sendFailure(Component.literal(ошибка.getMessage()));
            return 0;
        } catch (Throwable ошибка) {
            McFriendNeoForge.LOGGER.error("mcfriend client command failed: " + вход, ошибка);
            с.getSource().sendFailure(Component.literal("Команда не сработала: " + ошибка));
            return 0;
        }
    }

    /** Обёртка над CommandSourceStack для Fabric-кода клиентских команд. */
    public static final class ИсточникКоманды implements FabricClientCommandSource {
        private final CommandSourceStack стек;

        public ИсточникКоманды(CommandSourceStack стек) {
            this.стек = стек;
        }

        @Override
        public void sendFeedback(Component текст) {
            стек.sendSuccess(() -> текст, false);
        }

        @Override
        public Minecraft getClient() {
            return Minecraft.getInstance();
        }
    }
}
