/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule;

import java.util.List;

import net.minecraft.util.EnumHand;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Keeps the editor out of what a server loads. */
public final class ScheduleScreens {

    private ScheduleScreens() {}

    @SideOnly(Side.CLIENT)
    public static void open(EnumHand hand, Schedule schedule, List<String> stations) {
        net.minecraft.client.Minecraft.getMinecraft().displayGuiScreen(
            new zone.rong.prompt.client.ScheduleScreen(hand, schedule, stations));
    }
}
