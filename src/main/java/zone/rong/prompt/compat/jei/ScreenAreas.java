/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.jei;

import java.awt.Rectangle;
import java.util.List;

import mezz.jei.api.gui.IAdvancedGuiHandler;
import zone.rong.prompt.foundation.gui.menu.AbstractSimiContainerScreen;

/** Keeps HEI's lists off whatever a screen draws beside its window. */
@SuppressWarnings("rawtypes")
final class ScreenAreas implements IAdvancedGuiHandler<AbstractSimiContainerScreen> {

    @Override
    public Class<AbstractSimiContainerScreen> getGuiContainerClass() {
        return AbstractSimiContainerScreen.class;
    }

    @Override
    public List<Rectangle> getGuiExtraAreas(AbstractSimiContainerScreen screen) {
        return screen.getExtraAreas();
    }
}
