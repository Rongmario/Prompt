/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.gauge;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

public class GaugeObservedPacket extends BlockEntityConfigurationPacket<StressGaugeBlockEntity> {

    public GaugeObservedPacket() {
        super(StressGaugeBlockEntity.class);
    }

    public GaugeObservedPacket(BlockPos pos) {
        super(StressGaugeBlockEntity.class, pos);
    }

    @Override
    protected void applySettings(EntityPlayer player, StressGaugeBlockEntity gauge) {
        gauge.onObserved();
    }
}
