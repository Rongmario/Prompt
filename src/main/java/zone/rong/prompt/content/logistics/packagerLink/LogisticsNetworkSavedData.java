/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.content.logistics.packagerLink;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;

/** Where the logistics networks live between sessions. */
public class LogisticsNetworkSavedData extends WorldSavedData {

    private static final String NAME = "prompt_logistics";

    public final Map<UUID, LogisticsNetwork> networks = new HashMap<>();

    public LogisticsNetworkSavedData() {
        super(NAME);
    }

    public LogisticsNetworkSavedData(String name) {
        super(name);
    }

    public static LogisticsNetworkSavedData load(World world) {
        MapStorage storage = world.getMapStorage();
        if (storage == null) {
            return new LogisticsNetworkSavedData();
        }
        LogisticsNetworkSavedData data = (LogisticsNetworkSavedData) storage
            .getOrLoadData(LogisticsNetworkSavedData.class, NAME);
        if (data == null) {
            data = new LogisticsNetworkSavedData();
            storage.setData(NAME, data);
        }
        return data;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        this.networks.clear();
        NBTTagList list = tag.getTagList("Networks", 10);
        for (int index = 0; index < list.tagCount(); index++) {
            LogisticsNetwork network = LogisticsNetwork.read(list.getCompoundTagAt(index));
            this.networks.put(network.id, network);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        this.networks.values().forEach(network -> list.appendTag(network.write()));
        tag.setTag("Networks", list);
        return tag;
    }
}
