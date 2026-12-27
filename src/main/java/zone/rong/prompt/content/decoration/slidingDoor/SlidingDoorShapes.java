/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.slidingDoor;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;

/** Where an open door stands, slid into the frame or folded against it. */
public final class SlidingDoorShapes {

    private SlidingDoorShapes() {}

    public static AxisAlignedBB get(EnumFacing facing, boolean rightHinge, boolean folds) {
        if (folds) {
            return switch (facing) {
                case SOUTH -> rightHinge ? box(-3, 0, 3, 9) : box(13, 0, 19, 9);
                case WEST -> rightHinge ? box(7, -3, 16, 3) : box(7, 13, 16, 19);
                case NORTH -> rightHinge ? box(13, 7, 19, 16) : box(-3, 7, 3, 16);
                default -> rightHinge ? box(0, 13, 9, 19) : box(0, -3, 9, 3);
            };
        }
        return switch (facing) {
            case SOUTH -> rightHinge ? box(-13, 0, 3, 3) : box(13, 0, 29, 3);
            case WEST -> rightHinge ? box(13, -13, 16, 3) : box(13, 13, 16, 29);
            case NORTH -> rightHinge ? box(13, 13, 29, 16) : box(-13, 13, 3, 16);
            default -> rightHinge ? box(0, 13, 3, 29) : box(0, -13, 3, 3);
        };
    }

    private static AxisAlignedBB box(int minX, int minZ, int maxX, int maxZ) {
        return new AxisAlignedBB(minX / 16.0D, 0, minZ / 16.0D, maxX / 16.0D, 1, maxZ / 16.0D);
    }
}
