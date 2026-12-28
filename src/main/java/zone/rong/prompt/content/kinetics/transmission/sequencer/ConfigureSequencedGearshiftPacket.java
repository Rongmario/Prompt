/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.transmission.sequencer;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** The program as the gearshift's screen left it. */
public class ConfigureSequencedGearshiftPacket
    extends BlockEntityConfigurationPacket<SequencedGearshiftBlockEntity> {

    private final List<Instruction> instructions = new ArrayList<>();

    public ConfigureSequencedGearshiftPacket() {
        super(SequencedGearshiftBlockEntity.class);
    }

    public ConfigureSequencedGearshiftPacket(BlockPos pos, List<Instruction> instructions) {
        super(SequencedGearshiftBlockEntity.class, pos);
        this.instructions.addAll(instructions);
    }

    @Override
    protected void writeSettings(PacketBuffer buffer) {
        buffer.writeByte(this.instructions.size());
        for (Instruction instruction : this.instructions) {
            buffer.writeEnumValue(instruction.instruction);
            buffer.writeEnumValue(instruction.speedModifier);
            buffer.writeVarInt(instruction.value);
        }
    }

    @Override
    protected void readSettings(PacketBuffer buffer) {
        int count = Math.min(buffer.readByte(), SequencedGearshiftBlockEntity.MAX_INSTRUCTIONS);
        for (int index = 0; index < count; index++) {
            SequencerInstructions type = buffer.readEnumValue(SequencerInstructions.class);
            InstructionSpeedModifiers modifier =
                buffer.readEnumValue(InstructionSpeedModifiers.class);
            int value = buffer.readVarInt();
            this.instructions.add(new Instruction(type, modifier,
                type.hasValueParameter ? MathHelper.clamp(value, 1, type.maxValue) : value));
        }
    }

    @Override
    protected void applySettings(EntityPlayer player, SequencedGearshiftBlockEntity gearshift) {
        if (!gearshift.computer.isAttached()) {
            gearshift.setInstructions(new ArrayList<>(this.instructions));
        }
    }
}
