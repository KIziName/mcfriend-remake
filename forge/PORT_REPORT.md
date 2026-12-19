# Отчёт: Forge-порт «Бори» через bytecode-remap + шимы

## Результат сборки (1.5.35)

```
cd forge && ./gradlew build
-> forge/build/libs/mcfriend-forge-1.5.35.jar  (~5,0 МБ, 847 классов)
```

Проверка JAR:

```
unzip -l forge/build/libs/mcfriend-forge-1.5.35.jar | grep -c '\.class'  -> 847
unzip -t  forge/build/libs/mcfriend-forge-1.5.35.jar                     -> OK
```

В JAR входит вся игровая логика из корневого `src/` (Yarn → Mojang remap),
шимы `net.fabricmc.*` и `@Mod`-точка входа
`net.donila.friend.forge.McFriendForge`.

## Механизм

1. `./gradlew build` собирает Fabric-JAR.
2. `bash tools/make_named_jar.sh 1.5.35` переводит его intermediary → Yarn named
   и кладёт `forge/tools/mcfriend-1.5.35-named.jar` и
   `neoforge/tools/mcfriend-1.5.35-named.jar` (файлы в `.gitignore`).
3. `mappings`/`stubs` восстанавливаются генераторами:
   - `neoforge/tools/make_mappings.py` — Yarn named → Mojang (полная карта
     классов, методов и полей; исходники — Loom `mappings.tiny` + `client.txt`);
   - `neoforge/tools/minecraft-named-stubs-1.21.1.jar` — named-Minecraft-JAR
     для classpath tiny-remapper (берётся из кэша Loom).
4. `gradle:remapGame` — `tiny-remapper` (named → mojang) с `--mixin`.
5. `gradle:compileJava` компилирует шимы против переименованной логики;
   `jar` упаковывает и шимы, и переименованную игровую логику.
6. Forge-шимы: `FMLPaths`/`FMLEnvironment`, `MinecraftForge.EVENT_BUS`,
   `RegisterCommandsEvent`, `TickEvent`, `PlayerInteractEvent`, `BlockEvent`,
   `DeferredRegister`-мост, `SimpleChannel` вместо Fabric networking.

### Что исправлено в генераторе карты (1.5.33+)

- `1.5.35` (#78): fallback `NAME_MAP` срабатывал и тогда, когда Mojang-имя
  метода/поля совпадало с obf-именем (`get`, `add`, `of`, `create` и др.).
  Из-за этого `DefaultedList.get(int)` переименовывался в
  `NonNullList.getValue(int)` и порт падал при первом тике Бори. Теперь
  fallback только при `official_name is None`; общая карта
  `neoforge/tools/yarn-to-mojang.tiny` перегенерирована.

- `make_mappings.py` понимал только методы с номерами строк (`12:13:name`)
  и пропускал абстрактные/интерфейсные методы без номеров — теперь метод
  определяется по наличию `(`.
- В дескрипторе методов параметры склеивались через запятую
  (`(Lfoo;,I)V` вместо `(Lfoo;I)V`) — из-за этого методы с 2+ аргументами не
  матчились, а в байткоде оставались Yarn-имена (`getTicks`, `getOverworld`,
  `getPlayerManager`, `syncWorldEvent` → падения `NoSuchMethodError` и
  `@Inject target not found`). Теперь JVM-дескриптор собирается без запятых.
- Классы Mojang, у которых obf-имя содержит точки (например
  `net.minecraft.server.MinecraftServer`), нормализуются в `/` — иначе их
  методы не находились в карте.
- `getStill` → `getSource` (раньше ошибочно → `getFlowing` и конфликт
  `Unfixable conflicts` в tiny-remapper).

## Проверка на выделенном сервере Forge 1.21.1-52.1.21

Проверен **итоговый production-JAR** на настоящем установленном сервере
(`/tmp/opencode/forge-server`, Forge installer 1.21.1-52.1.21, Java 21.0.5):

- мод загружен: `Боря: инициализация Forge-порта`, `Мод готов: environment=server`;
- канал зарегистрирован: `Forge-канал зарегистрирован, payload=25`;
- игровая логика инициализирована: `игровая логика Fabric (полная классов)
  инициализирована`, реестры корректно разморожены/заморожены;
- сервер дошёл до `Done (24.602s)!` и отработал ~1 минуту без
  `NoSuchMethodError`/`NoClassDefFoundError` и без падений тиков.

## Честный список пробелов

1. **Клиентский рантайм Forge не проверялся** — тестировался выделенный сервер;
   клиентские рендеры/миксины/окно Бори требуют отдельного запуска.
2. `forge/build.gradle` в dev-режиме (`./gradlew runServer` из исходников) на
   кириллическом пути падает с `Bad escape` (баг Forge/ForgeGradle); тест
   выполнялся на ASCII-пути и на production-JAR.
3. В dev-режиме Forge грузит мод как каталог `build/resources/main`, поэтому
   `./gradlew runServer` без установленного JAR может не увидеть классы
   игровой логики — для проверки используйте собранный JAR в `mods/`.
4. Сборка под 1.21.11 не ведётся (см. `PORT_PLAN.md`).

## Итог

- **Сборка:** зелёная (`BUILD SUCCESSFUL`), JAR целый, 847 классов.
- **Выделенный сервер Forge 1.21.1:** мод инициализируется и тикает без ошибок.
- **Клиент:** не проверялся в этой итерации.
