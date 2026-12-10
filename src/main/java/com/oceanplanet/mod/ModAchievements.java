package com.oceanplanet.mod;

import java.util.Set;

/** Список достижений мода (общий для сервера и клиента; только строки, без клиентских классов). */
public final class ModAchievements {
    /** {id, иконка, рамка} - порядок = порядок в экране достижений. Должен совпадать с data/oceanplanet/advancements. */
    public static final String[][] ALL = {
            {"root", "minecraft:fishing_rod", "task"},
            {"first_catch", "minecraft:cod", "task"},
            {"logs", "minecraft:oak_log", "task"},
            {"workbench", "minecraft:crafting_table", "task"},
            {"furnace", "minecraft:furnace", "task"},
            {"fresh_fish", "minecraft:cooked_salmon", "task"},
            {"mini_island", "minecraft:sand", "goal"},
            {"iron", "minecraft:iron_ingot", "task"},
            {"bucket", "minecraft:bucket", "task"},
            {"obsidian", "minecraft:obsidian", "goal"},
            {"portal", "minecraft:flint_and_steel", "goal"},
            {"lava_rod", "oceanplanet:lava_rod", "goal"},
            {"lava_catch", "minecraft:magma_block", "task"},
            {"glowstone", "minecraft:glowstone_dust", "task"},
            {"ancient_debris", "minecraft:ancient_debris", "challenge"},
            {"blaze_rod", "minecraft:blaze_rod", "task"},
            {"drowned", "minecraft:trident", "task"},
            {"eye", "minecraft:ender_eye", "goal"},
            {"end", "minecraft:end_stone", "goal"},
            {"dragon", "minecraft:dragon_head", "challenge"},
    };

    /** Основная цепочка: именно по ней HUD подсказывает "Цель". */
    public static final String[] GOAL_ORDER = {
            "first_catch", "logs", "workbench", "furnace", "iron", "bucket", "obsidian", "portal",
            "lava_rod", "lava_catch", "blaze_rod", "eye", "end", "dragon"
    };

    public static final String[] IDS = new String[ALL.length];

    static {
        for (int i = 0; i < ALL.length; i++) {
            IDS[i] = ALL[i][0];
        }
    }

    private ModAchievements() {}

    /** Первая невыполненная цель основной цепочки или null, если всё сделано. */
    public static String nextGoal(Set<String> earned) {
        for (String id : GOAL_ORDER) {
            if (!earned.contains(id)) {
                return id;
            }
        }
        return null;
    }
}
