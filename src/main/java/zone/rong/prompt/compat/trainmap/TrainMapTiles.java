/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.trainmap;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/**
 * The track network as pictures of one pixel a block, cut into squares. A pixel's alpha is the
 * height of the track there rather than how solid it is.
 */
@SideOnly(Side.CLIENT)
final class TrainMapTiles {

    private static final int SIZE = 128;

    private final Map<Long, Tile> tiles = new HashMap<>();

    private record Tile(int x, int z, DynamicTexture texture) {}

    void clear() {
        this.tiles.values().forEach(tile -> tile.texture().deleteGlTexture());
        this.tiles.clear();
    }

    /** Sends what has been painted to the graphics card. */
    void upload() {
        this.tiles.values().forEach(tile -> tile.texture().updateDynamicTexture());
    }

    void set(int x, int z, int colour) {
        Tile tile = this.tiles.computeIfAbsent(key(x, z),
            key -> new Tile(Math.floorDiv(x, SIZE), Math.floorDiv(z, SIZE), new DynamicTexture(SIZE, SIZE)));
        tile.texture().getTextureData()[index(x, z)] = colour;
    }

    int get(int x, int z) {
        Tile tile = this.tiles.get(key(x, z));
        return tile == null ? 0 : tile.texture().getTextureData()[index(x, z)];
    }

    void fill(int fromX, int fromZ, int toX, int toZ, int colour) {
        for (int x = fromX; x <= toX; x++) {
            for (int z = fromZ; z <= toZ; z++) {
                this.set(x, z, colour);
            }
        }
    }

    /** Draws the squares that reach into the given blocks, with one unit to a block. */
    void draw(double left, double top, double right, double bottom) {
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0);
        GlStateManager.color(1, 1, 1, 1);
        for (Tile tile : this.tiles.values()) {
            int x = tile.x() * SIZE;
            int z = tile.z() * SIZE;
            if (x > right || z > bottom || x + SIZE < left || z + SIZE < top) {
                continue;
            }
            GlStateManager.bindTexture(tile.texture().getGlTextureId());
            Gui.drawModalRectWithCustomSizedTexture(x, z, 0, 0, SIZE, SIZE, SIZE, SIZE);
        }
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1F);
    }

    private static long key(int x, int z) {
        return (long) Math.floorDiv(x, SIZE) << 32 | Math.floorDiv(z, SIZE) & 0xFFFFFFFFL;
    }

    private static int index(int x, int z) {
        return Math.floorMod(z, SIZE) * SIZE + Math.floorMod(x, SIZE);
    }
}
