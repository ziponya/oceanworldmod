package com.oceanplanet.mod;

import java.util.List;

import com.oceanplanet.mod.net.ModNetwork;
import com.oceanplanet.mod.net.StoryPacket;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.BoatEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.FishingRodItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.loot.LootContext;
import net.minecraft.loot.LootParameterSets;
import net.minecraft.loot.LootParameters;
import net.minecraft.loot.LootTable;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Util;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.PacketDistributor;

/** Серверная логика мода. Всё считается на сервере, клиентам уходят только пакеты синхронизации. */
@Mod.EventBusSubscriber(modid = OceanPlanetMod.MODID)
public final class PlanetEvents {
    private static final String KIT_TAG = "oceanplanet_kit";

    private PlanetEvents() {}

    /** Вход в мир: стартовый набор (один раз), предыстория (один раз), синхронизация HUD (всегда). */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        PlayerEntity player = event.getPlayer();
        if (player.level.isClientSide || !(player instanceof ServerPlayerEntity)) {
            return;
        }
        ServerPlayerEntity sp = (ServerPlayerEntity) player;

        if (OceanPlanetWorldType.isOceanPlanet(player.level)) {
            CompoundNBT persisted = PlayerStats.persisted(player);
            if (!persisted.getBoolean(KIT_TAG)) {
                persisted.putBoolean(KIT_TAG, true);

                spawnBoat(player);
                give(player, new ItemStack(Items.FISHING_ROD));
                give(player, new ItemStack(ModItems.LOGBOOK.get()));
                give(player, new ItemStack(ModItems.RAFT.get(), 2));
                give(player, new ItemStack(ModItems.BAIT.get(), 3));
                give(player, new ItemStack(Items.BREAD, 5));
                player.sendMessage(new TranslationTextComponent("message.oceanplanet.welcome"), Util.NIL_UUID);

                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new StoryPacket());
            }
        }
        PlayerStats.sync(sp);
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
        boolean extraRoll = false;

        if (rod.getItem() instanceof GoldenRodItem) {
            luck += 2.0F;
            extraRoll = true;
        }
        ItemStack bait = findBait(player);
        if (!bait.isEmpty()) {
            bait.shrink(1);
            luck += 1.0F;
            extraRoll = true;
        }

        List<ItemStack> bonus = FishingHelper.roll(sw, player, rod, event.getHookEntity().position(),
                FishingHelper.WATER_LOOT, luck);
        if (extraRoll) {
            bonus.addAll(FishingHelper.roll(sw, player, rod, event.getHookEntity().position(),
                    FishingHelper.WATER_LOOT, luck));
        }
        event.getDrops().addAll(bonus);
        PlayerStats.addWater(player);
    }

    private static ItemStack findBait(PlayerEntity player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (main.getItem() == ModItems.BAIT.get()) {
            return main;
        }
        if (off.getItem() == ModItems.BAIT.get()) {
            return off;
        }
        return ItemStack.EMPTY;
    }

    /** Раз в тик на сервере: достижение "Свой островок" + плавающий дроп + чужие лодки. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        PlayerEntity player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level.isClientSide) {
            return;
        }
        if (!OceanPlanetWorldType.isOceanPlanet(player.level)) {
            return;
        }
        SeaLife.tick(player);

        if (player.tickCount % 40 == 0 && player.isOnGround() && !player.isPassenger() && !player.isInWater()) {
            BlockState below = player.level.getBlockState(player.blockPosition().below());
            if (below.getMaterial().isSolid() && !below.is(Blocks.BEDROCK)) {
                AdvancementHelper.grant(player, "mini_island");
            }
        }
    }

    /** Любое наше достижение -> обновляем HUD и список в окне достижений. */
    @SubscribeEvent
    public static void onAdvancement(AdvancementEvent event) {
        if (event.getPlayer() instanceof ServerPlayerEntity
                && OceanPlanetMod.MODID.equals(event.getAdvancement().getId().getNamespace())) {
            PlayerStats.sync((ServerPlayerEntity) event.getPlayer());
        }
    }

    /** Добыча с пиратов. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntityLiving();
        if (entity.level.isClientSide || !entity.getTags().contains(SeaLife.TAG_PIRATE)) {
            return;
        }
        ServerWorld sw = (ServerWorld) entity.level;
        LootTable table = sw.getServer().getLootTables().get(SeaLife.PIRATE_LOOT);
        LootContext ctx = new LootContext.Builder(sw)
                .withParameter(LootParameters.ORIGIN, entity.position())
                .withParameter(LootParameters.THIS_ENTITY, entity)
                .withRandom(sw.random)
                .create(LootParameterSets.SELECTOR);
        for (ItemStack stack : table.getRandomItems(ctx)) {
            event.getDrops().add(new ItemEntity(sw, entity.getX(), entity.getY(), entity.getZ(), stack));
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
