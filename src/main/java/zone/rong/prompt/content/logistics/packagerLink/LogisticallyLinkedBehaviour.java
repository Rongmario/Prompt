/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.content.logistics.packagerLink;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * A block's membership of a logistics network, keyed by the frequency it was given. Global links are
 * also recorded by the {@link GlobalLogisticsManager}, which remembers them while unloaded.
 */
public class LogisticallyLinkedBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<LogisticallyLinkedBehaviour> TYPE = new BehaviourType<>();

    /** A link is ignored while fully powered, which is how a network is split by redstone. */
    private static final int DISABLING_POWER = 15;

    private static final Map<UUID, Set<LogisticallyLinkedBehaviour>> LINKS = new HashMap<>();

    public UUID freqId = UUID.randomUUID();

    public int redstonePower;

    /** Who placed the link, which makes that player the owner of a new network. */
    public @Nullable UUID placedBy;

    private final boolean global;

    private boolean added;

    public LogisticallyLinkedBehaviour(SmartBlockEntity blockEntity, boolean global) {
        super(blockEntity);
        this.global = global;
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    static void clear() {
        LINKS.clear();
    }

    public static Collection<LogisticallyLinkedBehaviour> getAllPresent(UUID freq,
                                                                       boolean sortByPriority) {
        Set<LogisticallyLinkedBehaviour> links = LINKS.get(freq);
        if (links == null) {
            return Collections.emptyList();
        }
        List<LogisticallyLinkedBehaviour> valid = new ArrayList<>();
        for (Iterator<LogisticallyLinkedBehaviour> iterator = links.iterator();
             iterator.hasNext();) {
            LogisticallyLinkedBehaviour link = iterator.next();
            if (link.blockEntity.isInvalid()) {
                iterator.remove();
                continue;
            }
            if (link.redstonePower < DISABLING_POWER) {
                valid.add(link);
            }
        }
        if (sortByPriority) {
            valid.sort((first, second) ->
                Integer.compare(first.redstonePower, second.redstonePower));
        }
        return valid;
    }

    @Override
    public void initialize() {
        if (this.getWorld().isRemote) {
            return;
        }
        LINKS.computeIfAbsent(this.freqId, $ -> new LinkedHashSet<>()).add(this);
        if (!this.global) {
            return;
        }
        GlobalLogisticsManager.linkLoaded(this.freqId, this.linkPos());
        if (!this.added) {
            this.added = true;
            GlobalLogisticsManager.linkAdded(this.freqId, this.linkPos(), this.placedBy);
            this.blockEntity.markDirty();
        }
    }

    private LogisticsNetwork.LinkPos linkPos() {
        return new LogisticsNetwork.LinkPos(this.getWorld().provider.getDimension(), this.getPos());
    }

    @Override
    public void unload() {
        this.forget();
        if (this.global && this.added && !this.getWorld().isRemote) {
            GlobalLogisticsManager.linkUnloaded(this.freqId, this.linkPos());
        }
    }

    @Override
    public void destroy() {
        this.forget();
        if (this.global && this.added && !this.getWorld().isRemote) {
            GlobalLogisticsManager.linkRemoved(this.freqId, this.linkPos());
            this.added = false;
        }
    }

    private void forget() {
        Set<LogisticallyLinkedBehaviour> links = LINKS.get(this.freqId);
        if (links != null) {
            links.remove(this);
            if (links.isEmpty()) {
                LINKS.remove(this.freqId);
            }
        }
    }

    public void setFrequency(UUID freqId) {
        if (this.freqId.equals(freqId)) {
            return;
        }
        if (this.getWorld().isRemote) {
            this.freqId = freqId;
            return;
        }
        this.destroy();
        this.freqId = freqId;
        this.initialize();
        this.blockEntity.markDirty();
        // Clients outline the members of the network a held item is tuned to.
        this.blockEntity.sendData();
    }

    public void redstonePowerChanged(int power) {
        if (power == this.redstonePower) {
            return;
        }
        this.redstonePower = power;
        this.blockEntity.markDirty();
    }

    /** What the packager this link sits on can see. */
    public InventorySummary getSummary() {
        return this.blockEntity instanceof PackagerLinkBlockEntity link
            ? link.fetchSummaryFromPackager() : InventorySummary.EMPTY;
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        tag.setUniqueId("Freq", this.freqId);
        tag.setInteger("RedstonePower", this.redstonePower);
        tag.setBoolean("Added", this.added);
        if (this.placedBy != null) {
            tag.setUniqueId("PlacedBy", this.placedBy);
        }
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        if (tag.hasUniqueId("Freq")) {
            this.freqId = tag.getUniqueId("Freq");
        }
        this.redstonePower = tag.getInteger("RedstonePower");
        this.added = tag.getBoolean("Added");
        this.placedBy = tag.hasUniqueId("PlacedBy") ? tag.getUniqueId("PlacedBy") : null;
    }
}
