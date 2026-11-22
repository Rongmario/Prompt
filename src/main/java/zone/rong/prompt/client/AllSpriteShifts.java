/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.render.SpriteShift;

/**
 * Scrolling surfaces, mirroring Create's own {@code AllSpriteShifts}. The offset belt shares the
 * plain belt's scroll frames, which is Create's own choice.
 */
@SideOnly(Side.CLIENT)
public final class AllSpriteShifts {

    /** Both scroll sheets stack two copies of their still texture. */
    private static final int BELT_FRAMES = 2;

    public static final SpriteShift BELT = shift("belt", "belt_scroll");
    public static final SpriteShift BELT_OFFSET = shift("belt_offset", "belt_scroll");
    public static final SpriteShift BELT_DIAGONAL = shift("belt_diagonal", "belt_diagonal_scroll");

    private AllSpriteShifts() {}

    public static void invalidateAll() {
        BELT.invalidate();
        BELT_OFFSET.invalidate();
        BELT_DIAGONAL.invalidate();
    }

    private static SpriteShift shift(String original, String target) {
        return SpriteShift.of(block(original), block(target), BELT_FRAMES);
    }

    private static ResourceLocation block(String name) {
        return new ResourceLocation(Prompt.NAMESPACE, "block/" + name);
    }
}
