/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.foundation.blockEntity.SyncedBlockEntity;

/** Runs on the client thread. Kept apart so a packet class never names the client. */
public final class BlockEntityPacketHandlers {

    private BlockEntityPacketHandlers() {}

    public static void remove(BlockPos pos) {
        World world = Minecraft.getMinecraft().world;
        if (world != null && world.getTileEntity(pos) instanceof SyncedBlockEntity) {
            world.removeTileEntity(pos);
        }
    }
}
