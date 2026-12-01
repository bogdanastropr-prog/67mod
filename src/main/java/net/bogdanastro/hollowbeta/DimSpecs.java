package net.bogdanastro.hollowbeta;

/** СГЕНЕРИРОВАНО tools/gen_dims.py — таблица измерений Hollow Beta. */
public final class DimSpecs {
    private DimSpecs() {}

    public static final DimSpec[] ALL = {
        new DimSpec("library", "Бесконечная библиотека", DimSpec.Pattern.ROOMS, 20, 14, "minecraft:dark_oak_planks", "minecraft:spruce_planks", "minecraft:dark_oak_planks", "minecraft:bookshelf", DimSpec.Style.DOOR, DimSpec.Amb.LIBRARY, true),
        new DimSpec("yellow", "Жёлтые комнаты", DimSpec.Pattern.MAZE, 20, 5, "minecraft:yellow_terracotta", "minecraft:brown_terracotta", "minecraft:sandstone", "minecraft:redstone_lamp", DimSpec.Style.DOOR, DimSpec.Amb.BUZZ, true),
        new DimSpec("pool", "Бассейны", DimSpec.Pattern.POOL, 20, 10, "minecraft:white_concrete", "minecraft:light_blue_terracotta", "minecraft:quartz_block", "minecraft:water", DimSpec.Style.WELL, DimSpec.Amb.DRIP, true),
        new DimSpec("garage", "Парковка", DimSpec.Pattern.PILLARS, 20, 5, "minecraft:gray_concrete", "minecraft:stone", "minecraft:smooth_stone", "minecraft:yellow_concrete", DimSpec.Style.STAIRS, DimSpec.Amb.HUM, true),
        new DimSpec("hospital", "Больница", DimSpec.Pattern.MAZE, 20, 4, "minecraft:white_concrete", "minecraft:light_gray_concrete", "minecraft:white_concrete", "minecraft:green_concrete", DimSpec.Style.DOOR, DimSpec.Amb.RADIO, true),
        new DimSpec("school", "Школа", DimSpec.Pattern.ROOMS, 20, 6, "minecraft:smooth_sandstone", "minecraft:birch_planks", "minecraft:white_terracotta", "minecraft:oak_planks", DimSpec.Style.DOOR, DimSpec.Amb.BELLS, true),
        new DimSpec("subway", "Метро", DimSpec.Pattern.MAZE, 20, 5, "minecraft:stone_bricks", "minecraft:smooth_stone", "minecraft:stone_bricks", "minecraft:iron_bars", DimSpec.Style.STAIRS, DimSpec.Amb.HUM, true),
        new DimSpec("city", "Ночной город", DimSpec.Pattern.CITY, 20, 40, "minecraft:black_concrete", "minecraft:gray_concrete", "minecraft:black_concrete", "minecraft:gray_concrete", DimSpec.Style.MIRROR, DimSpec.Amb.WIND, false),
        new DimSpec("redfield", "Красное поле", DimSpec.Pattern.FIELD, 40, 8, "minecraft:spruce_log", "minecraft:red_sand", "minecraft:spruce_log", "minecraft:netherrack", DimSpec.Style.HOLE, DimSpec.Amb.WIND, false),
        new DimSpec("whitevoid", "Белая пустота", DimSpec.Pattern.PLAIN, 20, 0, "minecraft:white_concrete", "minecraft:white_concrete", "minecraft:white_concrete", "minecraft:white_concrete", DimSpec.Style.MIRROR, DimSpec.Amb.TINNITUS, false),
        new DimSpec("flooded", "Затопленный зал", DimSpec.Pattern.FLOOD, 20, 12, "minecraft:deepslate_bricks", "minecraft:deepslate_tiles", "minecraft:deepslate_bricks", "minecraft:water", DimSpec.Style.WELL, DimSpec.Amb.DRIP, true),
        new DimSpec("stairs", "Бесконечные лестницы", DimSpec.Pattern.STAIRS, 20, 0, "minecraft:stone_bricks", "minecraft:stone_bricks", "minecraft:stone_bricks", "minecraft:stone_bricks", DimSpec.Style.STAIRS, DimSpec.Amb.ECHO, false),
        new DimSpec("ossuary", "Костница", DimSpec.Pattern.ROOMS, 20, 8, "minecraft:bone_block", "minecraft:deepslate_bricks", "minecraft:bone_block", "minecraft:bone_block", DimSpec.Style.HOLE, DimSpec.Amb.WHISPERS, true),
        new DimSpec("flesh", "Плоть", DimSpec.Pattern.MAZE, 20, 4, "minecraft:nether_wart_block", "minecraft:red_nether_bricks", "minecraft:nether_wart_block", "minecraft:shroomlight", DimSpec.Style.HOLE, DimSpec.Amb.HEART, true),
        new DimSpec("office", "Офис", DimSpec.Pattern.ROOMS, 20, 4, "minecraft:light_gray_concrete", "minecraft:gray_wool", "minecraft:white_concrete", "minecraft:iron_bars", DimSpec.Style.DOOR, DimSpec.Amb.BUZZ, true),
        new DimSpec("mall", "Пустой торговый центр", DimSpec.Pattern.PILLARS, 20, 14, "minecraft:smooth_quartz", "minecraft:polished_andesite", "minecraft:smooth_quartz", "minecraft:quartz_block", DimSpec.Style.STAIRS, DimSpec.Amb.MUZAK, true),
        new DimSpec("hotel", "Отель", DimSpec.Pattern.MAZE, 20, 5, "minecraft:red_terracotta", "minecraft:red_wool", "minecraft:dark_oak_planks", "minecraft:dark_oak_planks", DimSpec.Style.DOOR, DimSpec.Amb.CREAK, true),
        new DimSpec("deadwood", "Лес мёртвых", DimSpec.Pattern.FIELD, 40, 20, "minecraft:spruce_log", "minecraft:podzol", "minecraft:spruce_log", "minecraft:coarse_dirt", DimSpec.Style.TREE, DimSpec.Amb.WIND, false),
        new DimSpec("saltflat", "Солёная равнина", DimSpec.Pattern.FIELD, 40, 0, "minecraft:calcite", "minecraft:smooth_quartz", "minecraft:calcite", "minecraft:white_concrete_powder", DimSpec.Style.MIRROR, DimSpec.Amb.TINNITUS, false),
        new DimSpec("playground", "Пустая площадка", DimSpec.Pattern.FIELD, 40, 6, "minecraft:iron_bars", "minecraft:gravel", "minecraft:iron_bars", "minecraft:red_sand", DimSpec.Style.HOLE, DimSpec.Amb.MUSICBOX, false),
        new DimSpec("apartment", "Квартира", DimSpec.Pattern.ROOMS, 20, 4, "minecraft:white_terracotta", "minecraft:oak_planks", "minecraft:white_concrete", "minecraft:oak_planks", DimSpec.Style.DOOR, DimSpec.Amb.KNOCKS, true),
        new DimSpec("blacklake", "Чёрное озеро", DimSpec.Pattern.FLOOD, 20, 30, "minecraft:black_concrete", "minecraft:blackstone", "minecraft:black_concrete", "minecraft:water", DimSpec.Style.WELL, DimSpec.Amb.BREATHING, false),
        new DimSpec("testroom", "Тестовая комната", DimSpec.Pattern.PLAIN, 20, 0, "minecraft:black_concrete", "minecraft:magenta_concrete", "minecraft:black_concrete", "minecraft:black_concrete", DimSpec.Style.TV, DimSpec.Amb.GLITCH, false),
        new DimSpec("antenna", "Антенное поле", DimSpec.Pattern.FIELD, 40, 40, "minecraft:iron_bars", "minecraft:coarse_dirt", "minecraft:iron_bars", "minecraft:red_concrete", DimSpec.Style.TV, DimSpec.Amb.RADIO, false),
        new DimSpec("under_1", "Подбедрочье I: серые залы", DimSpec.Pattern.CAVE, 20, 10, "minecraft:deepslate", "minecraft:cobbled_deepslate", "minecraft:bedrock", "minecraft:deepslate_bricks", DimSpec.Style.FALL, DimSpec.Amb.WIND, true),
        new DimSpec("under_2", "Подбедрочье II: море лавы", DimSpec.Pattern.CAVE, 20, 14, "minecraft:blackstone", "minecraft:magma_block", "minecraft:bedrock", "minecraft:obsidian", DimSpec.Style.FALL, DimSpec.Amb.RUMBLE, true),
        new DimSpec("under_3", "Подбедрочье III: песок душ", DimSpec.Pattern.CAVE, 20, 10, "minecraft:soul_sand", "minecraft:soul_sand", "minecraft:bedrock", "minecraft:blackstone", DimSpec.Style.FALL, DimSpec.Amb.WHISPERS, true),
        new DimSpec("under_4", "Подбедрочье IV: ребра", DimSpec.Pattern.CAVE, 20, 12, "minecraft:bone_block", "minecraft:deepslate_bricks", "minecraft:bedrock", "minecraft:bone_block", DimSpec.Style.FALL, DimSpec.Amb.HEART, true),
        new DimSpec("under_5", "Подбедрочье V: тишина", DimSpec.Pattern.CAVE, 20, 16, "minecraft:sculk", "minecraft:sculk", "minecraft:bedrock", "minecraft:deepslate", DimSpec.Style.FALL, DimSpec.Amb.TINNITUS, true),
        new DimSpec("under_6", "Подбедрочье VI: конец", DimSpec.Pattern.CAVE, 20, 20, "minecraft:end_stone", "minecraft:end_stone", "minecraft:bedrock", "minecraft:crying_obsidian", DimSpec.Style.FALL, DimSpec.Amb.DRONE, true)
    };

    public static DimSpec byId(String id) {
        for (DimSpec d : ALL) if (d.id.equals(id)) return d;
        return null;
    }

    public static int indexOf(String id) {
        for (int i = 0; i < ALL.length; i++) if (ALL[i].id.equals(id)) return i;
        return -1;
    }
}
