/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.processing.burner;

import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.fml.common.registry.GameRegistry;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * A blaze burner. It eats fuel, heats the basin above it and cools down when it runs out.
 *
 * <p>Create's burner has a blaze inside that looks around, wears goggles, eats from a data map of
 * fuels and has an unlit campfire form. Prompt keeps the heat and the fuel, with vanilla furnace
 * fuel for a kindled burn and a blaze cake for a seething one. See {@code docs/divergences.md}.
 */
public class BlazeBurnerBlockEntity extends SmartBlockEntity {

    /** Ticks a normal fuel burns for, matching Create's capacity. */
    public static final int MAX_HEAT_CAPACITY = 10000;

    public enum FuelType {
        NONE, NORMAL, SPECIAL
    }

    private FuelType activeFuel = FuelType.NONE;

    private int remainingBurnTime;

    public BlazeBurnerBlockEntity() {
        this.setLazyTickRate(20);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public FuelType getActiveFuel() {
        return this.activeFuel;
    }

    public int getRemainingBurnTime() {
        return this.remainingBurnTime;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote || this.remainingBurnTime <= 0) {
            return;
        }
        this.remainingBurnTime--;
        if (this.remainingBurnTime > 0) {
            return;
        }
        if (this.activeFuel == FuelType.SPECIAL) {
            this.activeFuel = FuelType.NORMAL;
            this.remainingBurnTime = MAX_HEAT_CAPACITY / 2;
        } else {
            this.activeFuel = FuelType.NONE;
        }
        this.updateHeatLevel();
    }

    /** Feeds the burner. Returns false when the item is not fuel it takes. */
    public boolean tryFeed(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() == AllItems.BLAZE_CAKE.get()) {
            this.activeFuel = FuelType.SPECIAL;
            this.remainingBurnTime = MAX_HEAT_CAPACITY;
            this.updateHeatLevel();
            return true;
        }
        int burnTime = GameRegistry.getFuelValue(stack);
        if (burnTime <= 0) {
            return false;
        }
        if (this.activeFuel == FuelType.SPECIAL) {
            return false;
        }
        this.activeFuel = FuelType.NORMAL;
        this.remainingBurnTime =
            Math.min(MAX_HEAT_CAPACITY, this.remainingBurnTime + burnTime);
        this.updateHeatLevel();
        return true;
    }

    public HeatLevel getHeatLevel() {
        if (this.remainingBurnTime <= 0 || this.activeFuel == FuelType.NONE) {
            return HeatLevel.SMOULDERING;
        }
        if (this.activeFuel == FuelType.SPECIAL) {
            return HeatLevel.SEETHING;
        }
        return this.remainingBurnTime > MAX_HEAT_CAPACITY / 20
            ? HeatLevel.KINDLED : HeatLevel.FADING;
    }

    /** The blockstate carries the heat, so the model and the basin above both follow it. */
    private void updateHeatLevel() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof BlazeBurnerBlock)) {
            return;
        }
        HeatLevel level = this.getHeatLevel();
        if (state.getValue(BlazeBurnerBlock.HEAT_LEVEL) != level) {
            this.world.setBlockState(this.pos,
                state.withProperty(BlazeBurnerBlock.HEAT_LEVEL, level), 3);
        }
        TileEntity above = this.world.getTileEntity(this.pos.up());
        if (above instanceof BasinBlockEntity basin) {
            basin.notifyChangeOfContents();
        }
        this.markDirty();
        this.sendData();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("FuelLevel", this.activeFuel.ordinal());
        tag.setInteger("BurnTimeRemaining", this.remainingBurnTime);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.activeFuel = FuelType.values()[
            Math.min(FuelType.values().length - 1, tag.getInteger("FuelLevel"))];
        this.remainingBurnTime = tag.getInteger("BurnTimeRemaining");
    }
}
