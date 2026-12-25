/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.simpleRelays;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import zone.rong.prompt.content.kinetics.base.IRotate;

/**
 * A cogwheel, which meshes with other cogwheels rather than connecting end to end.
 *
 * <p>Size is the whole distinction. A small cogwheel meshes with another small one beside it, or
 * with a large one diagonally. A large cogwheel against a small one changes the speed by two,
 * because it has twice the teeth.
 */
public interface ICogWheel extends IRotate {

    static boolean isSmallCog(IBlockState state) {
        return isSmallCog(state.getBlock());
    }

    static boolean isLargeCog(IBlockState state) {
        return isLargeCog(state.getBlock());
    }

    static boolean isSmallCog(Block block) {
        return block instanceof ICogWheel cog && cog.isSmallCog();
    }

    static boolean isLargeCog(Block block) {
        return block instanceof ICogWheel cog && cog.isLargeCog();
    }

    default boolean isLargeCog() {
        return false;
    }

    default boolean isSmallCog() {
        return !this.isLargeCog();
    }
}
