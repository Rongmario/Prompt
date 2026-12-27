/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.elevator;

import zone.rong.prompt.content.decoration.slidingDoor.DoorControl;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.infrastructure.network.PromptPacket;

public class ElevatorContactEditPacket extends PromptPacket {

    public static final int SHORT_LENGTH = 4;
    public static final int LONG_LENGTH = 30;

    private BlockPos pos;
    private String shortName;
    private String longName;
    private DoorControl doorControl;

    public ElevatorContactEditPacket() {}

    public ElevatorContactEditPacket(BlockPos pos, String shortName, String longName,
                                     DoorControl doorControl) {
        this.pos = pos;
        this.shortName = shortName;
        this.longName = longName;
        this.doorControl = doorControl;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.pos);
        buffer.writeString(this.shortName);
        buffer.writeString(this.longName);
        buffer.writeEnumValue(this.doorControl);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.pos = buffer.readBlockPos();
        this.shortName = buffer.readString(SHORT_LENGTH);
        this.longName = buffer.readString(LONG_LENGTH);
        this.doorControl = buffer.readEnumValue(DoorControl.class);
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender == null || !sender.world.isBlockLoaded(this.pos)
            || sender.getDistanceSqToCenter(this.pos) > 20 * 20 || !sender.isAllowEdit()) {
            return;
        }
        if (sender.world.getTileEntity(this.pos) instanceof ElevatorContactBlockEntity contact) {
            contact.updateName(this.shortName, this.longName);
            contact.doorControls.set(this.doorControl);
        }
    }
}
