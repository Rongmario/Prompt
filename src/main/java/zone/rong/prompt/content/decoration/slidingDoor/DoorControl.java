/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.slidingDoor;

import java.util.Locale;

import net.minecraft.util.EnumFacing;

/** Which doors of a stopped train or elevator open, by the side of the structure they are on. */
public enum DoorControl {

    ALL, NORTH, EAST, SOUTH, WEST, NONE;

    public boolean matches(EnumFacing side) {
        return this == ALL || this.name().equals(side.name());
    }

    public String translationKey() {
        return "contraption.door_control." + this.name().toLowerCase(Locale.ROOT);
    }
}
