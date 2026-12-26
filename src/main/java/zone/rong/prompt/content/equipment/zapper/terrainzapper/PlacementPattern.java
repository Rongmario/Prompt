/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.zapper.terrainzapper;

import java.util.List;
import java.util.Random;
import net.minecraft.util.math.BlockPos;

/** Which of a shape's blocks the worldshaper touches. */
public enum PlacementPattern {

    SOLID, CHECKERED, INVERSE_CHECKERED, CHANCE_25, CHANCE_50, CHANCE_75;

    public void apply(List<BlockPos> positions, Random random) {
        if (this != SOLID) {
            positions.removeIf(pos -> !this.keeps(pos, random));
        }
    }

    private boolean keeps(BlockPos pos, Random random) {
        boolean odd = ((pos.getX() + pos.getY() + pos.getZ()) & 1) != 0;
        return switch (this) {
            case SOLID -> true;
            case CHECKERED -> odd;
            case INVERSE_CHECKERED -> !odd;
            case CHANCE_25 -> random.nextInt(4) == 0;
            case CHANCE_50 -> random.nextBoolean();
            case CHANCE_75 -> random.nextInt(4) != 0;
        };
    }
}
