#!/usr/bin/env python3
"""Generates the resource pack of Thaumic Optics: blockstates, models, recipes, research entries,
loot tables, localisation and the small procedural textures."""
import json
import os
import struct
import zlib

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
NS = "thaumicoptics"
A = os.path.join(ROOT, "assets", NS)
D = os.path.join(ROOT, "data", NS)


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as handle:
        json.dump(data, handle, indent=2, ensure_ascii=False)
        handle.write("\n")


def write_png(path, pixels, size=16):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw = b"".join(b"\x00" + bytes(v for px in pixels[y] for v in px) for y in range(size))
    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)
    png = (b"\x89PNG\r\n\x1a\n"
           + chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0))
           + chunk(b"IDAT", zlib.compress(raw, 9))
           + chunk(b"IEND", b""))
    with open(path, "wb") as handle:
        handle.write(png)


def canvas(base):
    return [[base for _ in range(16)] for _ in range(16)]


def px(c, x, y, col):
    if 0 <= x < 16 and 0 <= y < 16:
        c[y][x] = col


def rect(c, x0, y0, x1, y1, col):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            px(c, x, y, col)


def noise(c, x0, y0, x1, y1, amount, seed=1):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            n = ((x * 73 + y * 151 + seed * 37) % 17) - 8
            r, g, b, a = c[y][x]
            f = 1.0 + (n / 255.0) * amount
            c[y][x] = (max(0, min(255, int(r * f))), max(0, min(255, int(g * f))),
                       max(0, min(255, int(b * f))), a)


def shade(c, x0, y0, x1, y1, factor):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            r, g, b, a = c[y][x]
            c[y][x] = (max(0, min(255, int(r * factor))), max(0, min(255, int(g * factor))),
                       max(0, min(255, int(b * factor))), a)


TEX = os.path.join(A, "textures", "block")
ITEX = os.path.join(A, "textures", "item")

# --- silver frame: brushed metal with a darker seam
c = canvas((186, 190, 199, 255))
noise(c, 0, 0, 15, 15, 0.7, 3)
shade(c, 0, 0, 15, 1, 0.82)
shade(c, 0, 14, 15, 15, 1.14)
for x in (0, 15):
    for y in range(16):
        px(c, x, y, (118, 122, 132, 255))
write_png(os.path.join(TEX, "silver_frame.png"), c)

# --- mirror eye: silver plate with a pale eye
c = canvas((58, 64, 78, 255))
noise(c, 0, 0, 15, 15, 0.8, 5)
rect(c, 0, 0, 15, 0, (176, 180, 190, 255))
rect(c, 0, 15, 15, 15, (176, 180, 190, 255))
rect(c, 0, 0, 0, 15, (150, 154, 164, 255))
rect(c, 15, 0, 15, 15, (150, 154, 164, 255))
for (x, y) in [(5, 6), (6, 5), (7, 5), (8, 5), (9, 6), (10, 7), (10, 8), (9, 9), (8, 10),
               (7, 10), (6, 9), (5, 8), (5, 7), (6, 7), (7, 6), (8, 6), (9, 7), (9, 8),
               (8, 9), (7, 9), (6, 8), (7, 7), (8, 7), (8, 8), (7, 8)]:
    px(c, x, y, (232, 238, 248, 255))
rect(c, 7, 7, 8, 8, (38, 44, 58, 255))
write_png(os.path.join(TEX, "mirror_eye.png"), c)

# --- revelation display: dark mirror face with a silver rim
c = canvas((22, 25, 33, 255))
noise(c, 1, 1, 14, 14, 0.5, 11)
for i in range(16):
    px(c, i, i, (78, 88, 104, 255))
    px(c, i, 15 - i, (60, 68, 82, 255))
rect(c, 0, 0, 15, 0, (172, 176, 186, 255))
rect(c, 0, 15, 15, 15, (172, 176, 186, 255))
rect(c, 0, 0, 0, 15, (140, 144, 154, 255))
rect(c, 15, 0, 15, 15, (140, 144, 154, 255))
write_png(os.path.join(TEX, "revelation_display.png"), c)

# --- call mirror: display face with an auric cyan rim
c = canvas((20, 26, 34, 255))
noise(c, 1, 1, 14, 14, 0.5, 17)
rect(c, 0, 0, 15, 1, (86, 196, 200, 255))
rect(c, 0, 14, 15, 15, (58, 150, 158, 255))
rect(c, 0, 0, 1, 15, (74, 178, 186, 255))
rect(c, 14, 0, 15, 15, (74, 178, 186, 255))
rect(c, 7, 7, 8, 8, (206, 244, 240, 255))
write_png(os.path.join(TEX, "call_mirror.png"), c)

