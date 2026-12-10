package com.oceanplanet.mod;

import java.util.ArrayList;
import java.util.List;

import com.oceanplanet.mod.net.ModNetwork;
import com.oceanplanet.mod.net.SyncPacket;

import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.network.PacketDistributor;

/** Серверная статистика игрока (хранится в PlayerPersisted, переживает смерть) и её отправка клиенту. */
public final class PlayerStats {
    private static final String WATER = "oc_water";
    private static final String LAVA = "oc_lava";

    private PlayerStats() {}

    public static CompoundNBT persisted(PlayerEntity player) {
        CompoundNBT root = player.getPersistentData();
        if (!root.contains(PlayerEntity.PERSISTED_NBT_TAG, Constants.NBT.TAG_COMPOUND)) {
            root.put(PlayerEntity.PERSISTED_NBT_TAG, new CompoundNBT());
        }
        return root.getCompound(PlayerEntity.PERSISTED_NBT_TAG);
    }

    public static void addWater(PlayerEntity player) {
        add(player, WATER);
    }

    public static void addLava(PlayerEntity player) {
        add(player, LAVA);
    }

    private static void add(PlayerEntity player, String key) {
        CompoundNBT data = persisted(player);
        data.putInt(key, data.getInt(key) + 1);
        if (player instanceof ServerPlayerEntity) {
            sync((ServerPlayerEntity) player);
        }
    }

    /** Отправить игроку: счётчики, список выполненных достижений мода, флаг "это Планета воды". */
    public static void sync(ServerPlayerEntity player) {
        CompoundNBT data = persisted(player);
        List<String> earned = new ArrayList<>();
        for (String id : ModAchievements.IDS) {
            Advancement adv = player.server.getAdvancements().getAdvancement(new ResourceLocation(OceanPlanetMod.MODID, id));
            if (adv != null && player.getAdvancements().getOrStartProgress(adv).isDone()) {
                earned.add(id);
            }
        }
        SyncPacket msg = new SyncPacket(OceanPlanetWorldType.isOceanPlanetWorld(player.server),
                data.getInt(WATER), data.getInt(LAVA), earned);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }
}
