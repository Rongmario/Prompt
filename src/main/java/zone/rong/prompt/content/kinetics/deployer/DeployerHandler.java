/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.deployer;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlockEntity.Mode;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * What a deployer actually does when it reaches out: interact with an entity in the way, else
 * punch or right click the block two along.
 *
 * <p>Create's own handler covers a long list of special cases. None of them are handled here, so
 * this is the plain interaction path. See {@code docs/divergences.md}.
 */
public final class DeployerHandler {

    private DeployerHandler() {}

    /**
     * Whether it is worth extending at all. Create's check, which stops a deployer placing the
     * same block over and over or emptying a bucket into the fluid it just poured.
     */
    public static boolean shouldActivate(ItemStack held, World world, BlockPos target,
                                         @Nullable EnumFacing facing) {
        if (held.getItem() instanceof ItemBlock block
            && world.getBlockState(target).getBlock() == block.getBlock()) {
            return false;
        }
        // The belt or depot says when an item is ready to be worked on.
        return held.isEmpty() || facing != EnumFacing.DOWN || BlockEntityBehaviour.get(world, target,
            TransportedItemStackHandlerBehaviour.TYPE) == null;
    }

    public static void activate(DeployerFakePlayer player, Vec3d center, BlockPos clickedPos,
                                Vec3d movement, Mode mode) {
        World world = player.world;
        Vec3d rayOrigin = center.add(movement.scale(3 / 2.0D + 1 / 64.0D));
        player.setPosition(rayOrigin.x, rayOrigin.y, rayOrigin.z);

        if (interactWithEntity(player, clickedPos, mode)) {
            return;
        }

        EnumFacing face = EnumFacing.getFacingFromVector((float) movement.x, (float) movement.y,
            (float) movement.z).getOpposite();

        if (mode == Mode.PUNCH) {
            punchBlock(player, world, clickedPos, face);
            return;
        }
        useOnBlock(player, world, clickedPos, face);
    }

    /**
     * An entity in the target block takes priority over the block itself.
     */
    private static boolean interactWithEntity(DeployerFakePlayer player, BlockPos clickedPos, Mode mode) {
        World world = player.world;
        List<Entity> entities = world.getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(clickedPos));
        if (entities.isEmpty()) {
            return false;
        }

        Entity entity = entities.get(world.rand.nextInt(entities.size()));

        if (mode == Mode.PUNCH) {
            player.attackTargetEntityWithCurrentItem(entity);
            return true;
        }

        if (entity.processInitialInteract(player, EnumHand.MAIN_HAND)) {
            return true;
        }
        ItemStack held = player.getHeldItemMainhand();
        return !held.isEmpty() && entity instanceof EntityLivingBase living
            && held.interactWithEntity(player, living, EnumHand.MAIN_HAND);
    }

    /**
     * Accumulates destroy progress the same way a player holding the button does, so a deployer
     * is as slow as the tool it holds.
     */
    private static void punchBlock(DeployerFakePlayer player, World world, BlockPos pos, EnumFacing face) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() == Blocks.AIR) {
            player.clearBreakingProgress();
            return;
        }

        state.getBlock().onBlockClicked(world, pos, player);
        if (player.getHeldItemMainhand().isEmpty()) {
            return;
        }

        float step = state.getBlock().getPlayerRelativeBlockHardness(state, player, world, pos) * 16.0F;
        float before = pos.equals(player.breakingPos) ? player.breakingProgress : 0;
        float progress = before + step;

        world.playSound(null, pos, state.getBlock().getSoundType(state, world, pos, player).getHitSound(),
            SoundCategory.NEUTRAL, 0.25F, 1.0F);

        if (progress >= 1) {
            player.clearBreakingProgress();
            player.interactionManager.tryHarvestBlock(pos);
            return;
        }
        if (progress <= 0) {
            player.clearBreakingProgress();
            return;
        }

        if ((int) (before * 10) != (int) (progress * 10)) {
            world.sendBlockBreakProgress(player.getEntityId(), pos,
                MathHelper.clamp((int) (progress * 10), 0, 9));
        }
        player.breakingPos = pos;
        player.breakingProgress = progress;
    }

    /**
     * The item's own use first, then the block's, then the item on the block, then the item on its
     * own. Vanilla's order.
     */
    private static void useOnBlock(DeployerFakePlayer player, World world, BlockPos pos, EnumFacing face) {
        ItemStack held = player.getHeldItemMainhand();
        IBlockState state = world.getBlockState(pos);
        float hitX = 0.5F;
        float hitY = 0.5F;
        float hitZ = 0.5F;

        if (ForgeHooks.onRightClickBlock(player, EnumHand.MAIN_HAND, pos, face,
            new Vec3d(pos).add(hitX, hitY, hitZ)).isCanceled()) {
            return;
        }

        if (!held.isEmpty() && held.onItemUseFirst(player, world, pos, EnumHand.MAIN_HAND, face,
            hitX, hitY, hitZ) == EnumActionResult.SUCCESS) {
            return;
        }

        if (state.getBlock().onBlockActivated(world, pos, state, player, EnumHand.MAIN_HAND, face,
            hitX, hitY, hitZ)) {
            return;
        }

        if (held.isEmpty()) {
            return;
        }

        if (held.onItemUse(player, world, pos, EnumHand.MAIN_HAND, face, hitX, hitY, hitZ)
            == EnumActionResult.SUCCESS) {
            return;
        }

        ActionResult<ItemStack> result = held.useItemRightClick(world, player, EnumHand.MAIN_HAND);
        if (result.getType() == EnumActionResult.SUCCESS) {
            player.setHeldItem(EnumHand.MAIN_HAND, result.getResult());
        }
    }
}
