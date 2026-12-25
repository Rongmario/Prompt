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

/** Every plane at once, the eight-fold mirror. */
public class TriplePlaneMirror extends SymmetryMirror {

    public TriplePlaneMirror(Vec3d position) {
        super(position);
    }

    @Override
    public void setOrientation(int index) {
        this.orientationIndex = 0;
    }

    @Override
    public String typeName() {
        return TRIPLE_PLANE;
    }

    @Override
    public Map<BlockPos, IBlockState> process(BlockPos position, IBlockState state) {
        Map<BlockPos, IBlockState> result = new HashMap<>();
        result.put(this.flipX(position), this.flipX(state));
        result.put(this.flipZ(position), this.flipZ(state));
        result.put(this.flipX(this.flipZ(position)), this.flipX(this.flipZ(state)));
        result.put(this.flipD1(position), this.flipD1(state));
        result.put(this.flipD2(position), this.flipD2(state));
        result.put(this.flipD1(this.flipX(position)), this.flipD1(this.flipX(state)));
        result.put(this.flipD2(this.flipX(position)), this.flipD2(this.flipX(state)));
        return result;
    }
}
