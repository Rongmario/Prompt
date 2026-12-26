/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagePort;

import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.client.PackagePortTargetSelectionHandler;

/** The client's half of the package port packets. */
final class PackagePortScreens {

    private PackagePortScreens() {}

    @SideOnly(Side.CLIENT)
    static void aim(BlockPos pos) {
        PackagePortTargetSelectionHandler.flushSettings(pos);
    }
}
