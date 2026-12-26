/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.SingleLineDisplaySource;

public class ItemNameDisplaySource extends SingleLineDisplaySource {

    public ItemNameDisplaySource() {
        super("combine_item_names");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return BlockEntityBehaviour.get(context.world(), context.sourcePos(),
            TransportedItemStackHandlerBehaviour.TYPE) != null;
    }

    @Override
    protected String provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        EnumFacing direction = context.link().getDirection();
        BlockPos pos = context.sourcePos();
        StringBuilder combined = new StringBuilder();
        for (int step = 0; step < 32; step++) {
            TransportedItemStackHandlerBehaviour behaviour = BlockEntityBehaviour.get(
                context.world(), pos, TransportedItemStackHandlerBehaviour.TYPE);
            if (behaviour == null) {
                break;
            }
            String[] name = { "" };
            behaviour.handleProcessingOnAllItems(transported -> {
                if (!transported.stack.isEmpty()) {
                    name[0] = transported.stack.getDisplayName();
                }
                return null;
            });
            combined.append(name[0]);
            pos = pos.offset(direction);
        }
        return combined.toString();
    }
}
