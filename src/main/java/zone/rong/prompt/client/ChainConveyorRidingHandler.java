/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorRidingPacket;
import zone.rong.prompt.foundation.utility.ServerSpeedProvider;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Carries the player along a chain while they hang from it by the wrench. Movement is the
 * client's, as it is for every player, and the server is only told to tolerate it.
 */
@SideOnly(Side.CLIENT)
public final class ChainConveyorRidingHandler {

    /** Ticks a rider is given to reach the chain before straying from it drops them. */
    private static final int CATCH_UP = 20;

    private static @Nullable BlockPos wheel;

    /** The chain being ridden towards a neighbour, or the origin while circling the wheel. */
    private static BlockPos connection;

    private static float position;

    private static boolean reversed;

    private static int catchingUp;

    private static int ticks;

    private ChainConveyorRidingHandler() {}

    static void embark(ChainConveyorBlockEntity at, float chainPosition, BlockPos chain) {
        Minecraft mc = Minecraft.getMinecraft();
        wheel = at.getPos();
        position = chainPosition;
        connection = chain;
        reversed = at.getSpeed() < 0;
        catchingUp = CATCH_UP;
        mc.ingameGUI.setOverlayMessage(
            I18n.format("mount.onboard", mc.gameSettings.keyBindSneak.getDisplayName()), false);
        play(1.0F);
    }

    static boolean isRiding() {
        return wheel != null;
    }

    static void tick(Minecraft mc) {
        if (wheel == null) {
            return;
        }
        EntityPlayerSP player = mc.player;
        ChainConveyorBlockEntity conveyor = conveyorAt(mc, wheel);
        if (player.getHeldItemMainhand().getItem() != AllItems.WRENCH.get()
            || player.movementInput.sneak || conveyor == null || !player.isEntityAlive()
            || onChain() && !conveyor.getConnections().contains(connection)) {
            stop();
            return;
        }

        advance(mc, conveyor);
        conveyor = conveyorAt(mc, wheel);
        if (conveyor == null) {
            return;
        }

        Vec3d target;
        if (onChain()) {
            ChainConveyorBlockEntity.ConnectionStats stats = conveyor.getStats(connection);
            if (stats == null) {
                return;
            }
            target = stats.start().add(stats.end().subtract(stats.start()).normalize()
                .scale(Math.min(stats.chainLength(), position)));
        } else {
            double angle = Math.toRadians(position);
            target = new Vec3d(wheel.getX() + 0.5D + Math.sin(angle), wheel.getY() + 0.25D,
                wheel.getZ() + 0.5D + Math.cos(angle));
        }

        // The wrench is held above the head.
        Vec3d hands = player.getPositionVector().add(0, player.height + 0.5D, 0);
        Vec3d off = target.subtract(hands);
        if (catchingUp > 0) {
            catchingUp--;
        } else if (off.length() > 3 || off.y < -1) {
            stop();
            return;
        }
        player.motionX = player.motionX * 0.75D + off.x * 0.25D;
        player.motionY = player.motionY * 0.75D + off.y * 0.25D;
        player.motionZ = player.motionZ * 0.75D + off.z * 0.25D;
        if (ticks++ % 10 == 0) {
            PromptNetwork.sendToServer(new ChainConveyorRidingPacket(wheel));
        }
    }

    private static boolean onChain() {
        return !BlockPos.ORIGIN.equals(connection);
    }

    private static @Nullable ChainConveyorBlockEntity conveyorAt(Minecraft mc, BlockPos pos) {
        TileEntity entity = mc.world.getTileEntity(pos);
        return entity instanceof ChainConveyorBlockEntity conveyor ? conveyor : null;
    }

    private static void advance(Minecraft mc, ChainConveyorBlockEntity conveyor) {
        float speed = conveyor.getSpeed() / 360.0F * ServerSpeedProvider.get();
        if (onChain()) {
            ChainConveyorBlockEntity.ConnectionStats stats = conveyor.getStats(connection);
            if (stats == null) {
                return;
            }
            // A chain that turns round carries its rider back on the other strand.
            if (reversed != conveyor.getSpeed() < 0) {
                reversed = !reversed;
                wheel = wheel.add(connection);
                position = stats.chainLength() - position;
                connection = BlockPos.ORIGIN.subtract(connection);
                return;
            }
            position = Math.min(stats.chainLength(), position + Math.abs(speed));
            if (position >= stats.chainLength()
                && conveyorAt(mc, wheel.add(connection)) != null) {
                position = conveyor.arrivalAngle(stats);
                wheel = wheel.add(connection);
                connection = BlockPos.ORIGIN;
            }
            return;
        }

        float previous = position;
        position = ChainConveyorBlockEntity.wrapAngle(
            position + (float) (speed / (Math.PI * 1.5) * 360));

        // The chain most nearly looked along is the one taken.
        BlockPos looked = null;
        double nearest = Double.MAX_VALUE;
        Vec3d look = mc.player.getLookVec();
        for (BlockPos candidate : conveyor.getConnections()) {
            double distance = new Vec3d(candidate).normalize().squareDistanceTo(look);
            if (distance <= nearest) {
                looked = candidate;
                nearest = distance;
            }
        }
        if (looked == null) {
            return;
        }
        ChainConveyorBlockEntity.ConnectionStats stats = conveyor.getStats(looked);
        if (stats != null && conveyor.crossed(position, previous, stats.tangentAngle())) {
            position = 0;
            connection = looked;
        }
    }

    private static void stop() {
        PromptNetwork.sendToServer(new ChainConveyorRidingPacket(wheel));
        wheel = null;
        play(0.35F);
    }

    /** Forgets a ride left over from a world that is gone. */
    static void reset() {
        wheel = null;
    }

    private static void play(float pitch) {
        Minecraft.getMinecraft().getSoundHandler().playSound(
            PositionedSoundRecord.getMasterRecord(SoundEvents.ITEM_ARMOR_EQUIP_CHAIN, pitch));
    }
}
