/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleDigging;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IWorldEventListener;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.foundation.block.IMultiPosDestruction;

/** Cracks across every cell of a belt, track curve or water wheel, and fewer break particles. */
@SideOnly(Side.CLIENT)
public final class DestroyEffects implements IWorldEventListener {

    /** The extra cells each breaker cracks, under the made up breaker ids the renderer knows them by. */
    private final Int2ObjectMap<List<Extra>> cracked = new Int2ObjectOpenHashMap<>();

    /** Real breaker ids are entity ids, which are positive. */
    private int nextId = -1;

    private record Extra(int id, BlockPos pos) {}

    @Override
    public void sendBlockBreakProgress(int breakerId, BlockPos pos, int progress) {
        Minecraft mc = Minecraft.getMinecraft();
        List<Extra> previous = this.cracked.remove(breakerId);
        if (previous != null) {
            for (Extra extra : previous) {
                mc.renderGlobal.sendBlockBreakProgress(extra.id, extra.pos, -1);
            }
        }
        if (progress < 0 || progress >= 10) {
            return;
        }
        IBlockState state = mc.world.getBlockState(pos);
        if (!(state.getBlock() instanceof IMultiPosDestruction block)) {
            return;
        }
        List<Extra> extras = new ArrayList<>();
        for (BlockPos other : block.getExtraDestructionPositions(mc.world, pos, state)) {
            if (!other.equals(pos)) {
                Extra extra = new Extra(this.nextId--, other);
                extras.add(extra);
                mc.renderGlobal.sendBlockBreakProgress(extra.id, extra.pos, progress);
            }
        }
        this.cracked.put(breakerId, extras);
    }

    /** As many particles for the whole block as vanilla spends on one of its boxes. */
    public static boolean addDestroyParticles(World world, BlockPos pos, ParticleManager manager) {
        IBlockState state = world.getBlockState(pos).getActualState(world, pos);
        List<AxisAlignedBB> boxes = new ArrayList<>();
        state.addCollisionBoxToList(world, pos, new AxisAlignedBB(pos).grow(1), boxes, null, true);
        if (boxes.isEmpty()) {
            boxes.add(state.getBoundingBox(world, pos).offset(pos));
        }
        double chance = 1.0D / boxes.size();
        for (AxisAlignedBB box : boxes) {
            double width = box.maxX - box.minX;
            double height = box.maxY - box.minY;
            double length = box.maxZ - box.minZ;
            int xParts = Math.max(2, MathHelper.ceil(Math.min(1, width) * 4));
            int yParts = Math.max(2, MathHelper.ceil(Math.min(1, height) * 4));
            int zParts = Math.max(2, MathHelper.ceil(Math.min(1, length) * 4));
            for (int x = 0; x < xParts; x++) {
                for (int y = 0; y < yParts; y++) {
                    for (int z = 0; z < zParts; z++) {
                        if (world.rand.nextDouble() > chance) {
                            continue;
                        }
                        double dx = (x + 0.5D) / xParts;
                        double dy = (y + 0.5D) / yParts;
                        double dz = (z + 0.5D) / zParts;
                        Particle particle = new ParticleDigging.Factory().createParticle(0, world,
                            box.minX + dx * width, box.minY + dy * height, box.minZ + dz * length,
                            dx - 0.5D, dy - 0.5D, dz - 0.5D, Block.getStateId(state));
                        manager.addEffect(((ParticleDigging) particle).setBlockPos(pos));
                    }
                }
            }
        }
        return true;
    }

    @Override
    public void notifyBlockUpdate(World world, BlockPos pos, IBlockState before, IBlockState after, int flags) {}

    @Override
    public void notifyLightSet(BlockPos pos) {}

    @Override
    public void markBlockRangeForRenderUpdate(int x1, int y1, int z1, int x2, int y2, int z2) {}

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
    public void broadcastSound(int soundId, BlockPos pos, int data) {}

    @Override
    public void playEvent(EntityPlayer player, int type, BlockPos pos, int data) {}
}
