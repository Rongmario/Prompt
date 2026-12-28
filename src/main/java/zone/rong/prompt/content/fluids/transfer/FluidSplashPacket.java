/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.transfer;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.client.FluidParticle;
import zone.rong.prompt.infrastructure.network.PromptPacket;

public class FluidSplashPacket extends PromptPacket {

    private BlockPos pos;

    private String fluid;

    public FluidSplashPacket() {}

    public FluidSplashPacket(BlockPos pos, String fluid) {
        this.pos = pos;
        this.fluid = fluid;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeString(this.fluid);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.fluid = buffer.readString(256);
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        FluidParticle.splash(this.pos, this.fluid);
    }
}
