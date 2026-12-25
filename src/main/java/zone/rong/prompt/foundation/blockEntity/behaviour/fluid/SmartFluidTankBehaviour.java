/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.fluid;

import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fluids.FluidStack;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.backport.animation.LerpedFloat.Chaser;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.fluid.CombinedTankWrapper;
import zone.rong.prompt.foundation.fluid.SmartFluidTank;

/**
 * One or more tanks on a block entity, with their own NBT, their own sync and an animated fill
 * level for the renderer.
 *
 * <p>Two of these can sit on one block entity, one for input and one for output, which is why the
 * behaviour type is a constructor argument rather than a constant.
 */
public class SmartFluidTankBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<SmartFluidTankBehaviour> TYPE = new BehaviourType<>("Fluid");

    public static final BehaviourType<SmartFluidTankBehaviour> INPUT = new BehaviourType<>("Input");

    public static final BehaviourType<SmartFluidTankBehaviour> OUTPUT = new BehaviourType<>("Output");

    /** Contents change far more often than a client needs to hear about it. */
    private static final int SYNC_RATE = 8;

    private final BehaviourType<SmartFluidTankBehaviour> behaviourType;
    private final TankSegment[] tanks;
    private final InternalFluidHandler capability;

    private boolean insertionAllowed = true;
    private boolean extractionAllowed = true;
    private Runnable fluidUpdateCallback = () -> {};

    private int syncCooldown;
    private boolean queuedSync;

    public SmartFluidTankBehaviour(BehaviourType<SmartFluidTankBehaviour> type, SmartBlockEntity blockEntity,
                                   int tanks, int tankCapacity, boolean enforceVariety) {
        super(blockEntity);
        this.behaviourType = type;
        this.tanks = new TankSegment[tanks];
        SmartFluidTank[] handlers = new SmartFluidTank[tanks];
        for (int index = 0; index < tanks; index++) {
            this.tanks[index] = new TankSegment(tankCapacity);
            handlers[index] = this.tanks[index].tank;
        }
        this.capability = new InternalFluidHandler(handlers, enforceVariety);
    }

    public static SmartFluidTankBehaviour single(SmartBlockEntity blockEntity, int capacity) {
        return new SmartFluidTankBehaviour(TYPE, blockEntity, 1, capacity, false);
    }

    public SmartFluidTankBehaviour whenFluidUpdates(Runnable callback) {
        this.fluidUpdateCallback = callback;
        return this;
    }

    public SmartFluidTankBehaviour forbidInsertion() {
        this.insertionAllowed = false;
        return this;
    }

    public SmartFluidTankBehaviour allowInsertion() {
        this.insertionAllowed = true;
        return this;
    }

    public SmartFluidTankBehaviour forbidExtraction() {
        this.extractionAllowed = false;
        return this;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (this.getWorld().isRemote) {
            return;
        }
        this.forEach(segment -> {
            segment.fluidLevel.forceNextSync();
            segment.onFluidStackChanged();
        });
    }

    @Override
    public void tick() {
        super.tick();

        if (this.syncCooldown > 0) {
            this.syncCooldown--;
            if (this.syncCooldown == 0 && this.queuedSync) {
                this.updateFluids();
            }
        }

        this.forEach(segment -> segment.fluidLevel.tickChaser());
    }

    public void sendDataImmediately() {
        this.syncCooldown = 0;
        this.queuedSync = false;
        this.updateFluids();
    }

    public void sendDataLazily() {
        if (this.syncCooldown > 0) {
            this.queuedSync = true;
            return;
        }
        this.updateFluids();
        this.queuedSync = false;
        this.syncCooldown = SYNC_RATE;
    }

    private void updateFluids() {
        this.fluidUpdateCallback.run();
        this.blockEntity.sendData();
        this.blockEntity.markDirty();
    }

    public SmartFluidTank getPrimaryHandler() {
        return this.tanks[0].tank;
    }

    public TankSegment getPrimaryTank() {
        return this.tanks[0];
    }

    public TankSegment[] getTanks() {
        return this.tanks;
    }

    public boolean isEmpty() {
        for (TankSegment segment : this.tanks) {
            if (!segment.tank.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public void forEach(Consumer<TankSegment> action) {
        for (TankSegment segment : this.tanks) {
            action.accept(segment);
        }
    }

    public InternalFluidHandler getCapability() {
        return this.capability;
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagList list = new NBTTagList();
        this.forEach(segment -> list.appendTag(segment.writeNBT()));
        tag.setTag(this.getType().getName() + "Tanks", list);
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        NBTTagList list = tag.getTagList(this.getType().getName() + "Tanks", 10);
        for (int index = 0; index < list.tagCount() && index < this.tanks.length; index++) {
            this.tanks[index].readNBT(list.getCompoundTagAt(index), clientPacket);
        }
    }

    @Override
    public BehaviourType<?> getType() {
        return this.behaviourType;
    }

    /**
     * Honours the insertion and extraction gates. {@link #forceFill} is the way past them, for the
     * machine's own output.
     */
    public class InternalFluidHandler extends CombinedTankWrapper {

        public InternalFluidHandler(SmartFluidTank[] handlers, boolean enforceVariety) {
            super(handlers);
            if (enforceVariety) {
                this.enforceVariety();
            }
        }

        @Override
        public int fill(@Nullable FluidStack resource, boolean doFill) {
            return SmartFluidTankBehaviour.this.insertionAllowed ? super.fill(resource, doFill) : 0;
        }

        public int forceFill(@Nullable FluidStack resource, boolean doFill) {
            return super.fill(resource, doFill);
        }

        @Override
        public @Nullable FluidStack drain(@Nullable FluidStack resource, boolean doDrain) {
            return SmartFluidTankBehaviour.this.extractionAllowed ? super.drain(resource, doDrain) : null;
        }

        @Override
        public @Nullable FluidStack drain(int maxDrain, boolean doDrain) {
            return SmartFluidTankBehaviour.this.extractionAllowed ? super.drain(maxDrain, doDrain) : null;
        }
    }

    /**
     * One tank, plus what the renderer needs. The rendered fluid outlives the contents by a tick
     * or two so the level can animate down to empty instead of vanishing.
     */
    public class TankSegment {

        protected final SmartFluidTank tank;
        protected final LerpedFloat fluidLevel;

        protected @Nullable FluidStack renderedFluid;

        public TankSegment(int capacity) {
            this.tank = new SmartFluidTank(capacity, fluid -> this.onFluidStackChanged());
            this.fluidLevel = LerpedFloat.linear().startWithValue(0).chase(0, 0.25D, Chaser.EXP);
        }

        public void onFluidStackChanged() {
            if (!SmartFluidTankBehaviour.this.blockEntity.hasWorld()) {
                return;
            }
            this.fluidLevel.chase(this.tank.getFluidAmount() / (float) this.tank.getCapacity(), 0.25D,
                Chaser.EXP);
            if (!SmartFluidTankBehaviour.this.getWorld().isRemote) {
                SmartFluidTankBehaviour.this.sendDataLazily();
            }
        }

        public SmartFluidTank getTank() {
            return this.tank;
        }

        public @Nullable FluidStack getRenderedFluid() {
            return this.renderedFluid;
        }

        public LerpedFloat getFluidLevel() {
            return this.fluidLevel;
        }

        public float getTotalUnits(float partialTicks) {
            return this.fluidLevel.getValue(partialTicks) * this.tank.getCapacity();
        }

        public boolean isEmpty(float partialTicks) {
            return this.renderedFluid == null || this.getTotalUnits(partialTicks) < 1;
        }

        public NBTTagCompound writeNBT() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setTag("TankContent", this.tank.writeToNBT(new NBTTagCompound()));
            tag.setTag("Level", this.fluidLevel.writeNBT());
            return tag;
        }

        public void readNBT(NBTTagCompound tag, boolean clientPacket) {
            this.tank.readFromNBT(tag.getCompoundTag("TankContent"));
            this.fluidLevel.readNBT(tag.getCompoundTag("Level"), clientPacket);
            if (!this.tank.isEmpty()) {
                this.renderedFluid = this.tank.getFluid();
            }
        }
    }
}
