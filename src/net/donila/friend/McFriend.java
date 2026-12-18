/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import net.donila.friend.debug.BoryaCommand;
import net.donila.friend.debug.BugReport;
import net.donila.friend.debug.BoxReport;
import net.donila.friend.debug.ChiselMode;
import net.donila.friend.debug.ChiselTest;
import net.donila.friend.debug.HoldKeys;
import net.donila.friend.debug.HomePlots;
import net.donila.friend.debug.JumpTest;
import net.donila.friend.debug.Panel;
import net.donila.friend.debug.PathReport;
import net.donila.friend.debug.PlayerTrace;
import net.donila.friend.debug.Replay;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.SkillsCommand;
import net.donila.friend.debug.SkillsPanel;
import net.donila.friend.debug.SpeedTest;
import net.donila.friend.debug.TickMeter;
import net.donila.friend.debug.TraceMode;
import net.donila.friend.debug.VillagerInBed;
import net.donila.friend.debug.WeatherPanel;
import net.donila.friend.debug.ЛогБеты;
import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.OwnLoading;
import net.donila.friend.entity.ЗлыеВокругБори;
import net.donila.friend.entity.Появление;
import net.donila.friend.face.Peepers;
import net.donila.friend.home.BoryaBedSync;
import net.donila.friend.home.BoryaBeds;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeZones;
import net.donila.friend.home.Placed;
import net.donila.friend.home.PlacedAsk;
import net.donila.friend.home.PlacedMarks;
import net.donila.friend.home.Presence;
import net.donila.friend.item.ModItems;
import net.donila.friend.mind.Settings;
import net.donila.friend.okno.ОкноБориСервер;
import net.donila.friend.place.Watch;
import net.donila.friend.place.ЦелитсяВБорю;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.skills.ОкноШахты;
import net.donila.friend.talk.ChatWithBorya;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Sounds;
import net.donila.friend.talk.Talk;
import net.donila.friend.talk.TalkCommand;
import net.donila.friend.talk.TalkPanel;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.ВерстакПоказ;
import net.donila.friend.task.ДелаетВещи;
import net.donila.friend.task.ДругойМир;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.Печка;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.Постройки;
import net.donila.friend.task.Уход;
import net.donila.friend.wheel.Wheel;
import net.donila.friend.wheel.WheelAsk;
import net.donila.friend.wheel.WheelPick;
import net.donila.friend.wheel.WheelShow;
import net.donila.friend.wood.Chops;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class McFriend
implements ModInitializer {
    public static final String MOD_ID = "mcfriend";
    public static final Logger LOGGER = LoggerFactory.getLogger((String)"mcfriend");
    private static long lastTickFault = 0L;
    private static final Map<String, Long> ПОСЛЕДНИЙ_ЗАПРОС = new HashMap<String, Long>();

    // Дорогие C2S-запросы без предела частоты: один игрок спамом кладёт
    // серверный поток. true = запрос слишком частый, его надо отбросить.
    private static boolean рано(ServerPlayerEntity игрок, String ключ, long минимумТиков) {
        String к = игрок.getUuid() + ":" + ключ;
        long сейчас = игрок.server.getTicks();
        Long было = ПОСЛЕДНИЙ_ЗАПРОС.get(к);
        if (было != null && сейчас - было < минимумТиков) {
            return true;
        }
        ПОСЛЕДНИЙ_ЗАПРОС.put(к, сейчас);
        return false;
    }

    public void onInitialize() {
        ModEntities.register();
        BoryaBag.register();
        net.donila.friend.entity.ЗаказДобычиМеню.register();
        net.donila.friend.skills.НавыкиСеть.register();
        Peepers.register();
        Sounds.register();
        boolean client = FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
        if (client) {
            // Отладочные HTTP-панели и браузер — только на клиенте:
            // на выделенном сервере нет Desktop и зачастую нет jdk.httpserver.
            WeatherPanel.register();
            SkillsPanel.register();
            TalkPanel.start();
        }
        OwnLoading.register();
        PlayerTrace.register();
        ЛогБеты.подключить();
        Chops.register();
        VillagerInBed.register();
        SkillsCommand.register();
        BoryaCommand.register();
        net.donila.friend.build.СтройкаКоманда.register();
        BugReport.register();
        Lines.load();
        ChatWithBorya.register();
        PayloadTypeRegistry.playS2C().register(PathReport.TYPE, PathReport.CODEC);
        PayloadTypeRegistry.playS2C().register(RouteReport.TYPE, RouteReport.CODEC);
        PayloadTypeRegistry.playS2C().register(HoldKeys.TYPE, HoldKeys.CODEC);
        PayloadTypeRegistry.playS2C().register(ChiselMode.TYPE, ChiselMode.CODEC);
        PayloadTypeRegistry.playS2C().register(TraceMode.TYPE, TraceMode.CODEC);
        PayloadTypeRegistry.playS2C().register(BoxReport.TYPE, BoxReport.CODEC);
        PayloadTypeRegistry.playS2C().register(ВерстакПоказ.TYPE, ВерстакПоказ.CODEC);
        PayloadTypeRegistry.playC2S().register(PlacedAsk.TYPE, PlacedAsk.CODEC);
        PayloadTypeRegistry.playS2C().register(PlacedMarks.TYPE, PlacedMarks.CODEC);
        PayloadTypeRegistry.playS2C().register(HomeZones.TYPE, HomeZones.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PlacedAsk.TYPE, (ask, context) -> context.server().execute(() -> {
            ServerPlayerEntity игрок = context.player();
            if (McFriend.рано(игрок, "placed", 10L)) return;
            int радиус = Math.max(8, Math.min(64, ask.radius()));
            long[] клетки = Placed.of(игрок.getServerWorld()).рядом(игрок.getBlockPos(), радиус);
            ServerPlayNetworking.send((ServerPlayerEntity)игрок, (CustomPayload)new PlacedMarks(клетки));
            BoryaEntity боря = игрок.getServerWorld().getNonSpectatingEntities(BoryaEntity.class, игрок.getBoundingBox().expand(64.0)).stream().min(Comparator.comparingDouble(arg_0 -> ((ServerPlayerEntity)игрок).squaredDistanceTo(arg_0))).orElse(null);
            ServerPlayNetworking.send((ServerPlayerEntity)игрок, (CustomPayload)HomeZones.из(HomeGuess.оценить(игрок.getServerWorld(), игрок.getBlockPos(), радиус, игрок), боря == null ? null : боря.дом().дом()));
        }));
        ServerTickEvents.START_SERVER_TICK.register(server -> safeTick("разметка", () -> Placed.сброс()));
        PayloadTypeRegistry.playC2S().register(WheelAsk.TYPE, WheelAsk.CODEC);
        PayloadTypeRegistry.playC2S().register(WheelPick.TYPE, WheelPick.CODEC);
        PayloadTypeRegistry.playS2C().register(WheelShow.TYPE, WheelShow.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(WheelAsk.TYPE, (просьба, context) -> context.server().execute(() -> {
            if (McFriend.рано(context.player(), "wheel", 10L)) return;
            // Колесо смотрит навыки хозяина, который его крутит.
            WorldSkills.под(context.player().getUuid());
            try {
                Wheel.открыть(context.player(), просьба);
            }
            finally {
                WorldSkills.назад();
            }
        }));
        ServerPlayNetworking.registerGlobalReceiver(WheelPick.TYPE, (выбор, context) -> context.server().execute(() -> {
            if (McFriend.рано(context.player(), "wheelpick", 10L)) return;
            WorldSkills.под(context.player().getUuid());
            try {
                Wheel.выбрал(context.player(), выбор);
            }
            finally {
                WorldSkills.назад();
            }
        }));
        PayloadTypeRegistry.playC2S().register(net.donila.friend.net.ЗаказДобычиПакет.TYPE, net.donila.friend.net.ЗаказДобычиПакет.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(net.donila.friend.net.ЗаказДобычиПакет.TYPE, (пакет, context) ->
            context.server().execute(() -> {
                if (!McFriend.рано(context.player(), "mineorder", 10L)) {
                    net.donila.friend.net.ЗаказДобычиПакет.принять(пакет, context.player());
                }
            }));
        ОкноБориСервер.register();
        net.donila.friend.net.RescueMarkers.register();
        PayloadTypeRegistry.playS2C().register(BoryaBeds.TYPE, BoryaBeds.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(server -> safeTick("кровати", () -> BoryaBedSync.тик(server)));
        ServerPlayConnectionEvents.DISCONNECT.register((обработчик, сервер) -> BoryaBedSync.забыть(обработчик.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((обработчик, сервер) -> {
            String префикс = обработчик.getPlayer().getUuid() + ":";
            ПОСЛЕДНИЙ_ЗАПРОС.keySet().removeIf(к -> к.startsWith(префикс));
        });
        UseBlockCallback.EVENT.register((игрок, мир, рука, куда) -> {
            if (мир.isClient || !(мир instanceof ServerWorld)) {
                return ActionResult.PASS;
            }
            ServerWorld сервер = (ServerWorld)мир;
            BlockPos где = куда.getBlockPos();
            BlockState s = сервер.getBlockState(где);
            if (!(s.getBlock() instanceof BedBlock)) {
                return ActionResult.PASS;
            }
            BlockPos голова = s.get((Property)BedBlock.PART) == BedPart.HEAD ? где : где.offset((Direction)s.get((Property)BedBlock.FACING));
            for (BoryaEntity боря : сервер.getNonSpectatingEntities(BoryaEntity.class, new Box(голова).expand(2.0))) {
                if (!Sleep.уступить(боря, голова, игрок)) continue;
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });
        UseBlockCallback.EVENT.register(ДелаетВещи::щелчок);
        ServerTickEvents.END_SERVER_TICK.register(server -> safeTick("присутствие", () -> Presence.тик(server)));
        ServerTickEvents.END_WORLD_TICK.register(world -> safeTick("злые вокруг Бори", () -> ЗлыеВокругБори.тик(world)));
        ServerTickEvents.START_SERVER_TICK.register(server -> safeTick("замер тиков", () -> TickMeter.begin(server)));
        TalkCommand.register();
        Fight.register();
        WorldSkills.register();
        Появление.register();
        Уход.register();
        Replay.register();
        HomePlots.register();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            safeTick("разговоры", () -> Talk.tick(server));
            safeTick("тест скорости", SpeedTest::tickAll);
            safeTick("тест прыжка", JumpTest::tickAll);
            safeTick("указка", () -> ModItems.Wand.watchTools(server));
            safeTick("замер тиков", () -> TickMeter.end(server));
        });
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> {
            ChiselTest.began(player, level, pos);
            return ActionResult.PASS;
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, entity) -> {
            ChiselTest.broke(player, level, pos, state);
            Печка.сломал(level, player, pos, state);
        });
        ModItems.register();
        Watch.register();
        ЦелитсяВБорю.register();
        ПодЗемлёй.подключить();
        Постройки.подключить();
        ДругойМир.подключить();
        Кирка.подключить();
        PayloadTypeRegistry.playS2C().register(ОкноШахты.TYPE, ОкноШахты.CODEC);
        if (client && Settings.get().panelOpen) {
            Panel.start(true);
        }
        // Последним: копирует уже зарегистрированные русские команды.
        net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> net.donila.friend.talk.КомандыEn.зеркала(dispatcher));
        net.donila.friend.compat.Compat.проверить();
        LOGGER.info("Мод готов: environment={}", client ? "client" : "server");
    }

    public static Identifier id(String path) {
        return Identifier.of((String)MOD_ID, (String)path);
    }

    // Сбой в одной вспомогательной системе не должен ронять серверный тик.
    static void safeTick(String what, Runnable job) {
        try {
            job.run();
        }
        catch (RuntimeException fault) {
            long now = System.currentTimeMillis();
            if (now - lastTickFault > 10000L) {
                lastTickFault = now;
                LOGGER.error("mcfriend: сбой в «{}» — тик продолжен", what, (Throwable)fault);
            }
        }
    }
}

