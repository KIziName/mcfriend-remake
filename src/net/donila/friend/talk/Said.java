/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.talk;

import java.util.LinkedHashMap;
import java.util.Map;
import net.donila.friend.talk.Lines;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.util.Identifier;

public final class Said {
    public static final long МОЛЧАТЬ = 36000L;
    public static final long МОЛЧАТЬ_СО_СТРАХУ = 1200L;
    public static final long МОЛЧАТЬ_НА_ВЗГЛЯД = 1200L;
    public static final long МОЛЧАТЬ_У_ВОДЫ = 6000L;
    public static final long МОЛЧАТЬ_ДОЖДЬ_НАЧАЛСЯ = 6000L;
    public static final long МОЛЧАТЬ_ДОЖДЬ = 2400L;
    public static final long МОЛЧАТЬ_ДОЖДЬ_КОНЧИЛСЯ = 1200L;
    public static final long МОЛЧАТЬ_СНЕГ = 6000L;
    public static final long МОЛЧАТЬ_НОЧЬ = 6000L;
    public static final long ПАУЗА_БОЯ = 200L;
    public static final long ПАУЗА_ДРАКИ = 100L;
    private final Map<Identifier, Long> когда = new LinkedHashMap<Identifier, Long>();
    private long бой = -4611686018427387904L;
    private boolean молчит;

