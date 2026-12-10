package com.oceanplanet.mod;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, OceanPlanetMod.MODID);

    /** Плот: плотный блок, который кладётся прямо на воду (на место воды). */
    public static final RegistryObject<Block> RAFT = BLOCKS.register("raft",
            () -> new Block(AbstractBlock.Properties.of(Material.WOOD).strength(1.5F, 3.0F).sound(SoundType.WOOD)));

    private ModBlocks() {}
}
