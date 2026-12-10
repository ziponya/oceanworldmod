package com.oceanplanet.mod;

import com.oceanplanet.mod.net.ModNetwork;

import net.minecraftforge.common.world.ForgeWorldType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Ocean Planet: тип мира "Планета воды" + лавовая удочка и другие предметы + вкладка достижений.
 * Мод нужен и на клиенте, и на сервере.
 */
@Mod(OceanPlanetMod.MODID)
public class OceanPlanetMod {
    public static final String MODID = "oceanplanet";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    private static final DeferredRegister<ForgeWorldType> WORLD_TYPES =
            DeferredRegister.create(ForgeRegistries.WORLD_TYPES, MODID);

    // Название в меню: ключ перевода generator.oceanplanet.ocean_planet
    public static final RegistryObject<ForgeWorldType> OCEAN_PLANET =
            WORLD_TYPES.register("ocean_planet", OceanPlanetWorldType::create);

    public OceanPlanetMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(bus);
        ModItems.ITEMS.register(bus);
        WORLD_TYPES.register(bus);
        bus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::init);
    }
}
