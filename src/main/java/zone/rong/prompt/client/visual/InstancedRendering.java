/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.visual;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.Minecraft;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.BlockEntityRenderers;

/** Hands Prompt's block entity models to CrankShaft. */
@SideOnly(Side.CLIENT)
public final class InstancedRendering {

    static final Set<RecordedModelsVisual> VISUALS = ConcurrentHashMap.newKeySet();

    private InstancedRendering() {}

    /** Call once every block entity renderer is bound. */
    public static void register() {
        BlockEntityRenderers.types().forEach(InstancedRendering::visualize);
        MinecraftForge.EVENT_BUS.register(InstancedRendering.class);
    }

    private static <T extends TileEntity> void visualize(Class<T> type) {
        // The renderer keeps running, since it records the models and still draws items and fluids.
        SimpleBlockEntityVisualizer.builder(type)
            .factory(RecordedModelsVisual<T>::new)
            .neverSkipVanillaRender()
            .apply();
    }

    /**
     * Runs before CrankShaft starts the frame's worker tasks, so nothing else is touching the
     * instances.
     */
    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            // Alfheim runs pending light updates on the next light read. CrankShaft collects the
            // changed sections in plain sets that its workers iterate, so a read during the frame
            // can crash a worker. Reading here runs the updates while the workers are idle.
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.world != null && mc.player != null) {
                BlockPos pos = new BlockPos(mc.player.posX, 0, mc.player.posZ);
                mc.world.getLightFor(EnumSkyBlock.SKY, pos);
                mc.world.getLightFor(EnumSkyBlock.BLOCK, pos);
            }
            VISUALS.forEach(RecordedModelsVisual::apply);
        }
    }
}
