/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.contraptionControls;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsBlock;

public class ContraptionControlsBlock extends ControlsBlock {

    private static final AxisAlignedBB NORTH = new AxisAlignedBB(0, 0, 6 / 16.0D, 1, 1, 1);
    private static final AxisAlignedBB SOUTH = new AxisAlignedBB(0, 0, 0, 1, 1, 10 / 16.0D);
    private static final AxisAlignedBB WEST = new AxisAlignedBB(6 / 16.0D, 0, 0, 1, 1, 1);
    private static final AxisAlignedBB EAST = new AxisAlignedBB(0, 0, 0, 10 / 16.0D, 1, 1);

    public ContraptionControlsBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ContraptionControlsBlockEntity();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!(world.getTileEntity(pos) instanceof ContraptionControlsBlockEntity controls)) {
            return false;
        }
        controls.pressButton();
        if (!world.isRemote) {
            controls.disabled = !controls.disabled;
            controls.notifyUpdate();
            ContraptionControlsBlockEntity.sendStatus(player, controls.getFilter(), !controls.disabled);
            AllSoundEvents.CONTROLLER_CLICK.play(world, null, pos, 1, controls.disabled ? 0.8F : 1.5F);
        }
        return true;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.getTileEntity(pos) instanceof ContraptionControlsBlockEntity controls) {
            controls.updatePoweredState();
        }
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }
}
