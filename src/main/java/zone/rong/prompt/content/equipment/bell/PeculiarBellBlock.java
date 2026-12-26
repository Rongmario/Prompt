/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.bell;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllSoundEvents;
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

    @Override
    public void playSound(World world, BlockPos pos) {
        AllSoundEvents.PECULIAR_BELL_USE.playOnServer(world, pos, 2.0F, 0.94F);
    }

    /** Fire on soul sand under it haunts the bell. */
    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        tryHaunt(world, pos, state);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos from) {
        super.neighborChanged(state, world, pos, block, from);
        IBlockState current = world.getBlockState(pos);
        if (current.getBlock() == this) {
            tryHaunt(world, pos, current);
        }
    }

    private static void tryHaunt(World world, BlockPos pos, IBlockState state) {
        if (world.isRemote || world.getBlockState(pos.down()).getBlock() != Blocks.FIRE
            || world.getBlockState(pos.down(2)).getBlock() != Blocks.SOUL_SAND) {
            return;
        }
        world.setBlockState(pos, AllBlocks.HAUNTED_BELL.getDefaultState()
            .withProperty(FACING, state.getValue(FACING))
            .withProperty(ATTACHMENT, state.getValue(ATTACHMENT)));
        AllSoundEvents.HAUNTED_BELL_CONVERT.playOnServer(world, pos);
        ((WorldServer) world).spawnParticle(EnumParticleTypes.SPELL_WITCH, pos.getX() + 0.5,
            pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.25, 0.25, 0.25, 0.05);
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new PeculiarBellBlockEntity();
    }
}
