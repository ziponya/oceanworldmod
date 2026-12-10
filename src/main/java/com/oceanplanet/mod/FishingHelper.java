package com.oceanplanet.mod;

import java.util.List;

import net.minecraft.entity.item.ExperienceOrbEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootContext;
import net.minecraft.loot.LootParameterSets;
import net.minecraft.loot.LootParameters;
import net.minecraft.loot.LootTable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;

/** Общая логика "бросить таблицу добычи рыбалки" для удочек и сети. */
public final class FishingHelper {
    public static final ResourceLocation WATER_LOOT = new ResourceLocation(OceanPlanetMod.MODID, "gameplay/water_fishing");
    public static final ResourceLocation LAVA_LOOT = new ResourceLocation(OceanPlanetMod.MODID, "gameplay/lava_fishing");

    private FishingHelper() {}

    public static List<ItemStack> roll(ServerWorld world, PlayerEntity player, ItemStack tool, Vector3d origin,
                                       ResourceLocation tableId, float luck) {
        LootTable table = world.getServer().getLootTables().get(tableId);
        LootContext ctx = new LootContext.Builder(world)
                .withParameter(LootParameters.ORIGIN, origin)
                .withParameter(LootParameters.TOOL, tool)
                .withParameter(LootParameters.THIS_ENTITY, player)
                .withRandom(world.random)
                .withLuck(luck)
                .create(LootParameterSets.FISHING);
        return table.getRandomItems(ctx);
    }

    /** Предметы вылетают из точки улова к игроку + немного опыта. */
    public static void deliver(ServerWorld world, PlayerEntity player, Vector3d origin, List<ItemStack> drops) {
        for (ItemStack drop : drops) {
            ItemEntity item = new ItemEntity(world, origin.x, origin.y + 0.5D, origin.z, drop);
            double dx = player.getX() - item.getX();
            double dy = player.getY() - item.getY();
            double dz = player.getZ() - item.getZ();
            item.setDeltaMovement(dx * 0.1D, dy * 0.1D + Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.08D, dz * 0.1D);
            world.addFreshEntity(item);
        }
        world.addFreshEntity(new ExperienceOrbEntity(world, player.getX(), player.getY() + 0.5D, player.getZ() + 0.5D,
                world.random.nextInt(6) + 1));
    }
}
