/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.BlockEntityRenderers;
import zone.rong.prompt.backport.render.SuperByteBufferCache;

import java.util.HashMap;
import java.util.Map;

/** Translucent previews of blocks that are not there yet. */
@SideOnly(Side.CLIENT)
public final class GhostBlocks {

    private static final float SCALE = 0.85F;
    private static final long BREATH_MILLIS = 2500;

    private static final Map<Object, Ghost> GHOSTS = new HashMap<>();

    private GhostBlocks() {}

    /** Draws the block at a position until the slot goes a tick without being shown again. */
    public static void show(Object slot, IBlockState state, BlockPos pos, float alpha) {
        GHOSTS.put(slot, new Ghost(state, pos, alpha, 1));
    }

    public static void tick() {
        GHOSTS.values().removeIf(ghost -> ghost.ticks() < 0);
        GHOSTS.replaceAll((slot, ghost) -> new Ghost(ghost.state(), ghost.pos(), ghost.alpha(), ghost.ticks() - 1));
    }

    public static void clear() {
        GHOSTS.clear();
    }

    public static void render(Vec3d camera) {
        if (GHOSTS.isEmpty()) {
            return;
        }
        float phase = Minecraft.getSystemTime() % BREATH_MILLIS / (float) BREATH_MILLIS;
        float breath = 0.55F - 0.2F * MathHelper.cos(phase * 2 * (float) Math.PI);
        for (Ghost ghost : GHOSTS.values()) {
            SuperByteBufferCache.block(ghost.state())
                .translate((float) (ghost.pos().getX() - camera.x + 0.5),
                    (float) (ghost.pos().getY() - camera.y + 0.5), (float) (ghost.pos().getZ() - camera.z + 0.5))
                .scale(SCALE, SCALE, SCALE)
                .translate(-0.5F, -0.5F, -0.5F)
                .color(255, 255, 255, (int) (255 * 0.75F * breath * ghost.alpha()))
                .light(0xF000F0)
                .renderInto(BlockEntityRenderers.pose(),
                    BlockEntityRenderers.buffers().getBuffer(PromptRenderTypes.BLOCK_TRANSLUCENT_LIT));
        }
    }

    private record Ghost(IBlockState state, BlockPos pos, float alpha, int ticks) {}
}