# --- spider eye: dark frame with red eyes
c = canvas((28, 24, 26, 255))
noise(c, 0, 0, 15, 15, 0.9, 23)
rect(c, 0, 0, 15, 0, (96, 84, 78, 255))
rect(c, 0, 15, 15, 15, (96, 84, 78, 255))
for (x, y) in [(3, 4), (4, 3), (12, 4), (11, 3), (3, 11), (4, 12), (12, 11), (11, 12)]:
    px(c, x, y, (226, 206, 150, 255))
    px(c, x + (1 if x < 8 else -1), y, (176, 44, 40, 255))
rect(c, 6, 6, 9, 9, (188, 58, 52, 255))
rect(c, 7, 7, 8, 8, (34, 12, 12, 255))
write_png(os.path.join(TEX, "spider_eye.png"), c)

# --- farseer table: the apron and legs seen from any side, the top is a separate texture
c = canvas((92, 68, 44, 255))
noise(c, 0, 0, 15, 15, 0.9, 31)
# silver trim along the lip of the table
rect(c, 0, 0, 15, 0, (188, 192, 202, 255))
rect(c, 0, 1, 15, 2, (150, 154, 164, 255))
for x in (2, 7, 12):
    px(c, x, 1, (200, 204, 214, 255))
    px(c, x, 2, (200, 204, 214, 255))
rect(c, 0, 3, 15, 3, (70, 52, 34, 255))
# the wooden apron below it: plank seams, a shadowed border and a dark foot line
rect(c, 5, 4, 5, 15, (74, 54, 34, 255))
rect(c, 10, 4, 10, 15, (74, 54, 34, 255))
rect(c, 0, 10, 15, 10, (78, 57, 36, 255))
rect(c, 0, 4, 0, 15, (66, 48, 32, 255))
rect(c, 15, 4, 15, 15, (66, 48, 32, 255))
rect(c, 0, 15, 15, 15, (58, 42, 28, 255))
write_png(os.path.join(TEX, "farseer_table_side.png"), c)

c = canvas((26, 38, 56, 255))
noise(c, 1, 1, 14, 14, 0.8, 41)
for y in range(16):
    for x in range(16):
        if (x * 7 + y * 11) % 23 == 0:
            px(c, x, y, (58, 84, 108, 255))
rect(c, 0, 0, 15, 0, (150, 154, 164, 255))
rect(c, 0, 15, 15, 15, (150, 154, 164, 255))
rect(c, 0, 0, 0, 15, (150, 154, 164, 255))
rect(c, 15, 0, 15, 15, (150, 154, 164, 255))
write_png(os.path.join(TEX, "farseer_table_top.png"), c)

# --- pocket mirror item
c = [[(0, 0, 0, 0) for _ in range(16)] for _ in range(16)]
for y in range(2, 11):
    for x in range(3, 13):
        if 2 <= y <= 10 and 3 <= x <= 12:
            px(c, x, y, (176, 180, 190, 255))
rect(c, 4, 3, 11, 9, (46, 54, 70, 255))
rect(c, 5, 4, 10, 8, (72, 84, 104, 255))
for i in range(4):
    px(c, 5 + i, 4 + i, (168, 184, 208, 255))
for y in range(10, 15):
    for x in range(7, 9):
        px(c, x, y, (196, 200, 210, 255))
px(c, 6, 14, (150, 154, 164, 255))
px(c, 9, 14, (150, 154, 164, 255))
write_png(os.path.join(ITEX, "call_hand_mirror.png"), c)

# --- navigator tablet item
c = canvas((0, 0, 0, 0))
rect(c, 1, 2, 14, 14, (104, 84, 58, 255))
rect(c, 2, 3, 13, 12, (30, 44, 62, 255))
for y in range(4, 12):
    for x in range(3, 13):
        if (x * 5 + y * 3) % 11 == 0:
            px(c, x, y, (54, 80, 104, 255))
rect(c, 7, 3, 8, 12, (150, 154, 164, 255))
rect(c, 3, 7, 13, 8, (150, 154, 164, 255))
px(c, 7, 7, (232, 236, 244, 255))
px(c, 8, 8, (232, 236, 244, 255))
write_png(os.path.join(ITEX, "navigator_tablet.png"), c)

