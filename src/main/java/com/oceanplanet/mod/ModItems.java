package com.oceanplanet.mod;

import net.minecraft.item.Food;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, OceanPlanetMod.MODID);

    public static final RegistryObject<Item> LAVA_ROD = ITEMS.register("lava_rod",
            () -> new LavaRodItem(new Item.Properties().tab(ItemGroup.TAB_TOOLS).durability(150).fireResistant()));

    public static final RegistryObject<Item> GOLDEN_ROD = ITEMS.register("golden_rod",
            () -> new GoldenRodItem(new Item.Properties().tab(ItemGroup.TAB_TOOLS).durability(320)));

    public static final RegistryObject<Item> NET = ITEMS.register("net",
            () -> new NetItem(new Item.Properties().tab(ItemGroup.TAB_TOOLS).durability(64)));

    public static final RegistryObject<Item> BAIT = ITEMS.register("bait",
            () -> new Item(new Item.Properties().tab(ItemGroup.TAB_MISC)));

    public static final RegistryObject<Item> LOGBOOK = ITEMS.register("logbook",
            () -> new LogbookItem(new Item.Properties().tab(ItemGroup.TAB_MISC).stacksTo(1)));

    public static final RegistryObject<Item> SUSHI = ITEMS.register("sushi",
            () -> new Item(new Item.Properties().tab(ItemGroup.TAB_FOOD)
                    .food(new Food.Builder().nutrition(8).saturationMod(0.9F).build())));

    public static final RegistryObject<Item> MAGMA_FISH = ITEMS.register("magma_fish",
            () -> new Item(new Item.Properties().tab(ItemGroup.TAB_FOOD)
                    .food(new Food.Builder().nutrition(6).saturationMod(0.8F).alwaysEat()
                            .effect(() -> new EffectInstance(Effects.FIRE_RESISTANCE, 1200), 1.0F).build())));

    public static final RegistryObject<Item> RAFT = ITEMS.register("raft",
            () -> new RaftItem(ModBlocks.RAFT.get(), new Item.Properties().tab(ItemGroup.TAB_BUILDING_BLOCKS)));

    private ModItems() {}
}
