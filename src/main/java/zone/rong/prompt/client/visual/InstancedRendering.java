/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.visual;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import dev.engine_room.flywheel.backend.engine.uniform.FrameUniforms;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import dev.engine_room.flywheel.lib.visualization.SimpleEntityVisualizer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.StructureBuffer;
import zone.rong.prompt.client.KineticBlockEntityRenderer;
import zone.rong.prompt.client.KineticParts;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.trains.track.TrackBlockEntity;
import zone.rong.prompt.client.ContraptionEntityRenderer;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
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
    static final Set<ContraptionVisual<?>> CONTRAPTIONS = ConcurrentHashMap.newKeySet();
    static final Map<TileEntity, RotatingVisual<?>> ROTATING = new ConcurrentHashMap<>();
    static final Set<TrackVisual> TRACKS = ConcurrentHashMap.newKeySet();
    /** The animation clock wrapped, so the shader's float keeps its precision. */
    private static final int SHADER_WRAP = 19200;
    /** The structures a visual is drawing, which their renderer leaves out. */
    static final Set<StructureBuffer> DRAWN = ConcurrentHashMap.newKeySet();

    private InstancedRendering() {}

    /** Call once every block entity renderer is bound. */
    public static void register() {
        BlockEntityRenderers.types().forEach(InstancedRendering::visualize);
        MinecraftForge.EVENT_BUS.register(InstancedRendering.class);
        SimpleBlockEntityVisualizer.builder(TrackBlockEntity.class).factory(TrackVisual::new).apply();
        // Nothing else sets it on 1.12.2, and the shader has to turn parts on the clock the
        // renderers use.
        FrameUniforms.setTickProvider(() -> AnimationTickHolder.getTicks() % SHADER_WRAP);
    }

    public static <T extends AbstractContraptionEntity> void visualize(Class<T> type,
                                                                      ContraptionEntityRenderer<? super T> renderer) {
        // The renderer keeps running for block entities, actors and translucent blocks.
        SimpleEntityVisualizer.builder(type)
            .factory((context, entity, partialTick) ->
                new ContraptionVisual<>(context, entity, partialTick, renderer))
            .neverSkipVanillaRender()
            .apply();
    }

    /** Draws a kinetic block entity that has nothing but turning and still models. */
    public static <T extends KineticBlockEntity> void visualize(Class<T> type,
                                                                KineticBlockEntityRenderer<? super T> renderer) {
        visualize(type, renderer::parts, true);
    }

    /** As above, for a renderer that lists its parts without being a kinetic renderer. */
    public static <T extends KineticBlockEntity> void visualize(Class<T> type, KineticParts.Source<? super T> source,
                                                                boolean tinted) {
        SimpleBlockEntityVisualizer.builder(type)
            .factory((context, blockEntity, partialTick) ->
                new RotatingVisual<>(context, blockEntity, partialTick, source, tinted))
            .apply();
    }

    /** Whether a visual draws all of this block entity, so its renderer must not. */
    public static boolean draws(TileEntity blockEntity) {
        return ROTATING.containsKey(blockEntity);
    }

    /** Whether vanilla would still run this block entity's renderer at this distance. */
    static boolean inRange(TileEntity blockEntity) {
        TileEntityRendererDispatcher view = TileEntityRendererDispatcher.instance;
        return blockEntity.getDistanceSq(view.entityX, view.entityY, view.entityZ)
            < blockEntity.getMaxRenderDistanceSquared();
    }

    public static boolean draws(StructureBuffer structure) {
        return DRAWN.contains(structure);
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
            ROTATING.values().forEach(RotatingVisual::refresh);
            TRACKS.forEach(TrackVisual::refresh);
            for (ContraptionVisual<?> contraption : CONTRAPTIONS) {
                contraption.frame(event.renderTickTime);
            }
        }
    }
}
