/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.tileentity.TileEntityCommandBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayOption;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.ValueListDisplaySource;

/** An objective's highest scores, read off a command block. */
public class ScoreboardDisplaySource extends ValueListDisplaySource {

    public ScoreboardDisplaySource() {
        this("scoreboard");
    }

    protected ScoreboardDisplaySource(String name) {
        super(name);
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof TileEntityCommandBlock;
    }

    @Override
    public List<DisplayOption> options(DisplayLinkContext context) {
        List<DisplayOption> options = new ArrayList<>();
        options.add(new DisplayOption("Objective", "display_source.scoreboard.objective"));
        options.addAll(super.options(context));
        return options;
    }

    @Override
    protected List<Entry> provideEntries(DisplayLinkContext context, int maxRows) {
        return this.scores(context, context.config().getString("Objective"), maxRows);
    }

    protected List<Entry> scores(DisplayLinkContext context, String name, int maxRows) {
        Scoreboard scoreboard = context.world().getScoreboard();
        ScoreObjective objective = scoreboard.getObjective(name);
        if (objective == null) {
            return List.of(new Entry(404, text("scoreboard.not_found", name)));
        }
        return scoreboard.getSortedScores(objective).stream()
            .map(score -> new Entry(score.getScorePoints(), score.getPlayerName()))
            .sorted(Comparator.comparingLong(Entry::value).reversed())
            .limit(maxRows)
            .toList();
    }

    @Override
    protected boolean valueFirst() {
        return false;
    }
}
