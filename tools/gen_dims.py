#!/usr/bin/env python3
"""Генерирует измерения (JSON датапака), таблицу DimSpecs.java и странные достижения для Hollow Beta."""
import json, os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
DATA = os.path.join(ROOT, "src", "main", "resources", "data", "hollowbeta")
JAVA = os.path.join(ROOT, "src", "main", "java", "net", "bogdanastro", "hollowbeta", "DimSpecs.java")

# id, имя, pattern, floorY, высота, wall, floor, ceil, accent, style входа, ambience, indoor, sky, fog, fixed_time
D = [
 ("library",   "Бесконечная библиотека", "ROOMS",   20, 14, "dark_oak_planks", "spruce_planks", "dark_oak_planks", "bookshelf", "DOOR", "LIBRARY", True, 0x000000, 0x000000, 18000),
 ("yellow",    "Жёлтые комнаты",         "MAZE",    20, 5,  "yellow_terracotta", "brown_terracotta", "sandstone", "redstone_lamp", "DOOR", "BUZZ", True, 0x1a1608, 0x2a2410, 18000),
 ("pool",      "Бассейны",               "POOL",    20, 10, "white_concrete", "light_blue_terracotta", "quartz_block", "water", "WELL", "DRIP", True, 0x0a1a1c, 0x153035, 18000),
 ("garage",    "Парковка",               "PILLARS", 20, 5,  "gray_concrete", "stone", "smooth_stone", "yellow_concrete", "STAIRS", "HUM", True, 0x050505, 0x0c0c0c, 18000),
 ("hospital",  "Больница",               "MAZE",    20, 4,  "white_concrete", "light_gray_concrete", "white_concrete", "green_concrete", "DOOR", "RADIO", True, 0x0a100c, 0x142018, 18000),
 ("school",    "Школа",                  "ROOMS",   20, 6,  "smooth_sandstone", "birch_planks", "white_terracotta", "oak_planks", "DOOR", "BELLS", True, 0x0c0a06, 0x18140c, 18000),
 ("subway",    "Метро",                  "MAZE",    20, 5,  "stone_bricks", "smooth_stone", "stone_bricks", "iron_bars", "STAIRS", "HUM", True, 0x040406, 0x0a0a10, 18000),
 ("city",      "Ночной город",           "CITY",    20, 40, "black_concrete", "gray_concrete", "black_concrete", "gray_concrete", "MIRROR", "WIND", False, 0x02030a, 0x05070f, 18000),
 ("redfield",  "Красное поле",           "FIELD",   40, 8,  "spruce_log", "red_sand", "spruce_log", "netherrack", "HOLE", "WIND", False, 0x5a0a0a, 0x300606, 13000),
 ("whitevoid", "Белая пустота",          "PLAIN",   20, 0,  "white_concrete", "white_concrete", "white_concrete", "white_concrete", "MIRROR", "TINNITUS", False, 0xf0f0f0, 0xffffff, 6000),
 ("flooded",   "Затопленный зал",        "FLOOD",   20, 12, "deepslate_bricks", "deepslate_tiles", "deepslate_bricks", "water", "WELL", "DRIP", True, 0x02080a, 0x061418, 18000),
 ("stairs",    "Бесконечные лестницы",   "STAIRS",  20, 0,  "stone_bricks", "stone_bricks", "stone_bricks", "stone_bricks", "STAIRS", "ECHO", False, 0x000000, 0x050507, 18000),
 ("ossuary",   "Костница",               "ROOMS",   20, 8,  "bone_block", "deepslate_bricks", "bone_block", "bone_block", "HOLE", "WHISPERS", True, 0x0a0806, 0x14100c, 18000),
 ("flesh",     "Плоть",                  "MAZE",    20, 4,  "nether_wart_block", "red_nether_bricks", "nether_wart_block", "shroomlight", "HOLE", "HEART", True, 0x2a0505, 0x400808, 18000),
 ("office",    "Офис",                   "ROOMS",   20, 4,  "light_gray_concrete", "gray_wool", "white_concrete", "iron_bars", "DOOR", "BUZZ", True, 0x08080a, 0x101014, 18000),
 ("mall",      "Пустой торговый центр",  "PILLARS", 20, 14, "smooth_quartz", "polished_andesite", "smooth_quartz", "quartz_block", "STAIRS", "MUZAK", True, 0x080808, 0x101010, 18000),
 ("hotel",     "Отель",                  "MAZE",    20, 5,  "red_terracotta", "red_wool", "dark_oak_planks", "dark_oak_planks", "DOOR", "CREAK", True, 0x100404, 0x200808, 18000),
 ("deadwood",  "Лес мёртвых",            "FIELD",   40, 20, "spruce_log", "podzol", "spruce_log", "coarse_dirt", "TREE", "WIND", False, 0x10141a, 0x1a2024, 13500),
 ("saltflat",  "Солёная равнина",        "FIELD",   40, 0,  "calcite", "smooth_quartz", "calcite", "white_concrete_powder", "MIRROR", "TINNITUS", False, 0x000004, 0x08080c, 18000),
 ("playground","Пустая площадка",        "FIELD",   40, 6,  "iron_bars", "gravel", "iron_bars", "red_sand", "HOLE", "MUSICBOX", False, 0x14161c, 0x22242a, 12800),
 ("apartment", "Квартира",               "ROOMS",   20, 4,  "white_terracotta", "oak_planks", "white_concrete", "oak_planks", "DOOR", "KNOCKS", True, 0x0a0a0a, 0x141414, 18000),
 ("blacklake", "Чёрное озеро",           "FLOOD",   20, 30, "black_concrete", "blackstone", "black_concrete", "water", "WELL", "BREATHING", False, 0x000004, 0x020206, 18000),
 ("testroom",  "Тестовая комната",       "PLAIN",   20, 0,  "black_concrete", "magenta_concrete", "black_concrete", "black_concrete", "TV", "GLITCH", False, 0x000000, 0x000000, 18000),
 ("antenna",   "Антенное поле",          "FIELD",   40, 40, "iron_bars", "coarse_dirt", "iron_bars", "red_concrete", "TV", "RADIO", False, 0x1a0606, 0x2a0a0a, 14000),
 ("under_1",   "Подбедрочье I: серые залы",   "CAVE", 20, 10, "deepslate", "cobbled_deepslate", "bedrock", "deepslate_bricks", "FALL", "WIND", True, 0x000000, 0x050505, 18000),
 ("under_2",   "Подбедрочье II: море лавы",   "CAVE", 20, 14, "blackstone", "magma_block", "bedrock", "obsidian", "FALL", "RUMBLE", True, 0x100000, 0x300800, 18000),
 ("under_3",   "Подбедрочье III: песок душ",  "CAVE", 20, 10, "soul_sand", "soul_sand", "bedrock", "blackstone", "FALL", "WHISPERS", True, 0x04060a, 0x0a1018, 18000),
 ("under_4",   "Подбедрочье IV: ребра",       "CAVE", 20, 12, "bone_block", "deepslate_bricks", "bedrock", "bone_block", "FALL", "HEART", True, 0x0a0806, 0x1c1812, 18000),
 ("under_5",   "Подбедрочье V: тишина",       "CAVE", 20, 16, "sculk", "sculk", "bedrock", "deepslate", "FALL", "TINNITUS", True, 0x000208, 0x00060c, 18000),
 ("under_6",   "Подбедрочье VI: конец",       "CAVE", 20, 20, "end_stone", "end_stone", "bedrock", "crying_obsidian", "FALL", "DRONE", True, 0x08000c, 0x14001c, 18000),
]

