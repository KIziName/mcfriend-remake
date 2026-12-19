# Выделенный сервер

Мод собирается с `environment: "*"` и имеет только серверный entrypoint
`McFriend` (клиентский `McFriendClient` подключается только на клиенте).

## Что сделано для сервера

- Отладочные HTTP-панели (`Panel`, `WeatherPanel`, `SkillsPanel`, `TalkPanel`)
  запускаются **только в клиентском окружении**. На выделенном сервере нет
  `java.awt.Desktop`, а `jdk.httpserver` есть не во всех JRE — раньше это
  могло уронить сервер на старте.
- Весь игровой код (сущности, задачи, команды, сохранения, network payloads)
  уже серверный и не импортирует `net.minecraft.client` / классы из
  `net.donila.friend.client` — это проверено поиском по исходникам.
- Микшины разделены: `mcfriend.mixins.json` общие, `mcfriend.client.mixins.json`
  с `"environment": "client"`.

## Как запустить

1. Собери JAR: `./gradlew build` → `build/libs/mcfriend-1.5.35.jar` (актуальную версию смотри в `build.gradle`).
2. Положи JAR в `mods/` выделенного сервера вместе с **Fabric API**.
3. Старт сервера под Java 21+ (рекомендуется 21 LTS).

Проверка локально:

```bash
./gradlew runServer
# первый запуск: принять eula.txt (eula=true)
```

В логе при старте должна быть строка `Мод готов: environment=server`.

## Конфиг

`config/mcfriend.json` создаётся на сервере при первом запуске. Для сервера
рекомендуется `"boryaAi": false` (и/или `"enabled": false`) — без LLM;
готовые фразы и все механики работают и без внешней модели.
