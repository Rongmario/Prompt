/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.display;

import zone.rong.prompt.content.trains.display.FlapDisplayLayout;
import zone.rong.prompt.content.trains.display.FlapDisplayBlockEntity;
import java.util.List;
import zone.rong.prompt.foundation.utility.PromptLang;

public abstract class DisplaySource {

    private final String name;

    protected DisplaySource(String name) {
        this.name = name;
    }

    public String getName() {
        return this.name;
    }

    /** Whether this source can read whatever sits at the context's source position. */
    public abstract boolean isValidFor(DisplayLinkContext context);

    public abstract List<String> provideText(DisplayLinkContext context, DisplayTargetStats stats);

    /** The rows a display board takes, each split into the text of its sections. */
    public List<List<String>> provideFlapDisplayText(DisplayLinkContext context, DisplayTargetStats stats) {
        return this.provideText(context, stats).stream().map(List::of).toList();
    }

    /** Splits a board's line into the sections that row's text goes in. */
    public void loadFlapDisplayLayout(DisplayLinkContext context, FlapDisplayBlockEntity display,
                                      FlapDisplayLayout layout, List<List<String>> rows, int row) {
        if (!layout.isDefault()) {
            layout.loadDefault(display.getMaxCharCount());
        }
    }

    public List<DisplayOption> options(DisplayLinkContext context) {
        return List.of();
    }

    public int getPassiveRefreshTicks() {
        return 100;
    }

    /** The link's redstone signal has just gone away. */
    public void onSignalReset(DisplayLinkContext context) {}

    /**
     * Words written into a target. They are translated on the server, so they live in the
     * {@code .lang} files, which a dedicated server loads.
     */
    protected static String text(String key, Object... args) {
        return PromptLang.translateDirect("display_text." + key, args).getString();
    }
}