# ---------------------------------------------------------------- blockstates
def pane_blockstate(block):
    variants = {
        "facing=north": {"model": f"{NS}:block/{block}"},
        "facing=south": {"model": f"{NS}:block/{block}", "y": 180},
        "facing=west": {"model": f"{NS}:block/{block}", "y": 270},
        "facing=east": {"model": f"{NS}:block/{block}", "y": 90},
        "facing=up": {"model": f"{NS}:block/{block}", "x": 270},
        "facing=down": {"model": f"{NS}:block/{block}", "x": 90},
    }
    write_json(os.path.join(A, "blockstates", f"{block}.json"), {"variants": variants})


def pane_model(block, face, frame="silver_frame"):
    model = {
        "textures": {
            "particle": f"{NS}:block/{face}",
            "face": f"{NS}:block/{face}",
            "frame": f"{NS}:block/{frame}",
        },
        "elements": [{
            "from": [0, 0, 0],
            "to": [16, 16, 2],
            "faces": {
                "north": {"texture": "#face", "uv": [0, 0, 16, 16]},
                "south": {"texture": "#frame", "uv": [0, 0, 16, 16]},
                "east": {"texture": "#frame", "uv": [0, 0, 16, 16]},
                "west": {"texture": "#frame", "uv": [0, 0, 16, 16]},
                "up": {"texture": "#frame", "uv": [0, 0, 16, 16]},
                "down": {"texture": "#frame", "uv": [0, 0, 16, 16]},
            },
        }],
    }
    write_json(os.path.join(A, "models", "block", f"{block}.json"), model)


for block, face in [("mirror_eye", "mirror_eye"), ("revelation_display", "revelation_display"),
                    ("call_mirror", "call_mirror"), ("spider_eye", "spider_eye")]:
    pane_blockstate(block)
    pane_model(block, face)

write_json(os.path.join(A, "blockstates", "farseer_table.json"),
           {"variants": {"": {"model": f"{NS}:block/farseer_table"}}})
write_json(os.path.join(A, "models", "block", "farseer_table.json"), {
    "textures": {
        "particle": f"{NS}:block/farseer_table_top",
        "top": f"{NS}:block/farseer_table_top",
        "side": f"{NS}:block/farseer_table_side",
    },
    "elements": [
        {"from": [0, 12, 0], "to": [16, 16, 16],
         "faces": {
             "up": {"texture": "#top", "uv": [0, 0, 16, 16]},
             "down": {"texture": "#side", "uv": [0, 4, 16, 16]},
             "north": {"texture": "#side", "uv": [0, 0, 16, 4]},
             "south": {"texture": "#side", "uv": [0, 0, 16, 4]},
             "east": {"texture": "#side", "uv": [0, 0, 16, 4]},
             "west": {"texture": "#side", "uv": [0, 0, 16, 4]},
         }},
        {"from": [1, 0, 1], "to": [3, 13, 3],
         "faces": {f: {"texture": "#side", "uv": [1, 4, 3, 16]}
                   for f in ("north", "south", "east", "west", "up", "down")}},
        {"from": [13, 0, 1], "to": [15, 13, 3],
         "faces": {f: {"texture": "#side", "uv": [1, 4, 3, 16]}
                   for f in ("north", "south", "east", "west", "up", "down")}},
        {"from": [1, 0, 13], "to": [3, 13, 15],
         "faces": {f: {"texture": "#side", "uv": [1, 4, 3, 16]}
                   for f in ("north", "south", "east", "west", "up", "down")}},
        {"from": [13, 0, 13], "to": [15, 13, 15],
         "faces": {f: {"texture": "#side", "uv": [1, 4, 3, 16]}
                   for f in ("north", "south", "east", "west", "up", "down")}},
    ],
})

# ---------------------------------------------------------------- item models
for block in ("mirror_eye", "revelation_display", "call_mirror", "spider_eye", "farseer_table"):
    write_json(os.path.join(A, "models", "item", f"{block}.json"),
               {"parent": f"{NS}:block/{block}"})

for item in ("call_hand_mirror", "navigator_tablet"):
    write_json(os.path.join(A, "models", "item", f"{item}.json"),
               {"parent": "minecraft:item/generated",
                "textures": {"layer0": f"{NS}:item/{item}"}})

# ---------------------------------------------------------------- recipes
def infusion(result_id, catalyst, components, aspects, research, instability=1, count=1):
    return {
        "type": "thaumaturge:infusion",
        "aspects": [{"aspect": f"thaumaturge:{a}", "amount": n} for a, n in aspects],
        "catalyst": catalyst,
        "components": components,
        "instability": instability,
        "research": {"entry": research},
        "result": {"id": result_id, "count": count},
    }


PRIMAL_ASPECTS = ("aer", "terra", "ignis", "aqua", "ordo", "perditio")


