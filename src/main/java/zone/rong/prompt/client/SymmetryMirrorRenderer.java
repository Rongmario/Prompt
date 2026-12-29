/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.joml.Quaternionf;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.BlockEntityRenderers;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.equipment.symmetryWand.SymmetryWandItem;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.CrossPlaneMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.EmptyMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.PlaneMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.SymmetryMirror;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.TriplePlaneMirror;

/** The mirror of each working wand on the hotbar, bobbing where it stands and giving off sparks. */
@SideOnly(Side.CLIENT)
public final class SymmetryMirrorRenderer {

    private static int ticks;

    private SymmetryMirrorRenderer() {}

    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.isGamePaused() || ++ticks % 10 != 0) {
            return;
        }
        World world = mc.world;
        for (int slot = 0; slot < InventoryPlayer.getHotbarSize(); slot++) {
            SymmetryMirror mirror = mirrorIn(mc.player, slot);
            if (mirror == null) {
                continue;
            }
            Vec3d at = mirror.getPosition().add(
                0.5 + (world.rand.nextDouble() - 0.5) * 0.3, 0.25, 0.5 + (world.rand.nextDouble() - 0.5) * 0.3);
            world.spawnParticle(EnumParticleTypes.END_ROD, at.x, at.y, at.z, 0, world.rand.nextDouble() / 8, 0);
        }
    }

    public static void render(Vec3d camera, float partialTicks) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) {
            return;
        }
        float lift = MathHelper.sin((float) AnimationTickHolder.getRenderTime(partialTicks) / 16) / 5 + 0.2F;
        PoseStack pose = BlockEntityRenderers.pose();
        for (int slot = 0; slot < InventoryPlayer.getHotbarSize(); slot++) {
            SymmetryMirror mirror = mirrorIn(mc.player, slot);
            if (mirror == null) {
                continue;
            }
            BlockPos pos = new BlockPos(mirror.getPosition());
            pose.pushPose();
            pose.translate(pos.getX() - camera.x + 0.5, pos.getY() - camera.y + lift, pos.getZ() - camera.z + 0.5);
            pose.mulPose(new Quaternionf().rotationY((float) Math.toRadians(yaw(mirror))));
            pose.translate(-0.5, 0, -0.5);
            ModelBuffer.emit(model(mirror).get(), pose,
                BlockEntityRenderers.buffers().getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT),
                mc.world.getCombinedLight(pos, 0), 0);
            pose.popPose();
        }
    }

    /** @return the mirror of the wand in that slot, or null when none is at work there */
    private static SymmetryMirror mirrorIn(EntityPlayerSP player, int slot) {
        ItemStack wand = player.inventory.getStackInSlot(slot);
        if (!(wand.getItem() instanceof SymmetryWandItem) || !SymmetryWandItem.isEnabled(wand)) {
            return null;
        }
        SymmetryMirror mirror = SymmetryWandItem.getMirror(wand);
        return mirror instanceof EmptyMirror ? null : mirror;
    }

    private static PartialModel model(SymmetryMirror mirror) {
        if (mirror instanceof TriplePlaneMirror) {
            return AllPartialModels.SYMMETRY_TRIPLEPLANE;
        }
        return mirror instanceof CrossPlaneMirror ? AllPartialModels.SYMMETRY_CROSSPLANE
            : AllPartialModels.SYMMETRY_PLANE;
    }

    private static float yaw(SymmetryMirror mirror) {
        if (mirror instanceof PlaneMirror plane) {
            return plane.align() == PlaneMirror.Align.XY ? 0 : 90;
        }
        if (mirror instanceof CrossPlaneMirror cross) {
            return cross.align() == CrossPlaneMirror.Align.Y ? 0 : 45;
        }
        return 0;
    }
}
