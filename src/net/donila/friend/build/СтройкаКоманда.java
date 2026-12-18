package net.donila.friend.build;

import java.util.Map;
import java.util.UUID;
import net.donila.friend.compat.Compat;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Команда заказа постройки: /строй ферма|ферму|фарма|дом|торг, /строй стоп. */
public final class СтройкаКоманда {
    private СтройкаКоманда() {
    }

    public static void register() {
        // Вид постройки — литералы, а не StringArgumentType.word(): Brigadier
        // читает word() только из [0-9A-Za-z_.+-], поэтому кириллическое
        // «/строй дом» падало с «Ожидался пробел, разделяющий аргументы».
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) ->
            dispatcher.register(CommandManager.literal("строй")
                .then(CommandManager.literal("дом")
                    .executes(c -> СтройкаКоманда.заказать(c.getSource(), "дом")))
                .then(CommandManager.literal("торг")
                    .executes(c -> СтройкаКоманда.заказать(c.getSource(), "торг")))
                .then(CommandManager.literal("фарма")
                    .executes(c -> СтройкаКоманда.заказать(c.getSource(), "фарма")))
                .then(CommandManager.literal("ферма")
                    .executes(c -> СтройкаКоманда.заказать(c.getSource(), "фарма")))
                .then(CommandManager.literal("ферму")
                    .executes(c -> СтройкаКоманда.заказать(c.getSource(), "фарма")))
                .then(CommandManager.literal("стоп")
                    .executes(c -> СтройкаКоманда.заказать(c.getSource(), "стоп")))));
    }

    private static int заказать(ServerCommandSource источник, String слово) {
        ServerWorld мир = источник.getWorld();
        PlayerEntity игрок = источник.getPlayer();
        if (игрок == null) {
            источник.sendMessage(Text.literal(net.donila.friend.talk.Язык.т("Команду можно вызвать только в игре.")));
            return 0;
        }
        if ("стоп".equalsIgnoreCase(слово)) {
            for (BoryaEntity боря : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive() && б.хозяин() != null && б.хозяин().equals(игрок.getUuid()))) {
                боря.стройки().clear();
                боря.stop();
            }
            источник.sendMessage(Text.literal(net.donila.friend.talk.Язык.т("Боря больше не строит.")));
            return 1;
        }
        Чертёж.Вид вид = Чертёж.Вид.из(слово);
        if (вид == null) {
            источник.sendMessage(Text.literal(net.donila.friend.talk.Язык.т("Такого чертежа нет: ферма (фарма), дом или торг.")));
            return 0;
        }
        BoryaEntity боря = СтройкаКоманда.свой(мир, игрок.getUuid());
        if (боря == null) {
            источник.sendMessage(Text.literal(net.donila.friend.talk.Язык.т("Рядом нет твоего Бори.")));
            return 0;
        }
        if (боря.стройки().первый() != null) {
            источник.sendMessage(Text.literal(net.donila.friend.talk.Язык.т("Боря ещё достраивает прошлую постройку. '/строй стоп' — отменить.")));
            return 0;
        }
        Чертёж чертёж = Чертёж.of(вид);
        BlockPos сундук = СтройкаКоманда.сундук(мир, игрок.getBlockPos(), чертёж);
        if (сундук == null) {
            источник.sendMessage(Text.literal(net.donila.friend.talk.Язык.т("Положи рядом сундук с материалами (в радиусе 10 блоков). Нужно для «") + net.donila.friend.talk.Язык.т(вид.ключ) + net.donila.friend.talk.Язык.т("»: ") + СтройкаКоманда.материалы(чертёж)));
            return 0;
        }
        // Без .up(): чертёж начинается с уровня ног игрока. Раньше вся
        // постройка уезжала на один блок вверх — это и видел репортёр.
        // Площадку ищем рядом: сундук с материалами часто стоит прямо в
        // будущей постройке, и старая проверка «в лоб» отвечала «место
        // занято» даже посреди чистого поля (issue #5).
        BlockPos место = СтройкаКоманда.площадка(мир, игрок, чертёж);
        if (место == null) {
            источник.sendMessage(Text.literal(net.donila.friend.talk.Язык.т("Место занято — выбери площадку почище.")));
            return 0;
        }
        // Снимаем прежний приказ «встань туда»: иначе Боря остаётся ordered
        // и вообще не берётся за задачи, пока приказ не закончится.
        боря.stop();
        боря.стройки().заказать(new Проект(вид, место, сундук, игрок.getUuid()));
        источник.sendMessage(Text.literal(net.donila.friend.talk.Язык.т("Боря начал строить: ") + net.donila.friend.talk.Язык.т(вид.ключ) + net.donila.friend.talk.Язык.т(". Нужно: ") + СтройкаКоманда.материалы(чертёж) + net.donila.friend.talk.Язык.т(". Материалы берёт из сундука.")));
        return 1;
    }

    /** Список материалов чертежа — чтобы игрок заранее знал, что класть в сундук. */
    private static String материалы(Чертёж чертёж) {
        StringBuilder список = new StringBuilder();
        for (Map.Entry<Item, Integer> пара : чертёж.цена().entrySet()) {
            if (список.length() > 0) {
                список.append(", ");
            }
            список.append(пара.getKey().getName().getString()).append(" ×").append(пара.getValue());
        }
        return список.length() == 0 ? net.donila.friend.talk.Язык.т("ничего") : список.toString();
    }

    /** Ищет рядом с игроком площадку, где чертёж не заденет дом или сундук. */
    private static BlockPos площадка(ServerWorld мир, PlayerEntity игрок, Чертёж чертёж) {
        BlockPos ноги = игрок.getBlockPos();
        Direction лицом = игрок.getHorizontalFacing();
        Direction[] стороны = {лицом, лицом.rotateYCounterclockwise(), лицом.rotateYClockwise(), лицом.getOpposite()};
        for (int даль = 4; даль <= 10; ++даль) {
            for (Direction сторона : стороны) {
                BlockPos центр = ноги.offset(сторона, даль);
                if (СтройкаКоманда.свободно(мир, центр, чертёж)) {
                    return центр;
                }
            }
        }
        return null;
    }

    private static boolean свободно(ServerWorld мир, BlockPos центр, Чертёж чертёж) {
        if (!мир.getBlockState(центр.down()).isSolidBlock(мир, центр.down())) {
            return false;
        }
        for (Чертёж.Элемент э : чертёж.элементы()) {
            BlockPos где = центр.add(э.смещение());
            if (Compat.smartNpcОхраняемыйБлок(мир, где)) {
                return false;
            }
            BlockState состояние = мир.getBlockState(где);
            if (состояние.isAir() || состояние.isReplaceable()) {
                continue;
            }
            // Нижний слой — пол/грядки: он может заменить природную землю,
            // иначе /строй отказывался работать на обычном лугу.
            if (э.y() == 0 && СтройкаКоманда.природное(состояние)) {
                continue;
            }
            return false;
        }
        return true;
    }

    private static boolean природное(BlockState состояние) {
        return состояние.isOf(Blocks.DIRT)
            || состояние.isOf(Blocks.GRASS_BLOCK)
            || состояние.isOf(Blocks.COARSE_DIRT)
            || состояние.isOf(Blocks.PODZOL)
            || состояние.isOf(Blocks.MYCELIUM)
            || состояние.isOf(Blocks.STONE)
            || состояние.isOf(Blocks.SAND)
            || состояние.isOf(Blocks.GRAVEL)
            || состояние.isOf(Blocks.CLAY)
            || состояние.isOf(Blocks.SNOW_BLOCK)
            || состояние.isOf(Blocks.FARMLAND)
            || состояние.isOf(Blocks.DIRT_PATH);
    }

    private static BoryaEntity свой(ServerWorld мир, UUID ids) {
        for (BoryaEntity б : мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive() && ids.equals(б.хозяин()))) {
            return б;
        }
        return null;
    }

    private static BlockPos сундук(ServerWorld мир, BlockPos центр, Чертёж чертёж) {
        BlockPos ближайший = null;
        double ближайшее = Double.MAX_VALUE;
        BlockPos сМатериалами = null;
        int лучшаяПольза = 0;
        double лучшееРасстояние = Double.MAX_VALUE;
        for (BlockPos где : BlockPos.iterate(центр.getX() - 10, центр.getY() - 5, центр.getZ() - 10, центр.getX() + 10, центр.getY() + 5, центр.getZ() + 10)) {
            if (!мир.isChunkLoaded(где.getX() >> 4, где.getZ() >> 4)) {
                continue;
            }
            if (Compat.smartNpcОхраняемыйБлок(мир, где)) {
                continue;
            }
            BlockState состояние = мир.getBlockState(где);
            net.minecraft.block.Block блок = состояние.getBlock();
            if (!(блок instanceof ChestBlock) && !(блок instanceof BarrelBlock)
                && !Compat.createХранилищеБлок(состояние)) {
                continue;
            }
            Inventory ящик = Box.at(мир, где);
            if (ящик == null) {
                continue;
            }
            double d = где.getSquaredDistance(центр);
            if (d < ближайшее) {
                ближайшее = d;
                ближайший = где;
            }
            // Раньше брался просто ближайший сундук. Если рядом стоял пустой
            // декоративный сундук, Боря говорил «сундук пуст», хотя материалы
            // лежали в соседнем (issue #5). Теперь выбираем тот, где реально
            // есть больше всего нужных блоков.
            int польза = 0;
            for (Map.Entry<Item, Integer> пара : чертёж.цена().entrySet()) {
                польза += Math.min(Box.count(ящик, с -> с.getItem() == пара.getKey()), пара.getValue());
            }
            if (польза > 0 && (польза > лучшаяПольза || (польза == лучшаяПольза && d < лучшееРасстояние))) {
                лучшаяПольза = польза;
                лучшееРасстояние = d;
                сМатериалами = где;
            }
        }
        return сМатериалами != null ? сМатериалами : ближайший;
    }
}
