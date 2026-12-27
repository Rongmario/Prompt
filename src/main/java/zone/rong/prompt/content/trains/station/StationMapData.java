/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.station;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapData;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * The stations marked on maps. 1.12.2 map decorations have a fixed set of types and no names, so the
 * markers are kept beside the maps and drawn by each client.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public class StationMapData extends WorldSavedData {

    private static final String NAME = "prompt_station_maps";

    private record Marker(int dimension, BlockPos source, BlockPos target, String name) {

        static Marker of(World world, StationBlockEntity station, GlobalStation global) {
            return new Marker(world.provider.getDimension(), station.getPos(),
                station.edgePoint.getPositionForMapMarker(), global.name);
        }
    }

    /** By map name, such as {@code map_3}. */
    private final Map<String, List<Marker>> maps = new HashMap<>();

    public StationMapData() {
        super(NAME);
    }

    /** Called by the map storage, which builds the data by reflection. */
    public StationMapData(String name) {
        super(name);
    }

    public static StationMapData get(MinecraftServer server) {
        MapStorage storage = server.getWorld(0).getMapStorage();
        StationMapData data = (StationMapData) storage.getOrLoadData(StationMapData.class, NAME);
        if (data == null) {
            data = new StationMapData();
            storage.setData(NAME, data);
        }
        return data;
    }

    /** Marks the station on the map, or takes its mark off. False if the map does not show it. */
    public boolean toggle(World world, ItemStack stack, StationBlockEntity station) {
        GlobalStation global = station.getStation();
        MapData map = Items.FILLED_MAP.getMapData(stack, world);
        if (global == null || map == null || map.dimension != world.provider.getDimension()) {
            return false;
        }
        Marker marker = Marker.of(world, station, global);
        if (position(map, marker.target) == null) {
            return false;
        }
        List<Marker> markers = this.maps.computeIfAbsent(map.mapName, name -> new ArrayList<>());
        if (!markers.removeIf(other -> other.target.equals(marker.target))) {
            markers.add(marker);
        }
        this.changed(world.getMinecraftServer());
        return true;
    }

    private void changed(MinecraftServer server) {
        this.markDirty();
        PromptNetwork.sendToAll(this.packet(server));
    }

    /** Where a block shows on a map in the units a decoration uses, or null if it is off the map. */
    private static @Nullable byte[] position(MapData map, BlockPos pos) {
        float x = (pos.getX() + 0.5F - map.xCenter) / (1 << map.scale);
        float z = (pos.getZ() + 0.5F - map.zCenter) / (1 << map.scale);
        return Math.abs(x) > 63 || Math.abs(z) > 63 ? null
            : new byte[] { (byte) (int) (x * 2 + 0.5F), (byte) (int) (z * 2 + 0.5F) };
    }

    public StationMapPacket packet(MinecraftServer server) {
        StationMapPacket packet = new StationMapPacket();
        this.maps.forEach((name, markers) -> {
            MapData map = (MapData) server.getWorld(0).loadData(MapData.class, name);
            if (map == null) {
                return;
            }
            for (Marker marker : markers) {
                byte[] at = position(map, marker.target);
                if (at != null) {
                    packet.entries.add(new StationMapPacket.Entry(name, at[0], at[1], marker.name));
                }
            }
        });
        return packet;
    }

    /** Drops the marks of stations that are gone and follows those that were renamed or moved. */
    public void verify(MinecraftServer server) {
        boolean changed = false;
        for (List<Marker> markers : this.maps.values()) {
            for (ListIterator<Marker> iterator = markers.listIterator(); iterator.hasNext(); ) {
                Marker marker = iterator.next();
                World world = DimensionManager.getWorld(marker.dimension);
                if (world == null || !world.isBlockLoaded(marker.source)) {
                    continue;
                }
                if (!(world.getTileEntity(marker.source) instanceof StationBlockEntity station)) {
                    iterator.remove();
                    changed = true;
                    continue;
                }
                GlobalStation global = station.getStation();
                if (global != null && !marker.equals(Marker.of(world, station, global))) {
                    iterator.set(Marker.of(world, station, global));
                    changed = true;
                }
            }
        }
        if (changed) {
            this.changed(server);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        this.maps.clear();
        for (String name : tag.getKeySet()) {
            List<Marker> markers = new ArrayList<>();
            for (NBTBase entry : tag.getTagList(name, Constants.NBT.TAG_COMPOUND)) {
                NBTTagCompound marker = (NBTTagCompound) entry;
                markers.add(new Marker(marker.getInteger("Dimension"), BlockPos.fromLong(marker.getLong("Source")),
                    BlockPos.fromLong(marker.getLong("Target")), marker.getString("Name")));
            }
            this.maps.put(name, markers);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        this.maps.forEach((name, markers) -> {
            NBTTagList list = new NBTTagList();
            for (Marker marker : markers) {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setInteger("Dimension", marker.dimension);
                entry.setLong("Source", marker.source.toLong());
                entry.setLong("Target", marker.target.toLong());
                entry.setString("Name", marker.name);
                list.appendTag(entry);
            }
            tag.setTag(name, list);
        });
        return tag;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (event.phase == TickEvent.Phase.END && server.getTickCounter() % 100 == 0) {
            get(server).verify(server);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP player) {
            PromptNetwork.sendToClient(player, get(player.server).packet(player.server));
        }
    }
}
