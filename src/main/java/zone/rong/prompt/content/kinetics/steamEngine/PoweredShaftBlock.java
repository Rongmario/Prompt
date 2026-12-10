/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.steamEngine;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;

/**
 * The shaft a steam engine turns. It appears when an engine is placed against a plain shaft.
 */
public class PoweredShaftBlock extends AbstractSimpleShaftBlock {

    public PoweredShaftBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new PoweredShaftBlockEntity();
    }
}
