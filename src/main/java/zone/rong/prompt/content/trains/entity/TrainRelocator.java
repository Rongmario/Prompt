/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.track.ITrackBlock;
import zone.rong.prompt.infrastructure.config.TrainsConfig;

/**
 * Moves a train with the wrench: a click on the train picks it up, a click on a track puts it
 * down, and a sneaking click calls it off.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class TrainRelocator {

    /** Which train each player is moving. */
    private static final Map<UUID, UUID> RELOCATING = new HashMap<>();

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
            relocate(player, pos);
        } else {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    private static void relocate(EntityPlayer player, BlockPos pos) {
        Train train = GlobalRailwayManager.get().getTrain(RELOCATING.get(player.getUniqueID()));
        if (train == null || Math.abs(train.speed) > 1.0E-3D) {
            RELOCATING.remove(player.getUniqueID());
            tell(player, TextFormatting.RED, "prompt.train.relocate.abort");
            return;
        }
        // Moving a train is only for somewhere near where it already stands.
        Carriage first = train.carriages.get(0);
        if (first.getDimension() != player.world.provider.getDimension()
            || first.positionAnchor == null || first.positionAnchor.squareDistanceTo(
                pos.getX(), pos.getY(), pos.getZ())
                > TrainsConfig.MAX_ASSEMBLY_LENGTH * TrainsConfig.MAX_ASSEMBLY_LENGTH) {
            tell(player, TextFormatting.RED, "prompt.train.relocate.too_far");
            return;
        }
        if (train.relocate(player.world, pos, player.getLookVec(), false)) {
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
