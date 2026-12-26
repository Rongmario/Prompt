/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.link.controller;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** The player let go of a controller on a lectern. */
public class LecternControllerStopPacket
    extends BlockEntityConfigurationPacket<LecternControllerBlockEntity> {

    public LecternControllerStopPacket() {
        super(LecternControllerBlockEntity.class);
    }

    public LecternControllerStopPacket(BlockPos pos) {
        super(LecternControllerBlockEntity.class, pos);
    }

    @Override
    protected void applySettings(EntityPlayer player, LecternControllerBlockEntity lectern) {
        lectern.tryStopUsing(player);
    }
}
