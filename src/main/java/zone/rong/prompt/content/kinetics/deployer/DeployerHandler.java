/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.deployer;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.BlockStaticLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemAppleGold;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemChorusFruit;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlockEntity.Mode;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * What a deployer actually does when it reaches out: interact with an entity in the way, else
 * punch or right click the block two along.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class DeployerHandler {

    private DeployerHandler() {}

    /**
     * Whether it is worth extending at all. Create's check, which stops a deployer placing the
     * same block over and over or emptying a bucket into the fluid it just poured.
     */
    public static boolean shouldActivate(ItemStack held, World world, BlockPos target,
                                         @Nullable EnumFacing facing) {
        IBlockState state = world.getBlockState(target);
        if (held.getItem() instanceof ItemBlock block && state.getBlock() == block.getBlock()) {
            return false;
        }
        FluidStack fluid = FluidUtil.getFluidContained(held);
        if (fluid != null && isSourceOf(state, fluid.getFluid().getBlock())) {
            return false;
        }
        // The belt or depot says when an item is ready to be worked on.
        return held.isEmpty() || facing != EnumFacing.DOWN || BlockEntityBehaviour.get(world, target,
            TransportedItemStackHandlerBehaviour.TYPE) == null;
    }

    private static boolean isSourceOf(IBlockState state, @Nullable Block fluid) {
        return fluid != null && (state.getBlock() == fluid || fluid instanceof BlockStaticLiquid
            && state.getBlock() == BlockLiquid.getFlowingBlock(state.getMaterial())
            && state.getMaterial() == fluid.getDefaultState().getMaterial()
            && state.getValue(BlockLiquid.LEVEL) == 0);
    }

    public static void activate(DeployerFakePlayer player, Vec3d center, BlockPos clickedPos,
                                Vec3d movement, Mode mode) {
        Vec3d rayOrigin = center.add(movement.scale(3 / 2.0D + 1 / 64.0D));
        Vec3d rayTarget = center.add(movement.scale(5 / 2.0D - 1 / 64.0D));
        player.setPosition(rayOrigin.x, rayOrigin.y, rayOrigin.z);

        if (interactWithEntity(player, clickedPos, mode)) {
            return;
        }

        World world = player.world;
        RayTraceResult hit = world.getBlockState(clickedPos)
            .collisionRayTrace(world, clickedPos, rayOrigin, rayTarget);
        EnumFacing face = hit != null ? hit.sideHit : EnumFacing.getFacingFromVector(
            (float) movement.x, (float) movement.y, (float) movement.z).getOpposite();
        Vec3d hitVec = hit != null ? hit.hitVec : new Vec3d(clickedPos).add(0.5D, 0.5D, 0.5D)
            .add(new Vec3d(face.getDirectionVec()).scale(0.5D));

        if (mode == Mode.PUNCH) {
            punchBlock(player, world, clickedPos, face, hitVec);
            return;
        }
        useOnBlock(player, world, clickedPos, face, hitVec);
    }

    /**
     * An entity in the target block takes priority over the block itself. Whatever it drops goes
     * to the deployer.
     */
    private static boolean interactWithEntity(DeployerFakePlayer player, BlockPos clickedPos, Mode mode) {
        World world = player.world;
        List<Entity> entities = world.getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(clickedPos),
            entity -> !(entity instanceof AbstractContraptionEntity));
        if (entities.isEmpty()) {
            return false;
        }

        Entity entity = entities.get(world.rand.nextInt(entities.size()));

        entity.captureDrops = true;
        boolean handled = true;
        if (mode == Mode.PUNCH) {
            player.attack(entity);
        } else {
            handled = player.interactOn(entity, EnumHand.MAIN_HAND) == EnumActionResult.SUCCESS
                || entity instanceof EntityPlayer target && feed(player, target);
            if (entity instanceof EntityVillager villager && villager.getCustomer() == player) {
                villager.setCustomer(null);
            }
        }
        entity.captureDrops = false;
        for (EntityItem drop : entity.capturedDrops) {
            player.inventory.placeItemBackInInventory(world, drop.getItem());
        }
        entity.capturedDrops.clear();
        return handled;
    }

    private static boolean feed(DeployerFakePlayer player, EntityPlayer target) {
        ItemStack held = player.getHeldItemMainhand();
        boolean eats = held.getItem() instanceof ItemFood && target.canEat(
            held.getItem() instanceof ItemAppleGold || held.getItem() instanceof ItemChorusFruit);
        if (!eats && held.getItemUseAction() != EnumAction.DRINK) {
            return false;
        }
        player.setHeldItem(EnumHand.MAIN_HAND, held.onItemUseFinish(player.world, target));
        return true;
    }

    /**
     * Accumulates destroy progress the same way a player holding the button does, so a deployer
     * is as slow as the tool it holds.
     */
    private static void punchBlock(DeployerFakePlayer player, World world, BlockPos pos, EnumFacing face,
                                   Vec3d hitVec) {
        IBlockState state = world.getBlockState(pos);
        if (!world.isBlockModifiable(player, pos)) {
            return;
        }
        if (state.getBlock().isAir(state, world, pos) || state.getMaterial().isLiquid()) {
            player.clearBreakingProgress();
            return;
        }

        PlayerInteractEvent.LeftClickBlock event = ForgeHooks.onLeftClickBlock(player, pos, face, hitVec);
        if (event.isCanceled() || world.extinguishFire(player, pos, face)) {
            return;
        }
        if (event.getUseBlock() != Event.Result.DENY) {
            state.getBlock().onBlockClicked(world, pos, player);
        }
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
    private static void useOnBlock(DeployerFakePlayer player, World world, BlockPos pos, EnumFacing face,
                                   Vec3d hitVec) {
        ItemStack held = player.getHeldItemMainhand();
        IBlockState state = world.getBlockState(pos);
        float hitX = (float) (hitVec.x - pos.getX());
        float hitY = (float) (hitVec.y - pos.getY());
        float hitZ = (float) (hitVec.z - pos.getZ());

        Event.Result useBlock = Event.Result.DEFAULT;
        Event.Result useItem = Event.Result.DEFAULT;
        if (!state.getBlock().isAir(state, world, pos)) {
            PlayerInteractEvent.RightClickBlock event = ForgeHooks.onRightClickBlock(player,
                EnumHand.MAIN_HAND, pos, face, hitVec);
            if (event.isCanceled()) {
                return;
            }
            useBlock = event.getUseBlock();
            useItem = event.getUseItem();
        }

        if (useItem != Event.Result.DENY && !held.isEmpty() && held.onItemUseFirst(player, world, pos,
            EnumHand.MAIN_HAND, face, hitX, hitY, hitZ) != EnumActionResult.PASS) {
            return;
        }

        if (useBlock != Event.Result.DENY && state.getBlock().onBlockActivated(world, pos, state, player,
            EnumHand.MAIN_HAND, face, hitX, hitY, hitZ)) {
            return;
        }

        if (held.isEmpty() || useItem == Event.Result.DENY) {
            return;
        }

        if (FluidUtil.getFluidHandler(held) != null) {
            useContainer(player, world, pos, face);
            return;
        }

        // Fire goes into the clicked block, which vanilla places relative to the face.
        BlockPos clicked = pos;
        EnumFacing side = face;
        if (held.getItem() == Items.FLINT_AND_STEEL) {
            if (state.getBlock().isAir(state, world, pos)) {
                clicked = pos.offset(face.getOpposite());
            } else if (!Blocks.FIRE.canPlaceBlockAt(world, pos.offset(face))) {
                side = EnumFacing.UP;
            }
        }

        if (held.onItemUse(player, world, clicked, EnumHand.MAIN_HAND, side, hitX, hitY, hitZ)
            == EnumActionResult.SUCCESS) {
            return;
        }
        if (held.getItem() == Items.ENDER_PEARL || held.getItemUseAction() == EnumAction.DRINK) {
            return;
        }

        player.interactionManager.processRightClick(player, world, held, EnumHand.MAIN_HAND);
        if (player.isHandActive()) {
            player.setHeldItem(EnumHand.MAIN_HAND,
                player.getHeldItemMainhand().onItemUseFinish(world, player));
            player.resetActiveHand();
        }
    }

    /**
     * Pours a full container into the clicked block, or fills an empty one from it. Vanilla's
     * bucket would trace its own ray past the block instead.
     */
    private static void useContainer(DeployerFakePlayer player, World world, BlockPos pos, EnumFacing face) {
        ItemStack held = player.getHeldItemMainhand();
        FluidStack contained = FluidUtil.getFluidContained(held);
        FluidActionResult result = contained != null
            ? FluidUtil.tryPlaceFluid(player, world, pos, held, contained)
            : FluidUtil.tryPickUpFluid(held, player, world, pos, face);
        if (!result.isSuccess()) {
            return;
        }
        held.shrink(1);
        if (held.isEmpty()) {
            player.setHeldItem(EnumHand.MAIN_HAND, result.getResult());
        } else {
            player.inventory.placeItemBackInInventory(world, result.getResult());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void collectMinedDrops(BlockEvent.HarvestDropsEvent event) {
        if (!(event.getHarvester() instanceof DeployerFakePlayer player)) {
            return;
        }
        for (ItemStack drop : event.getDrops()) {
            if (player.world.rand.nextFloat() <= event.getDropChance()) {
                player.inventory.placeItemBackInInventory(player.world, drop);
            }
        }
        event.getDrops().clear();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void collectKillDrops(LivingDropsEvent event) {
        if (!(event.getSource().getTrueSource() instanceof DeployerFakePlayer player)) {
            return;
        }
        for (EntityItem drop : event.getDrops()) {
            player.inventory.placeItemBackInInventory(player.world, drop.getItem());
        }
        event.getDrops().clear();
    }
}
