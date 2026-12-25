/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.level;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.IChunkProvider;

/**
 * Catnip's {@code WrappedLevel}: a world that answers most questions by asking a real one, so a
 * subclass only has to override the few it wants to answer itself.
 *
 * <p>Modern Minecraft has {@code Level} behind interfaces a wrapper can implement. 1.12.2's
 * {@link World} is an abstract class with a constructor that wants a save handler, so the wrapper
 * borrows the wrapped world's own and stubs the chunk provider, which nothing on a wrapped world
 * should be asking for.
 */
public class DelegatingWorld extends World {

    protected final World world;

    public DelegatingWorld(World world) {
        super(world.getSaveHandler(), world.getWorldInfo(), world.provider, world.profiler,
            world.isRemote);
        this.world = world;
        this.chunkProvider = world.getChunkProvider();
    }

    public World getWrapped() {
        return this.world;
    }

    @Override
    protected IChunkProvider createChunkProvider() {
        return this.world.getChunkProvider();
    }

    @Override
    protected boolean isChunkLoaded(int x, int z, boolean allowEmpty) {
        return true;
    }

    @Override
    public IBlockState getBlockState(BlockPos pos) {
        return this.world.getBlockState(pos);
    }

    @Override
    public boolean isAirBlock(BlockPos pos) {
        return this.getBlockState(pos).getBlock() == Blocks.AIR;
    }

    @Override
    public @Nullable TileEntity getTileEntity(BlockPos pos) {
        return this.world.getTileEntity(pos);
    }

    @Override
    public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
        return this.world.setBlockState(pos, state, flags);
    }

    @Override
    public Biome getBiome(BlockPos pos) {
        return this.world.getBiome(pos);
    }

    @Override
    public int getCombinedLight(BlockPos pos, int minimum) {
        return this.world.getCombinedLight(pos, minimum);
    }

    @Override
    public int getStrongPower(BlockPos pos, EnumFacing direction) {
        return this.world.getStrongPower(pos, direction);
    }

    @Override
    public boolean isSideSolid(BlockPos pos, EnumFacing side, boolean defaultValue) {
        return this.getBlockState(pos).isSideSolid(this, pos, side);
    }

    /**
     * No wrapped world has players of its own, so anything that looks for the nearest one finds
     * none rather than a player standing somewhere else.
     */
    @Override
    public @Nullable EntityPlayer getClosestPlayer(double x, double y, double z, double distance,
                                                   boolean spectator) {
        return null;
    }

    @Override
    public boolean spawnEntity(Entity entity) {
        entity.setWorld(this.world);
        return this.world.spawnEntity(entity);
    }
}
