/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.List;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagList;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayOption;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.utility.PromptLang;

/** How fast items pass a tunnel, averaged over the last ten arrivals. */
public class ItemThroughputDisplaySource extends AccumulatedItemCountDisplaySource {

    private static final int POOL = 10;

    public ItemThroughputDisplaySource() {
        super("item_throughput");
    }

    @Override
    protected List<DisplayOption> extraOptions() {
        return List.of(new DisplayOption("Interval", "display_source.item_throughput.interval",
            "display_source.item_throughput.interval.second",
            "display_source.item_throughput.interval.minute",
            "display_source.item_throughput.interval.hour"));
    }

    @Override
    protected String provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        NBTTagCompound config = context.config();
        float perTick = config.getFloat("Rate");
        // Twice the usual gap without an arrival means the line has stopped.
        if (perTick > 0 && context.world().getTotalWorldTime() - config.getLong("LastReceived")
            > 2 * config.getInteger("LastAmount") / perTick) {
            perTick = 0;
        }
        return PromptLang.number(perTick * 20 * Math.pow(60, config.getInteger("Interval")))
            .string();
    }

    @Override
    public void itemReceived(DisplayLinkContext context, int amount) {
        if (context.link().getBlockState().getValue(DisplayLinkBlock.POWERED)) {
            return;
        }
        NBTTagCompound config = context.config();
        long now = context.world().getTotalWorldTime();
        long gap = now - config.getLong("LastReceived");
        boolean first = !config.hasKey("LastReceived");
        config.setLong("LastReceived", now);
        config.setInteger("LastAmount", amount);
        context.link().markDirty();
        if (first || gap <= 0) {
            return;
        }

        NBTTagList rates = config.getTagList("Rates", 5);
        if (rates.tagCount() == POOL) {
            rates.removeTag(0);
        }
        rates.appendTag(new NBTTagFloat(amount / (float) gap));
        config.setTag("Rates", rates);
        float total = 0;
        for (int index = 0; index < rates.tagCount(); index++) {
            total += rates.getFloatAt(index);
        }
        config.setFloat("Rate", total / rates.tagCount());
        context.link().updateGatheredData();
    }

    @Override
    public void onSignalReset(DisplayLinkContext context) {
        context.config().removeTag("Rate");
        context.config().removeTag("Rates");
        context.config().removeTag("LastReceived");
    }
}
