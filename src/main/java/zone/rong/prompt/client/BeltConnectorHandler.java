/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllDataComponents;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.backport.component.DataComponents;
import zone.rong.prompt.infrastructure.config.KineticsConfig;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.item.BeltConnectorItem;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;

/** Dots from the first shaft to the aimed one, green where a belt would fit and red where not. */
@SideOnly(Side.CLIENT)
public final class BeltConnectorHandler {

    private BeltConnectorHandler() {}

    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer player = mc.player;
        World world = mc.world;
        if (player == null || world == null || mc.currentScreen != null) {
            return;
        }

        for (EnumHand hand : EnumHand.values()) {
            ItemStack held = player.getHeldItem(hand);
            if (held.getItem() != AllItems.BELT_CONNECTOR.get()
                || !DataComponents.has(held, AllDataComponents.BELT_FIRST_SHAFT)) {
                continue;
            }
            BlockPos first = DataComponents.get(held, AllDataComponents.BELT_FIRST_SHAFT);
            if (BeltBlock.isShaft(world.getBlockState(first))) {
                preview(mc, world, first,
                    world.getBlockState(first).getValue(AbstractSimpleShaftBlock.AXIS));
            }
        }
    }

    private static void preview(Minecraft mc, World world, BlockPos first, EnumFacing.Axis axis) {
        Random random = world.rand;
        RayTraceResult target = mc.objectMouseOver;
        if (target == null || target.typeOfHit != RayTraceResult.Type.BLOCK) {
            if (random.nextInt(50) == 0) {
                dot(world, new Vec3d(first).add(spread(random), spread(random), spread(random)), true);
            }
            return;
        }

        BlockPos selected = target.getBlockPos();
        if (world.getBlockState(selected).getBlock().isReplaceable(world, selected)) {
            return;
        }
        if (!BeltBlock.isShaft(world.getBlockState(selected))) {
            selected = selected.offset(target.sideHit);
        }
        int max = KineticsConfig.MAX_BELT_LENGTH;
        if (first.distanceSq(selected) >= (double) max * max) {
            return;
        }
        boolean fits = BeltConnectorItem.validateAxis(world, selected)
            && BeltConnectorItem.canConnect(world, first, selected);

        int x = axis == EnumFacing.Axis.X ? 0 : selected.getX() - first.getX();
        int y = axis == EnumFacing.Axis.Y ? 0 : selected.getY() - first.getY();
        int z = axis == EnumFacing.Axis.Z ? 0 : selected.getZ() - first.getZ();
        int length = Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)));
        if (length == 0) {
            return;
        }
        // The nearest of the straight and diagonal directions.
        Vec3d step = new Vec3d(nearest(x, length), nearest(y, length), nearest(z, length));
        if (axis == EnumFacing.Axis.Y && step.x != 0 && step.z != 0) {
            return;
        }
        for (float along = 0; along < length; along += 0.0625F) {
            if (random.nextInt(10) == 0) {
                dot(world, new Vec3d(first).add(step.scale(along)), fits);
            }
        }
    }

    private static int nearest(int span, int length) {
        return Math.abs(span) * 2 > length ? Integer.signum(span) : 0;
    }

    private static double spread(Random random) {
        return (random.nextFloat() - 0.5F) * 0.5F;
    }

    /** Redstone dust takes its colour through the speed arguments. */
    private static void dot(World world, Vec3d at, boolean fits) {
        world.spawnParticle(EnumParticleTypes.REDSTONE, at.x + 0.5, at.y + 0.5, at.z + 0.5,
            fits ? 0.3 : 0.9, fits ? 0.9 : 0.3, 0.5);
    }
}
