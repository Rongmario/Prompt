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

    /** A board's columns for a value, the number and then its unit where it has one. */
    protected List<String> flapValue(DisplayLinkContext context, long value) {
        if (!this.shortenNumbers(context)) {
            return List.of(Long.toString(value));
        }
        if (value < 1000) {
            return List.of(Long.toString(value), "");
        }
        return value < 1_000_000 ? List.of(Long.toString(value / 1000), text("number.thousand"))
            : List.of(Long.toString(value / 1_000_000), text("number.million"));
    }

    protected String flapUnitCycle() {
        return "shortened_numbers";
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

    @Override
    public List<List<String>> provideFlapDisplayText(DisplayLinkContext context, DisplayTargetStats stats) {
        List<List<String>> rows = new ArrayList<>();
        for (Entry entry : this.provideEntries(context, stats.maxRows())) {
            List<String> row = new ArrayList<>(this.flapValue(context, entry.value()));
            row.add(this.valueFirst() ? row.size() : 0, entry.name());
            rows.add(row);
        }
        return rows;
    }

    @Override
    public void loadFlapDisplayLayout(DisplayLinkContext context, FlapDisplayBlockEntity display,
                                      FlapDisplayLayout layout, List<List<String>> rows, int row) {
        boolean valueFirst = this.valueFirst();
        int numberColumn = valueFirst ? 0 : 1;
        boolean hasUnit = rows.getFirst().size() > 2;
        int numberLength = 4;
        int unitLength = hasUnit ? 1 : 0;
        for (List<String> values : rows) {
            numberLength = Math.max(numberLength, values.get(numberColumn).length());
            if (hasUnit) {
                unitLength = Math.max(unitLength, values.get(numberColumn + 1).length());
            }
        }
        String key = "ValueList_" + numberLength + "_" + unitLength;
        if (layout.isLayout(key)) {
            return;
        }
        int characters = display.getMaxCharCount(1);
        numberLength = Math.min(characters, numberLength);
        FlapDisplaySection number = new FlapDisplaySection(numberLength * FlapDisplaySection.MONOSPACE,
            "numeric", false, !hasUnit && valueFirst).rightAligned();
        FlapDisplaySection name = new FlapDisplaySection(
            Math.max(0, characters - numberLength - unitLength) * FlapDisplaySection.MONOSPACE,
            "alphabet", false, !valueFirst);
        List<FlapDisplaySection> sections = new ArrayList<>(List.of(number));
        if (hasUnit) {
            sections.add(new FlapDisplaySection(unitLength * FlapDisplaySection.MONOSPACE,
                this.flapUnitCycle(), true, valueFirst));
        }
        sections.add(valueFirst ? sections.size() : 0, name);
        layout.configure(key, sections);
    }
}
