#!/usr/bin/env python3
"""Build a tiny-v2 mapping tree with namespaces: official intermediary named mojang.
Sources: Loom's yarn mappings.tiny (official/intermediary/named) and Mojang's
client.txt official->obfuscated mappings for 1.21.1."""
import re
import sys
from pathlib import Path

YARN = Path(sys.argv[1])
MOJANG = Path(sys.argv[2])
OUT = Path(sys.argv[3])

PRIM = {"void": "V", "boolean": "Z", "int": "I", "long": "J", "float": "F",
        "double": "D", "byte": "B", "char": "C", "short": "S"}


def jvm_type(t):
    t = t.strip()
    arr = ""
    while t.endswith("[]"):
        arr += "["
        t = t[:-2]
    if t in PRIM:
        return arr + PRIM[t]
    return arr + "L" + t.replace(".", "/") + ";"


def replace_descriptors(desc, class_map):
    def sub(m):
        name = m.group(1)
        return "L" + class_map.get(name, name) + ";"
    return re.sub(r"L([^;]+);", sub, desc)


# Fabric API and Yarn convenience names that have no 1:1 entry in Mojang's
# mappings. Applied by member name when a regular lookup finds nothing.
NAME_MAP = {
    "of": "fromNamespaceAndPath", "ofVanilla": "withDefaultNamespace",
    "getWorld": "level", "isClient": "isClientSide", "world": "level",
    "getPos": "position", "getEyePos": "getEyePosition", "getUuid": "getUUID",
    "getStackInHand": "getItemInHand", "getStack": "getItem", "setStack": "setItem",
    "isValid": "canPlaceItem", "addStack": "addItem", "canInsert": "canPlaceItem",
    "getDefaultState": "defaultBlockState", "isOf": "is", "isIn": "is",
    "get": "getValue", "getHardness": "getDestroySpeed",
    "getMiningSpeedMultiplier": "getDestroySpeed", "decrement": "shrink",
    "areEqual": "isSameItem", "areItemsAndComponentsEqual": "isSameItemSameComponents",
    "isSuitableFor": "isCorrectToolForDrops", "isStill": "isSource",
    "getStill": "getSource", "matchesType": "isSame",
    "up": "above", "down": "below", "toImmutable": "immutable",
    "fromLong": "of", "getSquaredDistance": "distSqr", "add": "offset",
    "iterate": "betweenClosed", "ofFloored": "atLowerCornerOf",
    "getOffsetX": "stepX", "getOffsetY": "stepY", "getOffsetZ": "stepZ",
    "rotateYClockwise": "getClockWise", "matchesKey": "is",
    "getClosestPlayer": "findClosestPlayer", "getTopY": "getHeight",
    "getTimeOfDay": "getDayTime", "getLightLevel": "getMaxLocalRawBrightness",
    "getDimension": "dimensionType", "getDimensionEntry": "dimensionTypeRegistration",
    "getChunkManager": "getChunkSource", "getBottomY": "getMinY",
    "getEntityById": "getEntity", "getNonSpectatingEntities": "getEntities",
    "getOtherEntities": "getEntities", "raycast": "clip",
    "breakBlock": "destroyBlock", "setBlockBreakingInfo": "addDestroyEffect",
    "canSetBlock": "isLoadedAndInBounds", "hasRain": "isRainingAt",
    "spawnParticles": "sendParticles", "lookAt": "setLookAt",
    "moveTo": "setMovementVector", "isIdle": "isDone",
    "startMovingTo": "moveTo", "getMaxHeadRotation": "getMaxHeadXRot",
    "isClimbing": "onClimbable", "isTouchingWater": "isInWater",
    "getHeadYaw": "getYHeadRot", "headYaw": "yHeadRot", "prevHeadYaw": "yHeadRotO",
    "bodyYaw": "yBodyRot", "getVelocity": "getFlow",
    "lengthSquared": "lengthSqr", "horizontalLengthSquared": "horizontalLengthSqr",
    "squaredDistanceTo": "distanceToSqr", "multiply": "scale",
    "dotProduct": "dot", "ofCenter": "atCenterOf", "ofBottomCenter": "atBottomCenterOf",
    "expand": "inflate", "contract": "deflate", "getBoundingBoxes": "toAabbs",
    "getMax": "max", "getMin": "min", "absent": "of",
    "GENERIC_MOVEMENT_SPEED": "MOVEMENT_SPEED", "ORIGIN": "ZERO",
    "PART": "PART", "BARRIER": "BARRIER", "POINTED_DRIPSTONE": "POINTED_DRIPSTONE",
    "PLAYER_SLIM": "PLAYER_SLIM", "DEFAULT_UV": "DEFAULT_UV",
    "hasLabel": "shouldShowName", "getLightmapCoordinates": "getLightmapCoords",
    "getEntityCutoutNoCull": "entityCutoutNoCull", "textRenderer": "font",
    "wrapLines": "splitLines", "getWidth": "width",
    "getPart": "getModelPart", "dataType": "serializer", "getData": "value",
    "handler": "serializer", "breakBlock": "destroyBlock"
}

