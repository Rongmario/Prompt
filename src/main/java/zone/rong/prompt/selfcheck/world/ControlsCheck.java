/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import net.minecraft.item.EnumDyeColor;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraftforge.common.util.FakePlayer;
import zone.rong.prompt.content.kinetics.transmission.sequencer.ConfigureSequencedGearshiftPacket;
import zone.rong.prompt.content.kinetics.transmission.sequencer.Instruction;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencedGearshiftBlock;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencerInstructions;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.bearing.BearingBlock;
import zone.rong.prompt.content.contraptions.bearing.MechanicalBearingBlockEntity;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.crank.ValveHandleBlockEntity;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.selfcheck.WorldCheck;

/** The machines that are told what to do: by a value box, or by their instructions. */
public final class ControlsCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        BlockPos motor = plot.add(3, 1, 3);
        world.setBlockState(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        world.setBlockState(motor.east(), AllBlocks.SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.X));
        ((CreativeMotorBlockEntity) world.getTileEntity(motor)).setGeneratedSpeed(-100);

        BlockPos handle = plot.add(10, 1, 3);
        world.setBlockState(handle.up(), AllBlocks.MECHANICAL_BEARING.getDefaultState()
            .withProperty(BearingBlock.FACING, EnumFacing.UP));
        world.setBlockState(handle.up(2), Blocks.STONE.getDefaultState());
        world.setBlockState(handle, AllBlocks.COPPER_VALVE_HANDLE.get().getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.DOWN));

        BlockPos encased = plot.add(3, 1, 10);
        world.setBlockState(encased, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        world.setBlockState(encased.east(), AllBlocks.SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.X));

        // A motor, a standing gearshift and a bearing on top of it.
        BlockPos gearshift = plot.add(16, 2, 3);
        world.setBlockState(gearshift.down(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));
        world.setBlockState(gearshift, AllBlocks.SEQUENCED_GEARSHIFT.getDefaultState()
            .withProperty(SequencedGearshiftBlock.VERTICAL, true));
        world.setBlockState(gearshift.up(), AllBlocks.MECHANICAL_BEARING.getDefaultState()
            .withProperty(BearingBlock.FACING, EnumFacing.UP));
        world.setBlockState(gearshift.up(2), Blocks.STONE.getDefaultState());
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        float speed = ((KineticBlockEntity) world.getTileEntity(plot.add(4, 1, 3))).getSpeed();
        if (speed != -100) {
            failures.add("a motor set to -100 turns its shaft at " + speed);
        }

        BlockPos at = plot.add(10, 1, 3);
        ValveHandleBlockEntity handle = (ValveHandleBlockEntity) world.getTileEntity(at);
        MechanicalBearingBlockEntity bearing =
            (MechanicalBearingBlockEntity) world.getTileEntity(at.up());
        handle.activate(false);
        float turned = 0;
        for (int tick = 0; tick < 30; tick++) {
            handle.update();
            bearing.update();
            float angle = Math.abs(bearing.getInterpolatedAngle(0));
            turned = Math.max(turned, Math.min(angle, 360 - angle));
        }
        if (Math.abs(turned - 45) > 0.01F) {
            failures.add("a valve handle set to 45 degrees turned a bearing by " + turned);
        }

        FakePlayer dyer = player(world, at);
        dyer.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.DYE, 1, EnumDyeColor.RED.getDyeDamage()));
        world.getBlockState(at).getBlock().onBlockActivated(world, at, world.getBlockState(at), dyer,
            EnumHand.MAIN_HAND, EnumFacing.DOWN, 0.5F, 0, 0.5F);
        if (world.getBlockState(at).getBlock() != AllBlocks.dyedValveHandle(EnumDyeColor.RED).get()
            || world.getTileEntity(at) != handle) {
            failures.add("dyeing a valve handle did not keep its block entity");
        }

        this.checkGearshift(world, plot.add(16, 2, 3), failures);
        this.checkEncasing(world, plot.add(4, 1, 10), failures);
    }

    private void checkEncasing(WorldServer world, BlockPos at, List<String> failures) {
        FakePlayer player = player(world, at);
        ItemStack casing = new ItemStack(AllBlocks.ANDESITE_CASING.get(), 2);
        player.setHeldItem(EnumHand.MAIN_HAND, casing);
        world.getBlockState(at).getBlock().onBlockActivated(world, at, world.getBlockState(at), player,
            EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1, 0.5F);
        if (world.getBlockState(at).getBlock() != AllBlocks.ANDESITE_ENCASED_SHAFT.get()
            || casing.getCount() != 2 || !running(world, at)) {
            failures.add("casing did not close in a running shaft: " + world.getBlockState(at));
            return;
        }
        ((IWrenchable) world.getBlockState(at).getBlock())
            .onSneakWrenched(world.getBlockState(at), world, at, player);
        if (world.getBlockState(at).getBlock() != AllBlocks.SHAFT.get() || !running(world, at)) {
            failures.add("a wrench did not give the shaft back running: " + world.getBlockState(at));
        }
    }

    private static boolean running(WorldServer world, BlockPos pos) {
        KineticBlockEntity kinetic = (KineticBlockEntity) world.getTileEntity(pos);
        kinetic.update();
        return kinetic.getSpeed() != 0;
    }

    private static FakePlayer player(WorldServer world, BlockPos pos) {
        FakePlayer player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "[Prompt check]"));
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 2.5);
        return player;
    }

    private void checkGearshift(WorldServer world, BlockPos at, List<String> failures) {
        SequencedGearshiftBlockEntity gearshift =
            (SequencedGearshiftBlockEntity) world.getTileEntity(at);
        MechanicalBearingBlockEntity bearing =
            (MechanicalBearingBlockEntity) world.getTileEntity(at.up());
        CreativeMotorBlockEntity motor = (CreativeMotorBlockEntity) world.getTileEntity(at.down());
        for (int rpm : new int[] { 16, 64, 256 }) {
            world.setBlockToAir(at.east());
            world.getBlockState(at).getBlock()
                .updateTick(world, at, world.getBlockState(at), world.rand);
            motor.setGeneratedSpeed(rpm);
            world.setBlockState(at.east(), Blocks.REDSTONE_BLOCK.getDefaultState());

            float start = bearing.getInterpolatedAngle(0);
            float turned = 0;
            for (int pulse = 0; pulse < 2; pulse++) {
                // The second round stands for an unrelated neighbour update while still powered.
                world.getBlockState(at).getBlock()
                    .updateTick(world, at, world.getBlockState(at), world.rand);
                for (int tick = 0; tick < 40; tick++) {
                    gearshift.update();
                    bearing.update();
                    float angle = Math.abs(bearing.getInterpolatedAngle(0) - start) % 360;
                    turned = Math.max(turned, Math.min(angle, 360 - angle));
                }
            }
            if (Math.abs(turned - 90) > 0.01F || !gearshift.isIdle()) {
                failures.add("a gearshift told to turn 90 degrees at " + rpm
                    + " RPM turned a bearing by " + turned);
            }
        }

        FakePlayer player = player(world, at);
        new ConfigureSequencedGearshiftPacket(at, List.of(
            new Instruction(SequencerInstructions.DELAY, 40),
            new Instruction(SequencerInstructions.AWAIT),
            new Instruction(SequencerInstructions.END))).handle(player);
        List<Instruction> program = gearshift.getInstructions();
        if (program.size() != 3 || program.get(0).instruction != SequencerInstructions.DELAY
            || program.get(0).value != 40) {
            failures.add("a gearshift did not take the program sent to it");
        }
    }
}
