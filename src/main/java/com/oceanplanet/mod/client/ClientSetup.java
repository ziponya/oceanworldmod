package com.oceanplanet.mod.client;

import com.oceanplanet.mod.OceanPlanetMod;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = OceanPlanetMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        ClientRegistry.registerKeyBinding(ClientKeys.STORY);
        ClientRegistry.registerKeyBinding(ClientKeys.ACHIEVEMENTS);
        ClientRegistry.registerKeyBinding(ClientKeys.HUD);
    }
}
