/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.display;

import java.util.ArrayList;
import java.util.List;

/** One line of text, which most sources can prefix with a label. */
public abstract class SingleLineDisplaySource extends DisplaySource {

    protected SingleLineDisplaySource(String name) {
        super(name);
    }

    protected abstract String provideLine(DisplayLinkContext context, DisplayTargetStats stats);

    protected boolean allowsLabeling(DisplayLinkContext context) {
        return true;
    }

    protected List<DisplayOption> extraOptions() {
        return List.of();
    }

    @Override
    public List<DisplayOption> options(DisplayLinkContext context) {
        List<DisplayOption> options = new ArrayList<>();
        if (this.allowsLabeling(context)) {
            options.add(new DisplayOption("Label", "display_source.label"));
        }
        options.addAll(this.extraOptions());
        return options;
    }

    @Override
    public final List<String> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        String line = this.provideLine(context, stats);
        String label = context.config().getString("Label");
        return List.of(this.allowsLabeling(context) && !label.isEmpty()
            ? label + " " + line : line);
    }
}
