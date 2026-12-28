/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.funnel;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import org.apache.commons.lang3.mutable.MutableBoolean;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.VersionedInventoryTrackerBehaviour;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.logistics.box.PackageEntity;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlock;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlockEntity;
import zone.rong.prompt.content.logistics.filter.FilterSlots;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllSoundEvents;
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

    private VersionedInventoryTrackerBehaviour versions;

    private int extractionCooldown;

    /** The entity the last extraction dropped, while it is still in the way. */
    private Entity lastObserved;

    public final LerpedFloat flap = LerpedFloat.linear()
        .startWithValue(0.25F)
        .chase(0, 0.05F, LerpedFloat.Chaser.EXP);

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.FUNNEL);
        this.invManipulation = new InvManipulationBehaviour(this, (world, pos, state) -> {
            EnumFacing facing = AbstractFunnelBlock.getFunnelFacing(state);
            return new BlockFace(pos, facing == null ? EnumFacing.UP : facing.getOpposite());
        });
        behaviours.add(this.invManipulation);
        behaviours.add(this.versions = new VersionedInventoryTrackerBehaviour(this));
        behaviours.add(this.filtering = new FilteringBehaviour(this, FilterSlots.funnel())
            .withCallback(stack -> this.versions.reset())
            .showCountWhen(this::supportsAmountOnFilter)
            .onlyActiveWhen(this::supportsFiltering));
        // A funnel lying on its back takes what a machine throws down into it.
        behaviours.add(new DirectBeltInputBehaviour(this)
            .onlyInsertWhen(side -> this.collectsUpward())
            .setInsertionHandler((transported, side, simulate) ->
                this.collectsUpward() && !this.world.isBlockPowered(this.pos)
                    ? AbstractFunnelBlock.tryInsert(this.world, this.pos, transported.stack, simulate)
                    : transported.stack));
    }

    private boolean collectsUpward() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof FunnelBlock && !state.getValue(FunnelBlock.EXTRACTING)
            && state.getValue(FunnelBlock.FACING) == EnumFacing.UP;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("TransferCooldown", this.extractionCooldown);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.extractionCooldown = tag.getInteger("TransferCooldown");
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
        if (this.versions.stillWaiting(this.invManipulation.getInventory())) {
            return;
        }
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
            this.versions.awaitNewVersion(this.invManipulation.getInventory());
            return;
        }
        for (Entity entity : this.world.getEntitiesWithinAABB(Entity.class, this.overflowArea(facing))) {
            if (entity instanceof EntityItem || entity instanceof PackageEntity) {
                this.lastObserved = entity;
                return;
            }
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
        if (this.versions.stillWaiting(this.invManipulation.getInventory())) {
            return;
        }
        EnumFacing facing = this.getBlockState().getValue(BeltFunnelBlock.HORIZONTAL_FACING);
        DirectBeltInputBehaviour input =
            BlockEntityBehaviour.get(this.world, this.pos.down(), DirectBeltInputBehaviour.TYPE);
        if (input == null || !input.canInsertFromSide(facing) || input.isOccupied(facing)) {
            return;
        }
        int amount = this.getAmountToExtract();
        MutableBoolean denied = new MutableBoolean();
        ItemStack stack = this.invManipulation.extract(this.getModeToExtract(), amount, candidate -> {
            boolean accepted = input.handleInsertion(ItemHandlerHelper.copyStackWithSize(candidate,
                Math.min(candidate.getCount(), amount)), facing, true).isEmpty();
            if (!accepted) {
                denied.setTrue();
            }
            return accepted;
        });
        if (stack.isEmpty()) {
            // A full belt is no reason to stop watching the inventory.
            if (denied.isFalse()) {
                this.versions.awaitNewVersion(this.invManipulation.getInventory());
            }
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
        AllSoundEvents.FUNNEL_FLAP.playAt(this.world, this.pos, 1.0F, 1.0F, true);
    }

    public void onTransfer(ItemStack stack) {
        this.markDirty();
        this.award(AllAdvancements.FUNNEL);
        for (EnumFacing side : EnumFacing.VALUES) {
            BlockPos beside = this.pos.offset(side);
            if (this.world.getTileEntity(beside) instanceof SmartObserverBlockEntity observer
                && SmartObserverBlock.getTargetDirection(this.world.getBlockState(beside))
                    == side.getOpposite()) {
                observer.onFunnelTransfer(stack);
            }
        }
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
