/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.content.logistics.packagerLink;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;

/** What is known about one frequency, including the links whose chunks are not loaded. */
public class LogisticsNetwork {

    public record LinkPos(int dimension, BlockPos pos) {}

    public final UUID id;

    public final RequestPromiseQueue panelPromises =
        new RequestPromiseQueue(GlobalLogisticsManager::markDirty);

    public final Set<LinkPos> totalLinks = new HashSet<>();

    public final Set<LinkPos> loadedLinks = new HashSet<>();

    public @Nullable UUID owner;

    public boolean locked;

    public LogisticsNetwork(UUID id) {
        this.id = id;
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setUniqueId("Id", this.id);
        tag.setTag("Promises", this.panelPromises.write());
        NBTTagList links = new NBTTagList();
        for (LinkPos link : this.totalLinks) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setInteger("Dimension", link.dimension());
            entry.setLong("Pos", link.pos().toLong());
            links.appendTag(entry);
        }
        tag.setTag("Links", links);
        if (this.owner != null) {
            tag.setUniqueId("Owner", this.owner);
        }
        tag.setBoolean("Locked", this.locked);
        return tag;
    }

    public static LogisticsNetwork read(NBTTagCompound tag) {
        LogisticsNetwork network = new LogisticsNetwork(tag.getUniqueId("Id"));
        network.panelPromises.read(tag.getTagList("Promises", 10));
        NBTTagList links = tag.getTagList("Links", 10);
        for (int index = 0; index < links.tagCount(); index++) {
            NBTTagCompound entry = links.getCompoundTagAt(index);
            network.totalLinks.add(new LinkPos(entry.getInteger("Dimension"),
                BlockPos.fromLong(entry.getLong("Pos"))));
        }
        network.owner = tag.hasUniqueId("Owner") ? tag.getUniqueId("Owner") : null;
        network.locked = tag.getBoolean("Locked");
        return network;
    }
}
