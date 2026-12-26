/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagerLink;

import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.client.LogisticsLinkEffects;

/** The client's half of the link packets. */
final class PackagerLinkEffects {

    private PackagerLinkEffects() {}

    @SideOnly(Side.CLIENT)
    static void play(BlockPos pos) {
        LogisticsLinkEffects.signal(pos);
    }
}
