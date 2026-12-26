/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.thresholdSwitch;

import org.jspecify.annotations.Nullable;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlockEntity;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.TankManipulationBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.VersionedInventoryTrackerBehaviour;
import zone.rong.prompt.content.logistics.filter.FilterSlots;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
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
 * How full the watched inventory is, and the two thresholds the switch flips between.
 *
 * <p>Create types the thresholds into a screen. Sneak-clicking steps through presets instead, and
 * the count is always in items rather than stacks.
 */
public class ThresholdSwitchBlockEntity extends SmartBlockEntity {

    /** Upper and lower thresholds, in items, or in buckets when only a tank is watched. */
    private static final int[][] PRESETS = {
        {128, 64}, {64, 32}, {32, 16}, {16, 8}, {8, 4}, {4, 2}, {2, 1}, {512, 256}, {1024, 512}
    };

    private int onWhenAbove = 128;

    private int offWhenBelow = 64;

    private int currentLevel = -1;

    private int currentMaxLevel;

    private boolean redstoneState;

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
            .withCallback(stack -> this.versions.reset()));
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
        return this.redstoneState;
    }

    public int getStockLevel() {
        return this.currentLevel;
    }

    public int getMaxLevel() {
        return this.currentMaxLevel;
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (!this.world.isRemote) {
            this.updateCurrentLevel();
        }
    }

    public void cycleThresholds(EntityPlayer player) {
        int next = 0;
        for (int index = 0; index < PRESETS.length; index++) {
            if (PRESETS[index][0] == this.onWhenAbove) {
                next = (index + 1) % PRESETS.length;
                break;
            }
        }
        this.onWhenAbove = PRESETS[next][0];
        this.offWhenBelow = PRESETS[next][1];
        this.markDirty();
        this.sendData();
        PromptLang.translate("threshold_switch.thresholds", this.onWhenAbove, this.offWhenBelow).sendStatus(player);
    }

    public void updateCurrentLevel() {
        int previousLevel = this.currentLevel;

        PulleyBlockEntity pulley = this.observedPulley();
        if (pulley == null && !this.observedInventory.hasInventory() && !this.observedTank.hasInventory()) {
            if (this.currentLevel == -1) {
                return;
            }
            this.currentLevel = -1;
            this.currentMaxLevel = -1;
            this.redstoneState = false;
            this.setLevelProperty(0, true);
            this.sendData();
            return;
        }

        IItemHandler inventory = this.observedInventory.getInventory();
        IFluidHandler tank = this.observedTank.getInventory();
        if (tank == null && this.versions.stillWaiting(inventory)) {
            return;
        }

        int level = 0;
        int max = 0;
        if (inventory != null) {
            this.versions.awaitNewVersion(inventory);
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                int space = Math.min(stack.isEmpty() ? 64 : stack.getMaxStackSize(),
                    inventory.getSlotLimit(slot));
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
        // A pulley is read in blocks of rope let out.
        if (pulley != null) {
            level = (int) pulley.getInterpolatedOffset(0.5F);
            max = pulley.getExtensionRange();
        }
        this.currentMaxLevel = max;
        this.currentLevel = MathHelper.clamp(level, 0, max);
        int unit = inventory == null && pulley == null ? Fluid.BUCKET_VOLUME : 1;

        boolean previouslyPowered = this.redstoneState;
        if (this.redstoneState && this.currentLevel <= this.offWhenBelow * unit) {
            this.redstoneState = false;
        } else if (!this.redstoneState && this.currentLevel >= this.onWhenAbove * unit) {
            this.redstoneState = true;
        }
        boolean update = previouslyPowered != this.redstoneState;

        this.setLevelProperty(this.currentLevel > 0 ? 1 : 0, update);
        if (update || this.currentLevel != previousLevel) {
            DisplayLinkBlock.notifyGatherers(this.world, this.pos);
            this.markDirty();
            this.sendData();
        }
    }

    private @Nullable PulleyBlockEntity observedPulley() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof ThresholdSwitchBlock && this.world.getTileEntity(
            this.pos.offset(ThresholdSwitchBlock.getTargetDirection(state))) instanceof PulleyBlockEntity pulley
            ? pulley : null;
    }

    private void setLevelProperty(int level, boolean notifyNeighbours) {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof ThresholdSwitchBlock)
            || state.getValue(ThresholdSwitchBlock.LEVEL) == level) {
            if (notifyNeighbours) {
                this.world.notifyNeighborsOfStateChange(this.pos, state.getBlock(), false);
            }
            return;
        }
        this.world.setBlockState(this.pos,
            state.withProperty(ThresholdSwitchBlock.LEVEL, level), notifyNeighbours ? 3 : 2);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("OnAboveAmount", this.onWhenAbove);
        tag.setInteger("OffBelowAmount", this.offWhenBelow);
        tag.setInteger("CurrentAmount", this.currentLevel);
        tag.setInteger("CurrentMaxAmount", this.currentMaxLevel);
        tag.setBoolean("Powered", this.redstoneState);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.onWhenAbove = tag.hasKey("OnAboveAmount") ? tag.getInteger("OnAboveAmount") : 128;
        this.offWhenBelow = tag.hasKey("OffBelowAmount") ? tag.getInteger("OffBelowAmount") : 64;
        this.currentLevel = tag.getInteger("CurrentAmount");
        this.currentMaxLevel = tag.getInteger("CurrentMaxAmount");
        this.redstoneState = tag.getBoolean("Powered");
    }
}
