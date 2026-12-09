package com.oceanplanet.mod;

import java.util.List;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.ExperienceOrbEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FishingRodItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.loot.LootContext;
import net.minecraft.loot.LootParameterSets;
import net.minecraft.loot.LootParameters;
import net.minecraft.loot.LootTable;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

/**
 * Лавовая удочка.
 *
 * Как работает (без своей сущности-поплавка, поэтому очень надёжно):
 *  1. ПКМ, глядя на лаву  -> заброс. Ждём поклёвку (Lure сокращает ожидание).
 *  2. Когда клюнуло: всплеск, искры и надпись на экране. У вас ~1.2 секунды.
 *  3. Снова ПКМ в этот момент -> вытаскиваете добычу из таблицы gameplay/lava_fishing.
 *     Слишком рано или поздно -> рыба сорвалась.
 *
 * Расширяет FishingRodItem, поэтому на неё работают чары "Везучий рыболов" и "Приманка".
 */
public class LavaRodItem extends FishingRodItem {
    public static final ResourceLocation LOOT = new ResourceLocation(OceanPlanetMod.MODID, "gameplay/lava_fishing");

    private static final String TAG_POS = "CastPos";
    private static final String TAG_BITE = "BiteAt";
    private static final String TAG_LOST = "LostAt";
    private static final String TAG_BIT = "Bit";

    private static final int BITE_WINDOW_TICKS = 25;
    private static final double MAX_DISTANCE_SQR = 16.0D * 16.0D;

    public LavaRodItem(Properties properties) {
        super(properties);
    }

    @Override
    public ActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundNBT tag = stack.getTag();

        // Уже заброшено -> подсекаем / сматываем
        if (tag != null && tag.contains(TAG_POS)) {
            if (!world.isClientSide) {
                reelIn(world, player, hand, stack, tag);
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
        LootTable table = sw.getServer().getLootTables().get(LOOT);
        float luck = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FISHING_LUCK, stack) + player.getLuck();
        LootContext ctx = new LootContext.Builder(sw)
                .withParameter(LootParameters.ORIGIN, Vector3d.atCenterOf(pos))
                .withParameter(LootParameters.TOOL, stack)
                .withParameter(LootParameters.THIS_ENTITY, player)
                .withRandom(world.random)
                .withLuck(luck)
                .create(LootParameterSets.FISHING);

        List<ItemStack> drops = table.getRandomItems(ctx);
        for (ItemStack drop : drops) {
            ItemEntity item = new ItemEntity(sw, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, drop);
            double dx = player.getX() - item.getX();
            double dy = player.getY() - item.getY();
            double dz = player.getZ() - item.getZ();
            item.setDeltaMovement(dx * 0.1D, dy * 0.1D + Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.08D, dz * 0.1D);
            sw.addFreshEntity(item);
        }
        sw.addFreshEntity(new ExperienceOrbEntity(sw, player.getX(), player.getY() + 0.5D, player.getZ() + 0.5D,
                world.random.nextInt(6) + 1));

        sw.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 12, 0.3D, 0.2D, 0.3D, 0.02D);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FISHING_BOBBER_RETRIEVE, SoundCategory.NEUTRAL, 1.0F,
                0.4F / (world.random.nextFloat() * 0.4F + 0.8F));

        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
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
        // чтобы запись NBT при забросе не вызывала "дёргание" предмета в руке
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
