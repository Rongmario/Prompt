/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.inventory;

import java.util.concurrent.atomic.AtomicInteger;

import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;

/**
 * An inventory that counts its changes, so a machine that found nothing to do can wait for the next
 * one instead of searching again. Whoever owns the slots calls {@link #incrementVersion()}.
 */
public class VersionedInventoryWrapper extends CombinedInvWrapper {

    private static final AtomicInteger IDS = new AtomicInteger();

    private final int id = IDS.getAndIncrement();
    private int version;

    public VersionedInventoryWrapper(IItemHandlerModifiable... parts) {
        super(parts);
    }

    public void incrementVersion() {
        this.version++;
    }

    public int getId() {
        return this.id;
    }

    public int getVersion() {
        return this.version;
    }
}
