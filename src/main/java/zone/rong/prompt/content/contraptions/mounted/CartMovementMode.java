/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.mounted;

import java.util.Locale;

/** What a cart contraption does about corners. Set on the cart assembler. */
public enum CartMovementMode {

    /** Swing round to face the way the cart is going. */
    ROTATE,

    /** Swing round, but hold the actors still until the turn is finished. */
    ROTATE_PAUSED,

    /** Keep the orientation it was assembled at. */
    ROTATION_LOCKED;

    public CartMovementMode next() {
        return values()[(this.ordinal() + 1) % values().length];
    }

    public String translationKey() {
        return "contraptions.cart_movement_mode." + this.name().toLowerCase(Locale.ROOT);
    }
}
