/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packager.repackager;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.logistics.packager.PackagerBlock;

/**
 * The repackager. Same block as the packager, with the entity that pools and repacks.
 */
public class RepackagerBlock extends PackagerBlock {

    public RepackagerBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new RepackagerBlockEntity();
    }
}
