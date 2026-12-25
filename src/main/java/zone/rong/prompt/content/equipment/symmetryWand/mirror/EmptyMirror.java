/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.symmetryWand.mirror;

import java.util.Collections;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** No mirror at all, which is what a fresh wand carries. */
public class EmptyMirror extends SymmetryMirror {

    public EmptyMirror(Vec3d position) {
        super(position);
    }

    @Override
    public void setOrientation(int index) {
        this.orientationIndex = 0;
    }

    @Override
    public String typeName() {
        return EMPTY;
    }

    @Override
    public Map<BlockPos, IBlockState> process(BlockPos position, IBlockState state) {
        return Collections.emptyMap();
    }
}
