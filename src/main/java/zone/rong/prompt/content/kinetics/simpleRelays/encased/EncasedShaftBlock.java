/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.simpleRelays.encased;

import java.util.function.Supplier;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.AbstractEncasedShaftBlock;
import zone.rong.prompt.content.kinetics.base.SimpleKineticBlockEntity;

/**
 * A shaft inside a casing. Same relay behaviour as a bare shaft, with the casing's looks.
 */
public class EncasedShaftBlock extends AbstractEncasedShaftBlock {

    private final Supplier<Block> casing;

    public EncasedShaftBlock(BlockProperties properties, Supplier<Block> casing) {
        super(properties);
        this.casing = casing;
    }

    public Block getCasing() {
        return this.casing.get();
    }

    /**
     * Picks whichever half was clicked, so the end faces give a shaft and the sides give casing.
     */
    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos,
                                  EntityPlayer player) {
        return target.sideHit.getAxis() == this.getRotationAxis(state)
            ? AllBlocks.SHAFT.asStack()
            : new ItemStack(this.getCasing());
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SimpleKineticBlockEntity();
    }
}
