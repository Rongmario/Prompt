/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.animation;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * The clock looping animations run on. Catnip's {@code AnimationTickHolder}.
 *
 * <p>It counts client ticks, so it does not jump when the server resends the world time. The mod
 * has to call {@link #tick} once per client tick and {@link #reset} when a client world loads.
 */
@SideOnly(Side.CLIENT)
public final class AnimationTickHolder {

    /** A day of play. Any whole speed has completed whole turns by then, so wrapping shows nothing. */
    private static final int WRAP = 1_728_000;

    private static int ticks;

    private AnimationTickHolder() {}

    public static void reset() {
        ticks = 0;
    }

    public static void tick() {
        if (!Minecraft.getMinecraft().isGamePaused()) {
            ticks = (ticks + 1) % WRAP;
        }
    }

    public static int getTicks() {
        return ticks;
    }

    /**
     * A double, because a float this close to {@link #WRAP} only resolves eighths of a tick, and
     * multiplying it by a speed first loses more.
     */
    public static double getRenderTime(float partialTicks) {
        return ticks + (double) partialTicks;
    }
}
