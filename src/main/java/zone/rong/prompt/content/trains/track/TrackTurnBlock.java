/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Random;
import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation.DiscoveredLocation;

/**
 * A block of track that a curve leaves from. The shapes already use all of a state's metadata, so
 * a curve end is a block of its own.
 */
public class TrackTurnBlock extends TrackBlock {

    public TrackTurnBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TrackBlockEntity();
    }

    @Override
    public TrackMaterial getTrackMaterial(IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof TrackBlockEntity track && !track.getConnections().isEmpty()
            ? track.getConnections().values().iterator().next().material : TrackMaterial.ANDESITE;
    }

    @Override
    public Collection<DiscoveredLocation> getConnected(IBlockAccess world, BlockPos pos,
                                                       IBlockState state, int dimension,
                                                       @Nullable TrackNodeLocation fromEnd) {
        Collection<DiscoveredLocation> list = new ArrayList<>(
            super.getConnected(world, pos, state, dimension, fromEnd));
        if (!(world.getTileEntity(pos) instanceof TrackBlockEntity track)) {
            return list;
        }
        for (BezierConnection curve : track.getConnections().values()) {
            DiscoveredLocation near = new DiscoveredLocation(dimension, curve.starts.first())
                .withNormal(curve.normals.first())
                .viaTurn(curve);
            DiscoveredLocation far = new DiscoveredLocation(dimension, curve.starts.second())
                .withNormal(curve.normals.second())
                .viaTurn(curve);
            if (fromEnd == null) {
                list.add(near);
                list.add(far);
            } else if (near.equals(fromEnd)) {
                list.add(far);
            } else if (far.equals(fromEnd)) {
                list.add(near);
            }
        }
        return list;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        TrackPropagator.onRailAdded(world, pos, state);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote && !isTrack(world.getBlockState(pos))
            && world.getTileEntity(pos) instanceof TrackBlockEntity track) {
            track.removeInboundConnections();
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public void onBlockHarvested(World world, BlockPos pos, IBlockState state,
                                 EntityPlayer player) {
        if (player.isCreative()
            && world.getTileEntity(pos) instanceof TrackBlockEntity track) {
            track.cancelDrops = true;
        }
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Item.getItemFromBlock(AllBlocks.TRACK.get());
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        return new ItemStack(AllBlocks.TRACK.get());
    }
}
