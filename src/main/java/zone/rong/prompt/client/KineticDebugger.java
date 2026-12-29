/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.config.ClientConfig;

/** Colours kinetic networks apart and shows where the one looked at is driven from. */
@SideOnly(Side.CLIENT)
public final class KineticDebugger {

    private KineticDebugger() {}

    public static boolean isActive() {
        return ClientConfig.RAINBOW_DEBUG && Minecraft.getMinecraft().gameSettings.showDebugInfo;
    }

    /** A colour that stays with a network. */
    public static int colorOf(long network) {
        return java.awt.Color.HSBtoRGB((Long.hashCode(network) * 0x9E3779B9 >>> 16) / 65536.0F, 0.8F, 1) & 0xFFFFFF;
    }

    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        RayTraceResult hit = mc.objectMouseOver;
        if (!isActive() || mc.world == null || hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK
            || !(mc.world.getTileEntity(hit.getBlockPos()) instanceof KineticBlockEntity kinetic)) {
            return;
        }
        BlockPos from = kinetic.source == null ? kinetic.getPos() : kinetic.source;
        if (kinetic.getTheoreticalSpeed() != 0) {
            Outliner.getInstance()
                .chaseAABB("kineticSource", mc.world.getBlockState(from).getBoundingBox(mc.world, from).offset(from))
                .lineWidth(1 / 16.0F)
                .colored(kinetic.source == null || kinetic.network == null ? 0xFFCC00 : colorOf(kinetic.network));
        }
        if (kinetic.getBlockState().getBlock() instanceof IRotate rotate) {
            EnumFacing positive = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE,
                rotate.getRotationAxis(kinetic.getBlockState()));
            Vec3d along = new Vec3d(positive.getDirectionVec());
            Vec3d center = VecHelper.getCenterOf(kinetic.getPos());
            Outliner.getInstance()
                .showLine("rotationAxis", center.add(along), center.subtract(along))
                .lineWidth(1 / 16.0F);
        }
    }
}
