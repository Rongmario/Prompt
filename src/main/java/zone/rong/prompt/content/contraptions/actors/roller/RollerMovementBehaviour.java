/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.roller;

import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.client.RollerRenderer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.contraptions.pulley.PulleyContraption;
import zone.rong.prompt.content.kinetics.base.BlockBreakingMovementBehaviour;
import zone.rong.prompt.content.trains.track.ITrackBlock;
import zone.rong.prompt.foundation.damageTypes.PromptDamageSources;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/** A moving roller clears what is ahead of it and lays its paving material underneath. */
public class RollerMovementBehaviour extends BlockBreakingMovementBehaviour {

    @Override
    public boolean isActive(MovementContext context) {
        return super.isActive(context) && !(context.contraption instanceof PulleyContraption)
            && VecHelper.isVecPointingTowards(context.relativeMotion,
                context.state.getValue(AttachedActorBlock.FACING));
    }

    @Override
    public Vec3d getActiveAreaOffset(MovementContext context) {
        return new Vec3d(context.state.getValue(AttachedActorBlock.FACING).getDirectionVec())
            .scale(0.45).subtract(0, 2, 0);
    }

    @Override
    protected float getBlockBreakingSpeed(MovementContext context) {
        return MathHelper.clamp(super.getBlockBreakingSpeed(context) * 1.5F, 1 / 128.0F, 16.0F);
    }

    @Override
    public boolean canBreak(World world, BlockPos breakingPos, IBlockState state) {
        for (EnumFacing side : EnumFacing.VALUES) {
            if (isPortal(world.getBlockState(breakingPos.offset(side)))) {
                return false;
            }
        }
        return super.canBreak(world, breakingPos, state)
            && state.getCollisionBoundingBox(world, breakingPos) != null
            && !(state.getBlock() instanceof ITrackBlock);
    }

    private static boolean isPortal(IBlockState state) {
        return state.getBlock() == Blocks.PORTAL || state.getBlock() == Blocks.END_PORTAL;
    }

    @Override
    protected DamageSource getDamageSource() {
        return PromptDamageSources.ROLLER;
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        World world = context.world;
        if (!world.getBlockState(pos).isNormalCube()) {
            this.damageEntities(context, pos, world);
        }
        if (world.isRemote) {
            return;
        }

        BlockPos hardest = null;
        float hardness = -1;
        for (BlockPos target : this.getPositionsToBreak(context, pos)) {
            IBlockState state = world.getBlockState(target);
            float found = state.getBlock().getBlockHardness(state, world, target);
            if (found >= hardness) {
                hardness = found;
                hardest = target;
            }
        }
        if (hardest == null) {
            this.pave(context, pos);
            return;
        }

        context.data.setTag("ReferencePos", NBTUtil.createPosTag(pos));
        context.data.setTag("BreakingPos", NBTUtil.createPosTag(hardest));
        context.stall = true;
    }

    @Override
    protected void onBlockBroken(MovementContext context, BlockPos pos, IBlockState brokenState) {
        super.onBlockBroken(context, pos, brokenState);
        if (!context.data.hasKey("ReferencePos")) {
            return;
        }
        BlockPos reference = NBTUtil.getPosFromTag(context.data.getCompoundTag("ReferencePos"));
        for (BlockPos other : this.getPositionsToBreak(context, reference)) {
            if (!other.equals(pos)) {
                this.destroyBlock(context, other, context.world.getBlockState(other));
            }
        }
        this.pave(context, reference);
        context.data.removeTag("ReferencePos");
    }

    /** Half of what a roller flattens is lost, and all of what a stone tool is needed for. */
    @Override
    protected void destroyBlock(MovementContext context, BlockPos pos, IBlockState state) {
        if (state.getBlock().getHarvestLevel(state) < 1 && context.world.rand.nextBoolean()) {
            this.collectDrops(context, pos, state);
        } else {
            context.world.playEvent(2001, pos, Block.getStateId(state));
        }
        context.world.setBlockToAir(pos);
    }

