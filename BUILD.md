# Сборка мода

Проект настроен на **Fabric Loom 1.11.8**, **Gradle 8.14.2** (wrapper) и **Java 21**.

## Команды

```bash
./gradlew build        # собрать JAR
./gradlew runClient    # запустить dev-клиент Minecraft 1.21.1
```

`runClient` использует «чистые» JVM-аргументы (без костылей лаунчера
`-XX:-UseBASE64Intrinsics`) и `-Xmx2g -XX:-UseCompressedOops` — это проверка
вариантов 3 и 4 после SIGSEGV в G1 (`oop_oop_iterate<narrowOop>`).

Готовый список аргументов для лаунчера — в `jvm-args.txt`.
Главное отличие от текущих: убрать `-XX:-UseBASE64Intrinsics` и
`-XX:+UnlockDiagnosticVMOptions`, добавить `-XX:-UseCompressedOops`,
память снизить с 3 ГБ до 2 ГБ.

Если G1 всё равно падает (`hs_err_pid*.log` со словом `G1CMOopClosure`),
альтернатива — `jvm-args-zgc.txt`: та же память, но сборщик ZGC
вместо G1. Ещё лучше попробовать Java 25 из лаунчера: оба наблюдавшихся
SIGSEGV были на **21.0.13.1** (и системный OpenJDK, и Temurin игры).


Готовый мод: `build/libs/mcfriend-1.5.35.jar`.

## Что где лежит

- `src/` — декомпилированные исходники `net.donila.friend` (подключены как `sourceSets.main.java`).
- `assets/` — ресурсы: `fabric.mod.json`, конфиги микшинов, языки, диалоги, текстуры.
- `build.gradle` — версии Minecraft 1.21.1, Yarn `1.21.1+build.3`, Fabric Loader `0.16.14`, Fabric API `0.116.18+1.21.1`.
- `gradle.properties` — память и `-Xshare:off` (без этого JDK 21 в этом окружении падал с SIGSEGV на старте wrapper'а).

## ИИ (Ollama)

По умолчанию в `config/mcfriend.json`:

```json
"url": "http://127.0.0.1:11434/v1/chat/completions",
"model": "lfm3-omni:2b",
"enabled": true,
"boryaAi": true,
"aiPauseSeconds": 120,
"timeoutSeconds": 180
```

- Модель ставится командой `ollama pull lfm3-omni:2b`.
- Первый запрос к модели может идти ~90 с (холодный старт), поэтому таймаут 180 с.
- Ответы и запросы пишутся в `<папка игры>/mcfriend-chat.html`.
- `boryaAi: false` отключает разговоры Бори через модель (остаются готовые фразы).
