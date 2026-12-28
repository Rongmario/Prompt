/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.gauge;

import zone.rong.prompt.infrastructure.network.PromptNetwork;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.BlockPos;
import javax.annotation.Nullable;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.foundation.item.TooltipHelper;
import zone.rong.prompt.foundation.utility.LangBuilder;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.content.kinetics.base.IRotate.StressImpact;
import zone.rong.prompt.foundation.utility.ColorHelper;

/**
 * The stressometer. Its dial reads how much of the network's capacity is in use, and the needle
 * pins past the top once the network is overstressed.
 */
public class StressGaugeBlockEntity extends GaugeBlockEntity {

    /** The gauge the client last said it was reading, so each look is said once. */
    private static @Nullable BlockPos observed;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours,
            AllAdvancements.STRESSOMETER, AllAdvancements.STRESSOMETER_MAXED);
    }

    @Override
    public void updateFromNetwork(float maxStress, float currentStress, int networkSize) {
        super.updateFromNetwork(maxStress, currentStress, networkSize);
        if (this.isOverStressed()) {
            this.computer.queue("overstressed");
        } else {
            this.computer.queue("stress_change", currentStress, maxStress);
        }
        if (!StressImpact.isEnabled()) {
            this.dialTarget = 0;
        } else if (this.isOverStressed()) {
            this.dialTarget = 1.125F;
        } else {
            this.dialTarget = maxStress == 0 ? 0 : currentStress / maxStress;
        }
        if (this.dialTarget > 0) {
            this.colour = colourFor(this.dialTarget);
        }
        this.sendData();
        this.markDirty();
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        if (this.getSpeed() == 0) {
            this.dialTarget = 0;
            this.markDirty();
            return;
        }
        this.updateFromNetwork(this.getCapacity(), this.getStress(),
            this.getOrCreateNetwork().getSize());
    }

    /** Green through yellow to red, the way Create's dial reads. */
    private static int colourFor(float fill) {
        if (fill < 0.5F) {
            return ColorHelper.mix(0x00FF00, 0xFFFF00, fill * 2);
        }
        if (fill < 1) {
            return ColorHelper.mix(0xFFFF00, 0xFF0000, fill * 2 - 1);
        }
        return 0xFF0000;
    }

    @Override
    public boolean addToGoggleTooltip(List<ITextComponent> tooltip, boolean sneaking) {
        if (!StressImpact.isEnabled()) {
            return false;
        }
        super.addToGoggleTooltip(tooltip, sneaking);

        float capacity = this.getCapacity();
        double fraction = this.getStress() / (capacity == 0 ? 1 : capacity);
        PromptLang.translate("gui.stressometer.title")
            .style(TextFormatting.GRAY)
            .forGoggles(tooltip);

        if (this.getTheoreticalSpeed() == 0) {
            PromptLang.text(TooltipHelper.makeProgressBar(3, 0))
                .translate("gui.stressometer.no_rotation")
                .style(TextFormatting.DARK_GRAY)
                .forGoggles(tooltip);
            return true;
        }

        StressImpact.getFormattedStressText(fraction).forGoggles(tooltip);
        PromptLang.translate("gui.stressometer.capacity")
            .style(TextFormatting.GRAY)
            .forGoggles(tooltip);

        float remaining = capacity - this.getStress();
        LangBuilder unit = PromptLang.translate("generic.unit.stress");
        LangBuilder line = PromptLang.number(remaining)
            .add(unit)
            .style(StressImpact.of(fraction).getRelativeColor());
        if (remaining != capacity) {
            line.text(TextFormatting.GRAY, " / ")
                .add(PromptLang.number(capacity).add(unit).style(TextFormatting.DARK_GRAY));
        }
        line.forGoggles(tooltip, 1);

        if (!this.pos.equals(observed)) {
            observed = this.pos;
            PromptNetwork.sendToServer(new GaugeObservedPacket(this.pos));
        }
        return true;
    }

    public void onObserved() {
        this.award(AllAdvancements.STRESSOMETER);
        if (MathHelper.epsilonEquals(this.dialTarget, 1)) {
            this.award(AllAdvancements.STRESSOMETER_MAXED);
        }
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        if (clientPacket && this.pos.equals(observed)) {
            observed = null;
        }
    }
}
