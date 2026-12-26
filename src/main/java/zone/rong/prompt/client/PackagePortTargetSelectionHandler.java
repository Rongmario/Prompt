/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.Block;
import zone.rong.prompt.content.logistics.packagePort.postbox.PostboxBlock;
import zone.rong.prompt.content.trains.station.StationBlockEntity;
import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.logistics.packagePort.PackagePortBlockEntity;
import zone.rong.prompt.content.logistics.packagePort.PackagePortPlacementPacket;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * The spot on a chain picked for the next frogport. It is held on the client until the port is
 * placed, when the server asks for it.
 */
@SideOnly(Side.CLIENT)
public final class PackagePortTargetSelectionHandler {

    private static final int VALID = 0x9EDE73;

    private static final int INVALID = 0xFF7171;

    private static @Nullable Vec3d point;

    private static BlockPos wheel;

    private static BlockPos connection;

    private static float chainPosition;

    /** A station picked for a postbox, as against a chain picked for a frogport. */
    private static boolean station;

    private PackagePortTargetSelectionHandler() {}

    static void select(BlockPos at, float position, BlockPos chain, Vec3d exact) {
        wheel = at;
        chainPosition = position;
        connection = chain;
        point = exact;
        station = false;
    }

    static boolean selectStation(EntityPlayerSP player) {
        Minecraft mc = Minecraft.getMinecraft();
        RayTraceResult hit = mc.objectMouseOver;
        if (!isPostbox(player.getHeldItemMainhand()) || hit == null
            || hit.typeOfHit != RayTraceResult.Type.BLOCK
            || !(mc.world.getTileEntity(hit.getBlockPos()) instanceof StationBlockEntity)) {
            return false;
        }
        BlockPos at = hit.getBlockPos();
        select(at, 0, BlockPos.ORIGIN,
            new Vec3d(at.getX() + 0.5D, at.getY() + 0.5D, at.getZ() + 0.5D));
        station = true;
        return true;
    }

    private static boolean isPostbox(ItemStack stack) {
        return Block.getBlockFromItem(stack.getItem()) instanceof PostboxBlock;
    }

    private static boolean isFrogport(ItemStack stack) {
        return stack.getItem() == Item.getItemFromBlock(AllBlocks.PACKAGE_FROGPORT.get());
    }

    public static void flushSettings(BlockPos pos) {
        boolean postbox = Minecraft.getMinecraft().world.getBlockState(pos).getBlock()
            instanceof PostboxBlock;
        if (point == null || station != postbox) {
            PromptLang.translate("gui.package_port.not_targeting_anything")
                .sendStatus(Minecraft.getMinecraft().player);
            return;
        }
        if (problem(point, pos) == null) {
            PromptNetwork.sendToServer(new PackagePortPlacementPacket(pos, wheel.subtract(pos),
                chainPosition, connection));
        }
        point = null;
    }

    static void tick(Minecraft mc) {
        EntityPlayerSP player = mc.player;
        ItemStack held = player.getHeldItemMainhand();
        RayTraceResult hit = mc.objectMouseOver;
        boolean onBlock = hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK;

        // The wrench shows where a placed port is aimed.
        if (held.getItem() == AllItems.WRENCH.get()) {
            if (onBlock && mc.world.getTileEntity(hit.getBlockPos())
                instanceof PackagePortBlockEntity port && port.target != null) {
                Vec3d to = port.target.getExactTargetLocation(mc.world, port.getPos());
                if (to != null) {
                    draw(bottomCenter(port.getPos()), to, VALID);
                }
            }
            return;
        }

        if (point == null || !(station ? isPostbox(held) : isFrogport(held))) {
            return;
        }
        if (!onBlock) {
            mark(point, VALID);
            return;
        }
        BlockPos pos = hit.getBlockPos();
        if (!mc.world.getBlockState(pos).getBlock().isReplaceable(mc.world, pos)) {
            pos = pos.offset(hit.sideHit);
        }

        String problem = problem(point, pos);
        int color = problem == null ? VALID : INVALID;
        PromptLang.translate(problem == null ? "package_port.valid" : problem)
            .color(color).sendStatus(player);
        if (!mc.world.getBlockState(pos).getBlock().isReplaceable(mc.world, pos)) {
            mark(point, color);
            return;
        }
        Outliner.getInstance()
            .chaseAABB("frog_position", new AxisAlignedBB(pos).contract(0, 1, 0)
                .grow(-0.125D, 0, -0.125D))
            .colored(color).lineWidth(1 / 16.0F);
        draw(bottomCenter(pos), point, color);
    }

    private static Vec3d bottomCenter(BlockPos pos) {
        return new Vec3d(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
    }

    private static void mark(Vec3d at, int color) {
        Outliner.getInstance()
            .chaseAABB("port_target", new AxisAlignedBB(at.x, at.y, at.z, at.x, at.y, at.z))
            .colored(color).lineWidth(1 / 5.0F);
    }

    private static void draw(Vec3d from, Vec3d to, int color) {
        mark(to, color);
        Outliner.getInstance().showLine("port_link", from, to).colored(color).lineWidth(1 / 16.0F);
    }

    private static @Nullable String problem(Vec3d target, BlockPos placed) {
        Vec3d diff = target.subtract(bottomCenter(placed));
        if (!station && diff.y < 0) {
            return "package_port.cannot_reach_down";
        }
        return diff.length() > LogisticsConfig.PACKAGE_PORT_RANGE ? "package_port.too_far" : null;
    }
}
