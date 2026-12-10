package com.oceanplanet.mod.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.oceanplanet.mod.OceanPlanetMod;

import net.minecraftforge.fml.loading.FMLPaths;

/** Клиентское состояние: данные от сервера + список достижений, полученных "когда-либо" (для главного меню). */
public final class ClientData {
    /** Мир - Планета воды (иначе HUD скрыт). */
    public static boolean planet;
    public static int water;
    public static int lava;
    /** Достижения в ТЕКУЩЕМ мире. */
    public static final Set<String> earned = new HashSet<>();
    /** Достижения по всем мирам (хранятся в config/oceanplanet_achievements.txt). */
    public static final Set<String> ever = new HashSet<>();

    public static boolean pendingStory;
    public static boolean hudVisible = true;

    private static boolean loaded;
    /** Первая синхронизация после входа не должна выдавать пачку уведомлений. */
    private static boolean synced;

    private ClientData() {}

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("oceanplanet_achievements.txt");
    }

    public static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            Path f = file();
            if (Files.exists(f)) {
                for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
                    String id = line.trim();
                    if (!id.isEmpty()) {
                        ever.add(id);
                    }
                }
            }
        } catch (IOException e) {
            OceanPlanetMod.LOGGER.warn("Could not read achievements file", e);
        }
    }

    public static void apply(boolean planetWorld, int waterCatches, int lavaCatches, List<String> earnedIds) {
        ensureLoaded();
        if (synced) {
            for (String id : earnedIds) {
                if (!earned.contains(id)) {
                    AchievementPopups.push(id);
                }
            }
        }
        synced = true;
        planet = planetWorld;
        water = waterCatches;
        lava = lavaCatches;
        earned.clear();
        earned.addAll(earnedIds);
        if (ever.addAll(earnedIds)) {
            save();
        }
    }

    /** Выход из мира. */
    public static void reset() {
        synced = false;
        planet = false;
        water = 0;
        lava = 0;
        earned.clear();
        AchievementPopups.clear();
    }

    private static void save() {
        try {
            Files.write(file(), ever, StandardCharsets.UTF_8);
        } catch (IOException e) {
            OceanPlanetMod.LOGGER.warn("Could not save achievements file", e);
        }
    }
}
