/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.gui;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Opens screens and remembers the ones behind them. Mirrors Catnip's {@code ScreenOpener}. */
@SideOnly(Side.CLIENT)
public final class ScreenOpener {

    private static final int MAX_DEPTH = 15;

    private static final Deque<GuiScreen> BACK_STACK = new ArrayDeque<>();

    private ScreenOpener() {}

    public static void open(@Nullable GuiScreen screen) {
        open(Minecraft.getMinecraft().currentScreen, screen);
    }

    /** Opening a screen over none starts the history again. */
    public static void open(@Nullable GuiScreen current, @Nullable GuiScreen toOpen) {
        if (current == null) {
            BACK_STACK.clear();
        } else {
            if (BACK_STACK.size() >= MAX_DEPTH) {
                BACK_STACK.pollLast();
            }
            BACK_STACK.push(current);
        }
        Minecraft.getMinecraft().displayGuiScreen(toOpen);
    }

    public static void openPreviousScreen() {
        if (!BACK_STACK.isEmpty()) {
            Minecraft.getMinecraft().displayGuiScreen(BACK_STACK.pop());
        }
    }

    public static void clearStack() {
        BACK_STACK.clear();
    }

    /** The latest one first. */
    public static List<GuiScreen> getScreenHistory() {
        return new ArrayList<>(BACK_STACK);
    }
}
