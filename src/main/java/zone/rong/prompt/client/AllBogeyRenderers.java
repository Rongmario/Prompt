/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllBogeyStyles;
import zone.rong.prompt.content.trains.bogey.BogeySizes;
import zone.rong.prompt.content.trains.bogey.BogeySizes.BogeySize;
import zone.rong.prompt.content.trains.bogey.BogeyStyle;

/**
 * Which renderer draws which style at which size.
 *
 * <p>Create hangs these off {@link BogeyStyle} itself. Keeping them here is what lets the style be
 * a plain data class that a dedicated server can load.
 */
@SideOnly(Side.CLIENT)
public final class AllBogeyRenderers {

    private static final Map<ResourceLocation, Map<BogeySize, BogeyRenderer>> RENDERERS =
        new HashMap<>();

    static {
        register(AllBogeyStyles.STANDARD, BogeySizes.SMALL, new StandardBogeyRenderer.Small());
        register(AllBogeyStyles.STANDARD, BogeySizes.LARGE, new StandardBogeyRenderer.Large());
    }

    private AllBogeyRenderers() {}

    public static void register(BogeyStyle style, BogeySize size, BogeyRenderer renderer) {
        RENDERERS.computeIfAbsent(style.id, id -> new HashMap<>()).put(size, renderer);
    }

    public static @Nullable BogeyRenderer get(BogeyStyle style, BogeySize size) {
        Map<BogeySize, BogeyRenderer> bySize = RENDERERS.get(style.id);
        return bySize == null ? null : bySize.get(size);
    }
}
