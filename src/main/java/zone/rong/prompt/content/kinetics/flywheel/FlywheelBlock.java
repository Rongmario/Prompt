/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.flywheel;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;
import zone.rong.prompt.content.kinetics.base.SimpleKineticBlockEntity;

/**
 * A flywheel. It turns with the shaft it is on and nothing more.
 */
public class FlywheelBlock extends AbstractSimpleShaftBlock {

    public FlywheelBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SimpleKineticBlockEntity();
    }
}
