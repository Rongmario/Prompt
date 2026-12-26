/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.track.BezierConnection;
import zone.rong.prompt.content.trains.track.BezierTrackPointLocation;
import zone.rong.prompt.content.trains.track.ITrackBlock;
import zone.rong.prompt.content.trains.track.TrackBlockEntity;
import zone.rong.prompt.content.trains.track.TrackTargetingBlockItem;
import zone.rong.prompt.foundation.outliner.Outliner;

/** Marks the spot a held station or signal has picked, or would pick. */
@Mod.EventBusSubscriber(modid = Prompt.ID, value = Side.CLIENT)
public final class TrackTargetingClient {

    private TrackTargetingClient() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        EntityPlayerSP player = client.player;
        if (event.phase != TickEvent.Phase.END || player == null || client.isGamePaused()) {
            return;
        }
        ItemStack stack = player.getHeldItem(EnumHand.MAIN_HAND);
        if (!(stack.getItem() instanceof TrackTargetingBlockItem)) {
            return;
        }

        TrackTargetingBlockItem.Selection chosen = TrackTargetingBlockItem.Selection.of(stack);
        CurvedTrackInteraction.Selection curve = CurvedTrackInteraction.selected();
        if (chosen != null) {
            mark(client, chosen.track(), chosen.front(), chosen.curve());
        } else if (curve != null) {
            if (client.world.getTileEntity(curve.pos()) instanceof TrackBlockEntity track) {
                BezierConnection connection = track.getConnections().get(curve.target());
                if (connection != null) {
                    mark(client, curve.pos(),
                        CurvedTrackInteraction.looksAlong(player, connection, curve.segment()),
                        new BezierTrackPointLocation(curve.target(), curve.segment()));
                }
            }
        } else if (client.objectMouseOver != null
            && client.objectMouseOver.typeOfHit == RayTraceResult.Type.BLOCK) {
            BlockPos pos = client.objectMouseOver.getBlockPos();
            IBlockState state = client.world.getBlockState(pos);
            if (state.getBlock() instanceof ITrackBlock track) {
                Vec3d axis = track.getTrackAxes(client.world, pos, state).get(0);
                mark(client, pos, axis.dotProduct(player.getLookVec()) > 0, null);
            }
        }
    }

    /** A frame round the rails, with a point towards the side the block will face. */
    private static void mark(Minecraft client, BlockPos pos, boolean front,
                             @Nullable BezierTrackPointLocation curve) {
        IBlockState state = client.world.getBlockState(pos);
        if (!(state.getBlock() instanceof ITrackBlock track)) {
            return;
        }
        Vec3d centre;
        Vec3d ahead;
        if (curve == null) {
            centre = new Vec3d(pos.getX() + 0.5D,
                pos.getY() + track.getElevationAtCenter(client.world, pos, state),
                pos.getZ() + 0.5D);
            ahead = track.getTrackAxes(client.world, pos, state).get(0);
        } else {
            if (!(client.world.getTileEntity(pos) instanceof TrackBlockEntity tile)
                || !tile.getConnections().containsKey(curve.curveTarget())) {
                return;
            }
            BezierConnection connection = tile.getConnections().get(curve.curveTarget());
            double t = connection.getSegmentT(curve.segment());
            centre = connection.getPosition(t);
            ahead = connection.getPosition(Math.min(1, t + 0.01D))
                .subtract(connection.getPosition(Math.max(0, t - 0.01D)));
        }
        ahead = ahead.normalize().scale(front ? 0.5D : -0.5D);
        Vec3d side = new Vec3d(-ahead.z, 0, ahead.x).normalize().scale(0.5D);
        centre = centre.add(0, 5 / 16.0D, 0);

        Vec3d[] corners = {
            centre.subtract(ahead).add(side),
            centre.add(side),
            centre.add(ahead),
            centre.subtract(side),
            centre.subtract(ahead).subtract(side)
        };
        for (int i = 0; i < corners.length; i++) {
            Outliner.getInstance()
                .showLine("track_target" + i, corners[i], corners[(i + 1) % corners.length])
                .colored(0x74DA6F)
                .lineWidth(1 / 16.0F);
        }
    }
}
