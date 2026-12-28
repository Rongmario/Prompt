/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.block;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;

/**
 * Where a block being meshed stands. A block that lists {@link #PROPERTY} has it filled in by
 * {@link BaseBlock}, for a model that looks at the neighbours. Neighbours are not metadata.
 */
public record Surroundings(IBlockAccess world, BlockPos pos) {

    public static final IUnlistedProperty<Surroundings> PROPERTY = new IUnlistedProperty<>() {

        @Override
        public String getName() {
            return "surroundings";
        }

        @Override
        public boolean isValid(Surroundings value) {
            return true;
        }

        @Override
        public Class<Surroundings> getType() {
            return Surroundings.class;
        }

        @Override
        public String valueToString(Surroundings value) {
            return value.pos.toString();
        }
    };

    public static BlockStateContainer container(Block block, IProperty<?>... listed) {
        return new ExtendedBlockState(block, listed, new IUnlistedProperty<?>[] { PROPERTY });
    }
}
