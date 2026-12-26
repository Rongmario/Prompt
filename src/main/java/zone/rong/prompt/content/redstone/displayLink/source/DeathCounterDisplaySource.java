/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.List;
import net.minecraft.block.BlockBed;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.scoreboard.IScoreCriteria;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.stats.StatList;
import net.minecraft.world.WorldServer;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayOption;

/** How often each player has died. Create reads it off a respawn anchor, here a bed stands in. */
public class DeathCounterDisplaySource extends ScoreboardDisplaySource {

    private static final String OBJECTIVE = "prompt_auto_deaths";

    public DeathCounterDisplaySource() {
        super("player_deaths");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.world().getBlockState(context.sourcePos()).getBlock() instanceof BlockBed;
    }

    @Override
    public List<DisplayOption> options(DisplayLinkContext context) {
        return List.of();
    }

    @Override
    protected List<Entry> provideEntries(DisplayLinkContext context, int maxRows) {
        if (!(context.world() instanceof WorldServer world)) {
            return List.of();
        }
        Scoreboard scoreboard = world.getScoreboard();
        ScoreObjective objective = scoreboard.getObjective(OBJECTIVE);
        if (objective == null) {
            objective = scoreboard.addScoreObjective(OBJECTIVE, IScoreCriteria.DUMMY);
            objective.setDisplayName(text("scoreboard.deaths"));
        }
        for (EntityPlayerMP player : world.getMinecraftServer().getPlayerList().getPlayers()) {
            scoreboard.getOrCreateScore(player.getName(), objective)
                .setScorePoints(player.getStatFile().readStat(StatList.DEATHS));
        }
        return this.scores(context, OBJECTIVE, maxRows);
    }

    @Override
    protected boolean shortenNumbers(DisplayLinkContext context) {
        return false;
    }
}
