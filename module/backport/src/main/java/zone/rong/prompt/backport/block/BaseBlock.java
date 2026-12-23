/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.block;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.blockentity.BlockEntityHooks;

/**
 * A {@link Block} built from {@link BlockProperties}, so a ported block whose constructor reads
 * {@code super(properties)} needs no change.
 *
 * <p>Modern Minecraft's {@code Block} takes properties directly. 1.12.2's takes a material and a
 * map colour and expects the rest through setters, which is what this bridges.
 */
public class BaseBlock extends Block {

    private final BlockProperties properties;

    public BaseBlock(BlockProperties properties) {
        super(properties.material(), properties.mapColorValue());
        this.properties = properties;
        // Block's own constructor already asked isOpaqueCube, before the field above existed, and
        // cached the answer in these two. Correct them now rather than leave the block half opaque.
        this.fullBlock = properties.occludes();
        this.translucent = !properties.occludes();
        properties.applyTo(this);
    }

    /**
     * The properties this block was built from. Worth having, because 1.12.2 spreads them across
     * fields with no way to read some of them back.
     */
    public BlockProperties properties() {
        return this.properties;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (this.hasTileEntity(state) && world.getTileEntity(pos) instanceof BlockEntityHooks hooks) {
            hooks.destroy();
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (this.hasTileEntity(state) && world.getTileEntity(pos) instanceof BlockEntityHooks hooks) {
            hooks.onNeighborChanged(fromPos);
        }
    }

    // Every override below is called once from Block's constructor, before the field is assigned.
    // Falling back to super there is what keeps that call from throwing; the constructor corrects
    // the values it cached straight afterwards.

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return this.properties == null ? super.isOpaqueCube(state) : this.properties.occludes();
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return this.properties == null ? super.isFullCube(state) : this.properties.occludes();
    }

    @Override
    public boolean isTranslucent(IBlockState state) {
        return this.properties != null && !this.properties.occludes();
    }

    @Override
    public SoundType getSoundType() {
        return this.properties == null ? super.getSoundType() : this.properties.soundValue();
    }

    @Override
    public BlockRenderLayer getRenderLayer() {
        return this.properties == null ? BlockRenderLayer.SOLID : this.properties.renderLayerValue();
    }

    @Override
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.properties == null ? 0 : this.properties.lightEmissionFor(state);
    }
}
