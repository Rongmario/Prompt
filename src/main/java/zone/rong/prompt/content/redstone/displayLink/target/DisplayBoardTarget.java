/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.target;

import java.util.List;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.display.FlapDisplayBlock;
import zone.rong.prompt.content.trains.display.FlapDisplayBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTarget;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.SingleLineDisplaySource;

public class DisplayBoardTarget extends DisplayTarget {

    @Override
    public boolean isValidFor(TileEntity blockEntity) {
        return blockEntity instanceof FlapDisplayBlockEntity;
    }

    @Override
    public void acceptText(int line, List<String> text, DisplayLinkContext context) {
        if (!(context.getTargetBlockEntity() instanceof FlapDisplayBlockEntity board)) {
            return;
        }
        FlapDisplayBlockEntity controller = board.getController();
        if (!controller.isRunning()) {
            return;
        }
        // A list clears the rows it no longer reaches, a single line leaves them be.
        int rows = context.link().getActiveSource() instanceof SingleLineDisplaySource
            ? text.size() : controller.getLineCount() - line;
        for (int index = 0; index < rows && line + index < controller.getLineCount(); index++) {
            if (index == 0) {
                reserve(line, controller, context);
            } else if (isReserved(line + index, controller, context)) {
                break;
            }
            controller.setLine(line + index, index < text.size() ? text.get(index) : "");
        }
    }

    @Override
    public DisplayTargetStats provideStats(DisplayLinkContext context) {
        if (!(context.getTargetBlockEntity() instanceof FlapDisplayBlockEntity board)) {
            return new DisplayTargetStats(1, 16);
        }
        FlapDisplayBlockEntity controller = board.getController();
        return new DisplayTargetStats(controller.getLineCount(), controller.getMaxCharCount());
    }

    @Override
    public AxisAlignedBB bounds(World world, BlockPos pos) {
        if (!(world.getTileEntity(pos) instanceof FlapDisplayBlockEntity board)) {
            return super.bounds(world, pos);
        }
        FlapDisplayBlockEntity controller = board.getController();
        EnumFacing right = controller.getBlockType() instanceof FlapDisplayBlock
            ? world.getBlockState(controller.getPos())
                .getValue(FlapDisplayBlock.HORIZONTAL_FACING).rotateY()
            : EnumFacing.EAST;
        return super.bounds(world, controller.getPos()).union(super.bounds(world,
            controller.getPos().offset(right, controller.xSize - 1).down(controller.ySize - 1)));
    }
}
