/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.target;

import java.util.List;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.text.TextComponentString;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTarget;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;

/**
 * A vanilla sign, one line of text per row.
 */
public class SignDisplayTarget extends DisplayTarget {

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getTargetBlockEntity() instanceof TileEntitySign;
    }

    @Override
    public void acceptText(int line, List<String> text, DisplayLinkContext context) {
        TileEntity blockEntity = context.getTargetBlockEntity();
        if (!(blockEntity instanceof TileEntitySign sign)) {
            return;
        }
        boolean changed = false;
        for (int index = 0; index < text.size() && index + line < 4; index++) {
            sign.signText[index + line] = new TextComponentString(text.get(index));
            changed = true;
        }
        if (changed) {
            sign.markDirty();
            context.world().notifyBlockUpdate(context.targetPos(), sign.getBlockType()
                .getDefaultState(), sign.getBlockType().getDefaultState(), 2);
        }
    }

    @Override
    public DisplayTargetStats provideStats(DisplayLinkContext context) {
        return new DisplayTargetStats(4, 15);
    }
}
