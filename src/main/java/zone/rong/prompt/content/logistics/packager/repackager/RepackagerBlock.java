/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packager.repackager;

import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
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

    /** A repackager looks the same with or without a link. */
    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERED);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new RepackagerBlockEntity();
    }
}
