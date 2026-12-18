/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.entity.МирЗагружен;
import net.donila.friend.item.КиркаХозяйки;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.talk.Язык;
import net.donila.friend.task.ДругойМир;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.Уход;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.PersistentState;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;

public final class Появление
extends PersistentState {
    private static final String ИМЯ = "mcfriend_borya_appeared";
    private static final PersistentState.Type<Появление> FACTORY = new PersistentState.Type<>(Появление::new, Появление::load, null);
    private static final long ПЕРВЫЕ_ДНИ = 1L;
    public static boolean первыеДниНаСтенде;
    private static final boolean СТЕНД;
    private static final long НОВЫЙ_МИР = 1200L;
    private boolean решено;
    // Постоянный учёт: игрок -> UUID его Бори. Не зависит от загрузки чанков.
    private final Map<String, String> владельцы = new HashMap<String, String>();
    private final Map<String, Long> ждалБорю = new HashMap<String, Long>();
    private static final Set<UUID> ЗАГРУЖЕНЫ;

    public static boolean первыеДни(World мир) {
        return (!СТЕНД || первыеДниНаСтенде) && мир.getTimeOfDay() / 24000L < 1L;
    }

    private Появление() {
    }

    private static Появление load(NbtCompound тег, RegistryWrapper.WrapperLookup реестры) {
        Появление память = new Появление();
        память.решено = тег.getBoolean("решено");
        if (тег.contains("Хозяева")) {
            NbtCompound карта = тег.getCompound("Хозяева");
            for (String ключ : карта.getKeys()) {
                память.владельцы.put(ключ, карта.getString(ключ));
            }
        }
        if (тег.contains("ЖдалБорю")) {
            NbtCompound карта = тег.getCompound("ЖдалБорю");
            for (String ключ : карта.getKeys()) {
                память.ждалБорю.put(ключ, Long.valueOf(карта.getLong(ключ)));
            }
        }
        return память;
    }

    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        nbt.putBoolean("решено", this.решено);
        NbtCompound карта = new NbtCompound();
        for (Map.Entry<String, String> e : this.владельцы.entrySet()) {
            карта.putString(e.getKey(), e.getValue());
        }
        nbt.put("Хозяева", карта);
        NbtCompound ждал = new NbtCompound();
        for (Map.Entry<String, Long> e : this.ждалБорю.entrySet()) {
            ждал.putLong(e.getKey(), e.getValue().longValue());
        }
        nbt.put("ЖдалБорю", ждал);
        return nbt;
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((связь, отправитель, сервер) -> {
            Язык.установить(связь.getPlayer().getClientOptions().language());
            // Сравниваем не «было/стало», а язык, под который реплики уже
            // прочитаны: клиент ставит en_us ещё в главном меню, до входа в мир,
            // и прежняя проверка не видела изменения (issue #24).
            if (Lines.нужноПеречитать()) {
                Lines.load();
            }
            Появление.вошёл(связь.getPlayer(), сервер);
            Появление.обновитьИмена(сервер);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((связь, сервер) -> {
            ЗАГРУЖЕНЫ.remove(связь.getPlayer().getUuid());
            Появление.обновитьИмена(сервер);
        });
        // Яйцо — обычный предмет и при смерти выпадает. Если игрок умер до
        // призыва Бори (особенно в лаве), он оставался без яйца до перезахода.
        // На респавне возвращаем яйцо, если Бори у игрока так и нет.
        ServerPlayerEvents.AFTER_RESPAWN.register((старый, новый, жив) -> {
            if (!жив && новый != null) {
                Появление.послеСмерти(новый);
            }
        });
        PayloadTypeRegistry.playC2S().register(МирЗагружен.TYPE, МирЗагружен.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(МирЗагружен.TYPE, (знак, context) -> context.server().execute(() -> Появление.загрузился(context.player())));
    }

    private static void послеСмерти(ServerPlayerEntity игрок) {
        MinecraftServer сервер = игрок.getServer();
        if (сервер == null || игрок.isSpectator() || Уход.ушёл((World)игрок.getServerWorld())) {
            return;
        }
        Появление память = Появление.память(сервер);
        if (Появление.ужеЕсть(игрок)) {
            return;
        }
        if (Появление.найтиПоХозяину(сервер, игрок.getUuid()) != null) {
            return;
        }
        ItemStack яйцо = new ItemStack((ItemConvertible)net.donila.friend.item.ModItems.BORYA_EGG);
        if (!игрок.getInventory().contains(яйцо)) {
            игрок.getInventory().insertStack(яйцо);
            игрок.sendMessage((net.minecraft.text.Text)net.minecraft.text.Text.literal(net.donila.friend.talk.Язык.т("Боря: яйцо снова у тебя — можешь позвать меня.")), false);
            McFriend.LOGGER.info("Боря: яйцо возвращено после смерти игроку {}", игрок.getName().getString());
        }
    }

    public static void загрузился(ServerPlayerEntity игрок) {
        if (игрок != null) {
            ЗАГРУЖЕНЫ.add(игрок.getUuid());
        }
    }

    static boolean загружен(PlayerEntity игрок) {
        return ЗАГРУЖЕНЫ.contains(игрок.getUuid());
    }

    public static void поздороваться(BoryaEntity боря) {
        // Первую фразу говорим один раз за жизнь Бори, а не при каждом входе
        // в мир (issue #5). Флаг переживает перезапуск — хранится в NBT.
        if (боря.здоровался()) {
            боря.поздороваться(false);
            return;
        }
        if (!Lines.знаем(Lines.ПЕРВАЯ_ФРАЗА)) {
            боря.поздороваться(false);
            return;
        }
        for (PlayerEntity игрок : боря.getWorld().getPlayers()) {
            if (!игрок.isAlive() || игрок.isSpectator() || !Появление.загружен(игрок) || !Teleport.наЭкране(игрок, боря) || !Remark.сказать(боря, Lines.ПЕРВАЯ_ФРАЗА, null)) continue;
            боря.здоровался(true);
            боря.поздороваться(false);
            McFriend.LOGGER.info("Боря: новый мир — ты меня увидел, первая фраза");
            return;
        }
    }

    /**
     * Учёт хозяев должен быть общим для всех измерений, как и «Боря ушёл
     * навсегда» в {@link Уход}. Раньше состояние бралось из мира, в котором
     * игрок вошёл, поэтому реконнект в аду/Крае не видел Борю из верхнего мира
     * и разрешал создать второго.
     */
    private static Появление память(MinecraftServer сервер) {
        return (Появление)сервер.getOverworld().getPersistentStateManager().getOrCreate(FACTORY, ИМЯ);
    }

    /** Ищет Борю по UUID во всех измерениях: его чанк может быть загружен не там, где игрок. */
    private static BoryaEntity найти(MinecraftServer сервер, String uuid) {
        for (ServerWorld мир : сервер.getWorlds()) {
            for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive() && uuid.equals(б.getUuid().toString()))) {
                return боря;
            }
        }
        return null;
    }

    private static BoryaEntity найтиПоХозяину(MinecraftServer сервер, UUID хозяин) {
        for (ServerWorld мир : сервер.getWorlds()) {
            for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive() && хозяин.equals(б.хозяин()))) {
                return боря;
            }
        }
        return null;
    }

    private static UUID разобратьUuid(String значение) {
        if (значение == null || значение.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(значение);
        }
        catch (IllegalArgumentException беда) {
            return null;
        }
    }

    /** Запись о Боре в учёте хозяев ещё жива: сущность загружена или её чанк помнит OwnLoading. */
    private static boolean записьЖива(MinecraftServer сервер, String uuid) {
        if (Появление.найти(сервер, uuid) != null) {
            return true;
        }
        UUID разобранный = Появление.разобратьUuid(uuid);
        return разобранный != null && OwnLoading.помнит(сервер, разобранный);
    }

    /** Снять запись о хозяине, если Бори с этим UUID больше нет ни в одном мире. */
    private static boolean снятьУстаревшуюЗапись(MinecraftServer сервер, Появление память, String ключ, String uuid) {
        if (Появление.записьЖива(сервер, uuid)) {
            return false;
        }
        boolean изменено = память.владельцы.remove(ключ) != null;
        if (память.ждалБорю.remove(ключ) != null) {
            изменено = true;
        }
        if (изменено) {
            память.markDirty();
            McFriend.LOGGER.info("Боря: запись о прежнем Боре устарела ({}) — снимаю", uuid);
        }
        return true;
    }

    /** Уже есть Боря — в любом измерении или в сохранении мира. Нужно яйцу, чтобы не спавнить копию. */
    public static boolean ужеЕсть(ServerPlayerEntity игрок) {
        MinecraftServer сервер = игрок.getServer();
        if (сервер == null) {
            return false;
        }
        Появление память = Появление.память(сервер);
        String ключ = игрок.getUuid().toString();
        String известный = память.владельцы.get(ключ);
        if (известный != null && !Появление.снятьУстаревшуюЗапись(сервер, память, ключ, известный)) {
            return true;
        }
        BoryaEntity свой = Появление.найтиПоХозяину(сервер, игрок.getUuid());
        if (свой != null) {
            String uuid = свой.getUuid().toString();
            if (!uuid.equals(память.владельцы.get(ключ))) {
                память.владельцы.put(ключ, uuid);
                память.ждалБорю.remove(ключ);
                память.markDirty();
            }
            return true;
        }
        return false;
    }

    private static void вошёл(ServerPlayerEntity игрок, MinecraftServer сервер) {
        ЗАГРУЖЕНЫ.remove(игрок.getUuid());
        if (System.getProperty("fabric-api.gametest") != null || игрок.isSpectator()) {
            return;
        }
        ServerWorld мир = игрок.getServerWorld();
        if (Уход.ушёл((World)мир)) {
            return;
        }
        Появление память = Появление.память(сервер);
        String ключ = игрок.getUuid().toString();
        String известный = память.владельцы.get(ключ);

        // У игрока уже есть Боря — даже если его чанк сейчас не загружен.
        // Раньше проверка смотрела только загруженные сущности и спавнила второго.
        if (известный != null) {
            BoryaEntity боря = Появление.найти(сервер, известный);
            if (боря != null) {
                боря.хозяин(игрок.getUuid());
                Появление.назвать(боря, игрок);
                if (боря.getWorld() == мир) {
                    боря.поздороваться(true);
                }
                память.ждалБорю.remove(ключ);
                память.markDirty();
                return;
            }
            // Боря исчез без записи о смерти (например, яйцо когда-то
            // использовали в аду или чужом измерении): запись снимаем сразу,
            // иначе игрок навсегда оставался без Бори. Если же чанк с живым
            // Борей просто ещё не загрузился, OwnLoading о нём помнит — ждём.
            if (!Появление.снятьУстаревшуюЗапись(сервер, память, ключ, известный)) {
                Long с = память.ждалБорю.get(ключ);
                if (с == null) {
                    память.ждалБорю.put(ключ, Long.valueOf(сервер.getOverworld().getTime()));
                    память.markDirty();
                }
                return;
            }
        }

        // Подхватываем ничейного Борю рядом, только если он ещё никому не принадлежит.
        for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive() && б.хозяин() == null && б.squaredDistanceTo((Entity)игрок) <= 4096.0)) {
            боря.хозяин(игрок.getUuid());
            память.владельцы.put(ключ, боря.getUuid().toString());
            память.ждалБорю.remove(ключ);
            память.markDirty();
            Появление.назвать(боря, игрок);
            боря.поздороваться(true);
            return;
        }

        // Старое сохранение без записи хозяина: ищем своего Борю во всех мирах.
        BoryaEntity свой = Появление.найтиПоХозяину(сервер, игрок.getUuid());
        if (свой != null) {
            память.владельцы.put(ключ, свой.getUuid().toString());
            память.ждалБорю.remove(ключ);
            память.markDirty();
            return;
        }

        // В аду и Крае Боря не живёт (см. BoryaEntity#canTeleportBetween).
        // Не выдаём там яйцо: иначе копия появится, пока настоящий Боря ждёт
        // в незагруженном чанке верхнего мира.
        if (!ДругойМир.верхний((World)мир)) {
            return;
        }

        // Вместо авто-спавна игрок получает яйцо и решает сам — нужен Боря или нет.
        ItemStack яйцо = new ItemStack((ItemConvertible)net.donila.friend.item.ModItems.BORYA_EGG);
        if (!игрок.getInventory().contains(яйцо)) {
            игрок.getInventory().insertStack(яйцо);
            игрок.sendMessage((net.minecraft.text.Text)net.minecraft.text.Text.literal(net.donila.friend.talk.Язык.т("Боря: решишь позвать меня — используй яйцо Бори.")), false);
            McFriend.LOGGER.info("Боря: выдано яйцо игроку {}", игрок.getName().getString());
        }
    }

    /**
     * Позвать Борю обратно, если он «ушёл навсегда». Снимает флаг ухода и
     * выдаёт/спавнит Борю рядом с игроком. Возвращает null, если позвать
     * некого (уже есть живой Боря) или мир не тот.
     */
    public static BoryaEntity вернуть(ServerPlayerEntity игрок) {
        if (игрок == null || игрок.isSpectator()) {
            return null;
        }
        MinecraftServer сервер = игрок.getServer();
        if (сервер == null) {
            return null;
        }
        ServerWorld мир = игрок.getServerWorld();
        // В аду и Крае Боря не живёт: там его не спавним, иначе появится копия,
        // пока настоящий ждёт в незагруженном чанке верхнего мира.
        if (!ДругойМир.верхний((World)мир)) {
            return null;
        }
        Появление память = Появление.память(сервер);
        String ключ = игрок.getUuid().toString();
        String известный = память.владельцы.get(ключ);
        BoryaEntity живой = Появление.найтиПоХозяину(сервер, игрок.getUuid());
        if (живой == null && известный != null) {
            живой = Появление.найти(сервер, известный);
            if (живой == null) {
                // Живой Боря в незагруженном чанке: не создаём копию, пока
                // его чанк не разбудится. Устаревшую запись снимаем.
                UUID uuid = Появление.разобратьUuid(известный);
                if (uuid != null && OwnLoading.помнит(сервер, uuid)) {
                    return null;
                }
                память.владельцы.remove(ключ);
                память.ждалБорю.remove(ключ);
                память.markDirty();
                известный = null;
            }
        }
        if (живой != null) {
            Появление.закрепить(живой, игрок);
            return живой;
        }
        // Флаг ухода общий на мир. Раньше его сбрасывал и нового Борю получал
        // любой игрок: чужой уход отменялся, Бори плодились бесплатно.
        // Теперь: свой прежний Боря в учёте, оператор — или своё яйцо Бори
        // (тратится, как обычный призыв).
        boolean свойБыл = известный != null;
        boolean оператор = сервер.getPlayerManager().isOperator(игрок.getGameProfile());
        ItemStack яйцо = new ItemStack((ItemConvertible)net.donila.friend.item.ModItems.BORYA_EGG);
        boolean естьЯйцо = игрок.getInventory().contains(яйцо);
        if (!свойБыл && !оператор && !естьЯйцо) {
            return null;
        }
        Уход.вернуть(мир);
        if (!свойБыл && !оператор) {
            Появление.забратьЯйцо(игрок);
        }
        BoryaEntity боря = Появление.появиться(игрок);
        if (боря == null) {
            return null;
        }
        Появление.закрепить(боря, игрок);
        боря.поздороваться(true);
        return боря;
    }

    private static void забратьЯйцо(ServerPlayerEntity игрок) {
        for (int i = 0; i < игрок.getInventory().size(); ++i) {
            ItemStack стек = игрок.getInventory().getStack(i);
            if (!стек.isOf(net.donila.friend.item.ModItems.BORYA_EGG)) continue;
            стек.decrement(1);
            return;
        }
    }

    /**
     * Боря удалён без обычной смерти (настоящая смерть, /kill, уход навсегда
     * или появление в чужом измерении). Снимаем запись «у игрока есть Боря»,
     * иначе яйцо навсегда отвечает «Боря уже с тобой», хотя сущности в мире
     * нет, и нового Борю можно получить только перезаходом в мир.
     */
    public static void забыть(BoryaEntity боря) {
        MinecraftServer сервер = боря.getServer();
        if (сервер == null) {
            return;
        }
        Появление память = Появление.память(сервер);
        String uuid = боря.getUuid().toString();
        boolean изменено = память.владельцы.entrySet().removeIf(запись -> uuid.equals(запись.getValue()));
        if (боря.хозяин() != null) {
            String хозяин = боря.хозяин().toString();
            if (uuid.equals(память.владельцы.get(хозяин))) {
                память.владельцы.remove(хозяин);
                изменено = true;
            }
            if (память.ждалБорю.remove(хозяин) != null) {
                изменено = true;
            }
        }
        if (изменено) {
            память.markDirty();
            McFriend.LOGGER.info("Боря: запись хозяина снята ({})", uuid);
            Появление.обновитьИмена(сервер);
        }
    }

    public static void закрепить(BoryaEntity боря, ServerPlayerEntity игрок) {
        боря.хозяин(игрок.getUuid());
        Появление память = Появление.память(игрок.getServer());
        память.владельцы.put(игрок.getUuid().toString(), боря.getUuid().toString());
        память.ждалБорю.remove(игрок.getUuid().toString());
        память.markDirty();
        Появление.назвать(боря, игрок);
        OwnLoading.держать(боря);
        // Появился ещё один Боря — у остальных тоже может включиться ник.
        Появление.обновитьИмена(игрок.getServer());
    }

    static void назвать(BoryaEntity боря, ServerPlayerEntity игрок) {
        // В одиночке и на сервере с одним Борей ник хозяина не нужен:
        // надпись «Боря · ник» висит над котом без смысла (issue #7).
        if (!Появление.показыватьХозяина(игрок.getServer())) {
            боря.setCustomName(null);
            боря.setCustomNameVisible(false);
            return;
        }
        net.minecraft.util.Formatting[] цвета = new net.minecraft.util.Formatting[]{
            net.minecraft.util.Formatting.GOLD, net.minecraft.util.Formatting.YELLOW,
            net.minecraft.util.Formatting.GREEN, net.minecraft.util.Formatting.AQUA,
            net.minecraft.util.Formatting.LIGHT_PURPLE, net.minecraft.util.Formatting.RED,
            net.minecraft.util.Formatting.BLUE, net.minecraft.util.Formatting.DARK_GREEN};
        net.minecraft.util.Formatting цвет = цвета[Math.abs(игрок.getUuid().hashCode()) % цвета.length];
        net.minecraft.text.Text имя = net.minecraft.text.Text.literal(net.donila.friend.talk.Язык.т("Боря") + " · " + игрок.getName().getString())
            .copy().withColor(цвет.getColorValue().intValue());
        боря.setCustomName(имя);
        боря.setCustomNameVisible(true);
        McFriend.LOGGER.info("Боря: закреплён за {} ({})", игрок.getName().getString(), имя.getString());
    }

    private static boolean показыватьХозяина(MinecraftServer сервер) {
        if (сервер == null) {
            return false;
        }
        // На выделенном сервере Борь несколько и хозяин в надписи полезен.
        if (сервер.isDedicated()) {
            return true;
        }
        // В одиночке/на LAN — только если Боря не один.
        return Появление.память(сервер).владельцы.size() > 1;
    }

    /** Пересчитать надписи, когда игрок зашёл/вышел или появился ещё один Боря. */
    public static void обновитьИмена(MinecraftServer сервер) {
        if (сервер == null) {
            return;
        }
        for (ServerWorld мир : сервер.getWorlds()) {
            for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive())) {
                UUID хозяин = боря.хозяин();
                if (хозяин == null) {
                    continue;
                }
                ServerPlayerEntity игрок = сервер.getPlayerManager().getPlayer(хозяин);
                if (игрок != null) {
                    Появление.назвать(боря, игрок);
                }
            }
        }
    }

    public static BoryaEntity появиться(ServerPlayerEntity игрок) {
        ServerWorld мир = игрок.getServerWorld();
        if (!ДругойМир.верхний((World)мир)) {
            McFriend.LOGGER.info("Боря: в {} не появляюсь — только в обычном мире", мир.getRegistryKey().getValue().getPath());
            return null;
        }
        if (Уход.ушёл((World)мир)) {
            McFriend.LOGGER.info("Боря: ушёл из этого мира навсегда — не появляюсь");
            return null;
        }
        BoryaEntity боря = (BoryaEntity)ModEntities.BORYA.create((World)мир);
        if (боря == null) {
            return null;
        }
        // Раньше Боря появлялся с двумя стаками земли «на постройки». Игрок
        // видел бесплатные блоки в инвентаре и жаловался, что Боря строит
        // мосты из них на воде. Материалы он должен добывать/просить сам.
        боря.bag().setStack(27, КиркаХозяйки.новая());
        BlockPos я = игрок.getBlockPos();
        // Сначала ищем ближайшее место в шаге-трёх от игрока, затем — вплотную
        // или под ногами. В тесной шахте старый поиск (кольцо 2–4) не находил
        // места и мог оставить Борю в стене/за спиной.
        BlockPos место = Spots.near((BlockView)мир, Spots.of((World)мир), я, 1, 3, 3, 2, я, боря.getHeight());
        if (место == null) {
            место = Spots.near((BlockView)мир, Spots.of((World)мир), я, 0, 1, 2, 1, я, боря.getHeight());
        }
        Vec3d где = Vec3d.ofBottomCenter((Vec3i)(место != null ? место : я));
        float поворот = (float)(Math.atan2(игрок.getZ() - где.z, игрок.getX() - где.x) * 180.0 / Math.PI) - 90.0f;
        боря.refreshPositionAndAngles(где.x, где.y, где.z, поворот, 0.0f);
        боря.setHeadYaw(поворот);
        боря.initialize((ServerWorldAccess)мир, мир.getLocalDifficulty(боря.getBlockPos()), SpawnReason.COMMAND, null);
        if (!мир.spawnEntity((Entity)боря)) {
            McFriend.LOGGER.warn("Боря: мир не принял новую сущность рядом с {} ({})", игрок.getName().getString(), где);
            боря.discard();
            return null;
        }
        McFriend.LOGGER.info("Боря: новый мир — появился рядом с тобой, {}", боря.getBlockPos().toShortString());
        return боря;
    }

    static {
        СТЕНД = System.getProperty("fabric-api.gametest") != null;
        ЗАГРУЖЕНЫ = ConcurrentHashMap.newKeySet();
    }
}

