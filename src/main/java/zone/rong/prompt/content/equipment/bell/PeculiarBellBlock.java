/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.bell;

import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/** The plain bell. Striking it rings, and nothing more. */
public class PeculiarBellBlock extends AbstractBellBlock {

    public PeculiarBellBlock(BlockProperties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new PeculiarBellBlockEntity();
    }
}
