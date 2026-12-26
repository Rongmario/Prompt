/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.AxisAlignedBB;
import zone.rong.prompt.content.contraptions.actors.seat.SeatBlock;
import zone.rong.prompt.content.contraptions.actors.seat.SeatEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.SingleLineDisplaySource;

public class EntityNameDisplaySource extends SingleLineDisplaySource {

    public EntityNameDisplaySource() {
        super("entity_name");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.world().getBlockState(context.sourcePos()).getBlock() instanceof SeatBlock;
    }

    @Override
    protected String provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        List<SeatEntity> seats = context.world()
            .getEntitiesWithinAABB(SeatEntity.class, new AxisAlignedBB(context.sourcePos()));
        List<Entity> riders = seats.isEmpty() ? List.of() : seats.get(0).getPassengers();
        return riders.isEmpty() ? "" : riders.get(0).getDisplayName().getUnformattedText();
    }
}
