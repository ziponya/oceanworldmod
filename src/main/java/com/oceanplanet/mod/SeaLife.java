package com.oceanplanet.mod;

import java.util.List;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.item.BoatEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.merchant.villager.WanderingTraderEntity;
import net.minecraft.entity.monster.PillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.server.ServerWorld;

/**
 * Жизнь океана (только на Планете воды):
 *  - Плавающий дроп: на поверхности воды вокруг игрока время от времени появляются предметы
 *    (обломки, бочки, брёвна...) с подсветкой. Их можно подцепить обычной удочкой: забросить рядом и подсечь.
 *  - Чужие лодки: раз в несколько минут на горизонте появляется лодка - либо с торговцем (меняйте добычу),
 *    либо пиратская с пиллагерами (убейте - заберёте добычу).
 */
public final class SeaLife {
    public static final String TAG_FLOTSAM = "oc_flotsam";
    public static final String TAG_TRADER_BOAT = "oc_trader_boat";
    public static final String TAG_PIRATE_BOAT = "oc_pirate_boat";
    public static final String TAG_PIRATE = "oc_pirate";

    public static final ResourceLocation FLOTSAM_LOOT = new ResourceLocation(OceanPlanetMod.MODID, "gameplay/flotsam");
    public static final ResourceLocation PIRATE_LOOT = new ResourceLocation(OceanPlanetMod.MODID, "gameplay/pirate_loot");

    private static final int MAX_FLOTSAM_NEAR_PLAYER = 6;

    private SeaLife() {}

    /** Вызывать раз в тик для игрока на Планете воды (на сервере). */
    public static void tick(PlayerEntity player) {
        if (!(player.level instanceof ServerWorld)) {
            return;
        }
        ServerWorld world = (ServerWorld) player.level;
        int t = player.tickCount;
        if (t % 200 == 100) {
            spawnFlotsam(world, player);
        }
        if (t % 6000 == 3000) {
            spawnForeignBoat(world, player);
        }
    }

    private static Vector3d randomSurfacePoint(ServerWorld world, PlayerEntity player, double min, double max) {
        double angle = world.random.nextDouble() * Math.PI * 2.0D;
        double dist = min + world.random.nextDouble() * (max - min);
        double x = player.getX() + Math.cos(angle) * dist;
        double z = player.getZ() + Math.sin(angle) * dist;
        int sea = world.getSeaLevel();
        // только открытая вода (не на плоту и не на платформе)
        if (!world.getFluidState(new BlockPos(x, sea - 1, z)).is(FluidTags.WATER)) {
            return null;
        }
        return new Vector3d(x, sea + 0.2D, z);
    }

    private static void spawnFlotsam(ServerWorld world, PlayerEntity player) {
        List<ItemEntity> near = world.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(40.0D),
                e -> e.getTags().contains(TAG_FLOTSAM));
        if (near.size() >= MAX_FLOTSAM_NEAR_PLAYER || world.random.nextInt(3) == 0) {
            return;
        }
        Vector3d pos = randomSurfacePoint(world, player, 8.0D, 22.0D);
        if (pos == null) {
            return;
        }
        List<ItemStack> stacks = FishingHelper.roll(world, player, ItemStack.EMPTY, pos, FLOTSAM_LOOT, 0.0F);
        for (ItemStack stack : stacks) {
            ItemEntity item = new ItemEntity(world, pos.x, pos.y, pos.z, stack);
            item.addTag(TAG_FLOTSAM);
            item.setGlowing(true);
            world.addFreshEntity(item);
        }
        world.sendParticles(ParticleTypes.SPLASH, pos.x, pos.y, pos.z, 10, 0.3D, 0.1D, 0.3D, 0.05D);
    }

    private static void spawnForeignBoat(ServerWorld world, PlayerEntity player) {
        if (world.random.nextInt(2) == 0) {
            return;
        }
        // не больше одной чужой лодки рядом
        List<BoatEntity> boats = world.getEntitiesOfClass(BoatEntity.class, player.getBoundingBox().inflate(120.0D),
                b -> b.getTags().contains(TAG_TRADER_BOAT) || b.getTags().contains(TAG_PIRATE_BOAT));
        if (!boats.isEmpty()) {
            return;
        }
        Vector3d pos = randomSurfacePoint(world, player, 36.0D, 56.0D);
        if (pos == null) {
            return;
        }

        boolean pirates = world.random.nextInt(10) < 3 && world.getDifficulty() != Difficulty.PEACEFUL;
        BoatEntity boat = new BoatEntity(world, pos.x, world.getSeaLevel(), pos.z);
        boat.addTag(pirates ? TAG_PIRATE_BOAT : TAG_TRADER_BOAT);
        world.addFreshEntity(boat);

        if (pirates) {
            int crew = 1 + world.random.nextInt(2);
            for (int i = 0; i < crew; i++) {
                PillagerEntity pirate = EntityType.PILLAGER.create(world);
                if (pirate == null) {
                    continue;
                }
                pirate.moveTo(pos.x, world.getSeaLevel(), pos.z, 0.0F, 0.0F);
                pirate.finalizeSpawn(world, world.getCurrentDifficultyAt(boat.blockPosition()), SpawnReason.EVENT, null, null);
                pirate.addTag(TAG_PIRATE);
                pirate.setPersistenceRequired();
                world.addFreshEntity(pirate);
                pirate.startRiding(boat, true);
            }
            player.displayClientMessage(new TranslationTextComponent("message.oceanplanet.pirate_boat"), false);
        } else {
            WanderingTraderEntity trader = EntityType.WANDERING_TRADER.create(world);
            if (trader != null) {
                trader.moveTo(pos.x, world.getSeaLevel(), pos.z, 0.0F, 0.0F);
                trader.setDespawnDelay(24000);
                trader.setGlowing(true);
                world.addFreshEntity(trader);
                trader.startRiding(boat, true);
            }
            player.displayClientMessage(new TranslationTextComponent("message.oceanplanet.trader_boat"), false);
        }
    }
}
