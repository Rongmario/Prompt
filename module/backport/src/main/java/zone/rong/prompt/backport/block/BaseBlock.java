/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.block;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.NonNullList;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.property.IExtendedBlockState;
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

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state,
                         int fortune) {
        if (this.properties.dropsValue() == null) {
            super.getDrops(drops, world, pos, state, fortune);
        } else {
            drops.addAll(this.properties.dropsValue().apply(fortune));
        }
    }

    @Override
    public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state instanceof IExtendedBlockState extended
            && extended.getUnlistedNames().contains(Surroundings.PROPERTY)
            ? extended.withProperty(Surroundings.PROPERTY, new Surroundings(world, pos)) : state;
    }

    /** 1.12.2 leaves the state alone, and a facing or an axis has to turn with a structure. */
    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        boolean quarterTurn = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        for (IProperty<?> property : state.getPropertyKeys()) {
            if (property instanceof PropertyDirection facing) {
                state = state.withProperty(facing, rotation.rotate(state.getValue(facing)));
            } else if (quarterTurn && property.getValueClass() == EnumFacing.Axis.class
                && state.getValue(property) != EnumFacing.Axis.Y) {
                state = state.cycleProperty(property);
                if (state.getValue(property) == EnumFacing.Axis.Y) {
                    state = state.cycleProperty(property);
                }
            }
        }
        return state;
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        for (IProperty<?> property : state.getPropertyKeys()) {
            if (property instanceof PropertyDirection facing) {
                state = state.withProperty(facing, mirror.mirror(state.getValue(facing)));
            }
        }
        return state;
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

    @Override
    public boolean isBeaconBase(IBlockAccess world, BlockPos pos, BlockPos beacon) {
        return this.properties != null && this.properties.beaconBaseValue();
    }
}
