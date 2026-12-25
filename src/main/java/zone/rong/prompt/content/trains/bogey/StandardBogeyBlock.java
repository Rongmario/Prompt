/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.bogey;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.AllBogeyStyles;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.trains.bogey.BogeySizes.BogeySize;

/**
 * The bogey Prompt ships, in both wheel sizes. The large one spans the same two blocks as the
 * small one, so a carriage built on either is the same length.
 */
public class StandardBogeyBlock extends AbstractBogeyBlock {

    public StandardBogeyBlock(BlockProperties properties, BogeySize size) {
        super(properties, size);
    }

    @Override
    public BogeyStyle getDefaultStyle() {
        return AllBogeyStyles.STANDARD;
    }

    @Override
    public double getWheelPointSpacing() {
        return 2;
    }

    @Override
    public double getWheelRadius() {
        return this.getSize().wheelRadius();
    }

    @Override
    public Vec3d getConnectorAnchorOffset() {
        return new Vec3d(0, 7 / 32.0D, 1);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new StandardBogeyBlockEntity();
    }
}
