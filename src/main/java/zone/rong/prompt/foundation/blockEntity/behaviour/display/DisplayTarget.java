/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.display;

import java.util.List;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlock;

public abstract class DisplayTarget {

    private static final String RESERVED = "PromptDisplayLink";

    /** Whether this target can take text. */
    public abstract boolean isValidFor(TileEntity blockEntity);

    public abstract void acceptText(int line, List<String> text, DisplayLinkContext context);

    public abstract DisplayTargetStats provideStats(DisplayLinkContext context);

    /** Names one row on the link's screen. */
    public String lineKey() {
        return "display_target.line";
    }

    /** What is outlined while this is the chosen target. */
    public AxisAlignedBB bounds(World world, BlockPos pos) {
        return world.getBlockState(pos).getSelectedBoundingBox(world, pos);
    }

    /** Marks where a link starts writing, so that a link above stops before it. */
    protected static void reserve(int line, TileEntity target, DisplayLinkContext context) {
        if (line == 0) {
            return;
        }
        NBTTagCompound lines = target.getTileData().getCompoundTag(RESERVED);
        lines.setLong("Line" + line, context.link().getPos().toLong());
        target.getTileData().setTag(RESERVED, lines);
        target.markDirty();
    }

    protected static boolean isReserved(int line, TileEntity target, DisplayLinkContext context) {
        NBTTagCompound lines = target.getTileData().getCompoundTag(RESERVED);
        if (!lines.hasKey("Line" + line)) {
            return false;
        }
        BlockPos holder = BlockPos.fromLong(lines.getLong("Line" + line));
        if (!holder.equals(context.link().getPos()) && context.world().getBlockState(holder)
            .getBlock() instanceof DisplayLinkBlock) {
            return true;
        }
        lines.removeTag("Line" + line);
        return false;
    }
}
