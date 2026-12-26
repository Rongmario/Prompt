/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.contraptionControls;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.AllOreDictionary;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

/** Holds the kind of actor the controls switch, and whether they are switched off. */
public class ContraptionControlsBlockEntity extends SmartBlockEntity {

    public final Animation animation = new Animation();

    private FilteringBehaviour filtering;

    boolean disabled;
    private boolean powered;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.filtering = new FilteringBehaviour(this, new ContraptionControlsSlot())
            .withLabel("prompt.contraptions.contoller.target")
            .withPredicate(AllOreDictionary.CONTRAPTION_CONTROLLED::matches));
    }

    public ItemStack getFilter() {
        return this.filtering.getFilter();
    }

    public boolean isDisabled() {
        return this.disabled;
    }

    public void pressButton() {
        this.animation.press();
    }

    public void updatePoweredState() {
        if (this.world.isRemote) {
            return;
        }
        boolean powered = this.world.isBlockPowered(this.pos);
        if (this.powered == powered) {
            return;
        }
        this.powered = powered;
        this.disabled = powered;
        this.notifyUpdate();
    }

    @Override
    public void initialize() {
        super.initialize();
        this.updatePoweredState();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            this.animation.tick(this.disabled);
        }
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.disabled = tag.getBoolean("Disabled");
        this.powered = tag.getBoolean("Powered");
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean("Disabled", this.disabled);
        tag.setBoolean("Powered", this.powered);
        return super.write(tag, clientPacket);
    }

    static void sendStatus(EntityPlayer player, ItemStack filter, boolean enabled) {
        TextComponentTranslation state = new TextComponentTranslation(
            "prompt.contraption.controls.actor_toggle." + (enabled ? "on" : "off"));
        state.getStyle().setColor(enabled ? TextFormatting.GREEN : TextFormatting.GOLD);
        player.sendStatusMessage(filter.isEmpty()
            ? new TextComponentTranslation("prompt.contraption.controls.all_actor_toggle", state)
            : new TextComponentTranslation("prompt.contraption.controls.specific_actor_toggle",
                filter.getDisplayName(), state), true);
    }

    /** The button that sinks when pressed, and the dial that turns once the actors are off. */
    public static class Animation {

        public final LerpedFloat button = LerpedFloat.linear()
            .startWithValue(0)
            .chase(0, 0.125F, LerpedFloat.Chaser.EXP);
        public final LerpedFloat indicator = LerpedFloat.angular().startWithValue(0);

        void press() {
            this.button.setValue(1);
        }

        /** The dial turns one way while the cabin rises and the other while it sinks. */
        void spin(int targetY, int currentY) {
            this.button.tickChaser();
            this.indicator.tickChaser();

            boolean arrived = targetY == currentY;
            float current = this.indicator.getChaseTarget();
            boolean below = arrived ? current > 0 : targetY <= currentY;
            if (current == 0 && !arrived) {
                int start = below ? 181 : -181;
                this.indicator.setValue(start);
                this.indicator.updateChaseTarget(start);
                return;
            }

            int stage = Math.floorMod((int) Math.floor(current), 360) / 45;
            if (!arrived || stage != 0) {
                float step = stage == (below ? 4 : 3) ? 2.25F : 33.75F;
                this.indicator.chase(current + (below ? step : -step), 45, LerpedFloat.Chaser.LINEAR);
                return;
            }
            this.indicator.setValue(0);
            this.indicator.updateChaseTarget(0);
        }

        void tick(boolean disabled) {
            this.button.tickChaser();
            int angle = disabled ? 180 : 0;
            this.indicator.setValue(angle);
            this.indicator.updateChaseTarget(angle);
        }
    }
}
