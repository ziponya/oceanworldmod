package com.oceanplanet.mod;

import java.util.List;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.item.BoatEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FishingRodItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootContext;
import net.minecraft.loot.LootParameterSets;
import net.minecraft.loot.LootParameters;
import net.minecraft.loot.LootTable;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Util;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OceanPlanetMod.MODID)
public final class PlanetEvents {
    private static final ResourceLocation WATER_LOOT = new ResourceLocation(OceanPlanetMod.MODID, "gameplay/water_fishing");
    private static final String KIT_TAG = "oceanplanet_kit";

    private PlanetEvents() {}

    /** Первый вход в мир: лодка, удочка, немного еды. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        PlayerEntity player = event.getPlayer();
        if (player.level.isClientSide || !OceanPlanetWorldType.isOceanPlanet(player.level)) {
            return;
        }
        CompoundNBT persisted = player.getPersistentData().getCompound(PlayerEntity.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(KIT_TAG)) {
            return;
        }
        persisted.putBoolean(KIT_TAG, true);
        player.getPersistentData().put(PlayerEntity.PERSISTED_NBT_TAG, persisted);

        spawnBoat(player);
        give(player, new ItemStack(Items.FISHING_ROD));
        give(player, new ItemStack(Items.BREAD, 5));
        player.sendMessage(new TranslationTextComponent("message.oceanplanet.welcome"), Util.NIL_UUID);
    }

    /** Умерли и возродились посреди океана - получаем новую лодку (и удочку, если потеряли). */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        PlayerEntity player = event.getPlayer();
        if (player.level.isClientSide || event.isEndConquered() || !OceanPlanetWorldType.isOceanPlanet(player.level)) {
            return;
        }
        boolean onWater = player.isInWater()
                || player.level.getFluidState(player.blockPosition().below()).is(FluidTags.WATER);
        if (onWater) {
            spawnBoat(player);
            if (!player.inventory.contains(new ItemStack(Items.FISHING_ROD))) {
                give(player, new ItemStack(Items.FISHING_ROD));
            }
        }
    }

    /** Улов обычной удочкой на планете воды: к рыбе добавляются блоки и предметы. */
    @SubscribeEvent
    public static void onFished(ItemFishedEvent event) {
        PlayerEntity player = event.getPlayer();
        World world = player.level;
        if (world.isClientSide || !OceanPlanetWorldType.isOceanPlanet(world)) {
            return;
        }
        ServerWorld sw = (ServerWorld) world;

        ItemStack rod = player.getMainHandItem().getItem() instanceof FishingRodItem
                ? player.getMainHandItem() : player.getOffhandItem();
        float luck = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FISHING_LUCK, rod) + player.getLuck();

        LootTable table = sw.getServer().getLootTables().get(WATER_LOOT);
        LootContext ctx = new LootContext.Builder(sw)
                .withParameter(LootParameters.ORIGIN, event.getHookEntity().position())
                .withParameter(LootParameters.TOOL, rod)
                .withParameter(LootParameters.THIS_ENTITY, event.getHookEntity())
                .withRandom(world.random)
                .withLuck(luck)
                .create(LootParameterSets.FISHING);

        List<ItemStack> bonus = table.getRandomItems(ctx);
        event.getDrops().addAll(bonus);
    }

    /** Достижение "Свой островок": стоим на твёрдом блоке, а не в лодке. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        PlayerEntity player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level.isClientSide || player.tickCount % 40 != 0) {
            return;
        }
        if (!OceanPlanetWorldType.isOceanPlanet(player.level)) {
            return;
        }
        if (player.isOnGround() && !player.isPassenger() && !player.isInWater()) {
            BlockState below = player.level.getBlockState(player.blockPosition().below());
            if (below.getMaterial().isSolid() && !below.is(Blocks.BEDROCK)) {
                AdvancementHelper.grant(player, "mini_island");
            }
        }
    }

    private static void spawnBoat(PlayerEntity player) {
        BoatEntity boat = new BoatEntity(player.level, player.getX(), player.getY(), player.getZ());
        player.level.addFreshEntity(boat);
        player.startRiding(boat);
    }

    private static void give(PlayerEntity player, ItemStack stack) {
        if (!player.addItem(stack)) {
            player.drop(stack, false);
        }
    }
}
