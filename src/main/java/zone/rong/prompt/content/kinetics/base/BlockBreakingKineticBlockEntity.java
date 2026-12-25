/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import java.util.concurrent.atomic.AtomicInteger;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockAir;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

/**
 * A kinetic machine that chews through the block it points at, in ten steps of visible progress.
 *
 * <p>The breaker id is negative and unique per block entity, because vanilla keys break progress
 * by entity id and a positive one would collide with a player's own.
 */
public abstract class BlockBreakingKineticBlockEntity extends KineticBlockEntity {

    private static final AtomicInteger NEXT_BREAKER_ID = new AtomicInteger();

    protected int ticksUntilNextProgress;
    protected int destroyProgress;
    protected @Nullable BlockPos breakingPos;

    private final int breakerId = nextBreakerId();

    protected BlockBreakingKineticBlockEntity() {
        this.setLazyTickRate(20);
    }

    /** Negative and unique, for anything that shows break progress without being a block entity. */
    public static int nextBreakerId() {
        return -NEXT_BREAKER_ID.incrementAndGet();
    }

    protected abstract BlockPos getBreakingPos();

    protected boolean shouldRun() {
        return true;
    }

    public void destroyNextTick() {
        this.ticksUntilNextProgress = 1;
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        if (this.destroyProgress == -1) {
            this.destroyNextTick();
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.ticksUntilNextProgress == -1) {
            this.destroyNextTick();
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (this.world == null || this.world.isRemote || !this.shouldRun() || this.getSpeed() == 0) {
            return;
        }

        this.breakingPos = this.getBreakingPos();

        if (this.ticksUntilNextProgress < 0 || this.ticksUntilNextProgress-- > 0) {
            return;
        }

        IBlockState stateToBreak = this.world.getBlockState(this.breakingPos);
        float hardness = stateToBreak.getBlock().getBlockHardness(stateToBreak, this.world, this.breakingPos);

        if (!this.canBreak(stateToBreak, hardness)) {
            if (this.destroyProgress != 0) {
                this.destroyProgress = 0;
                this.world.sendBlockBreakProgress(this.breakerId, this.breakingPos, -1);
            }
            return;
        }

        float breakSpeed = this.getBreakSpeed();
        this.destroyProgress += MathHelper.clamp((int) (breakSpeed / hardness), 1, 10 - this.destroyProgress);
        this.world.playSound(null, this.pos,
            stateToBreak.getBlock().getSoundType(stateToBreak, this.world, this.breakingPos, null).getHitSound(),
            SoundCategory.BLOCKS, 0.25F, 1.0F);

        if (this.destroyProgress >= 10) {
            this.onBlockBroken(stateToBreak);
            this.destroyProgress = 0;
            this.ticksUntilNextProgress = -1;
            this.world.sendBlockBreakProgress(this.breakerId, this.breakingPos, -1);
            return;
        }

        this.ticksUntilNextProgress = (int) (hardness / breakSpeed);
        this.world.sendBlockBreakProgress(this.breakerId, this.breakingPos, this.destroyProgress);
    }

    public boolean canBreak(IBlockState stateToBreak, float hardness) {
        return !stateToBreak.getMaterial().isLiquid()
            && !(stateToBreak.getBlock() instanceof BlockAir)
            && hardness != -1;
    }

    public void onBlockBroken(IBlockState stateToBreak) {
        stateToBreak.getBlock().dropBlockAsItem(this.world, this.breakingPos, stateToBreak, 0);
        this.world.playEvent(2001, this.breakingPos, Block.getStateId(stateToBreak));
        this.world.setBlockToAir(this.breakingPos);
    }

    protected float getBreakSpeed() {
        return Math.abs(this.getSpeed() / 100.0F);
    }

    @Override
    public void unload() {
        super.unload();
        if (this.world != null && !this.world.isRemote && this.destroyProgress != 0
            && this.breakingPos != null) {
            this.world.sendBlockBreakProgress(this.breakerId, this.breakingPos, -1);
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound result = super.write(tag, clientPacket);
        result.setInteger("Progress", this.destroyProgress);
        result.setInteger("NextTick", this.ticksUntilNextProgress);
        if (this.breakingPos != null) {
            result.setTag("Breaking", NBTUtil.createPosTag(this.breakingPos));
        }
        return result;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.destroyProgress = tag.getInteger("Progress");
        this.ticksUntilNextProgress = tag.getInteger("NextTick");
        this.breakingPos = tag.hasKey("Breaking") ? NBTUtil.getPosFromTag(tag.getCompoundTag("Breaking")) : null;
    }
}
