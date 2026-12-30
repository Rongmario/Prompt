/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.mechanicalArm;

import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraft.util.math.AxisAlignedBB;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlockEntity;
import net.minecraft.init.Blocks;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.foundation.item.TooltipHelper;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.EnumFacing;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.INamedIconOptions;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import zone.rong.prompt.foundation.gui.AllIcons;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.TransformableBlockEntity;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;

/**
 * The mechanical arm. It takes items out of the blocks marked as inputs and puts them into the
 * blocks marked as outputs, one at a time.
 */
public class ArmBlockEntity extends KineticBlockEntity implements TransformableBlockEntity {

    public enum Phase {
        SEARCH_INPUTS, MOVE_TO_INPUT, SEARCH_OUTPUTS, MOVE_TO_OUTPUT, DANCING
    }

    public enum SelectionMode implements INamedIconOptions {
        ROUND_ROBIN(AllIcons.I_ARM_ROUND_ROBIN),
        FORCED_ROUND_ROBIN(AllIcons.I_ARM_FORCED_ROUND_ROBIN),
        PREFER_FIRST(AllIcons.I_ARM_PREFER_FIRST);

        private final AllIcons icon;

        SelectionMode(AllIcons icon) {
            this.icon = icon;
        }

        @Override
        public int iconColumn() {
            return this.icon.iconX / AllIcons.ICON_SIZE;
        }

        @Override
        public int iconRow() {
            return this.icon.iconY / AllIcons.ICON_SIZE;
        }

        @Override
        public String getTranslationKey() {
            return "prompt.mechanical_arm.selection_mode." + this.name().toLowerCase(Locale.ROOT);
        }
    }

    public final List<ArmInteractionPoint> inputs = new ArrayList<>();

    public final List<ArmInteractionPoint> outputs = new ArrayList<>();

    public ItemStack heldItem = ItemStack.EMPTY;

    /** Ticks before an empty target list is believed, since the lists arrive after the tile. */
    private int tooltipWarmup = 15;

    public Phase phase = Phase.SEARCH_INPUTS;

    public float chasedPointProgress;

    public int chasedPointIndex = -1;

    public LerpedFloat baseAngle = LerpedFloat.angular();
    public LerpedFloat lowerArmAngle = LerpedFloat.angular();
    public LerpedFloat upperArmAngle = LerpedFloat.angular();
    public LerpedFloat headAngle = LerpedFloat.angular();

    private ArmAngleTarget previousTarget = ArmAngleTarget.NO_TARGET;

    private float previousBaseAngle = ArmAngleTarget.NO_TARGET.baseAngle;

    private int lastInputIndex = -1;

    private int lastOutputIndex = -1;

    private ScrollOptionBehaviour<SelectionMode> selectionMode;

    private boolean goggles;

    /** A powered arm puts down what it holds and takes nothing more. */
    private boolean redstoneLocked;

    public ArmBlockEntity() {
        this.setLazyTickRate(10);
        this.baseAngle.startWithValue(this.previousTarget.baseAngle);
        this.lowerArmAngle.startWithValue(this.previousTarget.lowerArmAngle);
        this.upperArmAngle.startWithValue(this.previousTarget.upperArmAngle);
        this.headAngle.startWithValue(this.previousTarget.headAngle);
    }

