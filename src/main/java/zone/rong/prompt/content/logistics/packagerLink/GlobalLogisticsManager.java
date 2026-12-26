/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.content.logistics.packagerLink;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import zone.rong.prompt.Prompt;

/** Every logistics network of the running server, saved with the overworld. */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class GlobalLogisticsManager {

    private static @Nullable LogisticsNetworkSavedData savedData;

    private static Map<UUID, LogisticsNetwork> networks = new HashMap<>();

    private GlobalLogisticsManager() {}

    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load event) {
        World world = event.getWorld();
        if (world.isRemote || world.provider.getDimension() != 0) {
            return;
        }
        reset();
        savedData = LogisticsNetworkSavedData.load(world);
        networks = savedData.networks;
    }

    @SubscribeEvent
    public static void onWorldUnload(WorldEvent.Unload event) {
        World world = event.getWorld();
        if (!world.isRemote && world.provider.getDimension() == 0) {
            reset();
        }
    }

    private static void reset() {
        savedData = null;
        networks = new HashMap<>();
        LogisticallyLinkedBehaviour.clear();
        LogisticsManager.clearCaches();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        LogisticsManager.tick();
        networks.values().forEach(network -> {
            if (!network.panelPromises.isEmpty()) {
                network.panelPromises.tick();
                markDirty();
            }
        });
    }

    public static void markDirty() {
        if (savedData != null) {
            savedData.markDirty();
        }
    }

    public static @Nullable LogisticsNetwork get(UUID id) {
        return networks.get(id);
    }

    private static LogisticsNetwork getOrCreate(UUID id) {
        return networks.computeIfAbsent(id, LogisticsNetwork::new);
    }

    public static void linkAdded(UUID id, LogisticsNetwork.LinkPos pos, @Nullable UUID placedBy) {
        LogisticsNetwork network = getOrCreate(id);
        network.totalLinks.add(pos);
        if (placedBy != null && network.owner == null) {
            network.owner = placedBy;
        }
        markDirty();
    }

    public static void linkLoaded(UUID id, LogisticsNetwork.LinkPos pos) {
        getOrCreate(id).loadedLinks.add(pos);
    }

    public static void linkRemoved(UUID id, LogisticsNetwork.LinkPos pos) {
        LogisticsNetwork network = networks.get(id);
        if (network == null) {
            return;
        }
        network.totalLinks.remove(pos);
        network.loadedLinks.remove(pos);
        if (network.totalLinks.isEmpty()) {
            networks.remove(id);
        }
        markDirty();
    }

    public static void linkUnloaded(UUID id, LogisticsNetwork.LinkPos pos) {
        LogisticsNetwork network = networks.get(id);
        if (network != null) {
            network.loadedLinks.remove(pos);
        }
    }

    public static int getUnloadedLinkCount(UUID id) {
        LogisticsNetwork network = networks.get(id);
        return network == null ? 0 : network.totalLinks.size() - network.loadedLinks.size();
    }

    public static boolean mayInteract(UUID id, EntityPlayer player) {
        LogisticsNetwork network = networks.get(id);
        return network == null || network.owner == null || !network.locked
            || network.owner.equals(player.getUniqueID());
    }

    /** Does nothing for anyone but the owner, or for a network with no owner to lock it to. */
    public static void setLocked(UUID id, EntityPlayer player, boolean locked) {
        LogisticsNetwork network = get(id);
        if (network != null && network.owner != null && mayAdministrate(id, player)) {
            network.locked = locked;
            markDirty();
        }
    }

    public static boolean mayAdministrate(UUID id, EntityPlayer player) {
        LogisticsNetwork network = networks.get(id);
        return network == null || network.owner == null
            || network.owner.equals(player.getUniqueID());
    }
}
