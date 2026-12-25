/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.render;

/**
 * The packed overlay coordinate modern Minecraft threads through render calls for the hurt flash
 * and the block breaking progress.
 *
 * <p>1.12.2 does neither with a vertex attribute: a hurt entity is tinted with a colour multiplier
 * and a breaking block is a separate render pass. So the value is carried for source parity and
 * ignored unless a render type declares an overlay element.
 */
public final class OverlayTexture {

    public static final int NO_OVERLAY = pack(0, 10);

    private OverlayTexture() {}

    public static int pack(int u, int v) {
        return u | v << 16;
    }

    public static int u(int packed) {
        return packed & 0xFFFF;
    }

    public static int v(int packed) {
        return packed >> 16 & 0xFFFF;
    }
}
