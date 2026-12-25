/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.itemHatch;

import zone.rong.prompt.content.logistics.filter.FilterSlots;
import java.util.List;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

public class ItemHatchBlockEntity extends SmartBlockEntity {

    private FilteringBehaviour filtering;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.filtering = new FilteringBehaviour(this, FilterSlots.hatch()));
    }

    public FilteringBehaviour getFiltering() {
        return this.filtering;
    }
}
