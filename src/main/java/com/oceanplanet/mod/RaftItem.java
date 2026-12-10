package com.oceanplanet.mod;

import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUseContext;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;

/**
 * Плот. Обычные блоки нельзя поставить на воду "в пустоту" - не во что кликнуть.
 * Плот можно: смотрим на воду, ПКМ - он ложится на место воды (как кувшинка, но целым блоком).
 * Дальше от плота можно строить обычными блоками.
 */
public class RaftItem extends BlockItem {
    public RaftItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public ActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        BlockRayTraceResult hit = getPlayerPOVHitResult(world, player, RayTraceContext.FluidMode.SOURCE_ONLY);
        if (hit.getType() != RayTraceResult.Type.BLOCK
                || !world.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
            return ActionResult.pass(player.getItemInHand(hand));
        }
        ActionResultType result = this.useOn(new ItemUseContext(player, hand, hit));
        return new ActionResult<>(result, player.getItemInHand(hand));
    }
}
