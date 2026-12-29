/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.waterwheel;

import net.minecraft.client.particle.ParticleManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.client.DestroyEffects;
import zone.rong.prompt.foundation.block.IMultiPosDestruction;
import java.util.Collection;
import java.util.List;
import net.minecraft.util.EnumHand;
import net.minecraft.entity.player.EntityPlayer;
import zone.rong.prompt.content.equipment.goggles.IProxyHoveringInformation;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * The eight blocks a large water wheel fills around itself.
 *
 * <p>They are invisible and carry no block entity. Each one points at the next block towards the
 * wheel, so the wheel can be found from any of them by walking that direction, and so one of them
 * knows it is still part of a wheel rather than left behind.
 */
public class WaterWheelStructuralBlock extends BaseBlock implements IProxyHoveringInformation, IMultiPosDestruction {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    public WaterWheelStructuralBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    /**
     * Walks the chain of structural blocks to the wheel they belong to.
     */
    public static BlockPos getMaster(IBlockAccess world, BlockPos pos, IBlockState state) {
        EnumFacing direction = state.getValue(FACING);
        BlockPos targeted = pos.offset(direction);
        IBlockState targetedState = world.getBlockState(targeted);
        if (targetedState.getBlock() instanceof WaterWheelStructuralBlock) {
            return getMaster(world, targeted, targetedState);
        }
        return targeted;
    }

    /**
     * @param directlyAdjacent true while recursing, so only the first call accepts a wheel two
     *                         blocks away through another structural block
     */
    public boolean stillValid(IBlockAccess world, BlockPos pos, IBlockState state, boolean directlyAdjacent) {
        if (state.getBlock() != this) {
            return false;
        }

        EnumFacing direction = state.getValue(FACING);
        BlockPos targeted = pos.offset(direction);
        IBlockState targetedState = world.getBlockState(targeted);

        if (!directlyAdjacent && this.stillValid(world, targeted, targetedState, true)) {
            return true;
        }
        return targetedState.getBlock() instanceof LargeWaterWheelBlock
            && targetedState.getValue(LargeWaterWheelBlock.AXIS) != direction.getAxis();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        return world.getTileEntity(getMaster(world, pos, state)) instanceof WaterWheelBlockEntity wheel
            && wheel.applyMaterialIfValid(player.getHeldItem(hand));
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        if (this.stillValid(world, pos, state, false)) {
            BlockPos master = getMaster(world, pos, state);
            Block wheel = AllBlocks.LARGE_WATER_WHEEL.get();
            if (!world.isUpdateScheduled(master, wheel)) {
                world.scheduleUpdate(master, wheel, 1);
            }
            return;
        }
        if (!world.isUpdateScheduled(pos, this)) {
            world.scheduleUpdate(pos, this, 1);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, java.util.Random random) {
        if (!this.stillValid(world, pos, state, false)) {
            world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        }
    }

    /**
     * Breaking one of these breaks the wheel, which is what a player aiming at the wheel's own
     * geometry expects.
     */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (this.stillValid(world, pos, state, false)) {
            world.destroyBlock(getMaster(world, pos, state), true);
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos,
                                  net.minecraft.entity.player.EntityPlayer player) {
        return new ItemStack(Item.getItemFromBlock(AllBlocks.LARGE_WATER_WHEEL.get()));
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.INVISIBLE;
    }

    @Override
    public net.minecraft.block.material.EnumPushReaction getPushReaction(IBlockState state) {
        return net.minecraft.block.material.EnumPushReaction.BLOCK;
    }

    /**
     * Drops nothing of its own. The wheel it belongs to drops the item.
     */
    @Override
    public int quantityDropped(java.util.Random random) {
        return 0;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex();
    }

    @Override
    public BlockPos getInformationSource(World world, BlockPos pos, IBlockState state) {
        return getMaster(world, pos, state);
    }

    @Override
    public Collection<BlockPos> getExtraDestructionPositions(World world, BlockPos pos, IBlockState state) {
        return this.stillValid(world, pos, state, false) ? List.of(getMaster(world, pos, state)) : List.of();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean addDestroyEffects(World world, BlockPos pos, ParticleManager manager) {
        return DestroyEffects.addDestroyParticles(world, pos, manager);
    }
}
