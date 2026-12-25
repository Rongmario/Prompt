/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * One of Create's trapdoors.
 */
public class MetalTrapDoorBlock extends BlockTrapDoor {

    public MetalTrapDoorBlock(BlockProperties properties) {
        super(properties.material());
        this.setSoundType(properties.soundValue());
        properties.applyTo(this);
    }

    /** {@link BlockTrapDoor} turns a hand away from anything made of iron. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        IBlockState toggled = state.cycleProperty(OPEN);
        world.setBlockState(pos, toggled, 2);
        this.playSound(player, world, pos, toggled.getValue(OPEN));
        return true;
    }

    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT_MIPPED;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }
}
