/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.station.GlobalStation;
import zone.rong.prompt.content.trains.station.StationBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.SingleLineDisplaySource;

public class TrainStatusDisplaySource extends SingleLineDisplaySource {

    public TrainStatusDisplaySource() {
        super("train_status");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof StationBlockEntity;
    }

    @Override
    protected boolean allowsLabeling(DisplayLinkContext context) {
        return false;
    }

    @Override
    protected String provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        if (!(context.getSourceBlockEntity() instanceof StationBlockEntity block)) {
            return "";
        }
        GlobalStation station = block.getStation();
        Train train = station == null ? null : station.getPresentTrain();
        return train == null ? "" : train.runtime.waitingStatus(context.world());
    }
}
