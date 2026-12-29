/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import zone.rong.prompt.content.trains.entity.CarriageContraption;
import zone.rong.prompt.content.contraptions.mounted.MountedContraption;
import zone.rong.prompt.content.contraptions.OrientedContraptionEntity;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.BlockFalling;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;

/**
 * An actor that chews through whatever it reaches, in the same ten steps of visible progress a
 * standing {@link BlockBreakingKineticBlockEntity} uses.
 *
 * <p>The structure stalls while a block is being broken, because the actor has to stay over it.
 * Progress lives in the context's data, so a reload picks the same block back up.
 */
public class BlockBreakingMovementBehaviour implements MovementBehaviour {

    @Override
    public void startMoving(MovementContext context) {
        if (context.world.isRemote) {
            return;
        }
        context.data.setInteger("BreakerId", BlockBreakingKineticBlockEntity.nextBreakerId());
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        World world = context.world;
        IBlockState visited = world.getBlockState(pos);

        if (!visited.isNormalCube()) {
            this.damageEntities(context, pos, world);
        }
        if (world.isRemote || !this.canBreak(world, pos, visited)) {
            return;
        }

        context.data.setTag("BreakingPos", NBTUtil.createPosTag(pos));
        context.stall = true;
    }

    /**
     * Anything standing in the way is hurt and thrown clear, so a moving drill is not a free ride.
     */
    public void damageEntities(MovementContext context, BlockPos pos, World world) {
        if (context.contraption.entity instanceof OrientedContraptionEntity oriented && oriented.nonDamageTicks > 0) {
            return;
        }
        DamageSource damageSource = this.getDamageSource();
        if (damageSource == null && !this.throwsEntities()) {
            return;
        }

        List<Entity> entities = world.getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(pos));
        for (Entity entity : entities) {
            if (entity instanceof EntityItem || entity instanceof AbstractContraptionEntity) {
                continue;
            }
            if (context.contraption.entity != null
                && entity.isRidingSameEntity(context.contraption.entity)) {
                continue;
            }

            if (damageSource != null && !world.isRemote) {
                float damage = (float) MathHelper.clamp(
                    6 * Math.pow(context.relativeMotion.length(), 0.4) + 1, 2, 10);
                entity.attackEntityFrom(damageSource, damage);
            }
            // Players are thrown by their own client, everything else by the server, because each
            // side owns the motion it will actually apply.
            if (this.throwsEntities() && world.isRemote == entity instanceof EntityPlayer) {
                this.throwEntity(context, entity);
            }
        }
    }

    protected void throwEntity(MovementContext context, Entity entity) {
        Vec3d boost = context.motion.add(0, context.motion.length() / 4.0F, 0);
        double maxBoost = 4;
        if (boost.length() > maxBoost) {
            boost = boost.subtract(boost.normalize().scale(boost.length() - maxBoost));
        }
        entity.motionX += boost.x;
        entity.motionY += boost.y;
        entity.motionZ += boost.z;
        entity.velocityChanged = true;
    }

    /** Null for a breaker that only grinds blocks. */
    protected @Nullable DamageSource getDamageSource() {
        return null;
    }

    protected boolean throwsEntities() {
        return this.getDamageSource() != null;
    }

    @Override
    public void cancelStall(MovementContext context) {
        MovementBehaviour.super.cancelStall(context);
        if (context.world.isRemote || !context.data.hasKey("BreakingPos")) {
            return;
        }

        BlockPos breakingPos = NBTUtil.getPosFromTag(context.data.getCompoundTag("BreakingPos"));
        int id = context.data.getInteger("BreakerId");
        this.clearProgress(context);
        context.world.sendBlockBreakProgress(id, breakingPos, -1);
    }

    @Override
    public void stopMoving(MovementContext context) {
        this.cancelStall(context);
    }

    @Override
    public void tick(MovementContext context) {
        this.tickBreaker(context);

        NBTTagCompound data = context.data;
        if (!data.hasKey("WaitingTicks")) {
            return;
        }

        int waitingTicks = data.getInteger("WaitingTicks");
        if (waitingTicks-- > 0) {
            data.setInteger("WaitingTicks", waitingTicks);
            context.stall = true;
            return;
        }

        BlockPos pos = NBTUtil.getPosFromTag(data.getCompoundTag("LastPos"));
        data.removeTag("WaitingTicks");
        data.removeTag("LastPos");
        context.stall = false;
        this.visitNewPosition(context, pos);
    }

    public void tickBreaker(MovementContext context) {
        NBTTagCompound data = context.data;
        if (context.world.isRemote) {
            return;
        }
        if (!data.hasKey("BreakingPos") || context.relativeMotion.equals(Vec3d.ZERO)) {
            context.stall = false;
            return;
        }

        int ticksUntilNextProgress = data.getInteger("TicksUntilNextProgress");
        if (ticksUntilNextProgress-- > 0) {
            data.setInteger("TicksUntilNextProgress", ticksUntilNextProgress);
            return;
        }

        World world = context.world;
        BlockPos breakingPos = NBTUtil.getPosFromTag(data.getCompoundTag("BreakingPos"));
        int id = data.getInteger("BreakerId");
        int destroyProgress = data.getInteger("Progress");
        IBlockState stateToBreak = world.getBlockState(breakingPos);

        if (!this.canBreak(world, breakingPos, stateToBreak)) {
            if (destroyProgress != 0) {
                this.clearProgress(context);
                world.sendBlockBreakProgress(id, breakingPos, -1);
            }
            context.stall = false;
            return;
        }

        float hardness = stateToBreak.getBlock().getBlockHardness(stateToBreak, world, breakingPos);
        float breakSpeed = this.getBlockBreakingSpeed(context);
        destroyProgress += MathHelper.clamp((int) (breakSpeed / hardness), 1, 10 - destroyProgress);
        world.playSound(null, breakingPos,
            stateToBreak.getBlock().getSoundType(stateToBreak, world, breakingPos, null).getHitSound(),
            SoundCategory.NEUTRAL, 0.25F, 1.0F);

        if (destroyProgress < 10) {
            data.setInteger("TicksUntilNextProgress", (int) (hardness / breakSpeed));
            data.setInteger("Progress", destroyProgress);
            world.sendBlockBreakProgress(id, breakingPos, destroyProgress);
            return;
        }

        world.sendBlockBreakProgress(id, breakingPos, -1);

        // A column of sand is broken from the top down, so the rest does not fall into the hole
        // before the actor has moved on.
        BlockPos startPos = breakingPos;
        while (world.getBlockState(breakingPos.up()).getBlock() instanceof BlockFalling) {
            breakingPos = breakingPos.up();
        }
        stateToBreak = world.getBlockState(breakingPos);

        context.stall = false;
        if (this.shouldDestroyStartBlock(stateToBreak)) {
            this.destroyBlock(context, breakingPos, stateToBreak);
        }
        this.onBlockBroken(context, startPos, stateToBreak);
        this.clearProgress(context);
    }

    private void clearProgress(MovementContext context) {
        context.data.removeTag("Progress");
        context.data.removeTag("TicksUntilNextProgress");
        context.data.removeTag("BreakingPos");
    }

    protected void destroyBlock(MovementContext context, BlockPos pos, IBlockState state) {
        this.collectDrops(context, pos, state);
        context.world.setBlockToAir(pos);
    }

    protected float getBlockBreakingSpeed(MovementContext context) {
        // A cart or train rolls on slowly, so its actors have a floor to keep them from holding it up.
        float slowest = context.contraption instanceof CarriageContraption ? 2.0F
            : context.contraption instanceof MountedContraption ? 1.0F : 1 / 128.0F;
        return MathHelper.clamp(Math.abs(context.getAnimationSpeed()) / 500.0F, slowest, 16.0F);
    }

    protected boolean shouldDestroyStartBlock(IBlockState stateToBreak) {
        return true;
    }

    public boolean canBreak(World world, BlockPos breakingPos, IBlockState state) {
        float hardness = state.getBlock().getBlockHardness(state, world, breakingPos);
        return !state.getMaterial().isLiquid() && !world.isAirBlock(breakingPos) && hardness != -1;
    }

    /**
     * A broken falling block leaves whatever was above it in the air, so the actor waits for it to
     * land before deciding what to break next.
     */
    protected void onBlockBroken(MovementContext context, BlockPos pos, IBlockState brokenState) {
        if (!(brokenState.getBlock() instanceof BlockFalling)) {
            return;
        }
        context.data.setInteger("WaitingTicks", 10);
        context.data.setTag("LastPos", NBTUtil.createPosTag(pos));
        context.stall = true;
    }
}
