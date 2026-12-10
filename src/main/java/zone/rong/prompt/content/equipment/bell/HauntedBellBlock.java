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

/** Rings out a pulse that shows up what is lurking nearby. */
public class HauntedBellBlock extends AbstractBellBlock {

    public HauntedBellBlock(BlockProperties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new HauntedBellBlockEntity();
    }
}
