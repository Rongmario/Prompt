/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.inventory;

import org.jspecify.annotations.Nullable;

import net.minecraftforge.items.IItemHandler;

import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/** Remembers the state of the inventory a machine last gave up on. */
public class VersionedInventoryTrackerBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<VersionedInventoryTrackerBehaviour> TYPE =
        new BehaviourType<>();

    private int ignoredId = -1;
    private int ignoredVersion = -1;

    public VersionedInventoryTrackerBehaviour(SmartBlockEntity blockEntity) {
        super(blockEntity);
    }

    /** Whether nothing has changed since {@link #awaitNewVersion}. */
    public boolean stillWaiting(@Nullable IItemHandler inventory) {
        return inventory instanceof VersionedInventoryWrapper versioned
            && versioned.getId() == this.ignoredId
            && versioned.getVersion() == this.ignoredVersion;
    }

    public void awaitNewVersion(@Nullable IItemHandler inventory) {
        if (inventory instanceof VersionedInventoryWrapper versioned) {
            this.ignoredId = versioned.getId();
            this.ignoredVersion = versioned.getVersion();
        }
    }

    public void reset() {
        this.ignoredId = -1;
        this.ignoredVersion = -1;
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }
}
