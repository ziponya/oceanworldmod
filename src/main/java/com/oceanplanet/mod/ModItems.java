package com.oceanplanet.mod;

import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, OceanPlanetMod.MODID);

    public static final RegistryObject<Item> LAVA_ROD = ITEMS.register("lava_rod",
            () -> new LavaRodItem(new Item.Properties()
                    .tab(ItemGroup.TAB_TOOLS)
                    .durability(150)
                    .fireResistant()));

    private ModItems() {}
}
