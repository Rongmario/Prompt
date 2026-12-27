/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.slidingDoor;

import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

public class DoorControlBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<DoorControlBehaviour> TYPE = new BehaviourType<>();

    public DoorControl mode = DoorControl.ALL;

    public DoorControlBehaviour(SmartBlockEntity blockEntity) {
        super(blockEntity);
    }

    public void set(DoorControl mode) {
        if (this.mode != mode) {
            this.mode = mode;
            this.blockEntity.notifyUpdate();
        }
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        tag.setString("DoorControl", this.mode.name());
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        this.mode = tag.hasKey("DoorControl") ? DoorControl.valueOf(tag.getString("DoorControl")) : DoorControl.ALL;
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }
}
