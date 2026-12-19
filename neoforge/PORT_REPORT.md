# Отчёт: NeoForge-порт «Бори»

## Состояние сборки (1.5.35)

```
./gradlew -p neoforge build   -> BUILD SUCCESSFUL
neoforge/build/libs/mcfriend-neoforge-1.5.35.jar — ~5,0 МБ, 849 классов
```

Проверка JAR:

```
unzip -l neoforge/build/libs/mcfriend-neoforge-1.5.35.jar | grep -c '\.class' -> 849
unzip -t  neoforge/build/libs/mcfriend-neoforge-1.5.35.jar                     -> OK
```

В JAR входит вся игровая логика Fabric-версии (remap Yarn → Mojang через
`tiny-remapper` + `RefFixer`), все задачи, диалоги, move/home/skills/client и
шимы `net.fabricmc.*` поверх NeoForge (после `RelocateFabric` — в
`net/donila/friend/neoforge/shim/fabricmc/`).

## Как собрать

Нужен JDK 21. Gradle 8.14.2 не запускается на JDK 27
(`Unsupported class file major version 71`). Для NeoForm-рантайма проверен
JDK 21.0.5+11; сборка 21.0.13.1 падала в picocli reflection
(`NoClassDefFoundError: java/time/temporil/TemporalAccessor`).

```bash
# 1. Fabric JAR + named-JAR для портов
./gradlew build
bash tools/make_named_jar.sh 1.5.35

# 2. Восстановить сгенерированные карты/стабы (они в .gitignore)
#    YARN  = ~/.gradle/caches/fabric-loom/1.21.1/net.fabricmc.yarn.1_21_1.1.21.1+build.3-v2/mappings.tiny
#    MOJANG = client.txt от Mojang mappings 1.21.1
python3 neoforge/tools/make_mappings.py "$YARN" "$MOJANG" neoforge/tools/yarn-to-mojang.tiny
cp ~/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged/1.21.1-net.fabricmc.yarn.1_21_1.1.21.1+build.3-v2/minecraft-merged-1.21.1-net.fabricmc.yarn.1_21_1.1.21.1+build.3-v2.jar \
   neoforge/tools/minecraft-named-stubs-1.21.1.jar

# 3. Сборка порта
./gradlew -p neoforge build
```

### Исправления генератора карты

- `1.5.35` (#78): fallback `NAME_MAP` применялся не только при отсутствии
  записи в Mojang-маппингах, но и когда имя метода/поля совпадало с
  obf-именем (`get`, `add`, `of`, `create` и др.). Из-за этого
  `DefaultedList.get(int)` превращался в `NonNullList.getValue(int)` и
  NeoForge-порт падал при первом тике Бори. Теперь fallback срабатывает
  только при `official_name is None`.
- `make_mappings.py` теперь распознаёт методы без номеров строк (абстрактные
  методы интерфейсов), собирает JVM-дескриптор без лишних запятых и
  нормализует obf-имена классов с точками (`net.minecraft.server.MinecraftServer`).
  До этого в байткоде оставались Yarn-имена (`getTicks`, `getOverworld`,
  `getPlayerManager`, `syncWorldEvent`) → `NoSuchMethodError` и сломанный
  `@Inject` в `ServerLevelToWindow`.
- `getStill` маппится в `getSource` (а не в `getFlowing`), иначе tiny-remapper
  падал с `Unfixable conflicts`.

## Проверка на выделенном сервере NeoForge 1.21.1

`./gradlew -p neoforge runServer` (NeoForge 21.1.268):

- `Мод готов: environment=server`;
- `Done (20.950s)! For help, type "help"`;
- с установленным **Create 6.0.10 (NeoForge)** мод стартует без ошибок,
  в логе `Боря: совместимость — включена да, чужие моды: create`;
- с настоящим **SmartNpc 2.0.8 (NeoForge)** и Architectury 13.0.12 мод тоже
  стартует без ошибок, в логе `чужие моды: create smart_npc`;
- после исправления карты в логе **нет** `NoSuchMethodError`,
  `NoClassDefFoundError`, ошибок миксинов и падений тиков — сервер отработал
  до таймаута 100 с чисто.

## Честный список пробелов

1. **Клиентский рантайм NeoForge не проверялся** — тестировался выделенный
   сервер; клиентские экраны/рендер/миксины требуют отдельного запуска.
2. В логе dev-сервера встречается предупреждение о `build/remapped/mcfriend-fixed.jar`
   как Fabric-JAR (это внутренний remap-артефакт, не итоговый мод) — на загрузку
   `runServer` это не влияет, но лучше не держать его в mods.
3. Сборка под 1.21.11 не ведётся (см. `PORT_PLAN.md`).

## Итог

- **Сборка:** зелёная, JAR целый, 849 классов.
- **Выделенный сервер NeoForge 1.21.1:** мод загружается и тикает без ошибок.
- **Клиент:** не проверялся в этой итерации.
