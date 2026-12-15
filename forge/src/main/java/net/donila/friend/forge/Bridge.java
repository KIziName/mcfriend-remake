package net.donila.friend.forge;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Центральный мост:Fabric-стиль колбэки складываются в списки и
 * воспроизводятся на событиях Forge (Forge EVENT_BUS и mod event bus).
 */
public final class Bridge {
    private Bridge() {}

    public static final List<net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted> SERVER_STARTED = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping> SERVER_STOPPING = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped> SERVER_STOPPED = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.StartTick> SERVER_TICK_PRE = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick> SERVER_TICK_POST = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndWorldTick> WORLD_TICK_POST = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents.Load> WORLD_LOAD = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load> ENTITY_LOAD = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Unload> ENTITY_UNLOAD = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback> COMMANDS = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.event.player.UseBlockCallback> USE_BLOCK = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.event.player.AttackBlockCallback> ATTACK_BLOCK = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.event.player.UseEntityCallback> USE_ENTITY = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.event.player.AttackEntityCallback> ATTACK_ENTITY = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.event.player.UseItemCallback> USE_ITEM = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After> BREAK_BLOCK = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDamage> AFTER_DAMAGE = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath> AFTER_DEATH = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join> PLAYER_JOIN = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect> PLAYER_QUIT = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents.AfterPlayerChange> PLAYER_CHANGED_WORLD = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.message.v1.ServerMessageEvents.ChatMessage> CHAT_MESSAGE = new ArrayList<>();
    public static final List<net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AfterRespawn> PLAYER_RESPAWN = new ArrayList<>();

    public static final Map<net.minecraft.resources.ResourceLocation, Payload<?>> PAYLOADS = new LinkedHashMap<>();
    // Поставщики, а не готовые билдеры: в конструкторе мода держатели
    // forge:swim_speed ещё не привязаны, строить атрибуты там нельзя (issue #71).
    public static final Map<EntityType<? extends LivingEntity>, java.util.function.Supplier<AttributeSupplier.Builder>> ATTRIBUTES = new LinkedHashMap<>();
    public static final Map<ResourceKey<CreativeModeTab>, List<Consumer<net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries>>> TAB_ENTRIES = new LinkedHashMap<>();


    public static final class Payload<T extends CustomPacketPayload> {
        public final CustomPacketPayload.Type<T> type;
        public final StreamCodec<RegistryFriendlyByteBuf, T> codec;
        public final boolean toClient;
        public final Consumer<HandlerContext<T>> handler;
        public Payload(CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec,
                       boolean toClient, Consumer<HandlerContext<T>> handler) {
            this.type = type;
            this.codec = codec;
            this.toClient = toClient;
            this.handler = handler;
        }
    }

    /** Обёртка контекста Forge с Fabric-подобными методами server()/player()/client(). */
    public static final class HandlerContext<T extends CustomPacketPayload> {
        public final T payload;
        public final CustomPayloadEvent.Context context;
        public HandlerContext(T payload, CustomPayloadEvent.Context context) {
            this.payload = payload;
            this.context = context;
        }
        public ServerPlayer player() { return this.context.getSender(); }
        public MinecraftServer server() { return player() == null ? null : player().server; }
        public net.minecraft.client.Minecraft client() { return MinecraftBridge.client(); }
    }

    /** Ленивая ссылка на клиент, чтобы серверный класс не грузил Minecraft при загрузке на сервере. */
    public static final class MinecraftBridge {
        public static net.minecraft.client.Minecraft client() { return net.minecraft.client.Minecraft.getInstance(); }
    }

