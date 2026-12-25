/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.deployer;

import java.util.UUID;

import javax.annotation.Nullable;

import com.mojang.authlib.GameProfile;

import net.minecraft.entity.Entity;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

/**
 * The player a deployer acts through.
 *
 * <p>One per deployer rather than one shared instance, because each keeps its own held item and
 * its own progress on the block it is punching.
 */
public class DeployerFakePlayer extends FakePlayer {

    private static final GameProfile PROFILE =
        new GameProfile(UUID.fromString("9e2faded-cafe-4ec2-c314-dcf15a8129b6"), "Deployer");

    /** Where it is punching, and how far through, since vanilla only tracks this for real players. */
    public @Nullable BlockPos breakingPos;
    public float breakingProgress;

    public DeployerFakePlayer(WorldServer world) {
        super(world, PROFILE);
        this.interactionManager.setGameType(GameType.SURVIVAL);
        new SilentConnection(world.getMinecraftServer(), this);
        // Nothing ticks a fake player, and one in the air digs five times slower.
        this.onGround = true;
    }

    /** It reaches out from where it is put, so item ray traces start there too. */
    @Override
    public float getEyeHeight() {
        return 0;
    }

    /** A full swing with the held item's own damage, neither of which an unticked player has. */
    public void attack(Entity target) {
        ItemStack held = this.getHeldItemMainhand();
        this.getAttributeMap().applyAttributeModifiers(held.getAttributeModifiers(EntityEquipmentSlot.MAINHAND));
        this.ticksSinceLastSwing = 100;
        this.attackTargetEntityWithCurrentItem(target);
        this.getAttributeMap().removeAttributeModifiers(held.getAttributeModifiers(EntityEquipmentSlot.MAINHAND));
    }

    /**
     * Breaking a block and setting a cooldown both tell the player's client, and vanilla does not
     * ask whether there is one. The constructor of the handler puts it on the player.
     */
    private static final class SilentConnection extends NetHandlerPlayServer {

        SilentConnection(MinecraftServer server, DeployerFakePlayer player) {
            super(server, new NetworkManager(EnumPacketDirection.SERVERBOUND), player);
        }

        @Override
        public void sendPacket(Packet<?> packet) {}
    }

    public void clearBreakingProgress() {
        if (this.breakingPos != null) {
            this.world.sendBlockBreakProgress(this.getEntityId(), this.breakingPos, -1);
        }
        this.breakingPos = null;
        this.breakingProgress = 0;
    }

    @Override
    public boolean canUseCommand(int level, String command) {
        return false;
    }
}
