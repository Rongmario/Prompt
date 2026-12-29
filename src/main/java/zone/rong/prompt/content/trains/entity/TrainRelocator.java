/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.track.BezierTrackPointLocation;
import zone.rong.prompt.content.trains.track.ITrackBlock;
import zone.rong.prompt.infrastructure.config.TrainsConfig;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Moves a train with the wrench: a click on the train picks it up, a click on a track puts it
 * down, and a sneaking click calls it off.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class TrainRelocator {

    /** Which train each player is moving. */
    private static final Map<UUID, UUID> RELOCATING = new HashMap<>();

    /** How far off track may be pointed at, as far as a curve can be picked. */
    private static final double REACH = 24;

    private TrainRelocator() {}

    public static void start(EntityPlayer player, Train train) {
        if (player.world.isRemote) {
            return;
        }
        if (Math.abs(train.speed) > 1.0E-3D) {
            tell(player, TextFormatting.RED, "prompt.train.cannot_relocate_moving");
            return;
        }
        RELOCATING.put(player.getUniqueID(), train.id);
        tell(player, TextFormatting.WHITE, "prompt.train.relocate", train.name);
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        BlockPos pos = event.getPos();
        if (event.getWorld().isRemote || event.getItemStack().getItem() != AllItems.WRENCH.get()
            || !RELOCATING.containsKey(player.getUniqueID())) {
            return;
        }
        if (player.isSneaking()) {
            RELOCATING.remove(player.getUniqueID());
            tell(player, TextFormatting.RED, "prompt.train.relocate.abort");
        } else if (event.getWorld().getBlockState(pos).getBlock() instanceof ITrackBlock) {
            relocate(player, pos, null);
        } else {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    /** A player with a wrench pointing at track or a curve, which matters only mid-move. */
    static void point(EntityPlayerMP player, BlockPos pos, @Nullable BezierTrackPointLocation curve,
                      boolean place) {
        UUID id = RELOCATING.get(player.getUniqueID());
        if (id == null || player.getDistanceSqToCenter(pos) > REACH * REACH) {
            return;
        }
        if (place) {
            if (player.isSneaking()) {
                RELOCATING.remove(player.getUniqueID());
                tell(player, TextFormatting.RED, "prompt.train.relocate.abort");
            } else {
                relocate(player, pos, curve);
            }
            return;
        }
        Train train = GlobalRailwayManager.get().getTrain(id);
        if (train == null) {
            return;
        }
        List<Vec3d> wheels = new ArrayList<>();
        boolean valid = near(train, player, pos)
            && train.relocate(player.world, pos, curve, player.getLookVec(), true, wheels);
        PromptNetwork.sendToClient(player, new TrainRelocationPreviewPacket(wheels, valid));
        tell(player, valid ? TextFormatting.GREEN : TextFormatting.RED,
            valid ? "prompt.train.relocate.valid" : "prompt.train.relocate.invalid");
    }

    /** Moving a train is only for somewhere near where it already stands. */
    private static boolean near(Train train, EntityPlayer player, BlockPos pos) {
        Carriage first = train.carriages.get(0);
        return first.getDimension() == player.world.provider.getDimension() && first.positionAnchor != null
            && first.positionAnchor.squareDistanceTo(pos.getX(), pos.getY(), pos.getZ())
                <= TrainsConfig.MAX_ASSEMBLY_LENGTH * TrainsConfig.MAX_ASSEMBLY_LENGTH;
    }

    private static void relocate(EntityPlayer player, BlockPos pos, @Nullable BezierTrackPointLocation curve) {
        Train train = GlobalRailwayManager.get().getTrain(RELOCATING.get(player.getUniqueID()));
        if (train == null || Math.abs(train.speed) > 1.0E-3D) {
            RELOCATING.remove(player.getUniqueID());
            tell(player, TextFormatting.RED, "prompt.train.relocate.abort");
            return;
        }
        if (!near(train, player, pos)) {
            tell(player, TextFormatting.RED, "prompt.train.relocate.too_far");
            return;
        }
        if (train.relocate(player.world, pos, curve, player.getLookVec(), false, null)) {
            for (Carriage carriage : train.carriages) {
                CarriageContraptionEntity entity = carriage.getEntity();
                if (entity != null) {
                    entity.nonDamageTicks = 10;
                }
            }
            RELOCATING.remove(player.getUniqueID());
            tell(player, TextFormatting.GREEN, "prompt.train.relocate.success");
        } else {
            tell(player, TextFormatting.RED, "prompt.train.relocate.invalid");
        }
    }

    private static void tell(EntityPlayer player, TextFormatting color, String key,
                             Object... args) {
        TextComponentTranslation message = new TextComponentTranslation(key, args);
        message.getStyle().setColor(color);
        player.sendStatusMessage(message, true);
    }
}