def crystals(aspects):
    # The arcane workbench codec only accepts primal aspects, at most nine of them.
    for aspect in aspects:
        assert aspect in PRIMAL_ASPECTS, f"{aspect} is not a primal aspect"
    return [{"aspect": f"thaumaturge:{a}"} for a in aspects]


def workbench(result_id, ingredients, aspects, research, vis=50):
    # Shapeless recipes are limited to nine ingredients by the recipe codec.
    assert len(ingredients) <= 9, f"{result_id}: too many shapeless ingredients"
    return {
        "type": "thaumaturge:arcane_workbench_shapeless",
        "crystals": crystals(aspects),
        "ingredients": ingredients,
        "research": {"entry": research},
        "result": {"id": result_id, "count": 1},
        "vis": vis,
    }


def workbench_shaped(result_id, pattern, key, aspects, research, vis=50):
    return {
        "type": "thaumaturge:arcane_workbench_shaped",
        "crystals": crystals(aspects),
        "key": key,
        "pattern": pattern,
        "research": {"entry": research},
        "result": {"id": result_id, "count": 1},
        "vis": vis,
    }


write_json(os.path.join(D, "recipe", "infusion", "mirror_eye.json"), infusion(
    f"{NS}:mirror_eye",
    {"item": f"thaumaturge:mirrored_glass"},
    [{"item": "thaumaturge:cluster_silver"}, {"item": "thaumaturge:cluster_silver"},
     {"item": "minecraft:ender_pearl"}, {"item": f"thaumaturge:mirrored_glass"},
     {"item": f"thaumaturge:mirrored_glass"}],
    [("sensus", 6), ("auram", 4), ("vitreus", 6)],
    f"{NS}:sight_through_silver"))

write_json(os.path.join(D, "recipe", "infusion", "revelation_display.json"), infusion(
    f"{NS}:revelation_display",
    {"item": f"thaumaturge:mirrored_glass"},
    [{"item": f"thaumaturge:mirrored_glass"}, {"item": f"thaumaturge:mirrored_glass"},
     {"item": "minecraft:ender_pearl"}, {"item": "minecraft:glowstone"}],
    [("sensus", 4), ("lux", 4), ("vacuos", 4)],
    f"{NS}:sight_through_silver"))

write_json(os.path.join(D, "recipe", "infusion", "farseer_table.json"), infusion(
    f"{NS}:farseer_table",
    {"item": "minecraft:compass"},
    [{"item": f"thaumaturge:mirrored_glass"}, {"item": f"thaumaturge:mirrored_glass"},
     {"tag": "c:ingots/gold"}, {"tag": "c:ingots/gold"},
     {"tag": "c:ingots/gold"}, {"tag": "c:ingots/gold"}],
    [("motus", 6), ("cognitio", 6), ("auram", 4)],
    f"{NS}:birdseye", 2))

write_json(os.path.join(D, "recipe", "infusion", "call_mirror.json"), infusion(
    f"{NS}:call_mirror",
    {"item": f"{NS}:revelation_display"},
    [{"item": "minecraft:ender_pearl"}, {"item": "minecraft:ender_pearl"},
     {"item": "minecraft:amethyst_shard"}, {"item": "minecraft:amethyst_shard"}],
    [("auram", 8), ("vinculum", 8), ("sensus", 4)],
    f"{NS}:silver_call_network", 2))

write_json(os.path.join(D, "recipe", "arcane_workbench", "spider_eye.json"), workbench_shaped(
    f"{NS}:spider_eye",
    ["SES", "EGE", "SES"],
    {"S": {"item": "minecraft:string"},
     "E": {"item": "minecraft:spider_eye"},
     "G": {"item": "minecraft:glass_pane"}},
    ["perditio", "aqua"], f"{NS}:spider_sight"))

write_json(os.path.join(D, "recipe", "arcane_workbench", "call_hand_mirror.json"), workbench(
    f"{NS}:call_hand_mirror",
    [{"item": f"thaumaturge:mirrored_glass"}, {"item": f"thaumaturge:mirrored_glass"},
     {"item": "thaumaturge:cluster_silver"}, {"item": "minecraft:string"}],
    ["aer", "ordo", "aqua"], f"{NS}:silver_call_network"))

write_json(os.path.join(D, "recipe", "arcane_workbench", "navigator_tablet.json"), workbench(
    f"{NS}:navigator_tablet",
    [{"item": f"thaumaturge:mirrored_glass"}, {"item": "minecraft:compass"},
     {"tag": "c:ingots/gold"}],
    ["ordo", "aer"], f"{NS}:birdseye"))

