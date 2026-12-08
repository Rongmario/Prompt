/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.mounted;

/** What a cart contraption does about corners. Set on the cart assembler. */
public enum CartMovementMode {

    /** Swing round to face the way the cart is going. */
    ROTATE("Rotate"),

    /** Swing round, but hold the actors still until the turn is finished. */
    ROTATE_PAUSED("Pause while rotating"),

    /** Keep the orientation it was assembled at. */
    ROTATION_LOCKED("Lock rotation");

    private final String description;

    CartMovementMode(String description) {
        this.description = description;
    }

    public CartMovementMode next() {
        return values()[(this.ordinal() + 1) % values().length];
    }

    public String description() {
        return this.description;
    }
}
