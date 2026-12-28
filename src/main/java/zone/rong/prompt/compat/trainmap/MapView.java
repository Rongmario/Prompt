/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.trainmap;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.imaginebreaker.Index;
import zone.rong.prompt.Prompt;

/**
 * What a map mod's full screen map is showing. Both mods keep this to themselves, so it is read by
 * name, and nothing here needs either of them to build.
 *
 * @param x     the block in the middle of the screen
 * @param scale how many units of the screen one block covers
 */
@SideOnly(Side.CLIENT)
record MapView(double x, double z, double scale, int dimension) {

    private static boolean failed;

    static @Nullable MapView of(@Nullable GuiScreen screen) {
        if (screen == null || failed) {
            return null;
        }
        try {
            return switch (screen.getClass().getName()) {
                case "journeymap.client.ui.fullscreen.Fullscreen" -> journeyMap(screen.getClass());
                case "xaero.map.gui.GuiMap" -> worldMap(screen);
                default -> null;
            };
        } catch (RuntimeException changed) {
            failed = true;
            Prompt.LOGGER.error("This version of the map mod cannot show the train network", changed);
            return null;
        }
    }

    private static @Nullable MapView journeyMap(Class<?> fullscreen) {
        Object grid = read(null, fullscreen, "gridRenderer");
        Object state = call(null, fullscreen, "uiState");
        if (state == null || !(boolean) read(state, "active")) {
            return null;
        }
        return new MapView((double) call(grid, grid.getClass(), "getCenterBlockX"),
            (double) call(grid, grid.getClass(), "getCenterBlockZ"),
            (double) read(state, "blockSize") / guiScale(), (int) read(state, "dimension"));
    }

    private static MapView worldMap(GuiScreen screen) {
        Object processor = read(screen, "mapProcessor");
        Object world = call(processor, processor.getClass(), "getMapWorld");
        Object dimension = call(world, world.getClass(), "getCurrentDimension");
        return new MapView((double) read(screen, "cameraX"), (double) read(screen, "cameraZ"),
            (double) read(screen, "scale") / guiScale(),
            (int) call(dimension, dimension.getClass(), "getDimId"));
    }

    private static int guiScale() {
        return new ScaledResolution(Minecraft.getMinecraft()).getScaleFactor();
    }

    private static Object read(Object instance, String name) {
        return read(instance, instance.getClass(), name);
    }

    private static Object read(@Nullable Object instance, Class<?> owner, String name) {
        return Index.get().get(instance, Index.get().declaredField(owner, name));
    }

    private static Object call(@Nullable Object instance, Class<?> owner, String name) {
        return Index.get().invoke(instance, Index.get().declaredMethod(owner, name));
    }
}
