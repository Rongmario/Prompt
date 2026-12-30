/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.visual;

import dev.engine_room.flywheel.backend.engine.SectionPos;
import dev.engine_room.flywheel.impl.visualization.VisualizationManagerImpl;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.IWorldEventListener;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Tells the backend about light that arrives in a chunk packet.
 *
 * <p>CrankShaft only hears of light the client works out itself. A large block change, such as a
 * contraption assembling, is sent as chunk data with its light in it, which leaves the backend's
 * copy stale. The packet does mark the chunk for a render update.
 */
@SideOnly(Side.CLIENT)
public final class LightSync implements IWorldEventListener {

    private final World world;

    public LightSync(World world) {
        this.world = world;
    }

    @Override
    public void markBlockRangeForRenderUpdate(int x1, int y1, int z1, int x2, int y2, int z2) {
        VisualizationManagerImpl manager = VisualizationManagerImpl.get(this.world);
        if (manager == null) {
            return;
        }
        for (int x = x1 >> 4; x <= x2 >> 4; x++) {
            for (int y = Math.max(y1 >> 4, 0); y <= Math.min(y2 >> 4, 15); y++) {
                for (int z = z1 >> 4; z <= z2 >> 4; z++) {
                    manager.onLightUpdate(SectionPos.asLong(x, y, z), EnumSkyBlock.SKY);
                }
            }
        }
    }

    @Override
    public void notifyBlockUpdate(World world, BlockPos pos, IBlockState before, IBlockState after, int flags) {}

    @Override
    public void notifyLightSet(BlockPos pos) {}

    @Override
    public void sendBlockBreakProgress(int breakerId, BlockPos pos, int progress) {}

    @Override
    public void playSoundToAllNearExcept(@Nullable EntityPlayer player, SoundEvent sound, SoundCategory category,
                                         double x, double y, double z, float volume, float pitch) {}

    @Override
    public void playRecord(SoundEvent sound, BlockPos pos) {}

    @Override
    public void spawnParticle(int id, boolean ignoreRange, double x, double y, double z, double xSpeed,
                              double ySpeed, double zSpeed, int... parameters) {}

    @Override
    public void spawnParticle(int id, boolean ignoreRange, boolean minimal, double x, double y, double z,
                              double xSpeed, double ySpeed, double zSpeed, int... parameters) {}

    @Override
    public void onEntityAdded(Entity entity) {}

    @Override
    public void onEntityRemoved(Entity entity) {}

    @Override
    public void broadcastSound(int soundID, BlockPos pos, int data) {}

    @Override
    public void playEvent(EntityPlayer player, int type, BlockPos pos, int data) {}
}
