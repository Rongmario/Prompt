/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.thresholdSwitch;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** The thresholds as the switch's screen left them. */
public class ConfigureThresholdSwitchPacket
    extends BlockEntityConfigurationPacket<ThresholdSwitchBlockEntity> {

    private int offBelow;

    private int onAbove;

    private boolean inverted;

    private boolean inStacks;

    public ConfigureThresholdSwitchPacket() {
        super(ThresholdSwitchBlockEntity.class);
    }

    public ConfigureThresholdSwitchPacket(BlockPos pos, int offBelow, int onAbove,
                                          boolean inverted, boolean inStacks) {
        super(ThresholdSwitchBlockEntity.class, pos);
        this.offBelow = offBelow;
        this.onAbove = onAbove;
        this.inverted = inverted;
        this.inStacks = inStacks;
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeInt(this.offBelow);
        buffer.writeInt(this.onAbove);
        buffer.writeBoolean(this.inverted);
        buffer.writeBoolean(this.inStacks);
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        this.offBelow = buffer.readInt();
        this.onAbove = buffer.readInt();
        this.inverted = buffer.readBoolean();
        this.inStacks = buffer.readBoolean();
    }

    @Override
    protected void applySettings(EntityPlayer player, ThresholdSwitchBlockEntity switchEntity) {
        switchEntity.configure(this.offBelow, this.onAbove, this.inverted, this.inStacks);
    }
}
