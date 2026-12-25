/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.foundation.utility.VecHelper;

/** Draws what {@code SymmetryEffectPacket} carries, so the packet never names {@link Minecraft}. */
@SideOnly(Side.CLIENT)
public final class SymmetryPacketHandlers {

    private static final double SPACING = 0.8D;

    private SymmetryPacketHandlers() {}

    public static void drawEffects(BlockPos mirror, List<BlockPos> positions) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.world == null || minecraft.player == null
            || minecraft.player.getDistanceSq(mirror) > 100 * 100) {
            return;
        }
        for (BlockPos to : positions) {
            drawEffect(minecraft.world, VecHelper.getCenterOf(mirror), VecHelper.getCenterOf(to));
        }
    }

    /** White dust along the way, and a spark at either end. */
    private static void drawEffect(World world, Vec3d start, Vec3d end) {
        Vec3d diff = end.subtract(start);
        Vec3d step = diff.normalize().scale(SPACING);
        int steps = (int) (diff.length() / SPACING);

        for (int index = 3; index < steps - 1; index++) {
            Vec3d pos = start.add(step.scale(index));
            // The speed of a dust particle is its colour.
            world.spawnParticle(EnumParticleTypes.REDSTONE, pos.x, pos.y, pos.z, 1, 1, 1);
        }
        for (int index : new int[] { 2, steps }) {
            Vec3d pos = start.add(step.scale(index));
            world.spawnParticle(EnumParticleTypes.END_ROD, pos.x, pos.y, pos.z, 0,
                world.rand.nextDouble() / 32, 0);
        }
    }
}