    private List<BlockPos> getPositionsToBreak(MovementContext context, BlockPos visited) {
        List<BlockPos> positions = new ArrayList<>();
        if (getMode(context) != RollingMode.TUNNEL_PAVE) {
            return positions;
        }

        IBlockState paving = getStateToPaveWith(context);
        // The paved layer itself is only cleared when there is something to lay in its place.
        int start = paving.getBlock() != Blocks.AIR && !this.takeMaterial(context, true).isEmpty() ? 0 : 1;
        Set<BlockPos> columns = TrackProfile.below(context);
        for (BlockPos column : columns != null ? columns : Set.of(visited)) {
            for (int height = start; height <= 2; height++) {
                BlockPos target = column.up(height);
                IBlockState state = context.world.getBlockState(target);
                if ((height != 0 || state != paving) && this.canBreak(context.world, target, state)) {
                    positions.add(target);
                }
            }
        }
        return positions;
    }

    private ItemStack takeMaterial(MovementContext context, boolean simulate) {
        return ItemHelper.extract(context.contraption.getStorage().getItems(),
            context.getFilterFromBE()::test, ExtractionCountMode.UPTO, 1, simulate);
    }

    /** Lays one layer, then waits and comes back for the next while a fill mode has further to go. */
    private void pave(MovementContext context, BlockPos pos) {
        IBlockState paving = getStateToPaveWith(context);
        if (paving.getBlock() == Blocks.AIR) {
            return;
        }
        Set<BlockPos> columns = TrackProfile.below(context);
        if (columns == null) {
            columns = Set.of(pos);
        }
        RollingMode mode = getMode(context);

        for (int depth = 0; depth <= KineticsConfig.ROLLER_FILL_DEPTH; depth++) {
            Set<BlockPos> layer = new LinkedHashSet<>();
            int radius = mode == RollingMode.WIDE_FILL ? (depth + 1) / 2 : 0;
            for (BlockPos column : columns) {
                for (int x = -radius; x <= radius; x++) {
                    for (int z = -radius; z <= radius; z++) {
                        if (Math.abs(x) + Math.abs(z) <= radius) {
                            layer.add(column.add(x, -depth, z));
                        }
                    }
                }
            }

            boolean placed = false;
            boolean blocked = true;
            for (BlockPos target : layer) {
                Fill fill = this.tryFill(context, target, paving);
                placed |= fill == Fill.PLACED;
                blocked &= fill == Fill.BLOCKED;
            }

            // Falling material keeps going down on the same visit.
            if (placed && !(paving.getBlock() instanceof BlockFalling)) {
                context.data.setInteger("WaitingTicks", 2);
                context.data.setTag("LastPos", NBTUtil.createPosTag(pos));
                context.stall = true;
                return;
            }
            if (mode == RollingMode.TUNNEL_PAVE || !placed && blocked && depth > 0) {
                return;
            }
        }
    }

    private Fill tryFill(MovementContext context, BlockPos pos, IBlockState paving) {
        World world = context.world;
        if (!world.isBlockLoaded(pos)) {
            return Fill.BLOCKED;
        }
        IBlockState existing = world.getBlockState(pos);
        if (existing == paving) {
            return Fill.PASSED;
        }
        if (!existing.getBlock().isLeaves(existing, world, pos)
            && !existing.getBlock().isReplaceable(world, pos)
            && (existing.getCollisionBoundingBox(world, pos) != null || isPortal(existing))) {
            return Fill.BLOCKED;
        }
        if (this.takeMaterial(context, false).isEmpty()) {
            return Fill.BLOCKED;
        }
        world.setBlockState(pos, paving);
        return Fill.PLACED;
    }

    static IBlockState getStateToPaveWith(ItemStack stack) {
        if (stack.getItem() instanceof ItemBlock item) {
            return item.getBlock().getStateFromMeta(item.getMetadata(stack.getMetadata()));
        }
        return Blocks.AIR.getDefaultState();
    }

    private static IBlockState getStateToPaveWith(MovementContext context) {
        NBTTagCompound data = context.blockEntityData;
        return getStateToPaveWith(new ItemStack(data.getCompoundTag("Filter")));
    }

    private static RollingMode getMode(MovementContext context) {
        return RollingMode.values()[context.blockEntityData.getInteger("ScrollValue")];
    }

    @Override
    public boolean disableBlockEntityRendering() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInContraption(MovementContext context, ContraptionWorld renderWorld, PoseStack pose,
                                    MultiBufferSource buffer, float partialTick, int packedLight) {
        RollerRenderer.renderInContraption(context, pose, buffer, partialTick, packedLight);
    }

    private enum Fill {
        BLOCKED, PASSED, PLACED
    }
}
