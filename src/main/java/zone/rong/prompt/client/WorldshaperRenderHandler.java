/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.WorldshaperItem;
import zone.rong.prompt.foundation.outliner.AllSpecialTextures;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.foundation.utility.RaycastHelper;

/** Outlines the blocks the held worldshaper would change, and draws the beams of those fired. */
@SideOnly(Side.CLIENT)
public final class WorldshaperRenderHandler {

    private static final List<Beam> BEAMS = new ArrayList<>();

    private WorldshaperRenderHandler() {}

    public static void tick() {
        BEAMS.removeIf(beam -> beam.strength < 0.1F);
        for (Beam beam : BEAMS) {
            // The tail chases the head as the beam dies.
            Vec3d tail = beam.start.add(beam.end.subtract(beam.start).scale(1 - beam.strength));
            Outliner.getInstance().showLine(beam, tail, beam.end)
                .colored(0xFFFFFF)
                .lineWidth(beam.strength / 8);
            beam.strength *= 0.6F;
        }
        outline();
    }

    public static void fire(int shooter, Vec3d start, Vec3d end) {
        Minecraft mc = Minecraft.getMinecraft();
        World world = mc.world;
        if (world == null || mc.player == null) {
            return;
        }
        if (mc.player.getEntityId() == shooter) {
            WorldshaperItemRenderer.fire();
        }
        for (int i = 0; i < 10; i++) {
            world.spawnParticle(EnumParticleTypes.END_ROD, end.x, end.y, end.z, spread(world), spread(world),
                spread(world));
            world.spawnParticle(EnumParticleTypes.FIREWORKS_SPARK, end.x + spread(world), end.y + spread(world),
                end.z + spread(world), 0, 0, 0);
        }
        BEAMS.add(new Beam(start, end));
    }

    private static double spread(World world) {
        return (world.rand.nextDouble() - 0.5) * 0.2;
    }

    private static void outline() {
        EntityPlayerSP player = Minecraft.getMinecraft().player;
        if (player == null) {
            return;
        }
        ItemStack shaper = player.getHeldItem(EnumHand.MAIN_HAND);
        if (!(shaper.getItem() instanceof WorldshaperItem)) {
            shaper = player.getHeldItem(EnumHand.OFF_HAND);
            if (!(shaper.getItem() instanceof WorldshaperItem)) {
                return;
            }
        }
        Vec3d origin = player.getPositionEyes(1.0F);
        RayTraceResult hit = player.world.rayTraceBlocks(origin,
            RaycastHelper.getTraceTarget(player, WorldshaperItem.RANGE, origin), false, false, false);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        int[] params = WorldshaperItem.getParams(shaper);
        BlockPos target = hit.getBlockPos().add(WorldshaperItem.getBrush(shaper)
            .offset(hit.sideHit, params, WorldshaperItem.getPlacement(shaper)));
        Outliner.getInstance()
            .showCluster("worldshaper", WorldshaperItem.getBrush(shaper)
                .gather(player.world, target, hit.sideHit, params, WorldshaperItem.getTool(shaper)))
            .colored(0xBFBFBF)
            .lineWidth(1 / 32.0F)
            .withFaceTexture(AllSpecialTextures.CHECKERED);
    }

    private static final class Beam {

        private final Vec3d start;
        private final Vec3d end;
        private float strength = 1;

        private Beam(Vec3d start, Vec3d end) {
            this.start = start;
            this.end = end;
        }
    }
}
