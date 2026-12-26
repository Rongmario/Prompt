/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink.source;

import java.util.UUID;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.observer.TrackObserver;
import zone.rong.prompt.content.trains.observer.TrackObserverBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.SingleLineDisplaySource;

public class ObservedTrainNameDisplaySource extends SingleLineDisplaySource {

    public ObservedTrainNameDisplaySource() {
        super("observed_train_name");
    }

    @Override
    public boolean isValidFor(DisplayLinkContext context) {
        return context.getSourceBlockEntity() instanceof TrackObserverBlockEntity;
    }

    @Override
    public int getPassiveRefreshTicks() {
        return 400;
    }

    @Override
    protected String provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
        if (!(context.getSourceBlockEntity() instanceof TrackObserverBlockEntity block)) {
            return "";
        }
        TrackObserver observer = block.getObserver();
        UUID id = observer == null ? null : observer.getCurrentTrain();
        Train train = id == null ? null : GlobalRailwayManager.get().trains().get(id);
        return train == null ? "" : train.name;
    }
}
