/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.content.kinetics.gearbox.GearboxBlock;
import zone.rong.prompt.client.SoundScapes;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.content.equipment.goggles.IHaveHoveringInformation;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.foundation.utility.FontHelper;
import zone.rong.prompt.infrastructure.config.ClientConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.api.stress.BlockStressValues;
import zone.rong.prompt.content.kinetics.KineticNetwork;
import zone.rong.prompt.content.kinetics.RotationPropagator;
import zone.rong.prompt.content.kinetics.TorquePropagator;
import zone.rong.prompt.content.kinetics.base.IRotate.SpeedLevel;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.content.equipment.goggles.IHaveGoggleInformation;
import zone.rong.prompt.content.kinetics.base.IRotate.StressImpact;
import zone.rong.prompt.content.kinetics.simpleRelays.ICogWheel;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequenceContext;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.AxisHelper;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * A component that turns.
 *
 * <p>Three pieces of state define it. {@code speed} is how fast it turns, signed by direction.
 * {@code source} is the neighbour it got that speed from, which makes the network a tree pointing
 * back at whatever generates the rotation. {@code network} is the id of the stress bookkeeping it
 * belongs to.
 *
 * <p>Speed is set by {@link RotationPropagator} walking the tree, not computed here.
 */
public class KineticBlockEntity extends SmartBlockEntity
    implements IHaveGoggleInformation, IHaveHoveringInformation {

    public @Nullable Long network;
    public @Nullable BlockPos source;
    public boolean networkDirty;
    public boolean updateSpeed = true;

    /**
     * How far the sequenced gearshift driving this network means to travel. Copied along with the
     * source, so a gantry carriage downstream can stop itself after the right distance.
     */
    public @Nullable SequenceContext sequenceContext;

    /**
     * Suppresses one speed update, for a block state change that cannot have altered connections.
     */
    public int preventSpeedUpdate;

    protected float speed;
    protected float capacity;
    protected float stress;
    protected boolean overStressed;
    protected boolean wasMoved;

    protected float lastStressApplied;
    protected float lastCapacityProvided;

    public final KineticEffectHandler effects = new KineticEffectHandler(this);

    private int flickerTally;
    private int networkSize;
    private int validationCountdown;

    public static float convertToDirection(float axisSpeed, EnumFacing face) {
        return face.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? axisSpeed : -axisSpeed;
    }

    public static float convertToLinear(float speed) {
        return speed / 512.0F;
    }

    public static float convertToAngular(float speed) {
        return speed * 3.0F / 10.0F;
    }

    /**
     * Swaps a kinetic block's state without tearing down its network, when the new state connects
     * the same way.
     */
    public static void switchToBlockState(World world, BlockPos pos, IBlockState state) {
        if (world.isRemote) {
            return;
        }

        TileEntity blockEntity = world.getTileEntity(pos);
        IBlockState currentState = world.getBlockState(pos);
        if (currentState == state) {
            return;
        }
        if (!(blockEntity instanceof KineticBlockEntity kinetic)) {
            world.setBlockState(pos, state, 3);
            return;
        }

        if (state.getBlock() instanceof KineticBlock kineticBlock
            && !kineticBlock.areStatesKineticallyEquivalent(currentState, state)) {
            if (kinetic.hasNetwork()) {
                kinetic.getOrCreateNetwork().remove(kinetic);
            }
            kinetic.detachKinetics();
            kinetic.removeSource();
        }

        if (blockEntity instanceof GeneratingKineticBlockEntity generating) {
            generating.reActivateSource = true;
        }

        world.setBlockState(pos, state, 3);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    /**
     * A turned component meets different neighbours, so it leaves its network and asks the
     * propagator for a speed on its next tick.
     */
    @Override
    public void onBlockChanged(IBlockState oldState) {
        super.onBlockChanged(oldState);
        IBlockState state = this.getBlockState();
        if (this.world.isRemote || !(state.getBlock() instanceof KineticBlock block)
            || block.areStatesKineticallyEquivalent(oldState, state)) {
            return;
        }
        if (this.hasNetwork()) {
            this.getOrCreateNetwork().remove(this);
        }
        this.detachKinetics();
        this.warnOfMovement();
        this.clearKineticInformation();
        this.updateSpeed = true;
        if (this instanceof GeneratingKineticBlockEntity generating) {
            generating.reActivateSource = true;
        }
    }

    @Override
    public void initialize() {
        if (this.hasNetwork() && !this.world.isRemote) {
            KineticNetwork network = this.getOrCreateNetwork();
            if (!network.initialized) {
                network.initFromBlockEntity(this.capacity, this.stress, this.networkSize);
            }
            network.addSilently(this, this.lastCapacityProvided, this.lastStressApplied);
        }
        super.initialize();
        if (this.hasNetwork() && !this.world.isRemote) {
            this.getOrCreateNetwork().correct(this);
        }
    }

    @Override
    public void tick() {
        if (!this.world.isRemote && this.needsSpeedUpdate()) {
            this.attachKinetics();
        }

        super.tick();
        this.preventSpeedUpdate = 0;

        if (this.world.isRemote) {
            this.effects.tick();
            this.tickAudio();
            return;
        }

        if (this.validationCountdown-- <= 0) {
            this.validationCountdown = KineticsConfig.VALIDATION_FREQUENCY;
            this.validateKinetics();
        }

        if (this.getFlickerScore() > 0) {
            this.flickerTally = this.getFlickerScore() - 1;
        }

        if (this.networkDirty) {
            if (this.hasNetwork()) {
                this.getOrCreateNetwork().updateNetwork();
            }
            this.networkDirty = false;
        }
    }

    @SideOnly(Side.CLIENT)
    protected void tickAudio() {
        float componentSpeed = Math.abs(this.getSpeed());
        if (componentSpeed == 0) {
            return;
        }
        float pitch = MathHelper.clamp(componentSpeed / 256 + 0.45F, 0.85F, 1);
        if (this.isNoisy()) {
            SoundScapes.play(SoundScapes.AmbienceGroup.KINETIC, this.pos, pitch);
        }
        Block block = this.getBlockState().getBlock();
        if (ICogWheel.isSmallCog(block) || ICogWheel.isLargeCog(block) || block instanceof GearboxBlock) {
            SoundScapes.play(SoundScapes.AmbienceGroup.COG, this.pos, pitch);
        }
    }

    /** Whether turning this is heard as a hum of its own. */
    protected boolean isNoisy() {
        return true;
    }

    /**
     * Catches a component still claiming a source that is gone or stopped, which a missed update
     * would otherwise leave spinning forever.
     */
    private void validateKinetics() {
        if (this.hasSource()) {
            if (!this.hasNetwork()) {
                this.removeSource();
                return;
            }
            if (!this.world.isBlockLoaded(this.source)) {
                return;
            }

            TileEntity blockEntity = this.world.getTileEntity(this.source);
            KineticBlockEntity sourceBE =
                blockEntity instanceof KineticBlockEntity kinetic ? kinetic : null;
            if (sourceBE == null || sourceBE.speed == 0) {
                this.removeSource();
                this.detachKinetics();
            }
            return;
        }

        if (this.speed != 0 && this.getGeneratedSpeed() == 0) {
            this.speed = 0;
        }
    }

    public void updateFromNetwork(float maxStress, float currentStress, int networkSize) {
        this.networkDirty = false;
        this.capacity = maxStress;
        this.stress = currentStress;
        this.networkSize = networkSize;
        boolean overStressed = maxStress < currentStress && StressImpact.isEnabled();
        this.markDirty();

        if (overStressed != this.overStressed) {
            float prevSpeed = this.getSpeed();
            this.overStressed = overStressed;
            this.onSpeedChanged(prevSpeed);
            this.sendData();
        }
    }

    /**
     * Which block's stress numbers apply. Overridden where one block entity serves several blocks.
     */
    protected Block getStressConfigKey() {
        return this.getBlockState().getBlock();
    }

    public float calculateStressApplied() {
        float impact = (float) BlockStressValues.getImpact(this.getStressConfigKey());
        this.lastStressApplied = impact;
        return impact;
    }

    public float calculateAddedStressCapacity() {
        float capacity = (float) BlockStressValues.getCapacity(this.getStressConfigKey());
        this.lastCapacityProvided = capacity;
        return capacity;
    }

    /**
     * A component that starts, stops or reverses too often is flickering, which the propagator
     * treats as a build that cannot settle and breaks.
     */
    public void onSpeedChanged(float previousSpeed) {
        boolean fromOrToZero = (previousSpeed == 0) != (this.getSpeed() == 0);
        boolean directionSwap = !fromOrToZero && Math.signum(previousSpeed) != Math.signum(this.getSpeed());
        if (fromOrToZero || directionSwap) {
            this.flickerTally = this.getFlickerScore() + 5;
        }
        this.markDirty();
    }

    @Override
    public void remove() {
        if (!this.world.isRemote) {
            if (this.hasNetwork()) {
                this.getOrCreateNetwork().remove(this);
            }
            this.detachKinetics();
        }
        super.remove();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setFloat("Speed", this.speed);

        if (this.needsSpeedUpdate()) {
            tag.setBoolean("NeedsSpeedUpdate", true);
        }
        if (this.hasSource()) {
            tag.setLong("Source", this.source.toLong());
        }
        if (this.hasNetwork()) {
            NBTTagCompound networkTag = new NBTTagCompound();
            networkTag.setLong("Id", this.network);
            networkTag.setFloat("Stress", this.stress);
            networkTag.setFloat("Capacity", this.capacity);
            networkTag.setInteger("Size", this.networkSize);
            if (this.lastStressApplied != 0) {
                networkTag.setFloat("AddedStress", this.lastStressApplied);
            }
            if (this.lastCapacityProvided != 0) {
                networkTag.setFloat("AddedCapacity", this.lastCapacityProvided);
            }
            tag.setTag("Network", networkTag);
        }
        if (this.sequenceContext != null && (!clientPacket || this.syncSequenceContext())) {
            tag.setTag("Sequence", this.sequenceContext.serialize());
        }

        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        boolean overStressedBefore = this.overStressed;
        this.clearKineticInformation();

        // A block entity placed by a contraption keeps the speed it was moving with, so its saved
        // kinetic state is deliberately ignored.
        if (this.wasMoved) {
            super.read(tag, clientPacket);
            return;
        }

        this.speed = tag.getFloat("Speed");
        this.source = tag.hasKey("Source") ? BlockPos.fromLong(tag.getLong("Source")) : null;
        this.sequenceContext = SequenceContext.deserialize(tag.getCompoundTag("Sequence"));

        if (tag.hasKey("Network")) {
            NBTTagCompound networkTag = tag.getCompoundTag("Network");
            this.network = networkTag.getLong("Id");
            this.stress = networkTag.getFloat("Stress");
            // Motors once had no finite capacity, and a network seeded with infinity turns to NaN.
            float savedCapacity = networkTag.getFloat("Capacity");
            this.capacity = Float.isFinite(savedCapacity) ? savedCapacity : 0;
            this.networkSize = networkTag.getInteger("Size");
            this.lastStressApplied = networkTag.getFloat("AddedStress");
            this.lastCapacityProvided = networkTag.getFloat("AddedCapacity");
            this.overStressed = this.capacity < this.stress && StressImpact.isEnabled();
        }

        super.read(tag, clientPacket);

        if (clientPacket && overStressedBefore != this.overStressed && this.speed != 0) {
            this.effects.triggerOverStressedEffect();
        }
    }

    public boolean needsSpeedUpdate() {
        return this.updateSpeed;
    }

    /**
     * How fast this component generates rotation on its own. Zero for anything that only passes it
     * along.
     */
    public float getGeneratedSpeed() {
        return 0;
    }

    public boolean isSource() {
        return this.getGeneratedSpeed() != 0;
    }

    /**
     * The speed this component actually turns at, which is zero while overstressed.
     */
    public float getSpeed() {
        return this.overStressed ? 0 : this.getTheoreticalSpeed();
    }

    /**
     * The speed the network assigned, ignoring whether it is overstressed. What the propagator
     * compares.
     */
    public float getTheoreticalSpeed() {
        return this.speed;
    }

    public void setSpeed(float speed) {
        this.speed = speed;
    }

    /** Degrees a component is drawn ahead of its neighbours on the same axis. */
    public int getRotationAngleOffset(EnumFacing.Axis axis) {
        return 0;
    }

    public boolean hasSource() {
        return this.source != null;
    }

    public void setSource(BlockPos source) {
        this.source = source;
        if (this.world == null || this.world.isRemote) {
            return;
        }

        TileEntity blockEntity = this.world.getTileEntity(source);
        if (!(blockEntity instanceof KineticBlockEntity sourceBE)) {
            this.removeSource();
            return;
        }
        this.setNetwork(sourceBE.network);
        this.copySequenceContextFrom(sourceBE);
    }

    protected void copySequenceContextFrom(KineticBlockEntity sourceBE) {
        this.sequenceContext = sourceBE.sequenceContext;
    }

    public void removeSource() {
        float prevSpeed = this.getSpeed();
        this.speed = 0;
        this.source = null;
        this.setNetwork(null);
        this.sequenceContext = null;
        this.onSpeedChanged(prevSpeed);
    }

    public void setNetwork(@Nullable Long networkIn) {
        if (Objects.equals(this.network, networkIn)) {
            return;
        }
        if (this.network != null) {
            this.getOrCreateNetwork().remove(this);
        }

        this.network = networkIn;
        this.markDirty();

        if (networkIn == null) {
            return;
        }

        KineticNetwork network = this.getOrCreateNetwork();
        network.initialized = true;
        network.add(this);
    }

    public KineticNetwork getOrCreateNetwork() {
        return TorquePropagator.getOrCreateNetworkFor(this);
    }

    public boolean hasNetwork() {
        return this.network != null;
    }

    public void attachKinetics() {
        this.updateSpeed = false;
        RotationPropagator.handleAdded(this.world, this.pos, this);
    }

    public void detachKinetics() {
        RotationPropagator.handleRemoved(this.world, this.pos, this);
    }

    public boolean isSpeedRequirementFulfilled() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof IRotate definition)) {
            return true;
        }
        SpeedLevel required = definition.getMinimumRequiredSpeedLevel();
        return Math.abs(this.getSpeed()) >= required.getSpeedValue();
    }

    @Override
    public boolean addToTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        if (this.overStressed && ClientConfig.ENABLE_OVERSTRESSED_TOOLTIP) {
            PromptLang.translate("gui.stressometer.overstressed")
                .style(TextFormatting.GOLD)
                .forGoggles(tooltip);
            addWrapped(tooltip, PromptLang.translateDirect("gui.contraptions.network_overstressed"));
            return true;
        }
        if (this.getSpeed() != 0 && !this.isSpeedRequirementFulfilled()) {
            PromptLang.translate("tooltip.speedRequirement")
                .style(TextFormatting.GOLD)
                .forGoggles(tooltip);
            addWrapped(tooltip, PromptLang.translateDirect("gui.contraptions.not_fast_enough",
                this.getBlockState().getBlock().getLocalizedName()));
            return true;
        }
        return false;
    }

    private static void addWrapped(List<ITextComponent> tooltip, ITextComponent text) {
        for (MutableComponent line : FontHelper.cutTextComponent(text,
            FontHelper.Palette.GRAY_AND_WHITE)) {
            PromptLang.builder().add(line).forGoggles(tooltip);
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        if (!StressImpact.isEnabled()) {
            return false;
        }
        float stressAtBase = this.calculateStressApplied();
        if (stressAtBase == 0) {
            return false;
        }
        PromptLang.translate("gui.goggles.kinetic_stats").forGoggles(tooltip);
        this.addStressImpactStats(tooltip, stressAtBase);
        return true;
    }

    protected void addStressImpactStats(List<ITextComponent> tooltip, float stressAtBase) {
        PromptLang.translate("tooltip.stressImpact").style(TextFormatting.GRAY).forGoggles(tooltip);
        PromptLang.number(stressAtBase * Math.abs(this.getTheoreticalSpeed()))
            .translate("generic.unit.stress")
            .style(TextFormatting.AQUA)
            .space()
            .add(PromptLang.translate("gui.goggles.at_current_speed").style(TextFormatting.DARK_GRAY))
            .forGoggles(tooltip, 1);
    }

    public void clearKineticInformation() {
        this.speed = 0;
        this.source = null;
        this.network = null;
        this.overStressed = false;
        this.stress = 0;
        this.capacity = 0;
        this.lastStressApplied = 0;
        this.lastCapacityProvided = 0;
    }

    public void warnOfMovement() {
        this.wasMoved = true;
    }

    public int getFlickerScore() {
        return this.flickerTally;
    }

    public boolean isOverStressed() {
        return this.overStressed;
    }

    public float getStress() {
        return this.stress;
    }

    public float getCapacity() {
        return this.capacity;
    }

    public int getNetworkSize() {
        return this.networkSize;
    }

    /**
     * A chance to define a connection the standard shaft and cogwheel rules do not cover.
     *
     * @return the speed ratio from this component to the target, or zero to fall through to the
     *         standard rules
     */
    public float propagateRotationTo(KineticBlockEntity target, IBlockState stateFrom, IBlockState stateTo,
                                     BlockPos diff, boolean connectedByAxis, boolean connectedByGears) {
        return 0;
    }

    /**
     * Whether this component can reach the other at all. Shafts and cogwheels are already handled,
     * and the relation is assumed symmetrical, so only one side needs to say so.
     */
    /** Only a component that acts on the sequence needs it client side. */
    protected boolean syncSequenceContext() {
        return false;
    }

    public boolean isCustomConnection(KineticBlockEntity other, IBlockState state, IBlockState otherState) {
        return false;
    }

    /**
     * Extra positions to look at beyond the six neighbours. Small cogwheels mesh diagonally, which
     * is the only case here.
     */
    public List<BlockPos> addPropagationLocations(IRotate block, IBlockState state, List<BlockPos> neighbours) {
        if (!this.canPropagateDiagonally(block, state)) {
            return neighbours;
        }

        EnumFacing.Axis axis = block.getRotationAxis(state);
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (AxisHelper.choose(axis, x, y, z) != 0) {
                        continue;
                    }
                    // Diagonals only, so exactly two of the three components are non-zero.
                    if (x * x + y * y + z * z != 2) {
                        continue;
                    }
                    neighbours.add(this.pos.add(x, y, z));
                }
            }
        }
        return neighbours;
    }

    protected boolean canPropagateDiagonally(IRotate block, IBlockState state) {
        return ICogWheel.isSmallCog(state);
    }

    protected List<BlockPos> newNeighbourList() {
        return new ArrayList<>(6);
    }
}
