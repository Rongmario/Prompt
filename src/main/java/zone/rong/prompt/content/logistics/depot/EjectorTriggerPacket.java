/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.logistics.depot;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/**
 * A player stepped on an ejector. Their own client throws them, so the server only has to fire the
 * ejector under them.
 */
public class EjectorTriggerPacket extends BlockEntityConfigurationPacket<EjectorBlockEntity> {

    public EjectorTriggerPacket() {
        super(EjectorBlockEntity.class);
    }

    public EjectorTriggerPacket(BlockPos pos) {
        super(EjectorBlockEntity.class, pos);
    }

    @Override
    protected void applySettings(EntityPlayer player, EjectorBlockEntity ejector) {
        ejector.activate();
    }
}
