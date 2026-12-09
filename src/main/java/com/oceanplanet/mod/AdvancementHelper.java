package com.oceanplanet.mod;

import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.ResourceLocation;

/** Выдача достижений из кода (для тех, у которых критерий "minecraft:impossible"). */
public final class AdvancementHelper {
    private AdvancementHelper() {}

    public static void grant(PlayerEntity player, String id) {
        if (!(player instanceof ServerPlayerEntity)) {
            return;
        }
        ServerPlayerEntity sp = (ServerPlayerEntity) player;
        Advancement adv = sp.server.getAdvancements().getAdvancement(new ResourceLocation(OceanPlanetMod.MODID, id));
        if (adv != null) {
            sp.getAdvancements().award(adv, "done");
        }
    }
}
