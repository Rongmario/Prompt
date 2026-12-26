/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import net.minecraft.block.BlockPortal;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.Teleporter;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import org.jspecify.annotations.Nullable;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.foundation.utility.PromptLang;

/** Carries a straight run laid against a nether portal through to the other side. */
final class PortalTracks {

    private static final int NETHER = -1;
    private static final int OVERWORLD = 0;

    private PortalTracks() {}

    static void connect(World world, BlockPos pos, IBlockState state) {
        TrackShape shape = state.getValue(TrackBlock.SHAPE);
        if (shape != TrackShape.XO && shape != TrackShape.ZO) {
            return;
        }
        for (EnumFacing facing : EnumFacing.HORIZONTALS) {
            if (facing.getAxis() == (shape == TrackShape.XO ? EnumFacing.Axis.X : EnumFacing.Axis.Z)
                && world.getBlockState(pos.offset(facing)).getBlock() == Blocks.PORTAL) {
                open(world, pos, facing);
                return;
            }
        }
    }

    private static void open(World world, BlockPos pos, EnumFacing facing) {
        MinecraftServer server = world.getMinecraftServer();
        int dimension = world.provider.getDimension();
        if ((dimension != OVERWORLD && dimension != NETHER) || !server.getAllowNether()) {
            fail(world, pos, PromptLang.translateDirect("portal_track.missing"));
            return;
        }
        WorldServer other = server.getWorld(dimension == NETHER ? OVERWORLD : NETHER);
        BlockPos portal = findExitPortal(world, other, pos.offset(facing), facing);
        if (portal == null) {
            fail(world, pos, PromptLang.translateDirect("portal_track.missing"));
            return;
        }

        // The track leaves square to the far portal, whichever way that one stands.
        EnumFacing away = other.getBlockState(portal).getValue(BlockPortal.AXIS) == facing.getAxis()
            ? facing.rotateY() : facing;
        BlockPos exit = portal.offset(away);
        if (!other.getBlockState(exit).getMaterial().isReplaceable()) {
            fail(world, pos, PromptLang.translateDirect("portal_track.blocked",
                exit.getX(), exit.getY(), exit.getZ()));
            return;
        }

        IBlockState block = AllBlocks.TRACK_PORTAL.getDefaultState();
        EnumFacing back = away.getOpposite();
        world.setBlockState(pos, block.withProperty(TrackPortalBlock.FACING, facing), 3);
        other.setBlockState(exit, block.withProperty(TrackPortalBlock.FACING, back), 3);
        if (world.getTileEntity(pos) instanceof TrackPortalBlockEntity here
            && other.getTileEntity(exit) instanceof TrackPortalBlockEntity there) {
            here.bind(other.provider.getDimension(), exit, back);
            there.bind(dimension, pos, facing);
            TrackPropagator.onRailAdded(world, pos, world.getBlockState(pos));
        }
    }

    /**
     * The bottom block of the portal a player would come out of, which is built if there is none.
     * The stand in for the player is what vanilla's teleporter reads the way through from.
     */
    private static @Nullable BlockPos findExitPortal(World world, WorldServer other, BlockPos portal,
                                                     EnumFacing facing) {
        EntityArmorStand probe = new EntityArmorStand(world, portal.getX() + 0.5D, portal.getY(),
            portal.getZ() + 0.5D);
        probe.setPortal(portal);
        double scale = world.provider.getMovementFactor() / other.provider.getMovementFactor();
        probe.setWorld(other);
        probe.setLocationAndAngles(probe.posX * scale, probe.posY, probe.posZ * scale,
            facing.getHorizontalAngle(), 0);

        Teleporter teleporter = other.getDefaultTeleporter();
        if (!teleporter.placeInExistingPortal(probe, probe.rotationYaw)) {
            teleporter.makePortal(probe);
            if (!teleporter.placeInExistingPortal(probe, probe.rotationYaw)) {
                return null;
            }
        }

        BlockPos at = new BlockPos(probe);
        if (other.getBlockState(at).getBlock() != Blocks.PORTAL) {
            BlockPos beside = null;
            for (EnumFacing side : EnumFacing.VALUES) {
                if (other.getBlockState(at.offset(side)).getBlock() == Blocks.PORTAL) {
                    beside = at.offset(side);
                    break;
                }
            }
            if (beside == null) {
                return null;
            }
            at = beside;
        }
        while (other.getBlockState(at.down()).getBlock() == Blocks.PORTAL) {
            at = at.down();
        }
        return at;
    }

    /** Hands the track back and says why to whoever is nearest. */
    private static void fail(World world, BlockPos pos, ITextComponent reason) {
        world.destroyBlock(pos, true);
        EntityPlayer player = world.getClosestPlayer(pos.getX(), pos.getY(), pos.getZ(), 10, false);
        if (player == null) {
            return;
        }
        player.sendMessage(new TextComponentString("<!> ")
            .appendSibling(PromptLang.translateDirect("portal_track.failed"))
            .setStyle(new Style().setColor(TextFormatting.GOLD)));
        player.sendMessage(new TextComponentString(" - ").appendSibling(reason)
            .setStyle(new Style().setColor(TextFormatting.GRAY)));
    }
}
