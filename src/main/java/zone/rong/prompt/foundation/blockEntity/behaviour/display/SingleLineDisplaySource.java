/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.display;

import zone.rong.prompt.content.trains.display.FlapDisplaySection;
import zone.rong.prompt.content.trains.display.FlapDisplayLayout;
import zone.rong.prompt.content.trains.display.FlapDisplayBlockEntity;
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

    /** Names the characters a board's flaps turn through for the value. */
    protected String flapCycle(DisplayLinkContext context) {
        return "alphabet";
    }

    private String label(DisplayLinkContext context) {
        return this.allowsLabeling(context) ? context.config().getString("Label") : "";
    }

    @Override
    public final List<String> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        String line = this.provideLine(context, stats);
        String label = this.label(context);
        return List.of(label.isEmpty() ? line : label + " " + line);
    }

    @Override
    public List<List<String>> provideFlapDisplayText(DisplayLinkContext context, DisplayTargetStats stats) {
        String line = this.provideLine(context, stats);
        String label = this.label(context);
        return List.of(label.isEmpty() ? List.of(line) : List.of(label + " ", line));
    }

    @Override
    public void loadFlapDisplayLayout(DisplayLinkContext context, FlapDisplayBlockEntity display,
                                      FlapDisplayLayout layout, List<List<String>> rows, int row) {
        String cycle = this.flapCycle(context);
        int characters = display.getMaxCharCount();
        String label = this.label(context);
        int labelLength = label.isEmpty() ? 0 : Math.min(characters, label.length() + 1);
        String key = cycle + "_" + labelLength;
        if (layout.isLayout(key)) {
            return;
        }
        List<FlapDisplaySection> sections = new ArrayList<>();
        if (labelLength > 0) {
            sections.add(new FlapDisplaySection(labelLength * FlapDisplaySection.MONOSPACE,
                "alphabet", false, false));
        }
        if (labelLength < characters) {
            FlapDisplaySection value = new FlapDisplaySection(
                (characters - labelLength) * FlapDisplaySection.MONOSPACE, cycle, false, false);
            sections.add(cycle.equals("pixel") ? value.wideFlaps() : value);
        }
        layout.configure(key, sections);
    }
}
