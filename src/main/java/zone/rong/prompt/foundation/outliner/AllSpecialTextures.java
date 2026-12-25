/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.outliner;

import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.Prompt;

public final class AllSpecialTextures {

    public static final ResourceLocation CHECKERED = of("checkerboard");
    public static final ResourceLocation THIN_CHECKERED = of("thin_checkerboard");
    public static final ResourceLocation CUTOUT_CHECKERED = of("cutout_checkerboard");
    public static final ResourceLocation HIGHLIGHT_CHECKERED = of("highlighted_checkerboard");
    public static final ResourceLocation SELECTION = of("selection");
    public static final ResourceLocation GLUE = of("glue");

    private AllSpecialTextures() {}

    private static ResourceLocation of(String name) {
        return new ResourceLocation(Prompt.ID, "textures/special/" + name + ".png");
    }
}
