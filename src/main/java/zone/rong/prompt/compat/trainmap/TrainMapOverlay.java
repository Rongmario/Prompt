/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.trainmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.client.config.GuiUtils;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Mouse;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.compat.trainmap.TrainMapEntry.Wait;
import zone.rong.prompt.content.trains.RailwaySync;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.ClientConfig;
import zone.rong.prompt.infrastructure.config.ClientConfig.TrainMapTheme;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Draws the railway over the full screen map of JourneyMap or Xaero's World Map. */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
public final class TrainMapOverlay {

    private static final int TOGGLE_X = 3;
    private static final int TOGGLE_Y = 30;

    private static final TrainMapTiles TILES = new TrainMapTiles();

    // What the tiles were last painted from.
    private static int paintedVersion = -1;
    private static int paintedDimension;
    private static TrainMapTheme paintedTheme;

    private static int ticks;

    private TrainMapOverlay() {}

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || !ClientConfig.SHOW_TRAIN_MAP_OVERLAY || MapView.of(mc.currentScreen) == null) {
            if (ticks > 0) {
                ticks = 0;
                TrainMapClient.clear();
            }
            return;
        }
        if (ticks++ % TrainMapClient.INTERVAL == 0) {
            PromptNetwork.sendToServer(new TrainMapRequestPacket());
        }
    }

    @SubscribeEvent
    public static void onDraw(GuiScreenEvent.DrawScreenEvent.Post event) {
        GuiScreen screen = event.getGui();
        MapView view = MapView.of(screen);
        if (view == null || RailwaySync.clientGraphs().isEmpty()) {
            return;
        }
        int mouseX = event.getMouseX();
        int mouseY = event.getMouseY();
        List<String> tooltip = null;
        if (ClientConfig.SHOW_TRAIN_MAP_OVERLAY) {
            tooltip = drawMap(screen, view, mouseX, mouseY);
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(0, 0, 300);
        GlStateManager.disableDepth();
        GlStateManager.enableBlend();
        AllGuiTextures.TRAINMAP_TOGGLE_PANEL.render(TOGGLE_X, TOGGLE_Y);
        (ClientConfig.SHOW_TRAIN_MAP_OVERLAY ? AllGuiTextures.TRAINMAP_TOGGLE_ON
            : AllGuiTextures.TRAINMAP_TOGGLE_OFF).render(TOGGLE_X + 18, TOGGLE_Y + 3);
        GlStateManager.enableDepth();
        GlStateManager.popMatrix();

        if (overToggle(mouseX, mouseY)) {
            tooltip = List.of(PromptLang.translate("train_map.toggle").string());
        }
        if (tooltip != null) {
            GuiUtils.drawHoveringText(tooltip, mouseX, mouseY, screen.width, screen.height, 256,
                Minecraft.getMinecraft().fontRenderer);
            GlStateManager.disableLighting();
        }
    }

    @SubscribeEvent
    public static void onMouse(GuiScreenEvent.MouseInputEvent.Pre event) {
        if (Mouse.getEventButton() != 0 || !Mouse.getEventButtonState()
            || RailwaySync.clientGraphs().isEmpty() || MapView.of(event.getGui()) == null) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        GuiScreen screen = event.getGui();
        int x = Mouse.getEventX() * screen.width / mc.displayWidth;
        int y = screen.height - Mouse.getEventY() * screen.height / mc.displayHeight - 1;
        if (overToggle(x, y)) {
            ClientConfig.toggleTrainMapOverlay();
            event.setCanceled(true);
        }
    }

    private static boolean overToggle(int x, int y) {
        return x >= TOGGLE_X && x < TOGGLE_X + AllGuiTextures.TRAINMAP_TOGGLE_PANEL.getWidth()
            && y >= TOGGLE_Y && y < TOGGLE_Y + AllGuiTextures.TRAINMAP_TOGGLE_PANEL.getHeight();
    }

    /** Draws tracks, stations and trains, and answers with what to say about the one pointed at. */
    private static @Nullable List<String> drawMap(GuiScreen screen, MapView view, int mouseX, int mouseY) {
        int version = RailwaySync.clientVersion();
        if (version != paintedVersion || view.dimension() != paintedDimension
            || ClientConfig.TRAIN_MAP_THEME != paintedTheme) {
            paintedVersion = version;
            paintedDimension = view.dimension();
            paintedTheme = ClientConfig.TRAIN_MAP_THEME;
            TrainMapTracks.paint(TILES, RailwaySync.clientGraphs().values(), paintedDimension, paintedTheme);
        }

        double halfWidth = screen.width / 2.0 / view.scale() + 32;
        double halfHeight = screen.height / 2.0 / view.scale() + 32;
        Bounds bounds = new Bounds(view.x() - halfWidth, view.z() - halfHeight,
            view.x() + halfWidth, view.z() + halfHeight);
        double x = view.x() + (mouseX - screen.width / 2.0) / view.scale();
        double z = view.z() + (mouseY - screen.height / 2.0) / view.scale();

        GlStateManager.pushMatrix();
        GlStateManager.translate(screen.width / 2.0, screen.height / 2.0, 0);
        GlStateManager.scale(view.scale(), view.scale(), 1);
        GlStateManager.translate(-view.x(), -view.z(), 0);
        GlStateManager.disableDepth();
        GlStateManager.disableLighting();

        TILES.draw(bounds.left(), bounds.top(), bounds.right(), bounds.bottom());
        GlStateManager.enableBlend();
        String station = TrainMapSymbols.stations(view.dimension(), bounds, x, z);
        UUID train = TrainMapSymbols.trains(view.dimension(), bounds, x, z);

        GlStateManager.enableDepth();
        GlStateManager.popMatrix();

        if (train != null) {
            return details(TrainMapClient.trains.get(train));
        }
        return station == null ? null : List.of(station);
    }

    private static List<String> details(TrainMapEntry train) {
        List<String> lines = new ArrayList<>();
        lines.add(PromptLang.text(train.name()).string());
        if (!train.owner().isEmpty()) {
            line(lines, TextFormatting.GRAY, "train_owned_by", train.owner());
        }
        switch (train.state()) {
            case CONDUCTOR_MISSING, DERAILED, NAVIGATION_FAILED, SCHEDULE_INTERRUPTED -> {
                line(lines, TextFormatting.GOLD, train.state().name().toLowerCase(Locale.ROOT));
                return lines;
            }
            case RUNNING_MANUALLY -> line(lines, TextFormatting.GRAY, "player_controlled");
            case RUNNING -> {}
        }
        if (!train.station().isEmpty()) {
            if (train.distance() == 0) {
                line(lines, TextFormatting.AQUA, "train_at_station", train.station());
            } else {
                line(lines, TextFormatting.AQUA, "train_moving_to_station", train.station(), train.distance());
            }
        }
        if (train.held() != Wait.NOT_WAITING) {
            line(lines, TextFormatting.GOLD, "waiting_at_signal");
            TrainMapEntry other = train.waitingFor() == null ? null : TrainMapClient.trains.get(train.waitingFor());
            if (train.held() == Wait.FOR_REDSTONE) {
                line(lines, TextFormatting.GRAY, "redstone_powered");
            } else if (other != null) {
                line(lines, TextFormatting.GRAY, "for_other_train", other.name());
            } else {
                line(lines, TextFormatting.GRAY, train.held() == Wait.AT_CHAIN_SIGNAL
                    ? "cannot_traverse_section" : "section_reserved");
            }
        }
        if (train.fueled()) {
            line(lines, TextFormatting.AQUA, "fuel_boosted");
        }
        return lines;
    }

    private static void line(List<String> lines, TextFormatting colour, String key, Object... arguments) {
        lines.add(colour + PromptLang.translate("train_map." + key, arguments).string());
    }
}
