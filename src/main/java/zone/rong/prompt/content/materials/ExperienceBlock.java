/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.materials;

import java.util.Random;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

public class ExperienceBlock extends BaseBlock {

    public ExperienceBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (random.nextInt(5) != 0) {
            return;
        }
        world.spawnParticle(EnumParticleTypes.END_ROD,
            pos.getX() + 0.5D + MathHelper.clamp(random.nextGaussian() * 0.375D, -0.55D, 0.55D),
            pos.getY() + 0.5D + MathHelper.clamp(random.nextGaussian() * 0.375D, -0.55D, 0.55D),
            pos.getZ() + 0.5D + MathHelper.clamp(random.nextGaussian() * 0.375D, -0.55D, 0.55D),
            random.nextGaussian() * 0.005D, random.nextGaussian() * 0.005D, random.nextGaussian() * 0.005D);
    }
}
