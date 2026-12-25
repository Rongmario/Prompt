/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.chassis;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;

import zone.rong.prompt.content.contraptions.MoverValueBox;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettings;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/** A chassis's reach, set with a wrench, and across its whole group when Ctrl is held. */
public class ChassisRangeBehaviour extends ScrollValueBehaviour {

    private final ChassisBlockEntity chassis;

    ChassisRangeBehaviour(ChassisBlockEntity chassis) {
        super("prompt.contraptions.chassis.range", chassis, new MoverValueBox((state, side) -> true));
        this.chassis = chassis;
        this.between(1, KineticsConfig.MAX_CHASSIS_RANGE);
        this.value = KineticsConfig.MAX_CHASSIS_RANGE / 2;
        this.requiresWrench();
    }

    @Override
    public void setValueSettings(EntityPlayer player, ValueSettings settings, boolean ctrlDown) {
        if (ctrlDown) {
            for (ChassisBlockEntity other : this.chassis.collectChassisGroup()) {
                other.range.setValueSettings(player, settings, false);
            }
            return;
        }
        super.setValueSettings(player, settings, false);
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        if (tag.hasKey("ScrollValue")) {
            super.read(tag, clientPacket);
        }
    }
}