    private static Channel<CustomPacketPayload> channel;

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void init() {
        // Атрибуты строятся только на EntityAttributeCreationEvent: в
        // конструкторе мода держатели forge:swim_speed ещё не привязаны (issue #71).
        net.donila.friend.entity.Атрибуты.приёмник = (тип, поставщик) -> ATTRIBUTES.put(тип, поставщик);
        var bus = MinecraftForge.EVENT_BUS;
        bus.addListener((TickEvent.ServerTickEvent e) -> {
            if (e.phase == TickEvent.Phase.START) {
                for (var c : SERVER_TICK_PRE) {
                    try { c.onStartTick(e.getServer()); } catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend event callback failed", t); }
                }
            } else {
                for (var c : SERVER_TICK_POST) {
                    try { c.onEndTick(e.getServer()); } catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend event callback failed", t); }
                }
            }
        });
        bus.addListener((TickEvent.LevelTickEvent e) -> {
            if (e.phase == TickEvent.Phase.END && e.level instanceof ServerLevel sl) {
                for (var c : WORLD_TICK_POST) {
                    try { c.onEndTick(sl); } catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend event callback failed", t); }
                }
            }
        });
        bus.addListener((ServerStartedEvent e) -> {
            for (var c : SERVER_STARTED) {
                try { c.onServerStarted(e.getServer()); } catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend event callback failed", t); }
            }
        });
        bus.addListener((ServerStoppingEvent e) -> {
            for (var c : SERVER_STOPPING) {
                try { c.onServerStopping(e.getServer()); } catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend event callback failed", t); }
            }
        });
        bus.addListener((ServerStoppedEvent e) -> {
            for (var c : SERVER_STOPPED) {
                try { c.onServerStopped(e.getServer()); } catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend event callback failed", t); }
            }
        });
        bus.addListener((LevelEvent.Load e) -> {
            if (e.getLevel() instanceof ServerLevel sl) {
                for (var c : WORLD_LOAD) {
                    try { c.onWorldLoad(sl.getServer(), sl); } catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend event callback failed", t); }
                }
            }
        });
        bus.addListener((EntityJoinLevelEvent e) -> {
            if (e.getLevel() instanceof ServerLevel sl) {
                for (var c : ENTITY_LOAD) {
                    try { c.onLoad(e.getEntity(), sl); } catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend event callback failed", t); }
                }
            }
        });
        bus.addListener((EntityLeaveLevelEvent e) -> {
            if (e.getLevel() instanceof ServerLevel sl) {
                for (var c : ENTITY_UNLOAD) {
                    try { c.onUnload(e.getEntity(), sl); } catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend event callback failed", t); }
                }
            }
        });
        bus.addListener((RegisterCommandsEvent e) -> {
            for (var c : COMMANDS) {
                try { c.register(e.getDispatcher(), e.getBuildContext(), e.getCommandSelection()); }
                catch (Throwable t) { McFriendForge.LOGGER.error("command registration failed", t); }
            }
        });
        bus.addListener((PlayerInteractEvent.RightClickBlock e) -> {
            for (var c : USE_BLOCK) {
                InteractionResult r = c.interact(e.getEntity(), e.getLevel(), e.getHand(), e.getHitVec());
                if (r != InteractionResult.PASS) {
                    e.setCancellationResult(r);
                    e.setCanceled(true);
                    return;
                }
            }
        });
        bus.addListener((PlayerInteractEvent.LeftClickBlock e) -> {
            for (var c : ATTACK_BLOCK) {
                InteractionResult r = c.interact(e.getEntity(), e.getLevel(), e.getHand(), e.getPos(), e.getFace());
                if (r != InteractionResult.PASS) { e.setCanceled(true); return; }
            }
        });
        bus.addListener((PlayerInteractEvent.EntityInteractSpecific e) -> {
            for (var c : USE_ENTITY) {
                InteractionResult r = c.interact(e.getEntity(), e.getLevel(), e.getHand(), e.getTarget(), null);
                if (r != InteractionResult.PASS) {
                    e.setCancellationResult(r);
                    e.setCanceled(true);
                    return;
                }
            }
        });
        bus.addListener((AttackEntityEvent e) -> {
            for (var c : ATTACK_ENTITY) {
                InteractionResult r = c.interact(e.getEntity(), e.getEntity().level(), InteractionHand.MAIN_HAND, e.getTarget(), null);
                if (r != InteractionResult.PASS) { e.setCanceled(true); return; }
            }
        });
        bus.addListener((BlockEvent.BreakEvent e) -> {
            for (var c : BREAK_BLOCK) {
                try { c.afterBlockBreak((Level) e.getLevel(), e.getPlayer(), e.getPos(), e.getState(), null); }
                catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend break callback failed", t); }
            }
        });
        bus.addListener((LivingDamageEvent e) -> {
            for (var c : AFTER_DAMAGE) {
                try { c.afterDamage(e.getEntity(), e.getSource(), e.getAmount(), e.getAmount(), false); }
                catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend damage callback failed", t); }
            }
        });
        bus.addListener((LivingDeathEvent e) -> {
            for (var c : AFTER_DEATH) {
                try { c.afterDeath(e.getEntity(), e.getSource()); }
                catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend death callback failed", t); }
            }
        });
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                for (var c : PLAYER_JOIN) {
                    try { c.onPlayReady(sp.connection, new net.fabricmc.fabric.api.networking.v1.PacketSender() {}, sp.server); }
                    catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend join callback failed", t); }
                }
            }
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                for (var c : PLAYER_QUIT) {
                    try { c.onPlayDisconnect(sp.connection, sp.server); }
                    catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend quit callback failed", t); }
                }
            }
        });
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                ServerLevel from = sp.server.getLevel(e.getFrom());
                ServerLevel to = sp.server.getLevel(e.getTo());
                for (var c : PLAYER_CHANGED_WORLD) {
                    try { c.afterChangeWorld(sp, from, to); }
                    catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend dimension callback failed", t); }
                }
            }
        });

        bus.addListener((PlayerEvent.PlayerRespawnEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                for (var c : PLAYER_RESPAWN) {
                    try { c.afterRespawn(sp, sp, e.isEndConquered()); }
                    catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend respawn callback failed", t); }
                }
            }
        });
        bus.addListener((net.minecraftforge.event.ServerChatEvent e) -> {
            for (var c : CHAT_MESSAGE) {
                try {
                    c.onChatMessage(net.minecraft.network.chat.PlayerChatMessage.system(e.getRawText()), e.getPlayer(), null);
                } catch (Throwable t) { McFriendForge.LOGGER.error("mcfriend chat callback failed", t); }
            }
        });

        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener((EntityAttributeCreationEvent e) -> {
            // Полная Fabric-логика создаёт атрибуты и регистрирует сущности/предметы;
            // делаем это здесь, когда holder-ы Forge уже связаны.
            ATTRIBUTES.forEach((type, supplier) -> {
                try { e.put(type, supplier.get().build()); }
                catch (Throwable t) { McFriendForge.LOGGER.error("attribute registration failed for {}", type, t); }
            });
        });
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            List<Consumer<net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries>> entries = TAB_ENTRIES.get(e.getTabKey());
            if (entries == null) return;
            var wrapped = new net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroupEntries(e);
            for (var c : entries) c.accept(wrapped);
        });

        // Пакеты регистрируются после game logic (PayloadTypeRegistry наполняет PAYLOADS).
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerPayloads() {
        try {
            var builder = ChannelBuilder.named(McFriendForge.MOD_ID)
                    .networkProtocolVersion(1)
                    .clientAcceptedVersions((status, version) -> true)
                    .serverAcceptedVersions((status, version) -> true);
            var connection = builder.payloadChannel();
            var flow = (net.minecraftforge.network.payload.PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload>)
                    connection.play().bidirectional();
            for (var entry : PAYLOADS.entrySet()) {
                Payload p = entry.getValue();
                if (p.codec == null) {
                    McFriendForge.LOGGER.warn("payload {} has no codec, skipped", p.type.id());
                    continue;
                }
                try {
                    flow.add((CustomPacketPayload.Type<CustomPacketPayload>) p.type,
                            (StreamCodec<RegistryFriendlyByteBuf, CustomPacketPayload>) p.codec,
                            (msg, ctx) -> {
                                if (p.handler != null) {
                                    p.handler.accept(new HandlerContext(msg, ctx));
                                }
                                ctx.setPacketHandled(true);
                            });
                } catch (Throwable t) {
                    McFriendForge.LOGGER.error("payload registration failed for {}", p.type.id(), t);
                }
            }
            channel = flow.build();
            McFriendForge.LOGGER.info("Боря: Forge-канал зарегистрирован,payload={}", PAYLOADS.size());
        } catch (Throwable t) {
            McFriendForge.LOGGER.error("Боря: не удалось зарегистрировать Forge-канал", t);
        }
    }

    public static void registerPayload(CustomPacketPayload.Type<?> type, StreamCodec<RegistryFriendlyByteBuf, ?> codec, boolean toClient) {
        PAYLOADS.computeIfAbsent(type.id(),
                k -> new Payload(type, codec, toClient, null));
    }

    @SuppressWarnings("unchecked")
    public static <T extends CustomPacketPayload> void registerHandler(CustomPacketPayload.Type<T> type,
                                                                        Consumer<HandlerContext<T>> handler, boolean toClient) {
        Payload<?> old = PAYLOADS.get(type.id());
        Payload<T> typed = new Payload<>(type, old == null ? null : (StreamCodec<RegistryFriendlyByteBuf, T>) old.codec,
                toClient, handler);
        PAYLOADS.put(type.id(), typed);
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (channel != null) {
            channel.send(payload, PacketDistributor.PLAYER.with(player));
        }
    }

    public static void sendToServer(CustomPacketPayload payload) {
        if (channel != null) {
            channel.send(payload, PacketDistributor.SERVER.noArg());
        }
    }

}