    public static long срок(Identifier вид) {
        if (Lines.БОЙ.contains(вид)) {
            if (Lines.БОЙ_СЗАДИ.equals(вид) || Lines.БОЙ_КРИПЕР.equals(вид)) {
                return 200L;
            }
            if (Lines.БОЙ_ЗАМЕТИЛ.equals(вид)) {
                return 3600L;
            }
            if (Lines.БОЙ_РАНЕН.equals(вид) || Lines.БОЙ_НА_СТОЛБЕ.equals(вид)) {
                return 1200L;
            }
            if (Lines.БОЙ_НЕ_ЛЕЧЬ.equals(вид)) {
                return 6000L;
            }
            if (Lines.БОЙ_ПО_ДОРОГЕ.equals(вид)) {
                return 1800L;
            }
            if (Lines.БОЙ_ОПАСНО.equals(вид) || Lines.БОЙ_ПРОВОДИ.equals(вид) || Lines.БОЙ_НЕ_ПРОВОДИЛ.equals(вид) || Lines.БОЙ_ПОШЛИ.equals(вид) || Lines.БОЙ_ДОШЛИ.equals(вид) || Lines.БОЙ_НЕ_ТУДА.equals(вид) || Lines.БОЙ_УТРО.equals(вид) || Lines.БОЙ_С_ТОБОЙ.equals(вид) || Lines.БОЙ_ПРОВОДИ_СНОВА.equals(вид) || Lines.БОЙ_БРОСИЛ.equals(вид) || Lines.БОЙ_С_ТОБОЙ_СНОВА.equals(вид) || Lines.БОЙ_ДАЛЬШЕ_САМ.equals(вид) || Lines.БОЙ_Я_ТУТ.equals(вид) || Lines.БОЙ_ОН_ТУТ.equals(вид) || Lines.БОЙ_НЕ_УХОДИ.equals(вид) || Lines.БОЙ_ВЫЛЕЗ.equals(вид)) {
                return 20L;
            }
            return 600L;
        }
        if (Lines.ЛОПАТА_НЕ_УМЕЮ.equals(вид)) {
            return 600L;
        }
        if (Lines.ЕДА.contains(вид)) {
            return 20L;
        }
        if (Lines.НАЙДИ.contains(вид) || Lines.ЕДА_ТЫ_ЕШЬ.equals(вид) || Lines.ЕДА_ЗОЛОТО_ВМЕСТО.equals(вид)) {
            return 20L;
        }
        if (Lines.ЕДА_БЕЗ_ПРОСЬБЫ.equals(вид) || Lines.ЕДА_БЕЗ_ПРОСЬБЫ_МНОГО.equals(вид)) {
            return 600L;
        }
        if (Lines.ЦВЕТЫ.contains(вид)) {
            return 20L;
        }
        if (Lines.ПОДАРКИ.contains(вид)) {
            return 20L;
        }
        if (Lines.ШАХТА_БЕЗ_СИЛ.equals(вид) || Lines.ШАХТА_УСТАЛ.equals(вид)) {
            return 2400L;
        }
        if (Lines.ШАХТА.contains(вид)) {
            return 20L;
        }
        if (Lines.ГОРИТ.equals(вид)) {
            return 200L;
        }
        if (Lines.БЛОКИ.contains(вид)) {
            return 20L;
        }
        if (Lines.САЖЕНЦЫ_СПАСИБО.equals(вид) || Lines.САЖЕНЦЫ_МНОГО.equals(вид)) {
            return 20L;
        }
        if (Lines.ИНСТР_СДЕЛАЛ.equals(вид) || Lines.КАМЕНЬ_СДЕЛАЛ.equals(вид) || Lines.ЖЕЛЕЗО_СДЕЛАЛ.equals(вид)) {
            return 1200L;
        }
        if (Lines.ИНСТРУМЕНТЫ_САМ.contains(вид) || Lines.КАМЕНЬ_САМ.contains(вид) || Lines.ЖЕЛЕЗО_САМ.contains(вид)) {
            return 20L;
        }
        if (Lines.ИНВЕНТАРЬ.contains(вид)) {
            return 20L;
        }
        if (Lines.ДРОВА.contains(вид)) {
            return Lines.ДРОВА_НОЧЬЮ.equals(вид) ? 6000L : 20L;
        }
        if (Lines.дождь(вид)) {
            if (Lines.ДОЖДЬ_НАЧАЛСЯ.equals(вид)) {
                return 6000L;
            }
            if (Lines.ДОЖДЬ_КОНЧИЛСЯ.equals(вид)) {
                return 1200L;
            }
            return Lines.СНЕГ.equals(вид) ? 6000L : 2400L;
        }
        if (Lines.УСТАВИЛСЯ.equals(вид)) {
            return 1200L;
        }
        if (Lines.УСТАЛ.equals(вид)) {
            return 3600L;
        }
        if (Lines.ЖДУ_НОЧИ.equals(вид) || Lines.УСТАЛ_ЗА_ТОБОЙ.equals(вид)) {
            return 6000L;
        }
        if (Lines.БЕЗ_СИЛ.equals(вид)) {
            return 2400L;
        }
        if (Lines.УДАРИЛИ_СОННОГО.equals(вид) || Lines.ДАЛ_СДАЧИ.equals(вид) || Lines.НЕ_ДОГНАЛ.equals(вид) || Lines.ОТСТАЛ.equals(вид) || Lines.ЗАМУРОВАН_ЗАЧЕМ.equals(вид) || Lines.ЗАМУРОВАН_ЛОМАЮ.equals(вид) || Lines.ЗАМУРОВАН_УКРЫТИЕ.equals(вид) || Lines.ЗАМУРОВАН_ПРЕДУПРЕЖДАЮ.equals(вид) || Lines.ЗАМУРОВАН_УХОЖУ.equals(вид) || Lines.ВОДА_СТОЛКНУЛ.equals(вид) || Lines.ЦЕННОЕ.equals(вид) || Lines.ДОЛГИЙ_БЕГ.equals(вид)) {
            return 20L;
        }
        if (Lines.CREATE.contains(вид)) {
            return 2400L;
        }
        if (Lines.SMART_NPC.contains(вид)) {
            return 2400L;
        }
        if (Lines.НЕ_ПОЙДУ.equals(вид) || Lines.РАЗБУДИЛ.equals(вид) || Lines.ОЧНУЛСЯ.equals(вид) || Lines.ПАДАЮ.equals(вид) || Lines.КРОВАТЬ_ЗАНЯЛ.equals(вид) || Lines.УСТУПИЛ.equals(вид) || Lines.ИДУ_ЗА_ТОБОЙ.equals(вид) || Lines.ЗЛЮСЬ.equals(вид) || Lines.ЗАМУРОВАН_ЗЛЮСЬ.equals(вид) || Lines.ЗАМУРОВАН_ДРОВА_ЗЛЮСЬ.equals(вид) || Lines.ДОБЫЧА_ЗЛЮСЬ.equals(вид) || Lines.ДОБЫЧА_ДРОВА_ЗЛЮСЬ.equals(вид) || Lines.ВОДА_ЗЛЮСЬ.equals(вид) || Lines.ВОДА_ДРОВА_ЗЛЮСЬ.equals(вид) || Lines.ПЕЧКА_ЗЛЮСЬ.equals(вид) || Lines.ПЕЧКА_ДРОВА_ЗЛЮСЬ.equals(вид) || Lines.НОВАЯ_КРОВАТЬ.equals(вид) || Lines.КРОВАТЬ_СМЕНИЛАСЬ_В_ПУТИ.equals(вид) || Lines.КРОВАТЬ_УЖЕ_НЕ_МОЯ.equals(вид) || Lines.НЕСУ_А_ТЫ_ЗОВЁШЬ.equals(вид)) {
            return 600L;
        }
        if (Lines.СПЛЮ_ДНЁМ.equals(вид) || Lines.НЕТ_КРОВАТИ.equals(вид) || Lines.НЕТ_ДОМА.equals(вид) || Lines.СПАТЬ_ПОД_ДОЖДЁМ.equals(вид) || Lines.КРОВАТЬ_СЛОМАЛИ.equals(вид) || Lines.МОКНУ.equals(вид) || Lines.МОКНУ_БЕЗ_СИЛ.equals(вид) || Lines.КРОВАТЬ_НЕ_ПРОЙТИ.equals(вид) || Lines.НЕСУ_КРОВАТЬ.equals(вид)) {
            return 6000L;
        }
        if (Lines.В_ВОДЕ_БЕЗ_СИЛ.equals(вид)) {
            return 1200L;
        }
        if (Lines.БОЙ_ПРОСИТСЯ_НОЧЬЮ.equals(вид) || Lines.БОЙ_ХОТЕЛ_ДРАТЬСЯ.equals(вид)) {
            return 6000L;
        }
        if (Lines.СПОКОЙНОЙ_НОЧИ.equals(вид) || Lines.ВСТАЛ_ЗА_ТОБОЙ.equals(вид) || Lines.ГРОЗА_ДНЁМ.equals(вид) || Lines.ДВОЙНАЯ.equals(вид) || Lines.ИДУ_СПАТЬ.equals(вид) || Lines.УТРО.equals(вид) || Lines.НЕ_ВЫСПАЛСЯ.equals(вид) || Lines.ПРОМОК_ВО_СНЕ.equals(вид)) {
            return 6000L;
        }
        if (Lines.вода(вид)) {
            return 6000L;
        }
        if (Lines.грохот(вид)) {
            return 1200L;
        }
        return Lines.боится(вид) ? 1200L : 36000L;
    }

