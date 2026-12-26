/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.display;

import java.util.ArrayList;
import java.util.List;

/** A row per thing counted. A lectern takes them eight to a page. */
public abstract class ValueListDisplaySource extends DisplaySource {

    private static final int ENTRIES_PER_PAGE = 8;

    protected ValueListDisplaySource(String name) {
        super(name);
    }

    public record Entry(long value, String name) {}

    protected abstract List<Entry> provideEntries(DisplayLinkContext context, int maxRows);

    protected boolean valueFirst() {
        return true;
    }

    protected boolean shortenNumbers(DisplayLinkContext context) {
        return context.config().getInteger("Format") == 0;
    }

    protected String format(DisplayLinkContext context, long value) {
        if (!this.shortenNumbers(context) || value < 1000) {
            return Long.toString(value);
        }
        return value < 1_000_000 ? value / 1000 + text("number.thousand")
            : value / 1_000_000 + text("number.million");
    }

    @Override
    public List<DisplayOption> options(DisplayLinkContext context) {
        return List.of(new DisplayOption("Format", "display_source.value_list.display",
            "display_source.value_list.shortened", "display_source.value_list.full_number"));
    }

    @Override
    public List<String> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        boolean book = stats.book();
        List<String> lines = new ArrayList<>();
        for (Entry entry : this.provideEntries(context,
            stats.maxRows() * (book ? ENTRIES_PER_PAGE : 1))) {
            String value = this.format(context, entry.value());
            lines.add(this.valueFirst() ? value + " " + entry.name()
                : entry.name() + " " + value);
        }
        if (!book) {
            return lines;
        }
        List<String> pages = new ArrayList<>();
        for (int from = 0; from < lines.size(); from += ENTRIES_PER_PAGE) {
            pages.add(String.join("\n",
                lines.subList(from, Math.min(lines.size(), from + ENTRIES_PER_PAGE))));
        }
        return pages;
    }
}
