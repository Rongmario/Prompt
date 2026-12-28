/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.station;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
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
import zone.rong.prompt.content.trains.schedule.ScheduleItem;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * The station block.
 *
 * <p>An empty hand opens the station's screen, and sneaking turns the station round. A name tag
 * renames it, a schedule gains this station as a stop, and a redstone pulse assembles.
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
            PromptLang.translate("station.renamed", held.getDisplayName()).sendChat(player);
            return true;
        }

        if (held.getItem() == Items.FILLED_MAP) {
            StationMapData.get(world.getMinecraftServer()).toggle(world, held, station);
            return true;
        }

        if (held.getItem() instanceof ScheduleItem) {
            GlobalStation global = station.getStation();
            if (global == null) {
                PromptLang.translate("station.no_network").sendChat(player);
                return true;
            }
            ScheduleItem.addStop(held, global.name);
            PromptLang.translate("station.added_to_schedule", global.name).sendChat(player);
            return true;
        }

        if (!held.isEmpty()) {
            return false;
        }

        if (player.isSneaking()) {
            (station.flip()
                ? PromptLang.translate("station.faces", PromptLang.direction(station.getAssemblyDirection()))
                : PromptLang.translate("station.occupied")).sendChat(player);
            return true;
        }

        if (station.computer.isAttached()) {
            PromptLang.translate("computercraft.attached").sendStatus(player);
            return true;
        }

        PromptNetwork.sendToClient((EntityPlayerMP) player,
            StationScreenPacket.of(station, true));
        return true;
    }

    /** A pulse assembles a train the same way the screen does, so a station can be automated. */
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