    public boolean isOnCeiling() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof ArmBlock && state.getValue(ArmBlock.CEILING);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours,
            AllAdvancements.ARM_BLAZE_BURNER, AllAdvancements.ARM_MANY_TARGETS, AllAdvancements.MECHANICAL_ARM, AllAdvancements.MUSICAL_ARM);
        behaviours.add(this.selectionMode = new ScrollOptionBehaviour<>(SelectionMode.class,
            "prompt.logistics.when_multiple_outputs_available", this,
            new ValueBoxTransform.Sided(8, 3, 15.5) {
                @Override
                public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
                    Vec3d offset = super.getLocalOffset(state, side);
                    return state.getBlock() instanceof ArmBlock && state.getValue(ArmBlock.CEILING)
                        ? offset.add(0, 10 / 16.0, 0) : offset;
                }

                @Override
                public boolean isSideActive(IBlockState state, EnumFacing side) {
                    return side.getAxis().isHorizontal();
                }
            }));
    }

    /** Takes over the targets picked on the arm's item. Those out of reach are dropped. */
    public void setPoints(List<BlockPos> targets, List<Boolean> deposits) {
        this.inputs.clear();
        this.outputs.clear();
        for (int index = 0; index < targets.size(); index++) {
            ArmInteractionPoint point = new ArmInteractionPoint(targets.get(index));
            if (inRange(this.pos, point.pos) && point.isValid(this.world)) {
                (deposits.get(index) ? this.outputs : this.inputs).add(point);
            }
        }
        this.phase = this.heldItem.isEmpty() ? Phase.SEARCH_INPUTS : Phase.SEARCH_OUTPUTS;
        this.chasedPointProgress = 0;
        this.chasedPointIndex = -1;
        this.lastInputIndex = -1;
        this.lastOutputIndex = -1;
        this.markDirty();
        this.sendData();

        if (this.outputs.size() >= 10) {
            this.award(AllAdvancements.ARM_MANY_TARGETS);
        }
        if (Stream.concat(this.inputs.stream(), this.outputs.stream())
            .anyMatch(point -> this.world.getTileEntity(point.pos) instanceof BlazeBurnerBlockEntity)) {
            this.award(AllAdvancements.ARM_BLAZE_BURNER);
        }
    }

    public static boolean inRange(BlockPos arm, BlockPos target) {
        return target.distanceSq(arm)
            < (double) LogisticsConfig.MECHANICAL_ARM_RANGE * LogisticsConfig.MECHANICAL_ARM_RANGE;
    }

    public void putOnGoggles() {
        this.goggles = true;
        this.notifyUpdate();
    }

    public boolean hasGoggles() {
        return this.goggles;
    }

    public SelectionMode getSelectionMode() {
        return this.selectionMode.get();
    }

    public ScrollValueBehaviour selectionModeBehaviour() {
        return this.selectionMode;
    }

    @Override
    public void initialize() {
        super.initialize();
        this.redstoneUpdate();
    }

    @Override
    public void onNeighborChanged(BlockPos neighborPos) {
        super.onNeighborChanged(neighborPos);
        this.redstoneUpdate();
    }

    private void redstoneUpdate() {
        this.redstoneLocked = !this.world.isRemote && this.world.isBlockPowered(this.pos);
    }

    @Override
    public void transform(TileEntity blockEntity, StructureTransform transform) {
        for (List<ArmInteractionPoint> points : List.of(this.inputs, this.outputs)) {
            points.replaceAll(point -> new ArmInteractionPoint(
                this.pos.add(transform.applyWithoutOffset(point.pos.subtract(this.pos)))));
        }
        this.markDirty();
        this.sendData();
    }

    @Override
    public boolean addToTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        if (super.addToTooltip(tooltip, sneaking)) {
            return true;
        }
        if (sneaking || this.tooltipWarmup > 0 || !this.inputs.isEmpty() || !this.outputs.isEmpty()) {
            return false;
        }
        TooltipHelper.addHint(tooltip, "hint.mechanical_arm_no_targets");
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tooltipWarmup > 0) {
            this.tooltipWarmup--;
        }
        boolean targetReached = this.tickMovementProgress();

        if (!this.world.isRemote && this.phase == Phase.MOVE_TO_INPUT) {
            ArmInteractionPoint point = this.getTargetedInteractionPoint();
            if (point != null) {
                point.keepAlive(this.world);
            }
        }
        if (this.chasedPointProgress < 1 || this.world.isRemote) {
            return;
        }
        if (this.phase == Phase.MOVE_TO_INPUT) {
            this.collectItem();
        } else if (this.phase == Phase.MOVE_TO_OUTPUT) {
            this.depositItem();
        } else if (this.phase == Phase.SEARCH_INPUTS || this.phase == Phase.DANCING) {
            this.searchForItem();
        }
        if (targetReached) {
            this.lazyTick();
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.world.isRemote || this.chasedPointProgress < 0.5F) {
            return;
        }
        if (this.phase == Phase.SEARCH_INPUTS || this.phase == Phase.DANCING) {
            this.checkForMusic();
        }
        if (this.phase == Phase.SEARCH_OUTPUTS) {
            this.searchForDestination();
        }
    }

    private void checkForMusic() {
        boolean music = Stream.concat(this.inputs.stream(), this.outputs.stream())
            .anyMatch(point -> point.isPlayingRecord(this.world));
        if (music != (this.phase == Phase.DANCING)) {
            this.phase = music ? Phase.DANCING : Phase.SEARCH_INPUTS;
            this.markDirty();
            this.sendData();
        }
    }

    /** Moves the claw along, and on the client turns that into joint angles. */
    private boolean tickMovementProgress() {
        boolean targetReachedPreviously = this.chasedPointProgress >= 1;
        this.chasedPointProgress += Math.min(256, Math.abs(this.getSpeed())) / 1024.0F;
        if (this.chasedPointProgress > 1) {
            this.chasedPointProgress = 1;
        }
        if (!this.world.isRemote) {
            return !targetReachedPreviously && this.chasedPointProgress >= 1;
        }

        ArmInteractionPoint targeted = this.getTargetedInteractionPoint();
        ArmAngleTarget previous = this.previousTarget;
        ArmAngleTarget target = targeted == null ? ArmAngleTarget.NO_TARGET
            : targeted.getTargetAngles(this.world, this.pos, this.isOnCeiling());

        this.baseAngle.setValue(AngleHelper.angleLerp(this.chasedPointProgress,
            this.previousBaseAngle,
            target == ArmAngleTarget.NO_TARGET ? this.previousBaseAngle : target.baseAngle));

        if (this.chasedPointProgress < 0.5F) {
            target = ArmAngleTarget.NO_TARGET;
        } else {
            previous = ArmAngleTarget.NO_TARGET;
        }
        float progress = this.chasedPointProgress == 1 ? 1
            : (this.chasedPointProgress % 0.5F) * 2;

        this.lowerArmAngle.setValue(
            progress * target.lowerArmAngle + (1 - progress) * previous.lowerArmAngle);
        this.upperArmAngle.setValue(
            progress * target.upperArmAngle + (1 - progress) * previous.upperArmAngle);
        this.headAngle.setValue(AngleHelper.angleLerp(progress, previous.headAngle % 360,
            target.headAngle % 360));
        return false;
    }

    @Nullable
    private ArmInteractionPoint getTargetedInteractionPoint() {
        if (this.chasedPointIndex == -1) {
            return null;
        }
        if (this.phase == Phase.MOVE_TO_INPUT && this.chasedPointIndex < this.inputs.size()) {
            return this.inputs.get(this.chasedPointIndex);
        }
        if (this.phase == Phase.MOVE_TO_OUTPUT && this.chasedPointIndex < this.outputs.size()) {
            return this.outputs.get(this.chasedPointIndex);
        }
        return null;
    }

    /** Looks for an input holding something an output would take. */
    private void searchForItem() {
        if (this.redstoneLocked) {
            return;
        }
        SelectionMode mode = this.getSelectionMode();
        boolean found = false;
        for (int index = this.firstIndex(mode, this.lastInputIndex);
             !found && index < this.scanEnd(mode, this.lastInputIndex, this.inputs.size()); index++) {
            ArmInteractionPoint point = this.inputs.get(index);
            if (!point.isValid(this.world)) {
                continue;
            }
            for (int slot = 0; slot < point.getSlotCount(this.world); slot++) {
                if (this.getDistributableAmount(point, slot) != 0) {
                    this.selectIndex(true, index);
                    found = true;
                    break;
                }
            }
        }
        if (!found && mode == SelectionMode.ROUND_ROBIN
            || this.lastInputIndex == this.inputs.size() - 1) {
            this.lastInputIndex = -1;
        }
    }

    private void searchForDestination() {
        ItemStack held = this.heldItem.copy();
        SelectionMode mode = this.getSelectionMode();
        boolean found = false;
        for (int index = this.firstIndex(mode, this.lastOutputIndex);
             !found && index < this.scanEnd(mode, this.lastOutputIndex, this.outputs.size()); index++) {
            ArmInteractionPoint point = this.outputs.get(index);
            if (point.isValid(this.world)
                && point.insert(this.world, held, true).getCount() != held.getCount()) {
                this.selectIndex(false, index);
                found = true;
            }
        }
        if (!found && mode == SelectionMode.ROUND_ROBIN
            || this.lastOutputIndex == this.outputs.size() - 1) {
            this.lastOutputIndex = -1;
        }
    }

    private int firstIndex(SelectionMode mode, int last) {
        return mode == SelectionMode.PREFER_FIRST ? 0 : last + 1;
    }

    /** Forced round robin waits for the next target and looks no further. */
    private int scanEnd(SelectionMode mode, int last, int size) {
        return mode == SelectionMode.FORCED_ROUND_ROBIN ? Math.min(last + 2, size) : size;
    }

    private void selectIndex(boolean input, int index) {
        this.phase = input ? Phase.MOVE_TO_INPUT : Phase.MOVE_TO_OUTPUT;
        this.chasedPointIndex = index;
        this.chasedPointProgress = 0;
        if (input) {
            this.lastInputIndex = index;
        } else {
            this.lastOutputIndex = index;
        }
        this.markDirty();
        this.sendData();
    }

    /** How much of a slot's contents an output would actually accept. */
    private int getDistributableAmount(ArmInteractionPoint point, int slot) {
        ItemStack stack = point.extract(this.world, slot, 64, true);
        if (stack.isEmpty()) {
            return 0;
        }
        ItemStack remainder = this.simulateInsertion(stack);
        return stack.getCount() - remainder.getCount();
    }

    private ItemStack simulateInsertion(ItemStack stack) {
        ItemStack remainder = stack;
        for (ArmInteractionPoint point : this.outputs) {
            if (point.isValid(this.world)) {
                remainder = point.insert(this.world, remainder, true);
            }
            if (remainder.isEmpty()) {
                break;
            }
        }
        return remainder;
    }

    private void collectItem() {
        ArmInteractionPoint point = this.getTargetedInteractionPoint();
        if (point != null && point.isValid(this.world)) {
            for (int slot = 0; slot < point.getSlotCount(this.world); slot++) {
                int amount = this.getDistributableAmount(point, slot);
                if (amount == 0) {
                    continue;
                }
                this.heldItem = point.extract(this.world, slot, amount, false);
                this.world.playSound(null, this.pos, SoundEvents.ENTITY_ITEM_PICKUP,
                    SoundCategory.BLOCKS, 0.125F, 0.5F + this.world.rand.nextFloat() * 0.25F);
                this.phase = Phase.SEARCH_OUTPUTS;
                this.chasedPointProgress = 0;
                this.chasedPointIndex = -1;
                this.markDirty();
                this.sendData();
                return;
            }
        }
        this.phase = Phase.SEARCH_INPUTS;
        this.chasedPointProgress = 0;
        this.chasedPointIndex = -1;
        this.sendData();
    }

    private void depositItem() {
        ArmInteractionPoint point = this.getTargetedInteractionPoint();
        if (point != null && point.isValid(this.world)) {
            this.heldItem = point.insert(this.world, this.heldItem.copy(), false);
            if (this.heldItem.isEmpty() && this.world.getBlockState(point.pos).getBlock() == Blocks.JUKEBOX) {
                this.award(AllAdvancements.MUSICAL_ARM);
            }
            this.award(AllAdvancements.MECHANICAL_ARM);
        }
        this.phase = this.heldItem.isEmpty() ? Phase.SEARCH_INPUTS : Phase.SEARCH_OUTPUTS;
        this.chasedPointProgress = 0;
        this.chasedPointIndex = -1;
        this.markDirty();
        this.sendData();
    }

    @Override
    public void destroy() {
        super.destroy();
        if (!this.heldItem.isEmpty()) {
            InventoryHelper.spawnItemStack(this.world, this.pos.getX() + 0.5,
                this.pos.getY() + 0.5, this.pos.getZ() + 0.5, this.heldItem);
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean("Goggles", this.goggles);
        tag.setTag("HeldItem", this.heldItem.writeToNBT(new NBTTagCompound()));
        tag.setString("Phase", this.phase.name());
        tag.setFloat("Progress", this.chasedPointProgress);
        tag.setInteger("TargetPointIndex", this.chasedPointIndex);
        tag.setTag("Inputs", this.writePoints(this.inputs));
        tag.setTag("Outputs", this.writePoints(this.outputs));
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.goggles = tag.getBoolean("Goggles");
        this.heldItem = new ItemStack(tag.getCompoundTag("HeldItem"));
        this.phase = Phase.SEARCH_INPUTS;
        for (Phase phase : Phase.values()) {
            if (phase.name().equals(tag.getString("Phase"))) {
                this.phase = phase;
            }
        }
        float progress = MathHelper.clamp(tag.getFloat("Progress"), 0, 1);
        int index = tag.getInteger("TargetPointIndex");
        this.readPoints(tag.getTagList("Inputs", 10), this.inputs);
        this.readPoints(tag.getTagList("Outputs", 10), this.outputs);

        if (clientPacket && (index != this.chasedPointIndex || progress < this.chasedPointProgress)) {
            ArmInteractionPoint previous = this.getTargetedInteractionPoint();
            this.previousTarget = previous == null ? ArmAngleTarget.NO_TARGET
                : previous.getTargetAngles(this.world, this.pos, this.isOnCeiling());
            this.previousBaseAngle = this.baseAngle.getValue();
        }
        this.chasedPointProgress = progress;
        this.chasedPointIndex = index;
    }

    private NBTTagList writePoints(List<ArmInteractionPoint> points) {
        NBTTagList list = new NBTTagList();
        for (ArmInteractionPoint point : points) {
            list.appendTag(point.write(this.pos));
        }
        return list;
    }

    private void readPoints(NBTTagList list, List<ArmInteractionPoint> points) {
        points.clear();
        for (int index = 0; index < list.tagCount(); index++) {
            points.add(ArmInteractionPoint.read(list.getCompoundTagAt(index), this.pos));
        }
    }

    // The renderer's culling asks many times a frame.
    private BlockPos renderBoundsPos;
    private AxisAlignedBB renderBounds;

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        if (this.renderBoundsPos != this.pos) {
            this.renderBoundsPos = this.pos;
            this.renderBounds = new AxisAlignedBB(this.pos).grow(3);
        }
        return this.renderBounds;
    }
}
