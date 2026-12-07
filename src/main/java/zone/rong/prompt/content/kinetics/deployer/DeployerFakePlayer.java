/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.deployer;

import java.util.UUID;

import javax.annotation.Nullable;

import com.mojang.authlib.GameProfile;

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
        this.connection = null;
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
