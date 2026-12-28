/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import zone.rong.prompt.content.kinetics.base.IRotate.SpeedLevel;
import java.util.List;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.content.kinetics.base.IRotate.StressImpact;
import zone.rong.prompt.foundation.utility.PromptLang;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.kinetics.KineticNetwork;

/**
 * A component that generates rotation rather than only passing it along.
 *
 * <p>{@code reActivateSource} covers a generator that was overpowered by a faster network which
 * then went away. Nothing else would tell it to start driving again.
 */
public abstract class GeneratingKineticBlockEntity extends KineticBlockEntity {

    public boolean reActivateSource;

    protected void notifyStressCapacityChange(float capacity) {
        this.getOrCreateNetwork().updateCapacityFor(this, capacity);
    }

    @Override
    public void removeSource() {
        if (this.hasSource() && this.isSource()) {
            this.reActivateSource = true;
        }
        super.removeSource();
    }

    @Override
    public void setSource(BlockPos source) {
        super.setSource(source);
        TileEntity blockEntity = this.world.getTileEntity(source);
        if (!(blockEntity instanceof KineticBlockEntity sourceBE)) {
            return;
        }
        if (this.reActivateSource && Math.abs(sourceBE.getSpeed()) >= Math.abs(this.getGeneratedSpeed())) {
            this.reActivateSource = false;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.reActivateSource) {
            this.updateGeneratedRotation();
            this.reActivateSource = false;
        }
    }

    /**
     * Call after anything that changes what this generator produces.
     */
    public void updateGeneratedRotation() {
        float speed = this.getGeneratedSpeed();
        float prevSpeed = this.speed;

        if (this.world == null || this.world.isRemote) {
            return;
        }

        if (prevSpeed != speed) {
            if (!this.hasSource() && SpeedLevel.of(prevSpeed) != SpeedLevel.of(speed)) {
                this.effects.queueRotationIndicators();
            }
            this.applyNewSpeed(prevSpeed, speed);
        }

        if (this.hasNetwork() && speed != 0) {
            KineticNetwork network = this.getOrCreateNetwork();
            this.notifyStressCapacityChange(this.calculateAddedStressCapacity());
            network.updateStressFor(this, this.calculateStressApplied());
            network.updateStress();
        }

        this.onSpeedChanged(prevSpeed);
        this.sendData();
    }

    public void applyNewSpeed(float prevSpeed, float speed) {
        if (speed == 0) {
            // Still attached to someone else's network, so only the stress numbers change.
            if (this.hasSource()) {
                this.notifyStressCapacityChange(0);
                this.getOrCreateNetwork().updateStressFor(this, this.calculateStressApplied());
                return;
            }
            this.detachKinetics();
            this.setSpeed(0);
            this.setNetwork(null);
            return;
        }

        // Starting from a standstill, so this generator owns a new network.
        if (prevSpeed == 0) {
            this.setSpeed(speed);
            this.setNetwork(this.createNetworkId());
            this.attachKinetics();
            return;
        }

        if (this.hasSource()) {
            // Still slower than whatever is driving it, so it stays a passenger. Turning the other
            // way while attached is a conflict the build cannot resolve.
            if (Math.abs(prevSpeed) >= Math.abs(speed)) {
                if (Math.signum(prevSpeed) != Math.signum(speed)) {
                    this.world.destroyBlock(this.pos, true);
                }
                return;
            }

            // Now faster than its own network, so it takes over as the source.
            this.detachKinetics();
            this.setSpeed(speed);
            this.source = null;
            this.setNetwork(this.createNetworkId());
            this.attachKinetics();
            return;
        }

        this.detachKinetics();
        this.setSpeed(speed);
        this.attachKinetics();
    }

    /**
     * A network's id is its source's position, so it is stable across a reload without anything
     * serializing the graph.
     */
    public Long createNetworkId() {
        return this.pos.toLong();
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        boolean added = super.addToGoggleTooltip(tooltip, sneaking);
        float base = this.calculateAddedStressCapacity();
        if (!StressImpact.isEnabled() || base == 0) {
            return added;
        }

        PromptLang.translate("gui.goggles.generator_stats").forGoggles(tooltip);
        PromptLang.translate("tooltip.capacityProvided")
            .style(TextFormatting.GRAY)
            .forGoggles(tooltip);

        // A source driven faster by another still only gives what its own speed is worth.
        float speed = this.getTheoreticalSpeed();
        if (speed != this.getGeneratedSpeed() && speed != 0) {
            base *= this.getGeneratedSpeed() / speed;
        }
        PromptLang.number(Math.abs(base * speed))
            .translate("generic.unit.stress")
            .style(TextFormatting.AQUA)
            .space()
            .add(PromptLang.translate("gui.goggles.at_current_speed").style(TextFormatting.DARK_GRAY))
            .forGoggles(tooltip, 1);
        return true;
    }
}
