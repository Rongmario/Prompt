/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.depot;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

public class EjectorAwardPacket extends BlockEntityConfigurationPacket<EjectorBlockEntity> {

    public EjectorAwardPacket() {
        super(EjectorBlockEntity.class);
    }

    public EjectorAwardPacket(BlockPos pos) {
        super(EjectorBlockEntity.class, pos);
    }

    @Override
    protected void applySettings(EntityPlayer player, EjectorBlockEntity ejector) {
        AllAdvancements.EJECTOR_MAXED.awardTo(player);
    }
}
