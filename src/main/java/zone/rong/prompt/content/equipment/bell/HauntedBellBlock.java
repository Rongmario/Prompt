/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.bell;

import zone.rong.prompt.AllSoundEvents;
import net.minecraft.util.math.BlockPos;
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

    @Override
    public void playSound(World world, BlockPos pos) {
        AllSoundEvents.HAUNTED_BELL_USE.playOnServer(world, pos, 4.0F, 1.0F);
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new HauntedBellBlockEntity();
    }
}
