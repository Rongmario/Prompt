/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.mechanicalArm;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * While a player is marking blocks for an arm, their clicks go to that arm instead of the block
 * they hit.
 *
 * <p>Create picks the targets on the client before the arm is even placed, with a ghost preview
 * and a packet carrying the list. Prompt marks them on the placed block, so this handler is all
 * that is needed and nothing has to cross the network. See {@code docs/divergences.md}.
 */
public final class ArmInteractionHandler {

    private static final Map<UUID, BlockPos> SELECTING = new HashMap<>();

    private ArmInteractionHandler() {}

    public static void startSelecting(UUID player, BlockPos armPos) {
        SELECTING.put(player, armPos);
    }

    public static void stopSelecting(UUID player) {
        SELECTING.remove(player);
    }

    @Nullable
    public static BlockPos getSelectedArm(UUID player) {
        return SELECTING.get(player);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        if (player.world.isRemote) {
            return;
        }
        BlockPos armPos = SELECTING.get(player.getUniqueID());
        if (armPos == null || armPos.equals(event.getPos())) {
            return;
        }
        TileEntity blockEntity = player.world.getTileEntity(armPos);
        if (!(blockEntity instanceof ArmBlockEntity arm)) {
            SELECTING.remove(player.getUniqueID());
            return;
        }
        event.setCanceled(true);
        arm.toggleTarget(player, event.getPos(), player.isSneaking());
    }
}