    public boolean паузаБоя(long сейчас) {
        return сейчас - this.бой < 200L;
    }

    public boolean паузаДраки(long сейчас) {
        return сейчас - this.бой < 100L;
    }

    public void сказалВБою(long сейчас) {
        this.бой = сейчас;
    }

    public boolean можно(Identifier вид, long сейчас) {
        Long было = this.когда.get(вид);
        return было == null || сейчас - было >= Said.срок(вид);
    }

    public void молчит(boolean да) {
        this.молчит = да;
    }

    public void сказал(Identifier вид, long сейчас) {
        if (this.молчит) {
            return;
        }
        this.когда.put(вид, сейчас);
    }

    public void было(Identifier вид, long сейчас) {
        this.когда.put(вид, сейчас);
    }

    public long ждать(Identifier вид, long сейчас) {
        Long было = this.когда.get(вид);
        if (было == null) {
            return 0L;
        }
        return Math.max(0L, Said.срок(вид) - (сейчас - было));
    }

    public void забыть(Identifier вид) {
        this.когда.remove(вид);
    }

    public void забыть() {
        this.когда.clear();
        this.бой = -4611686018427387904L;
    }

    public void save(NbtCompound tag) {
        NbtCompound когда = new NbtCompound();
        for (Map.Entry<Identifier, Long> одно : this.когда.entrySet()) {
            когда.putLong(одно.getKey().toString(), одно.getValue().longValue());
        }
        tag.put("Молчание", (NbtElement)когда);
    }

    public void load(NbtCompound tag, long сейчас) {
        this.когда.clear();
        NbtCompound когда = tag.getCompound("Молчание");
        for (String вид : когда.getKeys()) {
            Identifier кто = Identifier.tryParse((String)вид);
            if (кто == null) continue;
            this.когда.put(кто, Math.min(когда.getLong(вид), сейчас));
        }
    }
}

