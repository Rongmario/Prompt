/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumHand;
import zone.rong.prompt.infrastructure.network.PromptPacket;

/** Sent ahead of a click made with the sprint key held, which asks for the widest curve. */
public class PlaceExtendedCurvePacket extends PromptPacket {

    @Override
    public void write(PacketBuffer buffer) {}

    @Override
    public void read(PacketBuffer buffer) {}

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender != null
            && sender.getHeldItem(EnumHand.MAIN_HAND).getItem() instanceof TrackBlockItem) {
            TrackBlockItem.extendNextCurve(sender.getHeldItem(EnumHand.MAIN_HAND));
        }
    }
}
