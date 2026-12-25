/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.symmetryWand.mirror;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Two planes at once, either along the axes or along the diagonals. */
public class CrossPlaneMirror extends SymmetryMirror {

    public enum Align { Y, D }

    public CrossPlaneMirror(Vec3d position) {
        super(position);
    }

    public Align align() {
        return Align.values()[this.orientationIndex];
    }

    @Override
    public void setOrientation(int index) {
        this.orientationIndex = Math.floorMod(index, Align.values().length);
    }

    @Override
    public String typeName() {
        return CROSS_PLANE;
    }

    @Override
    public Map<BlockPos, IBlockState> process(BlockPos position, IBlockState state) {
        Map<BlockPos, IBlockState> result = new HashMap<>();
        if (this.align() == Align.Y) {
            BlockPos flippedX = this.flipX(position);
            result.put(flippedX, this.flipX(state));
            result.put(this.flipZ(position), this.flipZ(state));
            result.put(this.flipZ(flippedX), this.flipZ(this.flipX(state)));
        } else {
            BlockPos flipped = this.flipD1(position);
            result.put(flipped, this.flipD1(state));
            result.put(this.flipD2(position), this.flipD2(state));
            result.put(this.flipX(this.flipZ(position)), this.flipX(this.flipZ(state)));
        }
        return result;
    }
}