def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)

def main():
    rows = []
    for (i, name, pat, fy, h, wall, floor, ceil, acc, style, amb, indoor, sky, fog, ft) in D:
        dt = {
            "ultrawarm": False, "natural": False, "coordinate_scale": 1.0,
            "has_skylight": not indoor, "has_ceiling": indoor, "ambient_light": 0.0,
            "fixed_time": ft, "piglin_safe": False, "bed_works": False, "respawn_anchor_works": False,
            "has_raids": False, "logical_height": 256, "min_y": 0, "height": 256,
            "infiniburn": "#minecraft:infiniburn_overworld",
            "effects": "minecraft:the_nether" if indoor else "minecraft:overworld",
            "monster_spawn_light_level": 0, "monster_spawn_block_light_limit": 0,
        }
        w(f"{DATA}/dimension_type/{i}.json", dt)
        biome = {
            "temperature": 0.5, "downfall": 0.5, "has_precipitation": False,
            "effects": {"sky_color": sky, "fog_color": fog, "water_color": 0x1a2a30 if i != "blacklake" else 0x000000,
                        "water_fog_color": 0x050a0c if i != "blacklake" else 0x000000},
            "carvers": {},
            "features": [[], [], [], [], [], [], [], [], [], [], []],
            "spawners": {k: [] for k in ["monster", "creature", "ambient", "axolotls", "underground_water_creature", "water_creature", "water_ambient", "misc"]},
            "spawn_costs": {},
        }
        w(f"{DATA}/worldgen/biome/{i}.json", biome)
        dim = {"type": f"hollowbeta:{i}", "generator": {"type": "minecraft:flat", "settings": {
            "biome": f"hollowbeta:{i}", "features": False, "lakes": False,
            "layers": [{"block": "minecraft:bedrock", "height": 1}], "structure_overrides": []}}}
        w(f"{DATA}/dimension/{i}.json", dim)
        rows.append(f'        new DimSpec("{i}", "{name}", DimSpec.Pattern.{pat}, {fy}, {h}, "minecraft:{wall}", "minecraft:{floor}", "minecraft:{ceil}", "minecraft:{acc}", DimSpec.Style.{style}, DimSpec.Amb.{amb}, {str(indoor).lower()})')
    java = "package net.bogdanastro.hollowbeta;\n\n/** СГЕНЕРИРОВАНО tools/gen_dims.py — таблица измерений Hollow Beta. */\npublic final class DimSpecs {\n    private DimSpecs() {}\n\n    public static final DimSpec[] ALL = {\n" + ",\n".join(rows) + "\n    };\n\n    public static DimSpec byId(String id) {\n        for (DimSpec d : ALL) if (d.id.equals(id)) return d;\n        return null;\n    }\n\n    public static int indexOf(String id) {\n        for (int i = 0; i < ALL.length; i++) if (ALL[i].id.equals(id)) return i;\n        return -1;\n    }\n}\n"
    open(JAVA, "w", encoding="utf-8").write(java)

    A = [
     ("not_alone", "Ты не один", "Он был в комнате с самого начала.", "minecraft:ender_eye"),
     ("blink", "Моргни", "Пока ты смотрел, он не двигался.", "minecraft:clock"),
     ("wrong_door", "Не та дверь", "Ты открыл то, что не должно открываться.", "minecraft:iron_door"),
     ("below", "Ниже", "Под бедроком тоже есть пол.", "minecraft:bedrock"),
     ("deeper", "Ещё ниже", "Глубина больше не измеряется.", "minecraft:deepslate"),
     ("tester", "Тестировщик №4", "Ты помнишь его имя? Он помнит твоё.", "minecraft:name_tag"),
     ("echo", "Эхо", "Шаги были не твои.", "minecraft:note_block"),
     ("quiet", "Слишком тихо", "Тихо — значит, он близко.", "minecraft:feather"),
     ("lost_chunk", "Пропавший чанк", "Там было что-то. Теперь нет.", "minecraft:map"),
     ("red_sky", "Небо не того цвета", "Закат длится слишком долго.", "minecraft:red_dye"),
     ("book", "Прочитано", "Страницы были пустыми. Теперь нет.", "minecraft:writable_book"),
     ("tape", "Перемотка", "Ты уже видел эту сцену.", "minecraft:music_disc_11"),
     ("file", "Файл на рабочем столе", "Ты точно не создавал его.", "minecraft:paper"),
     ("window", "Окно, которого не было", "Оно закрылось само.", "minecraft:glass_pane"),
     ("giant", "Тень на горизонте", "Ты почувствовал землю под ногами.", "minecraft:iron_boots"),
     ("library", "Тихо, это библиотека", "Не оборачивайся.", "minecraft:book"),
     ("yellow", "Запах мокрого ковра", "Лампы гудят. Они всегда гудят.", "minecraft:yellow_dye"),
     ("pool", "Плавать запрещено", "Вода слишком спокойна.", "minecraft:water_bucket"),
     ("exit", "Выход есть", "Ты нашёл его. Это уже подозрительно.", "minecraft:oak_door"),
     ("banned", "Забанен в этом мире", "Перезайди. Он подождёт.", "minecraft:barrier"),
     ("mask", "Лицо без лица", "Ты видел, как оно моргнуло.", "minecraft:white_banner"),
     ("laugh", "Детский смех", "Здесь нет детей.", "minecraft:cake"),
     ("static", "Помехи", "Что-то пытается пробиться.", "minecraft:redstone_torch"),
     ("end", "Билд 1.7.3_hb", "Наблюдатель не найден.", "minecraft:compass"),
    ]
    for (i, t, d, icon) in A:
        w(f"{DATA}/advancements/{i}.json", {
            "display": {"icon": {"item": icon}, "title": {"text": t}, "description": {"text": d},
                        "frame": "task", "show_toast": True, "announce_to_chat": False, "hidden": True},
            "criteria": {"x": {"trigger": "minecraft:impossible"}}})
    ids = ",\n        ".join(f'"{i}"' for (i, *_rest) in A)
    open(os.path.join(ROOT, "src", "main", "java", "net", "bogdanastro", "hollowbeta", "AchIds.java"), "w", encoding="utf-8").write(
        "package net.bogdanastro.hollowbeta;\n\n/** СГЕНЕРИРОВАНО tools/gen_dims.py */\npublic final class AchIds {\n    private AchIds() {}\n\n    public static final String[] ALL = {\n        " + ids + "\n    };\n}\n")
    print("dims:", len(D), "ach:", len(A))

main()