classes = {}
methods = {}
fields = {}
current_class = None
current_named_class = ""
cur = None
for line in MOJANG.read_text(encoding="utf-8").splitlines():
    if line.startswith("#") or not line.strip():
        continue
    if not line.startswith(" "):
        if " -> " in line:
            official, obf = line.split(" -> ", 1)
            obf = obf.rstrip(":").replace(".", "/")
            cur = obf
            classes[obf] = official.replace(".", "/")
        continue
    if cur is None or " -> " not in line:
        continue
    left, obf_name = (x.strip() for x in line.split(" -> ", 1))
    if "(" in left:
        # method: "12:13:returnType name(params)" or "returnType name(params)"
        # (у абстрактных методов без тел номеров строк нет, но скобки есть).
        first, rest = left.split(" ", 1)
        ret = first.split(":")[-1]
        mname = rest[:rest.index("(")]
        params = rest[rest.index("(") + 1:rest.rindex(")")]
        descriptor = "(" + "".join(jvm_type(p) for p in params.split(",") if p) + ")" + jvm_type(ret)
        methods[(cur, obf_name, descriptor)] = mname
    else:
        typ, fname = left.split(" ", 1)
        fields[(cur, obf_name, jvm_type(typ))] = fname

out = []
for line in YARN.read_text(encoding="utf-8").splitlines():
    prefix = "\t" if line.startswith("\t") else ""
    parts = line.lstrip("\t").split("\t")
    kind = parts[0]
    if kind == "c" and len(parts) >= 4:
        parts.append(classes.get(parts[1], parts[1]))
        current_class = parts[1]
        current_named_class = parts[3]
    elif kind in ("m", "f"):
        descriptor = parts[1]
        official_desc = replace_descriptors(descriptor, classes)
        named_class = current_named_class
        named_member = parts[3] if len(parts) == 4 else parts[4]
        if kind == "m":
            official_name = methods.get((current_class, parts[2], official_desc))
        else:
            official_name = fields.get((current_class, parts[2], official_desc))
        if official_name is None or official_name == parts[2]:
            official_name = NAME_MAP.get(named_member, named_member)
        if named_class == "net/minecraft/resources/ResourceLocation" and named_member == "of":
            official_name = "fromNamespaceAndPath" if official_desc.startswith("(Ljava/lang/String;Ljava/lang/String;)") else "parse"
        if named_class == "net/minecraft/world/phys/Vec3" and named_member == "of":
            official_name = "at"
        if named_class == "net/minecraft/core/BlockPos" and named_member == "add":
            official_name = "offset"
        parts.append(official_name)
    elif kind == "p":
        parts.append(parts[-1])
    elif kind == "tiny":
        parts = ["tiny", "2", "0", "official", "intermediary", "named", "mojang"]
    out.append(prefix + "\t".join(parts))

OUT.write_text("\n".join(out) + "\n", encoding="utf-8")
print(f"wrote {OUT}: {len(out)} lines, {len(classes)} classes, {len(methods)} methods")