# ---------------------------------------------------------------- research
def research(entry, name, parents, column, row, icons, stages, notes, complexity=2):
    return {
        "category": "thaumaturge:artifice",
        "name": name,
        "parents": parents,
        "column": column,
        "row": row,
        "icons": icons,
        "stages": stages,
        "note_aspects": [{"aspect": f"thaumaturge:{a}", "amount": n} for a, n in notes],
        "complexity": complexity,
    }


def stage_obtain(text, items, knowledge, research_req):
    return {
        "text": text,
        "obtain": [{"items": [item], "amount": amount} for item, amount in items],
        "required_knowledge": [{"type": kind, "category": "thaumaturge:artifice", "amount": amount}
                               for kind, amount in knowledge],
        "required_research": research_req,
    }


def stage_recipe(text, recipes):
    return {"text": text, "recipes": recipes}


write_json(os.path.join(D, "thaumaturge", "research_entry", "sight_through_silver.json"), research(
    "sight_through_silver",
    "research.thaumicoptics.sight_through_silver.title",
    ["thaumaturge:mirror"], -8, 1,
    [f"{NS}:mirror_eye"],
    [stage_obtain("research.thaumicoptics.sight_through_silver.stage_0",
                  [(f"thaumaturge:mirrored_glass", 1)], [("theory", 1), ("observation", 1)],
                  ["thaumaturge:mirror"]),
     stage_recipe("research.thaumicoptics.sight_through_silver.stage_1",
                  [f"{NS}:infusion/mirror_eye", f"{NS}:infusion/revelation_display"])],
    [("sensus", 6), ("vitreus", 3), ("auram", 3)], 3))

write_json(os.path.join(D, "thaumaturge", "research_entry", "spider_sight.json"), research(
    "spider_sight",
    "research.thaumicoptics.spider_sight.title",
    ["thaumaturge:mirror"], -8, 2,
    [f"{NS}:spider_eye"],
    [stage_obtain("research.thaumicoptics.spider_sight.stage_0",
                  [("minecraft:spider_eye", 1), ("minecraft:string", 1)],
                  [("observation", 1)], ["thaumaturge:mirror"]),
     stage_recipe("research.thaumicoptics.spider_sight.stage_1",
                  [f"{NS}:arcane_workbench/spider_eye"])],
    [("bestia", 6), ("tenebrae", 4)], 1))

write_json(os.path.join(D, "thaumaturge", "research_entry", "mirror_stitching.json"), research(
    "mirror_stitching",
    "research.thaumicoptics.mirror_stitching.title",
    [f"{NS}:sight_through_silver"], -10, 1,
    [f"{NS}:revelation_display"],
    [stage_obtain("research.thaumicoptics.mirror_stitching.stage_0",
                  [(f"{NS}:revelation_display", 2)], [("theory", 2)], [f"{NS}:sight_through_silver"]),
     {"text": "research.thaumicoptics.mirror_stitching.stage_1"}],
    [("permutatio", 6), ("vinculum", 3), ("vitreus", 3)], 3))

write_json(os.path.join(D, "thaumaturge", "research_entry", "birdseye.json"), research(
    "birdseye",
    "research.thaumicoptics.birdseye.title",
    [f"{NS}:mirror_stitching"], -12, 0,
    [f"{NS}:farseer_table"],
    [stage_obtain("research.thaumicoptics.birdseye.stage_0",
                  [("minecraft:compass", 1)], [("theory", 2), ("observation", 1)],
                  [f"{NS}:mirror_stitching"]),
     stage_recipe("research.thaumicoptics.birdseye.stage_1",
                  [f"{NS}:infusion/farseer_table", f"{NS}:arcane_workbench/navigator_tablet"])],
    [("cognitio", 6), ("motus", 6), ("auram", 4)], 3))

write_json(os.path.join(D, "thaumaturge", "research_entry", "silver_call_network.json"), research(
    "silver_call_network",
    "research.thaumicoptics.silver_call_network.title",
    [f"{NS}:mirror_stitching"], -10, 2,
    [f"{NS}:call_mirror"],
    [stage_obtain("research.thaumicoptics.silver_call_network.stage_0",
                  [("minecraft:ender_pearl", 1)], [("theory", 2), ("observation", 2)],
                  [f"{NS}:mirror_stitching"]),
     stage_recipe("research.thaumicoptics.silver_call_network.stage_1",
                  [f"{NS}:infusion/call_mirror", f"{NS}:arcane_workbench/call_hand_mirror"])],
    [("vinculum", 8), ("auram", 8), ("sensus", 4)], 3))

