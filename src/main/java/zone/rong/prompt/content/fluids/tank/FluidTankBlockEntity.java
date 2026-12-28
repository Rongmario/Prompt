/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.tank;

import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.foundation.blockEntity.ConnectivityHandler;
import zone.rong.prompt.foundation.blockEntity.IMultiBlockEntityContainer;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.fluid.SmartFluidTank;
import zone.rong.prompt.infrastructure.config.FluidsConfig;

/**
 * A fluid tank. Tanks merge into a box up to three by three across and thirty-two tall, and the
 * controller, the corner with the lowest coordinates, holds the fluid for every part.
 */
public class FluidTankBlockEntity extends SmartBlockEntity
    implements IMultiBlockEntityContainer.Fluid, IHaveGoggleInformation {

    private static final int MAX_WIDTH = 3;

    private final SmartFluidTank tank = this.createTank();

    private final BoilerData boiler = new BoilerData();

    private final IFluidHandler boilerHandler = this.boiler.createHandler();

    private boolean checkBoiler = true;

    private BlockPos controller;

    private BlockPos lastKnownPos;

    private boolean updateConnectivity;

    private boolean updateComparators;

    private int width = 1;

    private int height = 1;

    /** The light the fluid gave off when the blocks around were last relit. */
    private int litAs;

    /** On clients, the level on its way to the real one, and what to draw while it drains away. */
    private @Nullable LerpedFloat fluidLevel;

    private @Nullable FluidStack shownFluid;

    protected SmartFluidTank createTank() {
        return new SmartFluidTank(FluidsConfig.FLUID_TANK_CAPACITY, fluid -> this.onFluidChanged());
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.STEAM_ENGINE_MAXED, AllAdvancements.PIPE_ORGAN);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.lastKnownPos == null) {
            this.lastKnownPos = this.pos;
        } else if (!this.lastKnownPos.equals(this.pos)) {
            this.removeController(true);
            this.lastKnownPos = this.pos;
            return;
        }
        if (this.world.isRemote) {
            if (this.fluidLevel != null) {
                this.fluidLevel.tickChaser();
            }
            if (this.isController()) {
                this.boiler.clientTick(this);
            }
            return;
        }
        if (this.updateConnectivity) {
            this.updateConnectivity = false;
            if (this.isController()) {
                ConnectivityHandler.formMulti(this);
            }
        }
        if (this.isController()) {
            if (this.checkBoiler) {
                this.checkBoiler = false;
                this.updateBoilerState();
            }
            this.boiler.tick(this);
        }
        if (this.updateComparators) {
            this.updateComparators = false;
            this.forEachPart(part -> this.world.updateComparatorOutputLevel(part,
                this.world.getBlockState(part).getBlock()));
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.world.isRemote && this.isController()) {
            this.boiler.updateOcclusion(this);
        }
    }

    private void forEachPart(java.util.function.Consumer<BlockPos> action) {
        for (BlockPos part : BlockPos.getAllInBox(this.pos,
            this.pos.add(this.width - 1, this.height - 1, this.width - 1))) {
            action.accept(part);
        }
    }

    public BoilerData getBoiler() {
        return this.boiler;
    }

    /** Looks again at what stands on the tank. Windows shut while anything does. */
    public void updateBoilerState() {
        FluidTankBlockEntity source = this.getControllerBlockEntity();
        if (source == null) {
            return;
        }
        boolean wasActive = source.boiler.isActive();
        boolean changed = source.boiler.evaluate(source);
        if (!wasActive && source.boiler.isActive()) {
            source.forEachPart(part -> FluidTankBlock.setWindow(source.world, part, false));
        }
        if (changed) {
            source.notifyUpdate();
        }
    }

    protected void onFluidChanged() {
        this.updateComparators = true;
        this.markDirty();
        this.sendData();
        this.updateLight();
    }

    /** How much the tank's fluid lights each of its blocks. */
    public int getLuminosity() {
        FluidTankBlockEntity source = this.isController() ? this
            : this.world.isBlockLoaded(this.controller) ? this.getControllerBlockEntity() : null;
        FluidStack held = source == null ? null : source.tank.getFluid();
        return held == null || held.amount <= 0 ? 0 : held.getFluid().getLuminosity(held);
    }

    private void updateLight() {
        if (this.world == null || !this.isController()) {
            return;
        }
        int light = this.getLuminosity();
        if (light != this.litAs) {
            this.litAs = light;
            this.forEachPart(this.world::checkLight);
        }
    }

    @Override
    public boolean isController() {
        return this.controller == null || this.controller.equals(this.pos);
    }

    @Override
    public BlockPos getController() {
        return this.isController() ? this.pos : this.controller;
    }

    @Override
    @Nullable
    @SuppressWarnings("unchecked")
    public FluidTankBlockEntity getControllerBlockEntity() {
        if (this.isController()) {
            return this;
        }
        TileEntity blockEntity = this.world.getTileEntity(this.controller);
        return blockEntity instanceof FluidTankBlockEntity part ? part : null;
    }

    @Override
    public BlockPos getLastKnownPos() {
        return this.lastKnownPos;
    }

    @Override
    public void setController(BlockPos controller) {
        if (this.world.isRemote || controller.equals(this.controller)) {
            return;
        }
        this.controller = controller;
        this.markDirty();
        this.sendData();
    }

    @Override
    public void removeController(boolean keepContents) {
        if (this.world.isRemote) {
            return;
        }
        this.updateConnectivity = true;
        this.controller = null;
        this.checkBoiler = true;
        this.width = 1;
        this.height = 1;
        // Kept contents stay whole until the tank forms again, even past one block's worth.
        this.tank.setCapacity(Math.max(FluidsConfig.FLUID_TANK_CAPACITY,
            keepContents ? this.tank.getFluidAmount() : 0));
        this.onFluidChanged();
    }

    @Override
    public void preventConnectivityUpdate() {
        this.updateConnectivity = false;
    }

    @Override
    public void notifyMultiUpdated() {
        FluidTankBlockEntity source = this.getControllerBlockEntity();
        if (source != null && source != this) {
            FluidTankBlock.setWindow(this.world, this.pos,
                FluidTankBlock.hasWindow(this.world.getBlockState(source.pos)));
        }
        this.updateComparators = true;
        this.checkBoiler = true;
        this.markDirty();
        this.sendData();
        this.updateLight();
    }

    /** Switches the window of every block of the multiblock this one belongs to. */
    void toggleWindows() {
        FluidTankBlockEntity source = this.getControllerBlockEntity();
        if (source == null || source.boiler.isActive()) {
            return;
        }
        boolean window = !FluidTankBlock.hasWindow(this.world.getBlockState(source.pos));
        source.forEachPart(part -> FluidTankBlock.setWindow(this.world, part, window));
    }

    @Override
    public EnumFacing.Axis getMainConnectionAxis() {
        return EnumFacing.Axis.Y;
    }

    @Override
    public int getMaxLength(EnumFacing.Axis longAxis, int width) {
        return longAxis == EnumFacing.Axis.Y ? FluidsConfig.FLUID_TANK_MAX_HEIGHT : MAX_WIDTH;
    }

    @Override
    public int getMaxWidth() {
        return MAX_WIDTH;
    }

    @Override
    public int getHeight() {
        return this.height;
    }

    @Override
    public void setHeight(int height) {
        this.height = height;
    }

    @Override
    public int getWidth() {
        return this.width;
    }

    @Override
    public void setWidth(int width) {
        this.width = width;
    }

    @Override
    public SmartFluidTank getTank() {
        return this.tank;
    }

    @Override
    public void setTankSize(int blocks) {
        this.tank.setCapacity(blocks * FluidsConfig.FLUID_TANK_CAPACITY);
        int overflow = this.tank.getFluidAmount() - this.tank.getCapacity();
        if (overflow > 0) {
            this.tank.drain(overflow, true);
        }
    }

    /**
     * How full the tank is, for the window. A joining client can read a tank before it has the
     * server's capacity, so this stops at full.
     */
    public float getFillLevel() {
        FluidStack held = this.tank.getFluid();
        return held == null || this.tank.getCapacity() == 0 ? 0
            : Math.min(1, (float) held.amount / this.tank.getCapacity());
    }

    @Nullable
    public FluidStack getRenderedFluid() {
        return this.tank.getFluid() != null ? this.tank.getFluid() : this.shownFluid;
    }

    public float getRenderedLevel(float partialTicks) {
        return this.fluidLevel == null ? this.getFillLevel() : this.fluidLevel.getValue(partialTicks);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos, this.pos.add(this.width, this.height, this.width));
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            FluidTankBlockEntity source = this.getControllerBlockEntity();
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(source == null
                ? new FluidTank(0) : source.boiler.isActive() ? source.boilerHandler : source.tank);
        }
        return super.getCapability(capability, side);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        if (this.updateConnectivity) {
            tag.setBoolean("Uninitialized", true);
        }
        if (this.lastKnownPos != null) {
            tag.setTag("LastKnownPos", NBTUtil.createPosTag(this.lastKnownPos));
        }
        if (this.isController()) {
            tag.setInteger("Size", this.width);
            tag.setInteger("Height", this.height);
        } else {
            tag.setTag("Controller", NBTUtil.createPosTag(this.controller));
        }
        tag.setTag("Boiler", this.boiler.write());
        tag.setTag("Tank", this.tank.writeToNBT(new NBTTagCompound()));
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        BlockPos controllerBefore = this.controller;
        int widthBefore = this.width;
        int heightBefore = this.height;

        this.updateConnectivity = tag.hasKey("Uninitialized");
        this.lastKnownPos = tag.hasKey("LastKnownPos")
            ? NBTUtil.getPosFromTag(tag.getCompoundTag("LastKnownPos")) : null;
        this.controller = tag.hasKey("Controller")
            ? NBTUtil.getPosFromTag(tag.getCompoundTag("Controller")) : null;
        this.width = Math.max(1, tag.getInteger("Size"));
        this.height = Math.max(1, tag.getInteger("Height"));
        this.tank.setCapacity(this.width * this.width * this.height
            * FluidsConfig.FLUID_TANK_CAPACITY);
        // A column saved before tanks had a width forms again from what its lowest block holds.
        if (!tag.hasKey("Size") && this.controller == null && this.height > 1) {
            this.height = 1;
            this.updateConnectivity = true;
        }
        this.tank.readFromNBT(tag.getCompoundTag("Tank"));
        this.boiler.read(tag.getCompoundTag("Boiler"));

        if (clientPacket && this.world != null) {
            float level = this.getFillLevel();
            if (this.fluidLevel == null) {
                this.fluidLevel = LerpedFloat.linear().startWithValue(level);
            }
            this.fluidLevel.chase(level, 0.5D, LerpedFloat.Chaser.EXP);
            if (this.tank.getFluid() != null) {
                this.shownFluid = this.tank.getFluid().copy();
            }
            this.updateLight();
        }

        if (clientPacket && this.world != null && (widthBefore != this.width
            || heightBefore != this.height
            || !java.util.Objects.equals(controllerBefore, this.controller))) {
            this.world.markBlockRangeForRenderUpdate(this.pos,
                this.pos.add(this.width - 1, this.height - 1, this.width - 1));
        }
    }

    /** Empty while nothing is drawing on the boiler. */
    public List<String> boilerDisplayLines() {
        FluidTankBlockEntity controller = this.getControllerBlockEntity();
        return controller == null || !controller.boiler.isActive() ? List.of()
            : controller.boiler.displayLines(controller.width * controller.width * controller.height);
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        FluidTankBlockEntity controller = this.getControllerBlockEntity();
        if (controller == null) {
            return false;
        }
        return controller.boiler.addToGoggleTooltip(tooltip,
            controller.width * controller.width * controller.height)
            || this.containedFluidTooltip(tooltip, controller.getTank());
    }
}
