/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.logistics.funnel;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.belt.BeltHelper;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.utility.BlockFace;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Drives both funnel shapes. What it does each tick comes from the block state and from whether
 * the funnel is powered.
 */
public class FunnelBlockEntity extends SmartBlockEntity {

    private FilteringBehaviour filtering;

    private InvManipulationBehaviour invManipulation;

    private int extractionCooldown;

    /** The entity the last extraction dropped, while it is still in the way. */
    private Entity lastObserved;

    public final LerpedFloat flap = LerpedFloat.linear()
        .startWithValue(0.25F)
        .chase(0, 0.05F, LerpedFloat.Chaser.EXP);

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.invManipulation = new InvManipulationBehaviour(this, (world, pos, state) -> {
            EnumFacing facing = AbstractFunnelBlock.getFunnelFacing(state);
            return new BlockFace(pos, facing == null ? EnumFacing.UP : facing.getOpposite());
        });
        behaviours.add(this.invManipulation);
        behaviours.add(this.filtering = new FilteringBehaviour(this)
            .onlyActiveWhen(this::supportsFiltering));
    }

    private boolean supportsFiltering() {
        Block block = this.getBlockState().getBlock();
        return block == AllBlocks.BRASS_FUNNEL.get() || block == AllBlocks.BRASS_BELT_FUNNEL.get();
    }

    private boolean supportsAmountOnFilter() {
        IBlockState state = this.getBlockState();
        if (state.getBlock() instanceof BeltFunnelBlock) {
            return state.getValue(BeltFunnelBlock.SHAPE) == BeltFunnelBlock.Shape.PUSHING
                || BeltHelper.getSegmentBE(this.world, this.pos.down()) != null;
        }
        return state.getBlock() instanceof FunnelBlock && state.getValue(FunnelBlock.EXTRACTING);
    }

    public int getAmountToExtract() {
        if (!this.supportsAmountOnFilter()) {
            return 64;
        }
        return this.filtering.isActive() ? this.filtering.getAmount() : 1;
    }

    public ExtractionCountMode getModeToExtract() {
        return !this.supportsAmountOnFilter() || !this.filtering.isActive()
            || this.filtering.isUpTo() ? ExtractionCountMode.UPTO : ExtractionCountMode.EXACTLY;
    }

    /** The wall and belt shapes are different blocks that share one block entity. */
    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState,
                                 IBlockState newState) {
        return !AbstractFunnelBlock.isFunnel(oldState) || !AbstractFunnelBlock.isFunnel(newState);
    }

    public Mode determineCurrentMode() {
        IBlockState state = this.getBlockState();
        if (!AbstractFunnelBlock.isFunnel(state)) {
            return Mode.INVALID;
        }
        if (this.world.isBlockPowered(this.pos)) {
            return Mode.PAUSED;
        }
        if (state.getBlock() instanceof BeltFunnelBlock) {
            BeltFunnelBlock.Shape shape = state.getValue(BeltFunnelBlock.SHAPE);
            if (shape == BeltFunnelBlock.Shape.PUSHING) {
                return Mode.PUSHING_TO_BELT;
            }
            if (shape == BeltFunnelBlock.Shape.PULLING) {
                return Mode.TAKING_FROM_BELT;
            }
            BeltBlockEntity belt = BeltHelper.getSegmentBE(this.world, this.pos.down());
            if (belt == null) {
                return Mode.INVALID;
            }
            return belt.getMovementFacing()
                == state.getValue(BeltFunnelBlock.HORIZONTAL_FACING)
                ? Mode.PUSHING_TO_BELT : Mode.TAKING_FROM_BELT;
        }
        if (state.getBlock() instanceof FunnelBlock) {
            return state.getValue(FunnelBlock.EXTRACTING) ? Mode.EXTRACT : Mode.COLLECT;
        }
        return Mode.INVALID;
    }

    @Override
    public void tick() {
        super.tick();
        this.flap.tickChaser();
        if (this.world.isRemote) {
            return;
        }

        Mode mode = this.determineCurrentMode();
        if (mode == Mode.PAUSED) {
            this.extractionCooldown = 0;
            return;
        }
        if (mode == Mode.TAKING_FROM_BELT || mode == Mode.COLLECT || mode == Mode.INVALID) {
            return;
        }
        if (this.extractionCooldown > 0) {
            this.extractionCooldown--;
            return;
        }
        if (mode == Mode.PUSHING_TO_BELT) {
            this.activateExtractingBeltFunnel();
        } else {
            this.activateExtractor();
        }
    }

    private void activateExtractor() {
        EnumFacing facing = AbstractFunnelBlock.getFunnelFacing(this.getBlockState());
        if (facing == null) {
            return;
        }

        // Items already dropped in front block the funnel until they move on.
        if (this.lastObserved != null && !this.lastObserved.isDead) {
            if (this.lastObserved.getEntityBoundingBox().intersects(this.overflowArea(facing))) {
                return;
            }
            this.lastObserved = null;
        }

        int amount = this.getAmountToExtract();
        ExtractionCountMode mode = this.getModeToExtract();
        ItemStack stack = this.invManipulation.simulate().extract(mode, amount);
        if (stack.isEmpty()) {
            return;
        }
        for (Entity entity
            : this.world.getEntitiesWithinAABB(EntityItem.class, this.overflowArea(facing))) {
            this.lastObserved = entity;
            return;
        }

        stack = this.invManipulation.extract(mode, amount);
        if (stack.isEmpty()) {
            return;
        }
        this.flap(false);
        this.onTransfer(stack);

        boolean vertical = facing.getAxis().isVertical();
        boolean up = facing == EnumFacing.UP;
        Vec3d outputPos = VecHelper.getCenterOf(this.pos)
            .add(new Vec3d(facing.getDirectionVec()).scale(vertical ? up ? 0.15 : 0.5 : 0.25));
        if (!vertical) {
            outputPos = outputPos.subtract(0, 0.45, 0);
        }

        EntityItem item =
            new EntityItem(this.world, outputPos.x, outputPos.y, outputPos.z, stack.copy());
        item.setDefaultPickupDelay();
        item.motionX = 0;
        item.motionY = up ? 4 / 16.0 : 0;
        item.motionZ = 0;
        this.world.spawnEntity(item);
        this.lastObserved = item;
        this.extractionCooldown = LogisticsConfig.DEFAULT_EXTRACTION_TIMER;
    }

    private AxisAlignedBB overflowArea(EnumFacing facing) {
        AxisAlignedBB area = new AxisAlignedBB(this.pos);
        return facing == EnumFacing.UP ? area : area.expand(0, -1, 0);
    }

    private void activateExtractingBeltFunnel() {
        EnumFacing facing = this.getBlockState().getValue(BeltFunnelBlock.HORIZONTAL_FACING);
        DirectBeltInputBehaviour input =
            BlockEntityBehaviour.get(this.world, this.pos.down(), DirectBeltInputBehaviour.TYPE);
        if (input == null || !input.canInsertFromSide(facing) || input.isOccupied(facing)) {
            return;
        }
        int amount = this.getAmountToExtract();
        ItemStack stack = this.invManipulation.extract(this.getModeToExtract(), amount,
            candidate -> input.handleInsertion(ItemHandlerHelper.copyStackWithSize(candidate,
                Math.min(candidate.getCount(), amount)), facing, true).isEmpty());
        if (stack.isEmpty()) {
            return;
        }
        this.flap(false);
        this.onTransfer(stack);
        input.handleInsertion(stack, facing, false);
        this.extractionCooldown = LogisticsConfig.DEFAULT_EXTRACTION_TIMER;
    }

    public void flap(boolean inward) {
        if (!this.world.isRemote) {
            PromptNetwork.sendToClientsTracking(this.world, this.pos,
                new FunnelFlapPacket(this.pos, inward));
            return;
        }
        this.flap.setValue(inward ? -1 : 1);
        this.playFlapSound(SoundEvents.ENTITY_ITEMFRAME_ROTATE_ITEM, 0.125F, 1.5F);
        this.playFlapSound(SoundEvents.BLOCK_CLOTH_BREAK, 0.0425F, 0.75F);
    }

    private void playFlapSound(SoundEvent sound, float volume, float pitch) {
        this.world.playSound(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5,
            sound, SoundCategory.BLOCKS, volume, pitch, true);
    }

    public void onTransfer(ItemStack stack) {
        this.markDirty();
    }

    public boolean hasFlap() {
        EnumFacing facing = AbstractFunnelBlock.getFunnelFacing(this.getBlockState());
        return facing != null && facing.getAxis().isHorizontal();
    }

    /** How far the flaps sit from the block's own face, which the two shapes differ on. */
    public float getFlapOffset() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof BeltFunnelBlock)) {
            return -1 / 16.0F;
        }
        return switch (state.getValue(BeltFunnelBlock.SHAPE)) {
            case EXTENDED -> 8 / 16.0F;
            case PULLING, PUSHING -> -2 / 16.0F;
            default -> 0.0F;
        };
    }

    @Nullable
    public FilteringBehaviour getFiltering() {
        return this.filtering;
    }

    public enum Mode {
        INVALID, PAUSED, COLLECT, PUSHING_TO_BELT, TAKING_FROM_BELT, EXTRACT
    }
}
