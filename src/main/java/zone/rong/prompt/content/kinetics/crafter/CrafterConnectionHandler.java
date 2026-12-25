/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crafter;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;

/** A wrench on the edge two crafters share joins their inputs, or parts them again. */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class CrafterConnectionHandler {

    /** How far from an edge a click still counts. */
    private static final double MARGIN = 3 / 16.0;

    private CrafterConnectionHandler() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        EnumFacing face = event.getFace();
        Vec3d hit = event.getHitVec();
        if (player.isSneaking() || player.isSpectator() || face == null || hit == null
            || event.getItemStack().getItem() != AllItems.WRENCH.get()) {
            return;
        }
        EnumFacing side = sharedEdge(world, pos, face, hit);
        if (side == null) {
            return;
        }
        if (!world.isRemote) {
            ConnectedInput.toggleConnection(world, pos, pos.offset(side));
        }
        world.playSound(player, pos, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM, SoundCategory.BLOCKS,
            0.25F, 0.1F);
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    /** The side of the clicked face that another crafter can be joined across. */
    private static EnumFacing sharedEdge(World world, BlockPos pos, EnumFacing face, Vec3d hit) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof MechanicalCrafterBlock) || isCovered(world, pos, face)) {
            return null;
        }
        EnumFacing facing = state.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING);
        if (face == facing) {
            return null;
        }
        Vec3d fromCentre = hit.subtract(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        for (EnumFacing side : EnumFacing.VALUES) {
            if (side.getAxis() == face.getAxis() || side.getAxis() == facing.getAxis()
                || fromCentre.dotProduct(new Vec3d(side.getDirectionVec())) < 0.5 - MARGIN) {
                continue;
            }
            IBlockState neighbour = world.getBlockState(pos.offset(side));
            if (neighbour.getBlock() == state.getBlock()
                && neighbour.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING) == facing
                && !isCovered(world, pos.offset(side), face)) {
                return side;
            }
        }
        return null;
    }

    private static boolean isCovered(World world, BlockPos pos, EnumFacing face) {
        return world.isSideSolid(pos.offset(face), face.getOpposite());
    }
}
