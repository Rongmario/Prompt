/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.thresholdSwitch;

import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.backport.text.MutableComponent;
import org.jspecify.annotations.Nullable;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.TankManipulationBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.VersionedInventoryTrackerBehaviour;
import zone.rong.prompt.content.logistics.filter.FilterSlots;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlock;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import zone.rong.prompt.foundation.utility.BlockFace;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * How full the watched inventory or tank is, or how far the watched machine has got, and the two
 * thresholds the switch flips between. Fluids are counted in millibuckets.
 */
public class ThresholdSwitchBlockEntity extends SmartBlockEntity {

    private int onWhenAbove = 128;

    private int offWhenBelow = 64;

    private int currentMinLevel;

    private int currentLevel = -1;

    private int currentMaxLevel;

    private Type type = Type.UNSUPPORTED;

    private boolean inStacks;

    private boolean inverted;

    private boolean redstoneState;

    private boolean poweredAfterDelay;

    private FilteringBehaviour filtering;

    private InvManipulationBehaviour observedInventory;

    private TankManipulationBehaviour observedTank;

    private VersionedInventoryTrackerBehaviour versions;

    public ThresholdSwitchBlockEntity() {
        this.setLazyTickRate(10);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.versions = new VersionedInventoryTrackerBehaviour(this));
        behaviours.add(this.filtering = new FilteringBehaviour(this, FilterSlots.detector(true))
            .withCallback(stack -> {
                this.versions.reset();
                if (!this.world.isRemote) {
                    this.updateCurrentLevel();
                }
            }));
        behaviours.add(this.observedTank = new TankManipulationBehaviour(this,
            (world, pos, state) -> new BlockFace(pos,
                ThresholdSwitchBlock.getTargetDirection(state))));
        behaviours.add(this.observedInventory = InvManipulationBehaviour.forExtraction(this,
            (world, pos, state) -> new BlockFace(pos,
                ThresholdSwitchBlock.getTargetDirection(state))));
    }

    public FilteringBehaviour getFiltering() {
        return this.filtering;
    }

    public boolean isPowered() {
        return this.poweredAfterDelay;
    }

    public boolean isInverted() {
        return this.inverted;
    }

    public boolean isInStacks() {
        return this.inStacks;
    }

    public Type getTargetType() {
        return this.type;
    }

    public int getOnWhenAbove() {
        return this.onWhenAbove;
    }

    public int getOffWhenBelow() {
        return this.offWhenBelow;
    }

    public int getMinLevel() {
        return this.currentMinLevel;
    }

    public int getStockLevel() {
        return this.currentLevel;
    }

    public int getMaxLevel() {
        return this.currentMaxLevel;
    }

    /** The bar on the face, from 0 to 5. */
    public int getDisplayLevel() {
        int range = this.currentMaxLevel - this.currentMinLevel;
        if (this.type == Type.UNSUPPORTED || range <= 0 || this.currentLevel <= this.currentMinLevel) {
            return 0;
        }
        return 1 + (int) (4L * (this.currentLevel - this.currentMinLevel) / range);
    }

    public BlockPos getTargetPos() {
        return this.pos.offset(ThresholdSwitchBlock.getTargetDirection(this.getBlockState()));
    }

    public MutableComponent format(int value) {
        if (this.type == Type.CUSTOM
            && this.world.getTileEntity(this.getTargetPos()) instanceof ThresholdSwitchObservable observable) {
            return observable.format(value);
        }
        String unit = this.type == Type.FLUID ? "buckets" : this.inStacks ? "stacks" : "items";
        return PromptLang.text(value + " ")
            .add(PromptLang.translate("schedule.condition.threshold." + unit))
            .component();
    }

    public void configure(int offBelow, int onAbove, boolean inverted, boolean inStacks) {
        this.offWhenBelow = offBelow;
        this.onWhenAbove = onAbove;
        this.inStacks = inStacks;
        this.inverted = inverted;
        this.markDirty();
        this.updateLevelFrom(this.redstoneState);
        this.scheduleDelay();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (!this.world.isRemote) {
            this.updateCurrentLevel();
        }
    }

    public void updateCurrentLevel() {
        int previousLevel = this.currentLevel;
        int previousMax = this.currentMaxLevel;
        Type previousType = this.type;

        if (this.world.getTileEntity(this.getTargetPos()) instanceof ThresholdSwitchObservable observable) {
            this.type = Type.CUSTOM;
            this.currentMinLevel = observable.getMinValue();
            this.currentMaxLevel = observable.getMaxValue();
            this.currentLevel = observable.getCurrentValue();
        } else {
            IItemHandler inventory = this.observedInventory.getInventory();
            IFluidHandler tank = this.observedTank.getInventory();
            if (inventory == null && tank == null) {
                if (this.type == Type.UNSUPPORTED) {
                    return;
                }
                this.type = Type.UNSUPPORTED;
                this.currentLevel = -1;
                this.currentMaxLevel = -1;
                this.redstoneState = false;
                this.notifyUpdate();
                this.scheduleDelay();
                return;
            }
            this.type = inventory != null ? Type.ITEM : Type.FLUID;
            if (tank == null && this.versions.stillWaiting(inventory)) {
                return;
            }

            int level = 0;
            int max = 0;
            if (inventory != null) {
                this.versions.awaitNewVersion(inventory);
                // Storage Drawers holds far more than a stack in a slot, and its first slot only takes items in.
                boolean drawers = "storagedrawers".equals(this.world.getBlockState(this.getTargetPos())
                    .getBlock().getRegistryName().getNamespace());
                for (int slot = 0; slot < inventory.getSlots(); slot++) {
                    ItemStack stack = inventory.getStackInSlot(slot);
                    int space = drawers ? slot == 0 ? 0 : inventory.getSlotLimit(slot)
                        : Math.min(stack.isEmpty() ? 64 : stack.getMaxStackSize(), inventory.getSlotLimit(slot));
                    if (space == 0) {
                        continue;
                    }
                    max += space;
                    if (this.filtering.test(stack)) {
                        level += stack.getCount();
                    }
                }
            }
            if (tank != null) {
                for (IFluidTankProperties properties : tank.getTankProperties()) {
                    max += properties.getCapacity();
                    FluidStack fluid = properties.getContents();
                    if (fluid != null && this.filtering.test(fluid)) {
                        level += fluid.amount;
                    }
                }
            }
            this.currentMinLevel = 0;
            this.currentMaxLevel = max;
            this.currentLevel = level;
        }
        this.currentLevel = MathHelper.clamp(this.currentLevel, this.currentMinLevel,
            this.currentMaxLevel);

        boolean changed = this.currentLevel != previousLevel || this.currentMaxLevel != previousMax
            || this.type != previousType;
        if (this.updateLevelFrom(this.redstoneState) || changed) {
            DisplayLinkBlock.notifyGatherers(this.world, this.pos);
            this.notifyUpdate();
        }
    }

    /** Flips the switch if the level has crossed a threshold. */
    private boolean updateLevelFrom(boolean previous) {
        if (this.type != Type.UNSUPPORTED) {
            if (previous && this.currentLevel <= this.offWhenBelow) {
                this.redstoneState = false;
            } else if (!previous && this.currentLevel >= this.onWhenAbove) {
                this.redstoneState = true;
            }
        }
        if (previous == this.redstoneState) {
            return false;
        }
        this.scheduleDelay();
        return true;
    }

    private void scheduleDelay() {
        this.world.scheduleUpdate(this.pos, this.getBlockState().getBlock(), 2);
    }

    void updatePowerAfterDelay() {
        this.poweredAfterDelay = this.inverted != this.redstoneState;
        this.notifyUpdate();
        this.world.notifyNeighborsOfStateChange(this.pos, this.getBlockState().getBlock(), false);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("OnAboveAmount", this.onWhenAbove);
        tag.setInteger("OffBelowAmount", this.offWhenBelow);
        tag.setInteger("CurrentMinAmount", this.currentMinLevel);
        tag.setInteger("CurrentAmount", this.currentLevel);
        tag.setInteger("CurrentMaxAmount", this.currentMaxLevel);
        tag.setByte("TargetType", (byte) this.type.ordinal());
        tag.setBoolean("InStacks", this.inStacks);
        tag.setBoolean("Inverted", this.inverted);
        tag.setBoolean("Powered", this.redstoneState);
        tag.setBoolean("PoweredAfterDelay", this.poweredAfterDelay);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        int previousBar = clientPacket ? this.getDisplayLevel() : 0;
        this.onWhenAbove = tag.hasKey("OnAboveAmount") ? tag.getInteger("OnAboveAmount") : 128;
        this.offWhenBelow = tag.hasKey("OffBelowAmount") ? tag.getInteger("OffBelowAmount") : 64;
        this.currentMinLevel = tag.getInteger("CurrentMinAmount");
        this.currentLevel = tag.getInteger("CurrentAmount");
        this.currentMaxLevel = tag.getInteger("CurrentMaxAmount");
        this.type = Type.values()[tag.getByte("TargetType")];
        this.inStacks = tag.getBoolean("InStacks");
        this.inverted = tag.getBoolean("Inverted");
        this.redstoneState = tag.getBoolean("Powered");
        this.poweredAfterDelay = tag.getBoolean("PoweredAfterDelay");
        if (clientPacket && previousBar != this.getDisplayLevel()) {
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
    }

    public enum Type {
        UNSUPPORTED, ITEM, FLUID, CUSTOM
    }
}
