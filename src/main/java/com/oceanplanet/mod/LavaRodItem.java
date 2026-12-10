package com.oceanplanet.mod;

import java.util.List;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FishingRodItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

/**
 * Лавовая удочка.
 *
 *  1. ПКМ, глядя на лаву  -> заброс. Ждём поклёвку (Приманка сокращает ожидание).
 *  2. Когда клюнуло: всплеск, искры и надпись (и в HUD). У вас ~1.2 секунды.
 *  3. Снова ПКМ в этот момент -> добыча из таблицы gameplay/lava_fishing.
 *
 * Расширяет FishingRodItem, поэтому работают чары "Везучий рыболов" и "Приманка".
 * Всё состояние лежит в NBT предмета, своих сущностей нет - работает и в мультиплеере.
 */
public class LavaRodItem extends FishingRodItem {
    private static final String TAG_POS = "CastPos";
    private static final String TAG_BITE = "BiteAt";
    private static final String TAG_LOST = "LostAt";
    private static final String TAG_BIT = "Bit";

    private static final int BITE_WINDOW_TICKS = 25;
    private static final double MAX_DISTANCE_SQR = 16.0D * 16.0D;

    public LavaRodItem(Properties properties) {
        super(properties);
    }

    /** Для HUD: удочка заброшена. */
    public static boolean isCast(ItemStack stack) {
        CompoundNBT tag = stack.getTag();
        return tag != null && tag.contains(TAG_POS);
    }

    /** Для HUD: клюёт, пора подсекать. */
    public static boolean isBiting(ItemStack stack) {
        CompoundNBT tag = stack.getTag();
        return tag != null && tag.contains(TAG_POS) && tag.getBoolean(TAG_BIT);
    }

    @Override
    public ActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (isCast(stack)) {
            if (!world.isClientSide) {
                reelIn(world, player, hand, stack, stack.getTag());
            }
            return ActionResult.sidedSuccess(stack, world.isClientSide());
        }

        BlockRayTraceResult hit = getPlayerPOVHitResult(world, player, RayTraceContext.FluidMode.ANY);
        if (hit.getType() != RayTraceResult.Type.BLOCK
                || !world.getFluidState(hit.getBlockPos()).is(FluidTags.LAVA)) {
            if (!world.isClientSide) {
                player.displayClientMessage(new TranslationTextComponent("message.oceanplanet.aim_at_lava"), true);
            }
            return ActionResult.fail(stack);
        }

        if (!world.isClientSide) {
            int lure = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FISHING_SPEED, stack);
            int wait = Math.max(20, 60 + world.random.nextInt(100) - lure * 25);
            long now = world.getGameTime();

            CompoundNBT t = stack.getOrCreateTag();
            t.putLong(TAG_POS, hit.getBlockPos().asLong());
            t.putLong(TAG_BITE, now + wait);
            t.putLong(TAG_LOST, now + wait + BITE_WINDOW_TICKS);
            t.putBoolean(TAG_BIT, false);

            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.FISHING_BOBBER_THROW, SoundCategory.NEUTRAL, 0.5F,
                    0.4F / (world.random.nextFloat() * 0.4F + 0.8F));
            player.displayClientMessage(new TranslationTextComponent("message.oceanplanet.cast"), true);
        }
        return ActionResult.sidedSuccess(stack, world.isClientSide());
    }

    private void reelIn(World world, PlayerEntity player, Hand hand, ItemStack stack, CompoundNBT tag) {
        long now = world.getGameTime();
        BlockPos pos = BlockPos.of(tag.getLong(TAG_POS));
        boolean hooked = now >= tag.getLong(TAG_BITE) && now <= tag.getLong(TAG_LOST);
        clearCast(stack);

        if (!hooked) {
            player.displayClientMessage(new TranslationTextComponent("message.oceanplanet.too_early"), true);
            return;
        }

        ServerWorld sw = (ServerWorld) world;
        Vector3d origin = Vector3d.atCenterOf(pos).add(0.0D, 0.5D, 0.0D);
        float luck = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FISHING_LUCK, stack) + player.getLuck();

        List<ItemStack> drops = FishingHelper.roll(sw, player, stack, origin, FishingHelper.LAVA_LOOT, luck);
        FishingHelper.deliver(sw, player, origin, drops);

        sw.sendParticles(ParticleTypes.FLAME, origin.x, origin.y + 0.5D, origin.z, 12, 0.3D, 0.2D, 0.3D, 0.02D);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FISHING_BOBBER_RETRIEVE, SoundCategory.NEUTRAL, 1.0F,
                0.4F / (world.random.nextFloat() * 0.4F + 0.8F));

        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        PlayerStats.addLava(player);
        AdvancementHelper.grant(player, "lava_catch");
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (world.isClientSide) {
            return;
        }
        CompoundNBT tag = stack.getTag();
        if (tag == null || !tag.contains(TAG_POS)) {
            return;
        }

        boolean inHand = selected
                || (entity instanceof PlayerEntity && ((PlayerEntity) entity).getOffhandItem() == stack);
        BlockPos pos = BlockPos.of(tag.getLong(TAG_POS));
        Vector3d center = Vector3d.atCenterOf(pos);

        if (!inHand || entity.distanceToSqr(center) > MAX_DISTANCE_SQR) {
            clearCast(stack);
            message(entity, "message.oceanplanet.line_snapped");
            return;
        }

        ServerWorld sw = (ServerWorld) world;
        long now = world.getGameTime();

        if (now % 8L == 0L && !tag.getBoolean(TAG_BIT)) {
            sw.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                    2, 0.15D, 0.05D, 0.15D, 0.01D);
        }

        if (now >= tag.getLong(TAG_BITE) && !tag.getBoolean(TAG_BIT)) {
            tag.putBoolean(TAG_BIT, true);
            sw.sendParticles(ParticleTypes.LAVA, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                    8, 0.2D, 0.1D, 0.2D, 0.0D);
            world.playSound(null, pos, SoundEvents.FISHING_BOBBER_SPLASH, SoundCategory.NEUTRAL, 0.8F, 0.6F);
            message(entity, "message.oceanplanet.bite");
        }

        if (now > tag.getLong(TAG_LOST)) {
            clearCast(stack);
            message(entity, "message.oceanplanet.escaped");
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        // запись NBT при забросе не должна "дёргать" предмет в руке
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    private static void message(Entity entity, String key) {
        if (entity instanceof PlayerEntity) {
            ((PlayerEntity) entity).displayClientMessage(new TranslationTextComponent(key), true);
        }
    }

    private static void clearCast(ItemStack stack) {
        stack.removeTagKey(TAG_POS);
        stack.removeTagKey(TAG_BITE);
        stack.removeTagKey(TAG_LOST);
        stack.removeTagKey(TAG_BIT);
        CompoundNBT tag = stack.getTag();
        if (tag != null && tag.isEmpty()) {
            stack.setTag(null);
        }
    }
}
