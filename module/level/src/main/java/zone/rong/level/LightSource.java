/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.level;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Where a {@link VirtualWorld} gets its light.
 *
 * <p>Deliberately a function rather than an array. A renderer that lights per vertex calls it per
 * quad, and one that lights in a shader uploads the same source as a buffer, with no change at the
 * call site.
 */
@FunctionalInterface
public interface LightSource {

    /** Sky light in bits 20 and up, block light in bits 4 and up, which is 1.12.2's packing. */
    int packedLight(BlockPos pos);

    static LightSource delegate(World world) {
        return pos -> world.getCombinedLight(pos, 0);
    }

    static LightSource constant(int packed) {
        return pos -> packed;
    }

    /**
     * The brighter of two sources, per channel.
     *
     * <p>This is how a moving structure is lit by where it is now rather than by where it was
     * captured from: its own light, maxed against the real world's at its current position.
     */
    static LightSource max(LightSource first, LightSource second) {
        return pos -> {
            int a = first.packedLight(pos);
            int b = second.packedLight(pos);
            int sky = Math.max(a >> 20 & 0xF, b >> 20 & 0xF);
            int block = Math.max(a >> 4 & 0xF, b >> 4 & 0xF);
            return sky << 20 | block << 4;
        };
    }
}
