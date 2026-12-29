/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import zone.rong.prompt.content.logistics.tunnel.BeltTunnelBlockEntity;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.SingleLineDisplaySource;

/** Counts the items passing a tunnel. A redstone signal on the link starts the count over. */
public class AccumulatedItemCountDisplaySource extends SingleLineDisplaySource {

    public AccumulatedItemCountDisplaySource() {
        this("accumulate_items");
    }

    protected AccumulatedItemCountDisplaySource(String name) {
        super(name);
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof BeltTunnelBlockEntity;
    }

    @Override
    protected String flapCycle(DisplayLinkContext context) {
        return "numeric";
    }

    @Override
    protected String provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        return String.valueOf(context.config().getInteger("Collected"));
    }

    public void itemReceived(DisplayLinkContext context, int amount) {
        if (context.link().getBlockState().getValue(DisplayLinkBlock.POWERED)) {
            return;
        }
        context.config().setInteger("Collected",
            context.config().getInteger("Collected") + amount);
        context.link().markDirty();
        context.link().updateGatheredData();
    }

    @Override
    public void onSignalReset(DisplayLinkContext context) {
        context.config().removeTag("Collected");
    }

    @Override
    public int getPassiveRefreshTicks() {
        return 200;
    }
}