# ---------------------------------------------------------------- loot + tags
for block in ("mirror_eye", "revelation_display", "call_mirror", "spider_eye", "farseer_table"):
    write_json(os.path.join(D, "loot_table", "blocks", f"{block}.json"), {
        "type": "minecraft:block",
        "random_sequence": f"{NS}:blocks/{block}",
        "pools": [{
            "rolls": 1,
            "bonus_rolls": 0,
            "entries": [{"type": "minecraft:item", "name": f"{NS}:{block}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}],
        }],
    })

write_json(os.path.join(D, "tags", "item", "wands.json"),
           {"replace": False, "values": ["#thaumaturge:wands"]})

# ---------------------------------------------------------------- localisation
EN = {
    "itemGroup.thaumicoptics": "Thaumic Optics",
    "block.thaumicoptics.mirror_eye": "Mirror Eye",
    "block.thaumicoptics.revelation_display": "Revelation Display",
    "block.thaumicoptics.call_mirror": "Call Mirror",
    "block.thaumicoptics.spider_eye": "Spider Eye",
    "block.thaumicoptics.farseer_table": "Farseer Table",
    "item.thaumicoptics.call_hand_mirror": "Call Hand Mirror",
    "item.thaumicoptics.navigator_tablet": "Navigator Tablet",
    "message.thaumicoptics.pan": "Mirror eye turns to %s°",
    "message.thaumicoptics.tilt": "Mirror eye tilts to %s°",
    "message.thaumicoptics.zoom": "Mirror eye zoom: %s×",
    "message.thaumicoptics.fed": "The eye blinks and focuses (eyes left: %s)",
    "message.thaumicoptics.full": "The eye is sated",
    "message.thaumicoptics.channel_added": "The display has met the eye",
    "message.thaumicoptics.channel_full": "The display knows as many eyes as it can hold",
    "message.thaumicoptics.no_channel": "This display has not met an eye yet",
    "message.thaumicoptics.channel": "Channel %s of %s",
    "message.thaumicoptics.mosaic": "Mosaic: every eye at once",
    "message.thaumicoptics.single": "One whole picture",
    "message.thaumicoptics.pair_first": "The hand mirror remembers this panel — meet its partner",
    "message.thaumicoptics.pair_cleared": "The hand mirror forgets the panel",
    "message.thaumicoptics.pair_dimension": "Two panels in different worlds cannot be paired",
    "message.thaumicoptics.pair_missing": "The remembered panel is gone",
    "message.thaumicoptics.paired": "The two panels are now a pair",
    "message.thaumicoptics.no_vis": "The aura is too thin for that",
    "message.thaumicoptics.sent": "Sent through the mirror: %s",
    "message.thaumicoptics.too_narrow": "This slot is too narrow — crawl through it",
    "message.thaumicoptics.ringing": "The silver network rings",
    "message.thaumicoptics.answered": "The line is open",
    "message.thaumicoptics.hung_up": "The line is closed",
    "message.thaumicoptics.joined": "You join the shared call",
    "message.thaumicoptics.call_full": "The call is full",
    "message.thaumicoptics.no_network": "This mirror belongs to no network",
    "message.thaumicoptics.mirror_joined": "The pocket mirror now answers this network",
    "message.thaumicoptics.mirror_unbound": "The pocket mirror answers no network",
    "message.thaumicoptics.no_call": "Nobody is calling",
    "message.thaumicoptics.tablet_bound": "The tablet is bound to the table",
    "message.thaumicoptics.tablet_unbound": "The tablet is bound to no table",
    "message.thaumicoptics.table_status": "Farseer table: %s blocks, %s",
    "message.thaumicoptics.radius": "Farseer radius: %s blocks",
    "message.thaumicoptics.hologram": "hologram",
    "message.thaumicoptics.map": "flat map",
    "message.thaumicoptics.table_joined": "Tables linked — you can see further and closer",
    "message.thaumicoptics.table_left": "The table left the cluster",
    "message.thaumicoptics.table_alone": "No other farseer table nearby",
    "message.thaumicoptics.pocket_ringing": "Your pocket mirror trembles",
    "message.thaumicoptics.pocket_open": "Your pocket mirror opens the line",
    "tooltip.thaumicoptics.hand_mirror.unbound": "Sneak-use on a call mirror to join its network",
    "tooltip.thaumicoptics.hand_mirror.bound": "A member of a silver call network",
    "tooltip.thaumicoptics.tablet.unbound": "Sneak-use on a farseer table to bind",
    "tooltip.thaumicoptics.tablet.bound": "Bound to a farseer table (%s blocks)",
    "gui.thaumicoptics.navigator": "Navigator Tablet",
    "gui.thaumicoptics.navigator.radius": "Radius %s blocks",
    "research.thaumicoptics.sight_through_silver.title": "Sight Through Silver",
    "research.thaumicoptics.sight_through_silver.stage_0":
        "A mirror that only throws back your own face is a vanity. Mercury and glass remember light; "
        "teach one to keep it, and it will keep the light of elsewhere.",
    "research.thaumicoptics.sight_through_silver.stage_1":
        "The mirror eye looks; the revelation display listens. Meet one with the other and the silver holds a living picture.",
    "research.thaumicoptics.spider_sight.title": "Eyes of the Weaver",
    "research.thaumicoptics.spider_sight.stage_0":
        "Eight eyes see more than two, and none of them kindly. A frame of webbing and eyes will watch where you dare not.",
    "research.thaumicoptics.spider_sight.stage_1":
        "The spider eye is cheap and strange: it feeds on eyes, it loves the dark, and it shows the world cold and wide.",
    "research.thaumicoptics.mirror_stitching.title": "Stitching Mirrors",
    "research.thaumicoptics.mirror_stitching.stage_0":
        "Panels set edge to edge do not merely stand beside each other — they become one sheet. "
        "Two tall, four square, anything that fits.",
    "research.thaumicoptics.mirror_stitching.stage_1":
        "A paired sheet is also a door: items go through, and a thaumaturge may follow where they went.",
    "research.thaumicoptics.birdseye.title": "The Farseer's Table",
    "research.thaumicoptics.birdseye.stage_0":
        "The augur who climbs a mast sees more than the one who stays on deck. Put the mast in a bowl of silver.",
    "research.thaumicoptics.birdseye.stage_1":
        "The table reads the land from above; the tablet carries the same picture in a pocket. Both drink vis.",
    "research.thaumicoptics.silver_call_network.title": "The Silver Call",
    "research.thaumicoptics.silver_call_network.stage_0":
        "A mirror that shows a place can show a person. Bind the glass in a web, and the web will speak.",
    "research.thaumicoptics.silver_call_network.stage_1":
        "Call mirrors ring each other, a pocket mirror rings in a pocket, and up to four can share one call.",
}

RU = {
    "itemGroup.thaumicoptics": "Thaumic Optics",
    "block.thaumicoptics.mirror_eye": "Око-зеркало",
    "block.thaumicoptics.revelation_display": "Витрина откровения",
    "block.thaumicoptics.call_mirror": "Зеркало вызова",
    "block.thaumicoptics.spider_eye": "Око паука",
    "block.thaumicoptics.farseer_table": "Стол дальновидца",
    "item.thaumicoptics.call_hand_mirror": "Зеркальце вызова",
    "item.thaumicoptics.navigator_tablet": "Планшет штурмана",
    "message.thaumicoptics.pan": "Око-зеркало повёрнуто на %s°",
    "message.thaumicoptics.tilt": "Око-зеркало наклонено на %s°",
    "message.thaumicoptics.zoom": "Зум ока-зеркала: %s×",
    "message.thaumicoptics.fed": "Око смаргивает и фокусируется (глаз в запасе: %s)",
    "message.thaumicoptics.full": "Око сыто",
    "message.thaumicoptics.channel_added": "Витрина познакомилась с оком",
    "message.thaumicoptics.channel_full": "Витрина помнит столько оков, сколько может",
    "message.thaumicoptics.no_channel": "Эта витрина ещё не встречала око",
    "message.thaumicoptics.channel": "Канал %s из %s",
    "message.thaumicoptics.mosaic": "Мозаика: все оки сразу",
    "message.thaumicoptics.single": "Единая картина",
    "message.thaumicoptics.pair_first": "Зеркальце запомнило полотно — встреться с его партнёром",
    "message.thaumicoptics.pair_cleared": "Зеркальце забыло полотно",
    "message.thaumicoptics.pair_dimension": "Полотна из разных миров не сшить в пару",
    "message.thaumicoptics.pair_missing": "Запомненное полотно исчезло",
    "message.thaumicoptics.paired": "Два полотна сшиты в пару",
    "message.thaumicoptics.no_vis": "Аура слишком тонка для этого",
    "message.thaumicoptics.sent": "Отправлено сквозь зеркало: %s",
    "message.thaumicoptics.too_narrow": "Слишком узкая щель — проползите",
    "message.thaumicoptics.ringing": "Серебряная сеть звонит",
    "message.thaumicoptics.answered": "Линия открыта",
    "message.thaumicoptics.hung_up": "Линия закрыта",
    "message.thaumicoptics.joined": "Вы подключились к общему вызову",
    "message.thaumicoptics.call_full": "Вызов уже полон",
    "message.thaumicoptics.no_network": "Это зеркало не входит в сеть",
    "message.thaumicoptics.mirror_joined": "Зеркальце теперь отвечает этой сети",
    "message.thaumicoptics.mirror_unbound": "Зеркальце не привязано к сети",
    "message.thaumicoptics.no_call": "Никто не звонит",
    "message.thaumicoptics.tablet_bound": "Планшет привязан к столу",
    "message.thaumicoptics.tablet_unbound": "Планшет не привязан к столу",
    "message.thaumicoptics.table_status": "Стол дальновидца: %s блоков, %s",
    "message.thaumicoptics.radius": "Радиус обзора: %s блоков",
    "message.thaumicoptics.hologram": "голограмма",
    "message.thaumicoptics.map": "плоская карта",
    "message.thaumicoptics.table_joined": "Столы соединены — видно дальше и ближе",
    "message.thaumicoptics.table_left": "Стол отсоединён от связки",
    "message.thaumicoptics.table_alone": "Рядом нет другого стола дальновидца",
    "message.thaumicoptics.pocket_ringing": "Зеркальце в кармане дрожит",
    "message.thaumicoptics.pocket_open": "Зеркальце открывает линию",
    "tooltip.thaumicoptics.hand_mirror.unbound": "Присядьте и используйте на зеркале вызова, чтобы войти в сеть",
    "tooltip.thaumicoptics.hand_mirror.bound": "Участник серебряной сети вызова",
    "tooltip.thaumicoptics.tablet.unbound": "Присядьте и используйте на столе дальновидца",
    "tooltip.thaumicoptics.tablet.bound": "Привязан к столу (%s блоков)",
    "gui.thaumicoptics.navigator": "Планшет штурмана",
    "gui.thaumicoptics.navigator.radius": "Радиус %s блоков",
    "research.thaumicoptics.sight_through_silver.title": "Зрение сквозь серебро",
    "research.thaumicoptics.sight_through_silver.stage_0":
        "Зеркало, отражающее лишь собственное лицо, — тщеславие. Ртуть и стекло помнят свет; "
        "научите одно из них удерживать свет иного места.",
    "research.thaumicoptics.sight_through_silver.stage_1":
        "Око-зеркало смотрит, витрина откровения слушает. Сведите их — и серебро удержит живую картину.",
    "research.thaumicoptics.spider_sight.title": "Глаза ткача",
    "research.thaumicoptics.spider_sight.stage_0":
        "Восемь глаз видят больше двух, и ни один не смотрит по-доброму. Рама из нитей и глаз будет "
        "смотреть там, куда вам не стоит соваться.",
    "research.thaumicoptics.spider_sight.stage_1":
        "Око паука дёшево и странно: оно кормится глазами, любит темноту и видит мир холодным и широким.",
    "research.thaumicoptics.mirror_stitching.title": "Сшивка зеркал",
    "research.thaumicoptics.mirror_stitching.stage_0":
        "Полотна, поставленные вплотную, не просто стоят рядом — они становятся одним холстом. "
        "Два в высоту, четыре квадратом, любая подходящая форма.",
    "research.thaumicoptics.mirror_stitching.stage_1":
        "Сшитая пара — ещё и дверь: сквозь неё проходят предметы, а за ними может пройти и тауматург.",
    "research.thaumicoptics.birdseye.title": "Стол дальновидца",
    "research.thaumicoptics.birdseye.stage_0":
        "Авгур на мачте видит больше того, кто остался на палубе. Поместите мачту в чашу из серебра.",
    "research.thaumicoptics.birdseye.stage_1":
        "Стол читает землю сверху, планшет носит ту же картину в кармане. Оба пьют вис.",
    "research.thaumicoptics.silver_call_network.title": "Серебряная сеть вызова",
    "research.thaumicoptics.silver_call_network.stage_0":
        "Зеркало, показывающее место, может показать человека. Свяжите стёкла в сеть — и сеть заговорит.",
    "research.thaumicoptics.silver_call_network.stage_1":
        "Зеркала вызова звонят друг другу, карманное зеркальце звенит в кармане, и до четырёх могут делить один вызов.",
}

write_json(os.path.join(A, "lang", "en_us.json"), EN)
write_json(os.path.join(A, "lang", "ru_ru.json"), RU)

print("assets generated")
