/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.block.Surroundings;

/**
 * One of Create's trapdoors.
 */
public class MetalTrapDoorBlock extends BlockTrapDoor {

    public MetalTrapDoorBlock(BlockProperties properties) {
        super(properties.material());
        this.setSoundType(properties.soundValue());
        properties.applyTo(this);
    }

    /** {@link BlockTrapDoor} turns a hand away from anything made of iron. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        IBlockState toggled = state.cycleProperty(OPEN);
        world.setBlockState(pos, toggled, 2);
        this.playSound(player, world, pos, toggled.getValue(OPEN));
        return true;
    }

    /** Trapdoors lying or standing side by side hide the faces between them. */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        IBlockState other = world.getBlockState(pos.offset(side));
        return !(other.getBlock() == this && isConnected(state, other, side))
            && super.shouldSideBeRendered(state, world, pos, side);
    }

    public static boolean isConnected(IBlockState state, IBlockState other, EnumFacing side) {
        boolean open = state.getValue(OPEN);
        DoorHalf half = state.getValue(HALF);
        EnumFacing facing = state.getValue(FACING);
        if (open != other.getValue(OPEN)) {
            return false;
        }
        if (!open) {
            return half == other.getValue(HALF)
                ? side.getAxis() != EnumFacing.Axis.Y : side.getAxis() == EnumFacing.Axis.Y;
        }
        return facing.getOpposite() == other.getValue(FACING) && side.getAxis() == facing.getAxis()
            || facing == other.getValue(FACING) && side.getAxis() != facing.getAxis();
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, FACING, OPEN, HALF);
    }

    @Override
    public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return Surroundings.fill(state, world, pos);
    }

    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT_MIPPED;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }
}
