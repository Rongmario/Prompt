/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.trains.station;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.schedule.ScheduleItem;

/**
 * The station block.
 *
 * <p>Every action a station needs is a click or a redstone pulse, because Create's station
 * screen is not ported. An empty hand switches assembly mode on, assembles once it is on, and takes
 * a train apart when one is standing here. Sneaking turns the station round. A name tag renames it,
 * and a schedule adds this station to the schedule's list of stops.
 */
public class StationBlock extends BaseBlock {

    public static final PropertyBool ASSEMBLING = PropertyBool.create("assembling");

    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0, 0, 0, 1, 13 / 16.0D, 1);

    public StationBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState().withProperty(ASSEMBLING, false));
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new StationBlockEntity();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!(world.getTileEntity(pos) instanceof StationBlockEntity station)) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }

        ItemStack held = player.getHeldItem(hand);

        if (held.getItem() == Items.NAME_TAG && held.hasDisplayName()) {
            station.updateName(held.getDisplayName());
            station.tellPlayer(player, "Station renamed to " + held.getDisplayName());
            return true;
        }

        if (held.getItem() instanceof ScheduleItem) {
            GlobalStation global = station.getStation();
            if (global == null) {
                station.tellPlayer(player, "This station is not on a track network");
                return true;
            }
            ScheduleItem.addStop(held, global.name);
            station.tellPlayer(player, "Added " + global.name + " to the schedule");
            return true;
        }

        if (!held.isEmpty()) {
            return false;
        }

        if (player.isSneaking()) {
            station.tellPlayer(player, station.flip()
                ? "Station now faces " + station.getAssemblyDirection()
                : "A train is standing at the station");
            return true;
        }

        if (station.isAssembling()) {
            station.assemble(player.getUniqueID());
            String exception = station.getLastException();
            station.tellPlayer(player, exception == null
                ? "Train assembled" : "Cannot assemble: " + exception);
            return true;
        }

        if (station.tryDisassembleTrain(player)) {
            station.tellPlayer(player, "Train disassembled");
            return true;
        }

        GlobalStation global = station.getStation();
        Train present = global == null ? null : global.getPresentTrain();
        if (present != null) {
            station.tellPlayer(player, present.canDisassemble()
                ? "Train is still moving" : "Train is not lined up with the track");
            return true;
        }

        if (station.enterAssemblyMode(player)) {
            station.tellPlayer(player, "Assembly mode on, facing "
                + station.getAssemblyDirection());
        } else {
            station.tellPlayer(player, "Needs a straight piece of track next to it");
        }
        return true;
    }

    /** A pulse assembles a train the same way clicking does, so a station can be automated. */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        if (world.isRemote || !state.getValue(ASSEMBLING) || !world.isBlockPowered(pos)) {
            return;
        }
        if (world.getTileEntity(pos) instanceof StationBlockEntity station) {
            station.assemble(null);
        }
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof StationBlockEntity station
            && station.isTrainPresent() ? 15 : 0;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(ASSEMBLING, (meta & 1) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(ASSEMBLING) ? 1 : 0;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, ASSEMBLING);
    }
}
