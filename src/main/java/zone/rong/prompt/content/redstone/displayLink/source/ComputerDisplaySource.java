/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;

/** What a computer beside the link has written through its peripheral. */
public class ComputerDisplaySource extends DisplaySource {

    public static final String LINES = "ComputerSourceList";

    private static final Set<String> COMPUTERS = Set.of("computercraft:computer",
        "computercraft:command_computer", "computercraft:wired_modem_full");

    public ComputerDisplaySource() {
        super("computer");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return COMPUTERS.contains(String.valueOf(
            context.world().getBlockState(context.sourcePos()).getBlock().getRegistryName()));
    }

    @Override
    public List<String> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
        NBTTagList lines = context.config().getTagList(LINES, Constants.NBT.TAG_STRING);
        List<String> text = new ArrayList<>(lines.tagCount());
        for (int line = 0; line < lines.tagCount(); line++) {
            text.add(lines.getStringTagAt(line));
        }
        return text;
    }
}
