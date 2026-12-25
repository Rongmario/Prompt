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

/** One plane, along either XY or YZ. */
public class PlaneMirror extends SymmetryMirror {

    public enum Align { XY, YZ }

    public PlaneMirror(Vec3d position) {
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
        return PLANE;
    }

    @Override
    public Map<BlockPos, IBlockState> process(BlockPos position, IBlockState state) {
        Map<BlockPos, IBlockState> result = new HashMap<>();
        if (this.align() == Align.XY) {
            result.put(this.flipZ(position), this.flipZ(state));
        } else {
            result.put(this.flipX(position), this.flipX(state));
        }
        return result;
    }
}
