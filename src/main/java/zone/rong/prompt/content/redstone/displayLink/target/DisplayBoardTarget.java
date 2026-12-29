/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.target;

import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplaySource;
import zone.rong.prompt.content.trains.display.FlapDisplaySection;
import zone.rong.prompt.content.trains.display.FlapDisplayLayout;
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

    /** The source is asked again for its rows in sections, so the plain text goes unused. */
    @Override
    public void acceptText(int line, List<String> text, DisplayLinkContext context) {
        if (!(context.getTargetBlockEntity() instanceof FlapDisplayBlockEntity board)) {
            return;
        }
        FlapDisplayBlockEntity controller = board.getController();
        if (!controller.isSpeedRequirementFulfilled()) {
            return;
        }
        DisplaySource source = context.link().getActiveSource();
        List<List<String>> rows = source.provideFlapDisplayText(context, this.provideStats(context));
        List<FlapDisplayLayout> lines = controller.getLines();
        for (int row = 0; line + row < lines.size(); row++) {
            if (row == 0) {
                reserve(line, controller, context);
            } else if (controller.manualLines[line + row] || isReserved(line + row, controller, context)) {
                break;
            }
            if (row >= rows.size()) {
                // A list clears the rows it no longer reaches, a single line leaves them be.
                if (source instanceof SingleLineDisplaySource) {
                    break;
                }
                controller.applyTextManually(line + row, null);
                continue;
            }
            FlapDisplayLayout layout = lines.get(line + row);
            source.loadFlapDisplayLayout(context, controller, layout, rows, row);
            List<FlapDisplaySection> sections = layout.getSections();
            for (int i = 0; i < sections.size(); i++) {
                sections.get(i).text = i < rows.get(row).size() ? rows.get(row).get(i) : "";
            }
        }
        controller.markDirty();
        controller.sendData();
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
            ? controller.getDirection().rotateYCCW()
            : EnumFacing.EAST;
        return super.bounds(world, controller.getPos()).union(super.bounds(world,
            controller.getPos().offset(right, controller.xSize - 1).down(controller.ySize - 1)));
    }
}
