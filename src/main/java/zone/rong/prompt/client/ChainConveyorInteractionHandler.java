/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorConnectionPacket;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorPackage;
import zone.rong.prompt.content.logistics.chainConveyor.ChainPackageInteractionPacket;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Finds the spot on a wheel or chain the player is looking at, and hands the use key to whatever
 * the held item does there. Chains have no blocks, so the clicks are taken from the mouse.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class ChainConveyorInteractionHandler {

    /** Half the width of the box around a chain that counts as looking at it. */
    private static final double RADIUS = 0.175D;

    private static @Nullable Selection selection;

    private ChainConveyorInteractionHandler() {}

    @SubscribeEvent
    public static void onClick(MouseEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.player;
        if (player == null || player.isSpectator() || !event.isButtonstate()
            || event.getButton() - 100 != mc.gameSettings.keyBindUseItem.getKeyCode()) {
            return;
        }
        if (useSelection(player) || takePackage(player)
            || PackagePortTargetSelectionHandler.selectStation(player)
            || ChainConveyorConnectionHandler.onUse(player)) {
            player.swingArm(EnumHand.MAIN_HAND);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) {
            ChainConveyorRidingHandler.reset();
        }
        if (event.phase != TickEvent.Phase.END || mc.player == null || mc.isGamePaused()) {
            return;
        }
        ChainConveyorRidingHandler.tick(mc);
        selection = !ChainConveyorRidingHandler.isRiding()
            && isActive(mc.player.getHeldItemMainhand()) ? select(mc) : null;
        if (selection != null) {
            boolean wrench = mc.player.getHeldItemMainhand().getItem() == AllItems.WRENCH.get();
            if (!wrench) {
                Outliner.getInstance().chaseAABB("chain_point",
                        new AxisAlignedBB(selection.point.x, selection.point.y, selection.point.z,
                            selection.point.x, selection.point.y, selection.point.z))
                    .colored(0xFFFFFF).lineWidth(1 / 6.0F);
            } else if (selection.stats != null) {
                Outliner.getInstance()
                    .showLine("chain_line", selection.stats.start(), selection.stats.end())
                    .colored(mc.player.isSneaking() ? 0xEA5C2B : 0xFFFFFF).lineWidth(1 / 8.0F);
            }
        }
        ChainConveyorConnectionHandler.tick(mc);
        PackagePortTargetSelectionHandler.tick(mc);
    }

    private static boolean isFrogport(ItemStack stack) {
        return stack.getItem() == Item.getItemFromBlock(AllBlocks.PACKAGE_FROGPORT.get());
    }

    private static boolean isActive(ItemStack held) {
        return held.getItem() == AllItems.WRENCH.get() || isFrogport(held)
            || PackageItem.isPackage(held);
    }

    private static boolean useSelection(EntityPlayerSP player) {
        Selection picked = selection;
        if (picked == null) {
            return false;
        }
        ItemStack held = player.getHeldItemMainhand();
        BlockPos wheel = picked.wheel.getPos();
        if (isFrogport(held)) {
            PackagePortTargetSelectionHandler.select(wheel, picked.position, picked.connection,
                picked.point);
            return true;
        }
        if (PackageItem.isPackage(held)) {
            PromptNetwork.sendToServer(new ChainPackageInteractionPacket(wheel, picked.connection,
                picked.position, false));
            return true;
        }
        if (held.getItem() == AllItems.WRENCH.get() && !player.isSneaking()) {
            ChainConveyorRidingHandler.embark(picked.wheel, picked.position, picked.connection);
            return true;
        }
        if (held.getItem() == AllItems.WRENCH.get() && picked.stats != null) {
            PromptNetwork.sendToServer(new ChainConveyorConnectionPacket(wheel,
                wheel.add(picked.connection), false));
            return true;
        }
        return false;
    }

    private static boolean takePackage(EntityPlayerSP player) {
        Minecraft mc = Minecraft.getMinecraft();
        Vec3d from = player.getPositionEyes(1);
        Vec3d to = from.add(player.getLookVec().scale(mc.playerController.getBlockReachDistance() + 1));

        BlockPos wheel = null;
        BlockPos connection = null;
        ChainConveyorPackage best = null;
        double nearest = Double.MAX_VALUE;
        for (TileEntity entity : mc.world.loadedTileEntityList) {
            if (!(entity instanceof ChainConveyorBlockEntity conveyor)) {
                continue;
            }
            for (ChainConveyorPackage box : conveyor.getLoopingPackages()) {
                double distance = reach(box, from, to);
                if (distance < nearest) {
                    nearest = distance;
                    wheel = conveyor.getPos();
                    connection = BlockPos.ORIGIN;
                    best = box;
                }
            }
            for (var travelling : conveyor.getTravellingPackages().entrySet()) {
                for (ChainConveyorPackage box : travelling.getValue()) {
                    double distance = reach(box, from, to);
                    if (distance < nearest) {
                        nearest = distance;
                        wheel = conveyor.getPos();
                        connection = travelling.getKey();
                        best = box;
                    }
                }
            }
        }
        if (best == null) {
            return false;
        }
        PromptNetwork.sendToServer(
            new ChainPackageInteractionPacket(wheel, connection, best.chainPosition, true));
        return true;
    }

    /** How far along the look a hanging box is hit, or the largest value for a miss. */
    private static double reach(ChainConveyorPackage box, Vec3d from, Vec3d to) {
        ChainConveyorPackage.Swing swing = box.swing();
        if (swing == null) {
            return Double.MAX_VALUE;
        }
        Vec3d at = swing.target;
        RayTraceResult hit = new AxisAlignedBB(at.x, at.y - 0.25D, at.z, at.x, at.y + 0.25D, at.z)
            .grow(0.45D).calculateIntercept(from, to);
        return hit == null ? Double.MAX_VALUE : hit.hitVec.squareDistanceTo(from);
    }

    private static @Nullable Selection select(Minecraft mc) {
        EntityPlayerSP player = mc.player;
        Vec3d from = player.getPositionEyes(1);
        Vec3d to = from.add(player.getLookVec().scale(mc.playerController.getBlockReachDistance() + 1));
        boolean cutting = player.getHeldItemMainhand().getItem() == AllItems.WRENCH.get()
            && player.isSneaking();

        RayTraceResult looking = mc.objectMouseOver;
        double nearest = looking != null && looking.typeOfHit != RayTraceResult.Type.MISS
            ? looking.hitVec.squareDistanceTo(from) : Double.MAX_VALUE;
        Selection best = null;
        double range = KineticsConfig.MAX_CHAIN_CONVEYOR_LENGTH + 8;

        for (TileEntity entity : mc.world.loadedTileEntityList) {
            if (!(entity instanceof ChainConveyorBlockEntity wheel)
                || wheel.getPos().distanceSq(player.posX, player.posY, player.posZ)
                > range * range) {
                continue;
            }
            BlockPos pos = wheel.getPos();

            if (!cutting) {
                Vec3d center = new Vec3d(pos).add(0.5D, 0.25D, 0.5D);
                RayTraceResult hit = new AxisAlignedBB(center.x, center.y - 0.25D, center.z,
                    center.x, center.y + 0.25D, center.z).grow(1, 0, 1).calculateIntercept(from, to);
                // The wheel's own block stands taller than its rim, and counts as the wheel.
                boolean onBlock = looking != null && pos.equals(looking.getBlockPos());
                if (onBlock) {
                    hit = looking;
                }
                if (hit != null && hit.hitVec.squareDistanceTo(from) <= nearest) {
                    nearest = hit.hitVec.squareDistanceTo(from);
                    float angle = (float) Math.toDegrees(
                        Math.atan2(hit.hitVec.x - center.x, hit.hitVec.z - center.z));
                    float position = Math.floorMod(Math.round(angle / 45), 8) * 45.0F;
                    Vec3d point = center.add(VecHelper.rotate(new Vec3d(0, -0.125D, 0.875D),
                        position, EnumFacing.Axis.Y));
                    best = new Selection(wheel, BlockPos.ORIGIN, position, point, null);
                }
            }

            for (BlockPos connection : wheel.getConnections()) {
                ChainConveyorBlockEntity.ConnectionStats stats = wheel.getStats(connection);
                if (stats == null) {
                    continue;
                }
                Vec3d hit = intersect(stats, from, to);
                if (hit == null || hit.squareDistanceTo(from) > nearest) {
                    continue;
                }
                nearest = hit.squareDistanceTo(from);
                float position = snap(connection, stats, hit);
                Vec3d along = stats.end().subtract(stats.start()).normalize();
                best = new Selection(wheel, connection, position,
                    stats.start().add(along.scale(Math.min(position, stats.chainLength()))), stats);
            }
        }
        return best;
    }

    /** Clips the ray against a box turned to lie along the chain. */
    private static @Nullable Vec3d intersect(ChainConveyorBlockEntity.ConnectionStats stats,
                                             Vec3d from, Vec3d to) {
        Vec3d start = stats.start();
        Vec3d diff = stats.end().subtract(start);
        double yaw = Math.toDegrees(Math.atan2(diff.x, diff.z));
        double pitch = Math.toDegrees(
            Math.atan2(-diff.y, Math.sqrt(diff.x * diff.x + diff.z * diff.z)));

        AxisAlignedBB bounds = new AxisAlignedBB(start.x - RADIUS, start.y - RADIUS, start.z,
            start.x + RADIUS, start.y + RADIUS, start.z + diff.length());
        RayTraceResult hit = bounds.calculateIntercept(
            unturn(from, start, yaw, pitch), unturn(to, start, yaw, pitch));
        if (hit == null) {
            return null;
        }
        Vec3d local = hit.hitVec.subtract(start);
        local = VecHelper.rotate(local, pitch, EnumFacing.Axis.X);
        local = VecHelper.rotate(local, yaw, EnumFacing.Axis.Y);
        return local.add(start);
    }

    private static Vec3d unturn(Vec3d point, Vec3d pivot, double yaw, double pitch) {
        Vec3d local = point.subtract(pivot);
        local = VecHelper.rotate(local, -yaw, EnumFacing.Axis.Y);
        local = VecHelper.rotate(local, -pitch, EnumFacing.Axis.X);
        return local.add(pivot);
    }

    /** Rounds a hit to one of the evenly spaced places a port or package can take on a chain. */
    private static float snap(BlockPos connection, ChainConveyorBlockEntity.ConnectionStats stats,
                              Vec3d hit) {
        int places = (int) Math.round(ChainConveyorBlockEntity.length(connection) - 3);
        double length = stats.end().distanceTo(stats.start());
        double margin = length - places;
        double along = Math.min(length, hit.distanceTo(stats.start()));
        along = Math.max(0, Math.min(length - margin * 2, along - margin));
        return (float) (Math.round(along) + margin + 0.025D);
    }

    private record Selection(ChainConveyorBlockEntity wheel, BlockPos connection, float position,
                             Vec3d point,
                             @Nullable ChainConveyorBlockEntity.ConnectionStats stats) {}
}
