/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.computercraft;

import dan200.computercraft.api.lua.LuaException;
import net.minecraft.block.state.IBlockState;
import static dan200.computercraft.api.lua.ArgumentHelper.getInt;
import static dan200.computercraft.api.lua.ArgumentHelper.optInt;

import zone.rong.prompt.content.contraptions.chassis.StickerBlock;
import zone.rong.prompt.content.contraptions.chassis.StickerBlockEntity;
import zone.rong.prompt.content.kinetics.gauge.SpeedGaugeBlockEntity;
import zone.rong.prompt.content.kinetics.gauge.StressGaugeBlockEntity;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.kinetics.speedController.SpeedControllerBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.sequencer.Instruction;
import zone.rong.prompt.content.kinetics.transmission.sequencer.InstructionSpeedModifiers;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencerInstructions;

/** The peripherals of the moving parts. */
final class KineticPeripherals {

    private KineticPeripherals() {}

    static PromptPeripheral of(SpeedControllerBlockEntity controller) {
        PromptPeripheral peripheral = new PromptPeripheral("Create_RotationSpeedController", controller);
        peripheral.act("setTargetSpeed", arguments -> {
            controller.setTargetSpeed(getInt(arguments, 0));
            return null;
        });
        peripheral.read("getTargetSpeed", arguments -> LuaMethods.of(controller.getTargetSpeed()));
        return peripheral;
    }

    static PromptPeripheral of(CreativeMotorBlockEntity motor) {
        PromptPeripheral peripheral = new PromptPeripheral("Create_CreativeMotor", motor);
        peripheral.act("setGeneratedSpeed", arguments -> {
            motor.setGeneratedSpeed(getInt(arguments, 0));
            return null;
        });
        peripheral.read("getGeneratedSpeed", arguments -> LuaMethods.of(motor.getSpeedSetting()));
        return peripheral;
    }

    static PromptPeripheral of(SpeedGaugeBlockEntity gauge) {
        PromptPeripheral peripheral = new PromptPeripheral("Create_Speedometer", gauge);
        peripheral.read("getSpeed", arguments -> LuaMethods.of(gauge.getSpeed()));
        return peripheral;
    }

    static PromptPeripheral of(StressGaugeBlockEntity gauge) {
        PromptPeripheral peripheral = new PromptPeripheral("Create_Stressometer", gauge);
        peripheral.read("getStress", arguments -> LuaMethods.of(gauge.getStress()));
        peripheral.read("getStressCapacity", arguments -> LuaMethods.of(gauge.getCapacity()));
        return peripheral;
    }

    static PromptPeripheral of(SequencedGearshiftBlockEntity gearshift) {
        PromptPeripheral peripheral = new PromptPeripheral("Create_SequencedGearshift", gearshift);
        peripheral.act("rotate", arguments -> run(gearshift, SequencerInstructions.TURN_ANGLE, arguments));
        peripheral.act("move", arguments -> run(gearshift, SequencerInstructions.TURN_DISTANCE, arguments));
        peripheral.read("isRunning", arguments -> LuaMethods.of(!gearshift.isIdle()));
        return peripheral;
    }

    /** A program of one step, given its distance and, optionally, a speed from -2 to 2. */
    private static Object[] run(SequencedGearshiftBlockEntity gearshift, SequencerInstructions step,
                                Object[] arguments) throws LuaException {
        int value = Math.abs(getInt(arguments, 0));
        InstructionSpeedModifiers speed = InstructionSpeedModifiers.getByModifier(optInt(arguments, 1, 1));
        gearshift.getInstructions().clear();
        gearshift.getInstructions().add(new Instruction(step, speed, value));
        gearshift.getInstructions().add(new Instruction(SequencerInstructions.END));
        gearshift.run(0);
        return null;
    }

    static PromptPeripheral of(StickerBlockEntity sticker) {
        PromptPeripheral peripheral = new PromptPeripheral("Create_Sticker", sticker);
        peripheral.read("isExtended", arguments -> LuaMethods.of(sticker.isExtended()));
        peripheral.act("isAttachedToBlock", arguments -> {
            IBlockState state = sticker.getBlockState();
            return LuaMethods.of(sticker.isExtended() && state.getBlock() instanceof StickerBlock
                && !sticker.getWorld().getBlockState(sticker.getPos().offset(state.getValue(StickerBlock.FACING)))
                    .getMaterial().isReplaceable());
        });
        peripheral.act("extend", arguments -> setExtended(sticker, true));
        peripheral.act("retract", arguments -> setExtended(sticker, false));
        peripheral.act("toggle", arguments -> setExtended(sticker, !sticker.isExtended()));
        return peripheral;
    }

    private static Object[] setExtended(StickerBlockEntity sticker, boolean extended) {
        boolean changes = sticker.isExtended() != extended;
        sticker.setExtended(extended);
        return LuaMethods.of(changes);
    }
}
