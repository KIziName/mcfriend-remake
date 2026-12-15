package net.donila.friend.forge;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Клиентская половина моста. Загружается только когда Dist.CLIENT. */
public final class ClientBridge {
    private ClientBridge() {}

    public static final List<net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick> CLIENT_TICK_POST = new ArrayList<>();
    // Forge 52.1 больше не публикует RenderGuiEvent; оставляем очередь, но не проигрываем её.
    public static final List<net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback> HUD_RENDER = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AfterEntities> WORLD_RENDER = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect> CLIENT_DISCONNECT = new ArrayList<>();
    public static final List<KeyMapping> KEY_MAPPINGS = new ArrayList<>();
    public static final List<RendererRegistration> RENDERERS = new ArrayList<>();

    /** Клиентские команды мода (Fabric-типы) + переадресаторы в диспетчер Forge. */
    private static final CommandDispatcher<FabricClientCommandSource> CLIENT_COMMANDS = new CommandDispatcher<>();
    private static boolean командыПодключены;

    public interface RendererRegistration {
        void register(EntityRenderersEvent.RegisterRenderers event);
    }

    public static void init() {
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener((TickEvent.ClientTickEvent e) -> {
            if (e.phase != TickEvent.Phase.END) return;
            for (var c : CLIENT_TICK_POST) {
                try { c.onEndTick(Minecraft.getInstance()); }
                catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend client tick failed", t); }
            }
        });
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            for (var c : CLIENT_DISCONNECT) {
                try { c.onPlayDisconnect(connection, Minecraft.getInstance()); }
                catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend client disconnect failed", t); }
            }
        });
        // Без этого /ии и /отметка на Forge были неизвестны (issue #32).
        bus.addListener((RegisterClientCommandsEvent e) -> {
            if (!командыПодключены) {
                командыПодключены = true;
                for (var listener : ClientCommandRegistrationCallback.EVENT.invokers()) {
                    try { listener.register(CLIENT_COMMANDS, e.getBuildContext()); }
                    catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend client command registration failed", t); }
                }
            }
            подключитьПереадресаторы(e.getDispatcher());
        });

        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener((RegisterKeyMappingsEvent e) -> KEY_MAPPINGS.forEach(e::register));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            for (var r : RENDERERS) {
                try { r.register(e); }
                catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend renderer registration failed", t); }
            }
        });
        McFriendForge.LOGGER.info("Боря: клиентский мост инициализирован, renderers={}, keys={}",
                RENDERERS.size(), KEY_MAPPINGS.size());
    }

    public static <T extends Entity> void addRenderer(EntityType<? extends T> type, EntityRendererProvider<T> provider) {
        RENDERERS.add(e -> e.registerEntityRenderer(type, provider));
    }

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
            McFriendForge.LOGGER.error("mcfriend client command failed: " + вход, ошибка);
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
