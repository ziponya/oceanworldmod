package com.oceanplanet.mod;

import java.util.function.Consumer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;

import net.minecraft.util.registry.DynamicRegistries;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.SimpleRegistry;
import net.minecraft.world.Dimension;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.Biomes;
import net.minecraft.world.biome.provider.MultiNoiseBiomeProvider;
import net.minecraft.world.biome.provider.SingleBiomeProvider;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.DimensionSettings;
import net.minecraft.world.gen.NoiseChunkGenerator;
import net.minecraft.world.gen.settings.DimensionGeneratorSettings;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.world.ForgeWorldType;

/**
 * Тип мира "Планета воды".
 *
 *  - Обычный мир: бесконечный глубокий океан, дно - один слой бедрока (под воду не нырнуть и ничего не накопать).
 *  - Нижний мир: лавовый океан (уровень лавы поднят до LAVA_SEA_LEVEL).
 *  - Энд: ванильный.
 *
 * Настройки генерации берутся из ванильных, кодируются в JSON, правятся и читаются обратно,
 * поэтому нам не нужно знать приватные конструкторы DimensionSettings.
 */
public final class OceanPlanetWorldType {
    /** Уровень лавы в Незере (в ванили 32). Больше число - больше лавы. */
    public static final int LAVA_SEA_LEVEL = 70;

    private OceanPlanetWorldType() {}

    public static ForgeWorldType create() {
        return new ForgeWorldType(new ForgeWorldType.IChunkGeneratorFactory() {
            @Override
            public ChunkGenerator createChunkGenerator(Registry<Biome> biomes, Registry<DimensionSettings> settings,
                                                       long seed, String generatorSettings) {
                return overworldGenerator(biomes, settings, seed);
            }

            @Override
            public DimensionGeneratorSettings createSettings(DynamicRegistries dyn, long seed, boolean generateStructures,
                                                             boolean bonusChest, String generatorSettings) {
                Registry<Biome> biomes = dyn.registryOrThrow(Registry.BIOME_REGISTRY);
                Registry<DimensionType> types = dyn.registryOrThrow(Registry.DIMENSION_TYPE_REGISTRY);
                Registry<DimensionSettings> settings = dyn.registryOrThrow(Registry.NOISE_GENERATOR_SETTINGS_REGISTRY);

                // ванильные измерения нужны только чтобы взять из них Энд
                SimpleRegistry<Dimension> vanilla = DimensionType.defaultDimensions(types, biomes, settings, seed);

                SimpleRegistry<Dimension> dims = new SimpleRegistry<>(Registry.LEVEL_STEM_REGISTRY, Lifecycle.experimental());
                dims.register(Dimension.OVERWORLD,
                        new Dimension(() -> types.getOrThrow(DimensionType.OVERWORLD_LOCATION),
                                overworldGenerator(biomes, settings, seed)),
                        Lifecycle.stable());
                dims.register(Dimension.NETHER,
                        new Dimension(() -> types.getOrThrow(DimensionType.NETHER_LOCATION),
                                netherGenerator(biomes, settings, seed)),
                        Lifecycle.stable());
                dims.register(Dimension.END, vanilla.get(Dimension.END), Lifecycle.stable());

                return new DimensionGeneratorSettings(seed, generateStructures, bonusChest, dims);
            }
        });
    }

    private static ChunkGenerator overworldGenerator(Registry<Biome> biomes, Registry<DimensionSettings> settings, long seed) {
        DimensionSettings base = settings.getOrThrow(DimensionSettings.OVERWORLD);
        DimensionSettings ocean = edit(base, json -> {
            // Рельеф "отрицательный" везде -> твёрдых блоков нет, всё ниже уровня моря заливается водой.
            JsonObject noise = json.getAsJsonObject("noise");
            if (noise != null) {
                noise.addProperty("density_offset", -100.0D);
            }
            // Шахты в воде нам не нужны (иначе это бесплатные доски и сундуки).
            JsonObject structures = json.getAsJsonObject("structures");
            if (structures != null && structures.has("structures")) {
                structures.getAsJsonObject("structures").remove("minecraft:mineshaft");
            }
        });
        return new NoiseChunkGenerator(new SingleBiomeProvider(biomes.getOrThrow(Biomes.DEEP_OCEAN)), seed, () -> ocean);
    }

    private static ChunkGenerator netherGenerator(Registry<Biome> biomes, Registry<DimensionSettings> settings, long seed) {
        DimensionSettings base = settings.getOrThrow(DimensionSettings.NETHER);
        DimensionSettings lava = edit(base, json -> json.addProperty("sea_level", LAVA_SEA_LEVEL));
        return new NoiseChunkGenerator(MultiNoiseBiomeProvider.Preset.NETHER.biomeSource(biomes, seed), seed, () -> lava);
    }

    private static DimensionSettings edit(DimensionSettings base, Consumer<JsonObject> editor) {
        JsonElement json = DimensionSettings.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, base)
                .getOrThrow(false, OceanPlanetMod.LOGGER::error);
        editor.accept(json.getAsJsonObject());
        return DimensionSettings.DIRECT_CODEC.parse(JsonOps.INSTANCE, json)
                .getOrThrow(false, OceanPlanetMod.LOGGER::error);
    }

    /** То же, но по серверу (для синхронизации с клиентом): мир создан как "Планета воды". */
    public static boolean isOceanPlanetWorld(net.minecraft.server.MinecraftServer server) {
        ServerWorld overworld = server.overworld();
        return overworld != null && overworld.getChunkSource().getGenerator().getBiomeSource() instanceof SingleBiomeProvider;
    }

    /** true, если это обычный мир типа "Планета воды" (один океанический биом везде). */
    public static boolean isOceanPlanet(World world) {
        if (!(world instanceof ServerWorld)) {
            return false;
        }
        ServerWorld sw = (ServerWorld) world;
        return sw.dimension() == World.OVERWORLD
                && sw.getChunkSource().getGenerator().getBiomeSource() instanceof SingleBiomeProvider;
    }
}
