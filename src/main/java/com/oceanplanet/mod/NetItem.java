package com.oceanplanet.mod;

import java.util.List;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

/** Рыболовная сеть: ПКМ по воде = мгновенный улов из таблицы воды (без рыбы). Перезарядка 2.5 сек. */
public class NetItem extends Item {
    public NetItem(Properties properties) {
        super(properties);
    }

    @Override
    public ActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockRayTraceResult hit = getPlayerPOVHitResult(world, player, RayTraceContext.FluidMode.SOURCE_ONLY);
        if (hit.getType() != RayTraceResult.Type.BLOCK
                || !world.getFluidState(hit.getBlockPos()).is(FluidTags.WATER)) {
            return ActionResult.pass(stack);
        }

        if (!world.isClientSide) {
            ServerWorld sw = (ServerWorld) world;
            Vector3d origin = Vector3d.atCenterOf(hit.getBlockPos());
            float luck = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FISHING_LUCK, stack) + player.getLuck();

            List<ItemStack> drops = FishingHelper.roll(sw, player, stack, origin, FishingHelper.WATER_LOOT, luck);
            FishingHelper.deliver(sw, player, origin, drops);

            sw.sendParticles(ParticleTypes.SPLASH, origin.x, origin.y + 0.5D, origin.z, 20, 0.3D, 0.1D, 0.3D, 0.1D);
            world.playSound(null, hit.getBlockPos(), SoundEvents.FISHING_BOBBER_SPLASH, SoundCategory.PLAYERS, 1.0F, 1.0F);

            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            player.getCooldowns().addCooldown(this, 50);
            PlayerStats.addWater(player);
        }
        return ActionResult.sidedSuccess(stack, world.isClientSide());
    }
}
