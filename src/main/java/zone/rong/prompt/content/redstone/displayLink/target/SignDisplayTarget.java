/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.target;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.text.TextComponentString;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTarget;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;

public class SignDisplayTarget extends DisplayTarget {

    @Override
    public boolean isValidFor(TileEntity blockEntity) {
        return blockEntity instanceof TileEntitySign;
    }

    @Override
    public void acceptText(int line, List<String> text, DisplayLinkContext context) {
        if (!(context.getTargetBlockEntity() instanceof TileEntitySign sign)) {
            return;
        }
        boolean changed = false;
        for (int index = 0; index < text.size() && line + index < 4; index++) {
            if (index == 0) {
                reserve(line, sign, context);
            } else if (isReserved(line + index, sign, context)) {
                break;
            }
            sign.signText[line + index] = new TextComponentString(text.get(index));
            changed = true;
        }
        if (changed) {
            sign.markDirty();
            IBlockState state = context.world().getBlockState(context.targetPos());
            context.world().notifyBlockUpdate(context.targetPos(), state, state, 2);
        }
    }

    @Override
    public DisplayTargetStats provideStats(DisplayLinkContext context) {
        return new DisplayTargetStats(4, 15);
    }
}
