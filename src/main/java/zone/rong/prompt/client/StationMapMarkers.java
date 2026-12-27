/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapData;
import net.minecraft.world.storage.MapDecoration;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.station.StationMapPacket;

/** Puts the station marks into the client's copy of each map. */
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class StationMapMarkers {

    private record Mark(String map, String key, Decoration decoration) {}

    private static final List<Mark> MARKS = new ArrayList<>();

    private StationMapMarkers() {}

    public static void set(List<StationMapPacket.Entry> entries) {
        for (Mark mark : MARKS) {
            MapData map = map(mark.map);
            if (map != null) {
                map.mapDecorations.remove(mark.key);
            }
        }
        MARKS.clear();
        for (StationMapPacket.Entry entry : entries) {
            MARKS.add(new Mark(entry.map(), Prompt.ID + ":station-" + entry.x() + "," + entry.y(),
                new Decoration(entry.x(), entry.y(), entry.name())));
        }
    }

    private static @Nullable MapData map(String name) {
        World world = Minecraft.getMinecraft().world;
        return world == null ? null : (MapData) world.loadData(MapData.class, name);
    }

    /** A map update from the server clears the decorations, so they go back in every tick. */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        for (Mark mark : MARKS) {
            MapData map = map(mark.map);
            if (map != null) {
                map.mapDecorations.put(mark.key, mark.decoration);
            }
        }
    }

    @SubscribeEvent
    public static void onLeaveServer(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        MARKS.clear();
    }

    private static final class Decoration extends MapDecoration {

        private static final ResourceLocation ICON =
            new ResourceLocation(Prompt.ID, "textures/map/decorations/station.png");
        private static final ResourceLocation VANILLA_ICONS = new ResourceLocation("textures/map/map_icons.png");

        private final String name;

        Decoration(byte x, byte y, String name) {
            super(Type.TARGET_POINT, x, y, (byte) 0);
            this.name = name;
        }

        @Override
        public boolean renderOnFrame() {
            return true;
        }

        @Override
        public boolean render(int index) {
            Minecraft mc = Minecraft.getMinecraft();
            GlStateManager.pushMatrix();
            GlStateManager.translate(this.getX() / 2.0F + 64, this.getY() / 2.0F + 64, -0.02F - index * 0.001F);
            GlStateManager.color(1, 1, 1, 1);
            mc.getTextureManager().bindTexture(ICON);
            Gui.drawModalRectWithCustomSizedTexture(-4, -4, 0, 0, 8, 8, 8, 8);
            int half = mc.fontRenderer.getStringWidth(this.name) / 2;
            GlStateManager.translate(0, 4, -0.01F);
            GlStateManager.scale(0.67F, 0.67F, 1);
            Gui.drawRect(-half - 1, 0, half + 1, 9, 0x80000000);
            GlStateManager.translate(0, 0, -0.01F);
            mc.fontRenderer.drawString(this.name, -half, 1, -1);
            GlStateManager.popMatrix();
            mc.getTextureManager().bindTexture(VANILLA_ICONS);
            return true;
        }
    }
}
