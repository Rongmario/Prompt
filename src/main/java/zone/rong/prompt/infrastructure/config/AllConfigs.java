/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.config;

import java.io.File;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.client.event.ConfigChangedEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Reads {@code config/prompt/client.cfg} and {@code config/prompt/server.cfg}.
 *
 * <p>The server file holds everything that changes how the world behaves. A client that joins a
 * server plays by that server's file until it leaves.
 */
public final class AllConfigs {

    private static Configuration client = new Configuration();
    private static Configuration server = new Configuration();

    private AllConfigs() {}

    /** Runs once the blocks are registered, and again whenever a world is about to start. */
    public static void load() {
        if (FMLCommonHandler.instance().getSide().isClient()) {
            client = open("client");
            ClientConfig.load(client);
            client.save();
        }
        server = open("server");
        applyServer(server);
        server.save();
    }

    public static Configuration client() {
        return client;
    }

    public static Configuration server() {
        return server;
    }

    /** The config screen edits the loaded files, which then have to be kept and read again. */
    @SubscribeEvent
    public static void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
        if (!Prompt.ID.equals(event.getModID())) {
            return;
        }
        ClientConfig.load(client);
        client.save();
        // A remote server's values stay in force until the player leaves it.
        if (!event.isWorldRunning() || FMLCommonHandler.instance().getMinecraftServerInstance() != null) {
            applyServer(server);
        }
        server.save();
    }

    private static Configuration open(String name) {
        return new Configuration(new File(Loader.instance().getConfigDir(), "prompt/" + name + ".cfg"));
    }

    static void applyServer(Configuration config) {
        KineticsConfig.load(config);
        StressConfig.load(config);
        FluidsConfig.load(config);
        LogisticsConfig.load(config);
        SchematicsConfig.load(config);
        EquipmentConfig.load(config);
        RecipesConfig.load(config);
        TrainsConfig.load(config);
        WorldgenConfig.load(config);
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        // The host of a single player world shares these fields with its own server.
        if (event.player instanceof EntityPlayerMP player && !player.connection.netManager.isLocalChannel()) {
            PromptNetwork.sendToClient(player, new ConfigSyncPacket(server));
        }
    }

    @SubscribeEvent
    public static void onLeaveServer(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        applyServer(server);
    }
}
