/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorConnectionPacket;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorConnections;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Stringing a chain: click one wheel, then another, with a preview in between. */
@SideOnly(Side.CLIENT)
public final class ChainConveyorConnectionHandler {

    private static @Nullable BlockPos first;

    private static @Nullable World firstWorld;

    private ChainConveyorConnectionHandler() {}

    static boolean onUse(EntityPlayerSP player) {
        if (!ChainConveyorConnections.isChain(player.getHeldItemMainhand())
            || !player.isAllowEdit()) {
            return false;
        }
        RayTraceResult hit = Minecraft.getMinecraft().objectMouseOver;
        boolean onBlock = hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK;
        ChainConveyorBlockEntity wheel = onBlock ? wheelAt(player.world, hit.getBlockPos()) : null;

        if (first != null && (player.isSneaking() || onBlock && wheel == null)) {
            first = null;
            PromptLang.translate("chain_conveyor.selection_cleared").sendStatus(player);
            return true;
        }
        if (wheel == null) {
            return false;
        }
        BlockPos pos = wheel.getPos();

        if (first == null || firstWorld != player.world) {
            if (wheel.getConnections().size() >= KineticsConfig.MAX_CHAIN_CONVEYOR_CONNECTIONS) {
                warn(player, "chain_conveyor.cannot_add_more_connections");
                return true;
            }
            first = pos;
            firstWorld = player.world;
            return true;
        }

        String problem = problem(player, first, pos);
        if (problem != null) {
            warn(player, problem);
        } else {
            PromptNetwork.sendToServer(new ChainConveyorConnectionPacket(first, pos, true));
            player.world.playSound(player, pos, SoundEvents.BLOCK_METAL_PLACE,
                SoundCategory.BLOCKS, 1.0F, 0.8F);
            PromptLang.text("").sendStatus(player);
        }
        first = null;
        return true;
    }

    private static @Nullable String problem(EntityPlayerSP player, BlockPos from, BlockPos to) {
        String broken = ChainConveyorConnections.validate(from, to);
        if (broken != null) {
            return broken;
        }
        ChainConveyorBlockEntity source = wheelAt(player.world, from);
        ChainConveyorBlockEntity target = wheelAt(player.world, to);
        if (source == null || target == null) {
            return "chain_conveyor.blocks_invalid";
        }
        if (target.getConnections().size() >= KineticsConfig.MAX_CHAIN_CONVEYOR_CONNECTIONS) {
            return "chain_conveyor.cannot_add_more_connections";
        }
        if (target.getConnections().contains(from.subtract(to))) {
            return "chain_conveyor.already_connected";
        }
        if (!player.capabilities.isCreativeMode && !ChainConveyorConnections.hasChains(player,
            ChainConveyorConnections.cost(to.subtract(from)))) {
            return "chain_conveyor.not_enough_chains";
        }
        return null;
    }

    static void tick(Minecraft mc) {
        BlockPos from = first;
        if (from == null) {
            return;
        }
        EntityPlayerSP player = mc.player;
        if (firstWorld != player.world || wheelAt(player.world, from) == null) {
            first = null;
            PromptLang.translate("chain_conveyor.selection_cleared").sendStatus(player);
            return;
        }
        if (!ChainConveyorConnections.isChain(player.getHeldItemMainhand())) {
            return;
        }

        RayTraceResult hit = mc.objectMouseOver;
        BlockPos to = hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK
            && wheelAt(player.world, hit.getBlockPos()) != null ? hit.getBlockPos() : null;
        if (to == null || to.equals(from)) {
            highlight(from, 0xFFFFFF, "chain_from");
            if (to != null) {
                PromptLang.translate("chain_conveyor.select_second").sendStatus(player);
            }
            return;
        }

        String problem = problem(player, from, to);
        int color = problem == null ? 0x95CD41 : 0xEA5C2B;
        if (!player.capabilities.isCreativeMode
            && (problem == null || problem.equals("chain_conveyor.not_enough_chains"))) {
            BlueprintOverlayRenderer.showCost(AllItems.CHAIN.asStack(),
                ChainConveyorConnections.cost(to.subtract(from)), problem == null);
        }
        if (problem == null) {
            PromptLang.translate("chain_conveyor.valid_connection")
                .style(TextFormatting.GREEN).sendStatus(player);
        } else {
            warn(player, problem);
        }
        highlight(from, color, "chain_from");
        highlight(to, color, "chain_to");

        Vec3d start = VecHelper.getCenterOf(to);
        Vec3d end = VecHelper.getCenterOf(from);
        Vec3d diff = start.subtract(end);
        if (diff.length() < 1) {
            return;
        }
        Vec3d step = diff.normalize().scale(0.5D);
        start = start.subtract(step);
        end = end.add(step);
        Vec3d side = diff.crossProduct(new Vec3d(0, 1, 0)).normalize().scale(0.875D);
        Outliner.getInstance().showLine("chain_line_0", start.add(side), end.add(side))
            .colored(color).lineWidth(1 / 16.0F);
        Outliner.getInstance().showLine("chain_line_1", start.subtract(side), end.subtract(side))
            .colored(color).lineWidth(1 / 16.0F);
    }

    /** Two octagons round the rim. */
    private static void highlight(BlockPos pos, int color, String key) {
        Vec3d center = new Vec3d(pos).add(0.5D, 0, 0.5D);
        for (int level = 0; level < 2; level++) {
            Vec3d rim = new Vec3d(0, 0.125D + level * 0.75D, 1.25D);
            Vec3d previous = center.add(VecHelper.rotate(rim, -22.5D, EnumFacing.Axis.Y));
            for (int i = 0; i < 8; i++) {
                Vec3d next = center.add(VecHelper.rotate(rim, 22.5D + i * 45, EnumFacing.Axis.Y));
                Outliner.getInstance().showLine(key + level + i, previous, next)
                    .colored(color).lineWidth(1 / 16.0F);
                previous = next;
            }
        }
    }

    private static void warn(EntityPlayerSP player, String key) {
        PromptLang.translate(key).style(TextFormatting.RED).sendStatus(player);
    }

    private static @Nullable ChainConveyorBlockEntity wheelAt(World world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof ChainConveyorBlockEntity wheel ? wheel : null;
    }
}
