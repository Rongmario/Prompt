/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.mounted;

import zone.rong.prompt.foundation.blockEntity.behaviour.INamedIconOptions;
import zone.rong.prompt.foundation.gui.AllIcons;
import java.util.Locale;

/** What a cart contraption does about corners. Set on the cart assembler. */
public enum CartMovementMode implements INamedIconOptions {

    /** Swing round to face the way the cart is going. */
    ROTATE(AllIcons.I_CART_ROTATE),
    /** Swing round, but hold the actors still until the turn is finished. */
    ROTATE_PAUSED(AllIcons.I_CART_ROTATE_PAUSED),
    /** Keep the orientation it was assembled at. */
    ROTATION_LOCKED(AllIcons.I_CART_ROTATE_LOCKED);

    private final AllIcons icon;

    CartMovementMode(AllIcons icon) {
        this.icon = icon;
    }

    @Override
    public int iconColumn() {
        return this.icon.iconX / AllIcons.ICON_SIZE;
    }

    @Override
    public int iconRow() {
        return this.icon.iconY / AllIcons.ICON_SIZE;
    }

    @Override
    public String getTranslationKey() {
        return "prompt.contraptions.cart_movement_mode." + this.name().toLowerCase(Locale.ROOT);
    }
}
