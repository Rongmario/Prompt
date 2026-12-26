/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/** The quarter of a gauge block that one panel takes up. */
public enum PanelSlot {
    TOP_LEFT(1, 1),
    TOP_RIGHT(0, 1),
    BOTTOM_LEFT(1, 0),
    BOTTOM_RIGHT(0, 0);

    public final int xOffset;

    public final int yOffset;

    PanelSlot(int xOffset, int yOffset) {
        this.xOffset = xOffset;
        this.yOffset = yOffset;
    }

    public static PanelSlot byIndex(int index) {
        return values()[Math.floorMod(index, values().length)];
    }

    public String id() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** How a gauge looking out of {@code front} turns about the upright axis, in degrees. */
    public static float yRot(EnumFacing front) {
        EnumFacing horizontal = front.getAxis().isHorizontal() ? front : EnumFacing.NORTH;
        return (front == EnumFacing.DOWN ? 180 : 0) + AngleHelper.horizontalAngle(horizontal);
    }

    public static float xRot(EnumFacing front) {
        return front == EnumFacing.DOWN ? 90 : front == EnumFacing.UP ? -90 : 0;
    }

    /**
     * The middle of this panel within the block.
     *
     * @param front  the way the gauge looks, away from what it is stuck to
     * @param height how far the point stands off the back of the gauge
     */
    public Vec3d centre(EnumFacing front, double height) {
        Vec3d point = new Vec3d(0.25 + this.xOffset * 0.5, height, 0.25 + this.yOffset * 0.5);
        point = VecHelper.rotateCentered(point, 180, EnumFacing.Axis.Y);
        point = VecHelper.rotateCentered(point, xRot(front) + 90, EnumFacing.Axis.X);
        return VecHelper.rotateCentered(point, yRot(front), EnumFacing.Axis.Y);
    }

    /** The panel nearest a point within the block. */
    public static PanelSlot at(EnumFacing front, Vec3d local) {
        PanelSlot nearest = BOTTOM_LEFT;
        for (PanelSlot slot : values()) {
            if (slot.centre(front, 0).squareDistanceTo(local)
                < nearest.centre(front, 0).squareDistanceTo(local)) {
                nearest = slot;
            }
        }
        return nearest;
    }
}
