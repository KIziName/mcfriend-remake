#!/usr/bin/env bash
# Готовит мод к публикации: три JAR с правильными именами, SHA256.txt,
# отдельные ZIP по загрузчикам и общий ZIP. Запуск: bash prepare_publish.sh
set -euo pipefail
cd "$(dirname "$0")"

VERSION=$(grep -m1 "^version" build.gradle | sed "s/.*'\(.*\)'/\1/")
FABRIC=build/libs/mcfriend-$VERSION.jar
NEOFORGE=neoforge/build/libs/mcfriend-neoforge-$VERSION.jar
FORGE=forge/build/libs/mcfriend-forge-$VERSION.jar

for f in "$FABRIC" "$NEOFORGE" "$FORGE"; do
    if [[ ! -f "$f" ]]; then echo "[стоп] нет $f" >&2; exit 1; fi
done

rm -rf publish && mkdir -p publish/stage
cp "$FABRIC"   publish/mcfriend-$VERSION-1.21.1-fabric.jar
cp "$NEOFORGE" publish/mcfriend-$VERSION-1.21.1-neoforge.jar
cp "$FORGE"    publish/mcfriend-$VERSION-1.21.1-forge.jar

cd publish
sha256sum mcfriend-$VERSION-1.21.1-*.jar > SHA256.txt

echo "=== проверка контрольных сумм ==="
sha256sum -c SHA256.txt
echo "=== проверка целостности ZIP ==="
for j in mcfriend-$VERSION-1.21.1-*.jar; do
    if unzip -t "$j" > /dev/null 2>&1; then
        echo "$j: OK ($(unzip -l "$j" | grep -c '\.class') классов)"
    else
        echo "$j: БИТЫЙ" >&2
        exit 1
    fi
done

cat > ЧИТАТЬ_ПЕРЕД_ПУБЛИКАЦИЕЙ.txt <<EOF
Боря $VERSION — Minecraft 1.21.1.

В папке три JAR — по одному на загрузчик. Ставить только свой.
SHA256.txt — хэши всех трёх файлов. Прикрепи его к посту отдельным файлом
или скопируй нужную строку в текст (моноширинным шрифтом).

Важно: JAR из разных папок/версий не смешивать. Под 1.21.11 отдельные
сборки пока не собираются — см. PORT_PLAN.md.

Borya $VERSION — Minecraft 1.21.1.

The folder has three JARs, one per loader. Install only yours.
SHA256.txt contains the hashes of all three files.
Do not mix JARs from different folders or versions.
English README: README.en.md. English UI and dialogue are selected
automatically by the game client language.
EOF
cp ../assets/LICENSE_mcfriend LICENSE.txt

for loader in fabric neoforge forge; do
    jar="mcfriend-$VERSION-1.21.1-${loader}.jar"
    d="stage/$loader"
    mkdir -p "$d"
    cp "$jar" "$d/"
    grep "  mcfriend-$VERSION-1.21.1-${loader}.jar\$" SHA256.txt > "$d/SHA256.txt"
    cp LICENSE.txt "$d/"
    cat > "$d/INSTALL.txt" <<EOF
Боря $VERSION — загрузчик $loader, Minecraft 1.21.1, Java 21.

1. Положи $jar в папку mods.
2. Убедись, что установлен $loader под 1.21.1.
3. Запусти игру. Проверь хэш командой из SHA256.txt.

1. Put $jar into the mods folder.
2. Make sure $loader for 1.21.1 is installed.
3. Launch the game. Verify the hash with the command from SHA256.txt.
EOF
    (cd "$d" && zip -q -r "../../mcfriend-${loader}-1.21.1-publish.zip" .)
done

rm -rf stage
echo
echo "Готово. Файлы в ./publish/:"
ls -lh *.jar *.zip *.txt
