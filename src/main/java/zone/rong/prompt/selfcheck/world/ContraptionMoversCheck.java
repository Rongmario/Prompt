/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import zone.rong.prompt.content.decoration.slidingDoor.DoorControl;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockDoor;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.bearing.BearingBlock;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.contraptions.bearing.ClockHands;
import zone.rong.prompt.content.contraptions.bearing.ClockworkBearingBlockEntity;
import zone.rong.prompt.content.contraptions.bearing.MechanicalBearingBlockEntity;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContactBlockEntity;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContraption;
import zone.rong.prompt.content.contraptions.elevator.ElevatorPulleyBlockEntity;
import zone.rong.prompt.content.contraptions.gantry.GantryCarriageBlock;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.content.contraptions.mounted.CartAssembleRailType;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlock;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.PistonState;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlockEntity;
import zone.rong.prompt.content.contraptions.piston.PistonExtensionPoleBlock;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlock;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlockEntity;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.gantry.GantryShaftBlock;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.redstone.contact.RedstoneContactBlock;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * Every mover, taking a glued slab with a chest on it somewhere and back. Most of it runs in
 * {@link #read}, which ticks the plot by hand so it can stop, reverse and reload in mid-travel.
 */
public final class ContraptionMoversCheck implements WorldCheck {

    private static final Logger LOGGER = LogManager.getLogger("PromptWorldCheck");

    private static final int DIAMONDS = 17;

    /** A sixteenth of a block per tick, so an offset lands on whole blocks exactly. */
    private static final int SLOW = 32;

    @Override
    public void build(WorldServer world, BlockPos plot) {
        BlockPos piston = livePiston(plot);
        buildPiston(world, piston, 3, false);
        buildSlab(world, piston.east(), EnumFacing.Axis.X);
        drive(world, piston.down(), -SLOW);

        BlockPos pulley = livePulley(plot);
        buildPulley(world, pulley);
        buildSlab(world, pulley.down(), EnumFacing.Axis.Y);
        world.setBlockState(pulley.down(6), Blocks.STONE.getDefaultState());
        drive(world, pulley.north(), SLOW);
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        expectSlab(world, livePiston(plot).east(4), EnumFacing.Axis.X, "the piston left running", failures);
        expectSlab(world, livePulley(plot).down(5), EnumFacing.Axis.Y, "the pulley left running", failures);

        BlockPos pos = plot.add(11, 30, 11);
        for (int poles : new int[] { 1, 3 }) {
            attempt(world, pos, "a piston with " + poles + " poles", failures,
                what -> checkPoles(world, pos, poles, what, failures));
        }
        attempt(world, pos, "a sticky piston", failures, what -> checkPiston(world, pos, what, failures));
        for (String part : new String[] { "pole", "head", "base" }) {
            attempt(world, pos, "breaking the " + part + " of a piston", failures,
                what -> checkBrokenPiston(world, pos, part, what, failures));
        }
        attempt(world, pos, "breaking a moving piston", failures,
            what -> checkBrokenMovingPiston(world, pos, what, failures));
        attempt(world, pos, "a slimed piston", failures, what -> checkSlime(world, pos, what, failures));
        for (PistonState state : new PistonState[] { PistonState.RETRACTED, PistonState.EXTENDED }) {
            attempt(world, pos, "a lifted piston, " + state.getName(), failures,
                what -> checkLiftedPiston(world, pos, state, what, failures));
        }
        for (int speed : new int[] { 32, 128, 256 }) {
            attempt(world, pos, "a piston stopped at " + speed + " RPM", failures,
                what -> checkObstacle(world, pos, speed, what, failures));
            attempt(world, pos, "a pulley stopped at " + speed + " RPM", failures,
                what -> checkFloor(world, pos, speed, what, failures));
        }
        attempt(world, pos, "a rope pulley", failures, what -> checkPulley(world, pos, what, failures));
        attempt(world, pos, "a broken rope", failures, what -> checkBrokenRope(world, pos, what, failures));
        // Away from the others, whose glue outlives the sweep until the world next ticks.
        BlockPos apart = pos.up(24);
        attempt(world, apart, "two pulleys on one platform", failures,
            what -> checkMirrored(world, apart, what, failures));
        attempt(world, pos, "an elevator", failures, what -> checkElevator(world, pos, what, failures));
        attempt(world, pos, "a gantry", failures, what -> checkGantry(world, pos, what, failures));
        attempt(world, pos, "a clockwork bearing", failures,
            what -> checkClockwork(world, pos, what, failures));
        attempt(world, pos, "a clockwork bearing broken while it turns", failures,
            what -> checkBrokenClockwork(world, pos, what, failures));
        attempt(world, pos, "a stabilized bearing", failures,
            what -> checkStabilized(world, pos, what, failures));
        attempt(world, pos, "a cart contraption", failures, what -> checkCart(world, pos, what, failures));
    }

    /** Out as far as the poles reach and back into the base, with nothing in front of the head. */
    private static void checkPoles(WorldServer world, BlockPos pos, int poles, String what,
                                   List<String> failures) {
        buildPiston(world, pos, poles, false);
        drive(world, pos.down(), -SLOW);
        run(world, pos, poles * 16 + 10);
        expectPiston(world, pos, PistonState.EXTENDED, poles, 0, what + ", extended", failures);

        drive(world, pos.down(), SLOW);
        run(world, pos, poles * 16 + 10);
        expectPiston(world, pos, PistonState.RETRACTED, 0, poles, what + ", retracted", failures);
        expect(failures, "items dropped by " + what, 0, drops(world, pos));
    }

    private static void checkPiston(WorldServer world, BlockPos pos, String what, List<String> failures) {
        buildPiston(world, pos, 4, true);
        buildSlab(world, pos.east(), EnumFacing.Axis.X);
        MechanicalPistonBlockEntity piston = (MechanicalPistonBlockEntity) world.getTileEntity(pos);
        drive(world, pos.down(), -SLOW);
        expectWithin(world, pos, 40, () -> piston.offset >= 1.5F, what + " never set off", failures);
        reload(world, pos, piston.getMovedContraption());
        run(world, pos, 50);
        expectPiston(world, pos, PistonState.EXTENDED, 4, 0, what + ", extended", failures);
        expectSlab(world, pos.east(5), EnumFacing.Axis.X, what + ", extended", failures);

        // Turned round halfway back in, so it goes out again before it comes home.
        drive(world, pos.down(), SLOW);
        run(world, pos, 40);
        drive(world, pos.down(), -SLOW);
        run(world, pos, 50);
        expectSlab(world, pos.east(5), EnumFacing.Axis.X, what + ", reversed", failures);
        drive(world, pos.down(), SLOW);
        run(world, pos, 80);
        expectPiston(world, pos, PistonState.RETRACTED, 0, 4, what + ", retracted", failures);
        expectSlab(world, pos.east(), EnumFacing.Axis.X, what + ", retracted", failures);
        expect(failures, "items dropped by " + what, 0, drops(world, pos));
    }

    /** Every part of a run breaks the rest, and only a player who pays for blocks gets them back. */
    private static void checkBrokenPiston(WorldServer world, BlockPos pos, String part, String what,
                                          List<String> failures) {
        for (boolean creative : new boolean[] { false, true }) {
            buildPiston(world, pos, 3, false);
            drive(world, pos.down(), -SLOW);
            run(world, pos, 60);
            expectPiston(world, pos, PistonState.EXTENDED, 3, 0, what + ", extended", failures);

            BlockPos broken = switch (part) {
                case "pole" -> pos.east(2);
                case "head" -> pos.east(3);
                default -> pos;
            };
            breakAs(world, broken, creative);
            for (int x = 1; x <= 3; x++) {
                if (!world.isAirBlock(pos.east(x))) {
                    failures.add(what + " left " + world.getBlockState(pos.east(x)));
                }
            }
            if (!broken.equals(pos)
                && MechanicalPistonBlock.stateOf(world, pos) != PistonState.RETRACTED) {
                failures.add(what + " left the base " + MechanicalPistonBlock.stateOf(world, pos));
            }
            expect(failures, "poles from " + what + (creative ? " in creative" : ""), creative ? 0 : 3,
                drops(world, pos, Item.getItemFromBlock(AllBlocks.PISTON_EXTENSION_POLE.get())));
            clear(world, pos);
        }
    }

    private static void checkBrokenMovingPiston(WorldServer world, BlockPos pos, String what,
                                                List<String> failures) {
        buildPiston(world, pos, 3, false);
        buildSlab(world, pos.east(), EnumFacing.Axis.X);
        drive(world, pos.down(), -SLOW);
        run(world, pos, 24);
        expect(failures, "structures moved by " + what, 1, contraptions(world, pos).size());
        breakAs(world, pos, false);
        run(world, pos, 2);

        expect(failures, "structures after " + what, 0, contraptions(world, pos).size());
        for (int x = -3; x <= 1; x++) {
            if (!world.isAirBlock(pos.east(x))) {
                failures.add(what + " left " + world.getBlockState(pos.east(x)));
            }
        }
        expectSlab(world, pos.east(2), EnumFacing.Axis.X, what, failures);
        expect(failures, "poles from " + what, 3,
            drops(world, pos, Item.getItemFromBlock(AllBlocks.PISTON_EXTENSION_POLE.get())));
    }

    private static void checkSlime(WorldServer world, BlockPos pos, String what, List<String> failures) {
        buildPiston(world, pos, 3, false);
        FakePlayer player = player(world);
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.SLIME_BALL));
        IBlockState state = world.getBlockState(pos);
        state.getBlock().onBlockActivated(world, pos, state, player, EnumHand.MAIN_HAND, EnumFacing.EAST,
            1, 0.5F, 0.5F);
        if (!MechanicalPistonBlock.isStickyPiston(world.getBlockState(pos))) {
            failures.add(what + " is not sticky");
        }
        expectPiston(world, pos, PistonState.RETRACTED, 0, 3, what, failures);
        expect(failures, "items dropped by " + what, 0, drops(world, pos));
    }

    private static void checkLiftedPiston(WorldServer world, BlockPos pos, PistonState state, String what,
                                          List<String> failures) {
        int inFront = state == PistonState.EXTENDED ? 2 : 0;
        buildPiston(world, pos, 2 - inFront, false);
        world.setBlockToAir(pos.down());
        ((MechanicalPistonBlockEntity) world.getTileEntity(pos)).setPistonState(state);
        if (inFront > 0) {
            world.setBlockState(pos.east(), pole());
            world.setBlockState(pos.east(2), AllBlocks.MECHANICAL_PISTON_HEAD.getDefaultState()
                .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        }
        glue(world, pos.west(2 - inFront), pos.east(inFront));

        BearingContraption contraption = new BearingContraption(false, EnumFacing.UP);
        try {
            contraption.assemble(world, pos.down());
        } catch (AssemblyException e) {
            throw new IllegalStateException(e);
        }
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        expect(failures, "blocks of " + what, 3, contraption.getBlocks().size());
        contraption.addBlocksToWorld(world, new StructureTransform(contraption.anchor, 0, 0, 0));
        expectPiston(world, pos, state, inFront, 2 - inFront, what, failures);
        expect(failures, "items dropped by " + what, 0, drops(world, pos));
    }

    /** Bedrock, because anything else in the way could be picked up and pushed along. */
    private static void checkObstacle(WorldServer world, BlockPos pos, int speed, String what,
                                      List<String> failures) {
        buildPiston(world, pos, 8, false);
        world.setBlockState(pos.east(), Blocks.PLANKS.getDefaultState());
        world.setBlockState(pos.east(5), Blocks.BEDROCK.getDefaultState());
        drive(world, pos.down(), -speed);
        run(world, pos, 60);
        if (world.getBlockState(pos.east(4)).getBlock() != Blocks.PLANKS) {
            failures.add(what + " has " + world.getBlockState(pos.east(4)) + " against the bedrock");
        }
        expectPiston(world, pos, PistonState.EXTENDED, 3, 5, what, failures);
    }

    private static void checkFloor(WorldServer world, BlockPos pos, int speed, String what,
                                   List<String> failures) {
        buildPulley(world, pos);
        buildSlab(world, pos.down(), EnumFacing.Axis.Y);
        world.setBlockState(pos.down(6).east(), Blocks.STONE.getDefaultState());
        drive(world, pos.north(), speed);
        run(world, pos, 80);
        expectSlab(world, pos.down(5), EnumFacing.Axis.Y, what, failures);
        expectRope(world, pos, 4, what, failures);

        // Nowhere left to go, so it must not pick the slab up again.
        drive(world, pos.north(), 0);
        drive(world, pos.north(), speed);
        run(world, pos, 3);
        expect(failures, "structures moved by " + what + " on the floor", 0,
            contraptions(world, pos).size());
    }

    private static void checkPulley(WorldServer world, BlockPos pos, String what, List<String> failures) {
        buildPulley(world, pos);
        buildSlab(world, pos.down(), EnumFacing.Axis.Y);
        PulleyBlockEntity pulley = (PulleyBlockEntity) world.getTileEntity(pos);
        drive(world, pos.north(), SLOW);
        expectWithin(world, pos, 50, () -> pulley.offset >= 2.5F, what + " never left the top", failures);
        reload(world, pos, pulley.getMovedContraption());

        PulleyBlockEntity reloaded = (PulleyBlockEntity) world.getTileEntity(pos);
        expectWithin(world, pos, 60, () -> reloaded.offset >= 5, what + " never came down", failures);
        drive(world, pos.north(), 0);
        run(world, pos, 2);
        expectSlab(world, pos.down(6), EnumFacing.Axis.Y, what + ", lowered", failures);
        expectRope(world, pos, 5, what + ", lowered", failures);

        drive(world, pos.north(), -SLOW);
        run(world, pos, 1);
        if (reloaded.offset < 4.9F || reloaded.getMovedContraption() == null
            || reloaded.getMovedContraption().posY > pos.getY() - 5.8) {
            failures.add(what + " starts back up from " + reloaded.offset + " with "
                + reloaded.getMovedContraption());
        }
        run(world, pos, 100);
        expectSlab(world, pos.down(), EnumFacing.Axis.Y, what + ", raised", failures);
        expectRope(world, pos, 0, what + ", raised", failures);
        expect(failures, "items dropped by " + what, 0, drops(world, pos));
    }

    private static void checkBrokenRope(WorldServer world, BlockPos pos, String what,
                                        List<String> failures) {
        buildPulley(world, pos);
        buildSlab(world, pos.down(), EnumFacing.Axis.Y);
        world.setBlockState(pos.down(6), Blocks.STONE.getDefaultState());
        drive(world, pos.north(), SLOW);
        run(world, pos, 80);
        expectRope(world, pos, 4, what + ", lowered", failures);
        world.setBlockToAir(pos.down(2));
        expectRope(world, pos, 0, what, failures);
        expect(failures, "rope out of a pulley with " + what, 0,
            (int) ((PulleyBlockEntity) world.getTileEntity(pos)).offset);
        expect(failures, "items dropped by " + what, 0, drops(world, pos));
    }

    private static void checkMirrored(WorldServer world, BlockPos pos, String what,
                                      List<String> failures) {
        BlockPos second = pos.east();
        buildPulley(world, pos);
        buildPulley(world, second);
        buildSlab(world, pos.down(), EnumFacing.Axis.Y);
        drive(world, pos.north(), SLOW);
        drive(world, second.north(), SLOW);
        run(world, pos, 40);

        PulleyBlockEntity first = (PulleyBlockEntity) world.getTileEntity(pos);
        PulleyBlockEntity other = (PulleyBlockEntity) world.getTileEntity(second);
        expect(failures, "structures moved by " + what, 1, contraptions(world, pos).size());
        if ((first.getMirrorParent() == null) == (other.getMirrorParent() == null)) {
            failures.add(what + " have no one owner");
            return;
        }
        PulleyBlockEntity owner = first.getMirrorParent() == null ? first : other;
        if (first.getInterpolatedOffset(0.5F) < 1
            || first.getInterpolatedOffset(0.5F) != other.getInterpolatedOffset(0.5F)) {
            failures.add(what + " hang " + first.getInterpolatedOffset(0.5F) + " and "
                + other.getInterpolatedOffset(0.5F) + " of rope");
        }

        reload(world, owner.getPos(), owner.getMovedContraption());
        drive(world, pos.north(), -SLOW);
        drive(world, second.north(), -SLOW);
        run(world, pos, 80);
        expectSlab(world, pos.down(), EnumFacing.Axis.Y, what + ", raised", failures);
        expectRope(world, pos, 0, what + ", raised", failures);
        expectRope(world, second, 0, what + ", raised", failures);
        expect(failures, "items dropped by " + what, 0, drops(world, pos));
    }

    private static void checkElevator(WorldServer world, BlockPos pos, String what,
                                      List<String> failures) {
        BlockPos top = pos.down(3);
        BlockPos bottom = top.down(5);
        world.setBlockState(pos, AllBlocks.ELEVATOR_PULLEY.getDefaultState());
        buildMotor(world, pos.west(), EnumFacing.EAST);
        buildSlab(world, top, EnumFacing.Axis.Y);
        world.setBlockState(top.west(), contact(EnumFacing.WEST));
        for (BlockPos floor : new BlockPos[] { top, bottom }) {
            world.setBlockState(floor.west(2), contact(EnumFacing.EAST));
        }

        drive(world, pos.west(), 128);
        ElevatorPulleyBlockEntity pulley = (ElevatorPulleyBlockEntity) world.getTileEntity(pos);
        pulley.clicked();
        run(world, pos, 10);
        world.setBlockState(bottom.west(3), Blocks.REDSTONE_BLOCK.getDefaultState());
        expectWithin(world, pos, 100, () -> pulley.offset >= 4, what + " never left the top", failures);
        reload(world, pos, pulley.getMovedContraption());
        ElevatorPulleyBlockEntity reloaded = (ElevatorPulleyBlockEntity) world.getTileEntity(pos);
        run(world, pos, 150);
        reloaded.clicked();
        expectSlab(world, bottom, EnumFacing.Axis.Y, what + ", lowered", failures);

        world.setBlockToAir(bottom.west(3));
        reloaded.clicked();
        run(world, pos, 10);
        world.setBlockState(top.west(3), Blocks.REDSTONE_BLOCK.getDefaultState());
        run(world, pos, 150);
        checkFloors(world, pos, reloaded, top.west(2), bottom.west(2), failures);
        reloaded.clicked();
        expectSlab(world, top, EnumFacing.Axis.Y, what + ", raised", failures);
        expect(failures, "items dropped by " + what, 0, drops(world, pos));
    }

    /** Floors are named, listed to the cabin, reported on arrival and reachable by picking one. */
    private static void checkFloors(WorldServer world, BlockPos pos, ElevatorPulleyBlockEntity pulley,
                                    BlockPos top, BlockPos bottom, List<String> failures) {
        ElevatorContactBlockEntity upper = (ElevatorContactBlockEntity) world.getTileEntity(top);
        ElevatorContactBlockEntity lower = (ElevatorContactBlockEntity) world.getTileEntity(bottom);
        if (upper.getShortName().isBlank() || lower.getShortName().isBlank()
            || upper.getShortName().equals(lower.getShortName())) {
            failures.add("elevator floors were numbered '" + lower.getShortName() + "' and '"
                + upper.getShortName() + "'");
        }
        lower.updateName("G", "Ground");
        run(world, pos, 20);
        ElevatorContraption elevator =
            (ElevatorContraption) pulley.getMovedContraption().getContraption();
        if (elevator.getFloors().stream().noneMatch(floor -> floor.shortName().equals("G"))) {
            failures.add("an elevator cabin lists floors " + elevator.getFloors() + " after a rename");
        }

        for (ElevatorContactBlockEntity floor : new ElevatorContactBlockEntity[] { lower, upper }) {
            elevator.call(world, floor.getPos().getY());
            run(world, pos, 150);
            if (!upper.getCurrentFloor().equals(floor.getShortName())) {
                failures.add("an elevator sent to floor '" + floor.getShortName() + "' reports '"
                    + upper.getCurrentFloor() + "'");
            }
        }
        checkCabinDoor(world, pulley, elevator, upper, failures);
    }

    /** A door in the cabin follows what the floor it waits at says. */
    private static void checkCabinDoor(WorldServer world, ElevatorPulleyBlockEntity pulley,
                                       ElevatorContraption elevator, ElevatorContactBlockEntity floor,
                                       List<String> failures) {
        BlockPos local = new BlockPos(0, 40, 0);
        StructureBlockInfo info = new StructureBlockInfo(local,
            Block.getBlockFromName("prompt:brass_door").getDefaultState(), null);
        elevator.getBlocks().put(local, info);
        MovementContext context = new MovementContext(world, info, elevator);
        context.position = new Vec3d(floor.getPos()).add(0, 0, 8);
        context.firstMovement = false;

        for (DoorControl mode : new DoorControl[] { DoorControl.NONE, DoorControl.ALL }) {
            floor.doorControls.set(mode);
            context.temporaryData = null;
            MovementBehaviour.get(info.state()).tick(context);
            boolean open = elevator.getBlocks().get(local).state().getValue(BlockDoor.OPEN);
            if (open != (mode == DoorControl.ALL)) {
                failures.add("a cabin door at a floor set to " + mode + " was open: " + open);
            }
        }
        elevator.getBlocks().remove(local);
    }

    private static void checkGantry(WorldServer world, BlockPos pos, String what, List<String> failures) {
        buildMotor(world, pos.west(), EnumFacing.EAST);
        for (int x = 0; x <= 6; x++) {
            world.setBlockState(pos.east(x), AllBlocks.GANTRY_SHAFT.getDefaultState()
                .withProperty(GantryShaftBlock.FACING, EnumFacing.EAST));
        }
        IBlockState carriage = AllBlocks.GANTRY_CARRIAGE.getDefaultState()
            .withProperty(GantryCarriageBlock.FACING, EnumFacing.UP);
        if (AllBlocks.GANTRY_CARRIAGE.get().getRotationAxis(carriage) != EnumFacing.Axis.Z) {
            carriage = carriage.cycleProperty(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE);
        }
        world.setBlockState(pos.up(), carriage);
        buildSlab(world, pos.up(2), EnumFacing.Axis.Y);
        glue(world, pos.up(), pos.up(2));

        drive(world, pos.west(), -SLOW);
        run(world, pos, 40);
        List<AbstractContraptionEntity> moving = contraptions(world, pos);
        expect(failures, "structures moved by " + what, 1, moving.size());
        if (moving.isEmpty()) {
            return;
        }
        reload(world, null, moving.get(0));
        run(world, pos, 80);
        expectSlab(world, pos.east(6).up(2), EnumFacing.Axis.Y, what + ", far end", failures);
        drive(world, pos.west(), SLOW);
        run(world, pos, 120);
        expectSlab(world, pos.up(2), EnumFacing.Axis.Y, what + ", near end", failures);
        if (world.getBlockState(pos.up()) != carriage) {
            failures.add(what + " came back as " + world.getBlockState(pos.up()));
        }
        expect(failures, "items dropped by " + what, 0, drops(world, pos));
    }

    /** At noon a 24 hour hand points half a turn from where it starts. */
    private static void checkClockwork(WorldServer world, BlockPos pos, String what,
                                       List<String> failures) {
        world.setBlockState(pos, AllBlocks.CLOCKWORK_BEARING.getDefaultState()
            .withProperty(BearingBlock.FACING, EnumFacing.UP));
        buildMotor(world, pos.down(), EnumFacing.UP);
        buildSlab(world, pos.up(), EnumFacing.Axis.Y);
        ClockworkBearingBlockEntity bearing = (ClockworkBearingBlockEntity) world.getTileEntity(pos);
        bearing.getBehaviour(ScrollValueBehaviour.TYPE).setValue(ClockHands.HOUR_FIRST_24.ordinal());
        drive(world, pos.down(), SLOW);
        run(world, pos, 15);
        List<AbstractContraptionEntity> moving = contraptions(world, pos);
        expect(failures, "structures moved by " + what, 1, moving.size());
        if (moving.isEmpty()) {
            return;
        }
        reload(world, pos, moving.get(0));
        run(world, pos, 5);
        drive(world, pos.down(), -SLOW);
        run(world, pos, 5);
        float angle = ((ControlledContraptionEntity) contraptions(world, pos).get(0)).getAngle(1);
        if (Math.abs(angle) < 60) {
            failures.add(what + " only turned to " + angle);
        }
        drive(world, pos.down(), 0);
        run(world, pos, 2);
        expectSlab(world, pos.up(), EnumFacing.Axis.Y, what, failures);
        expect(failures, "items dropped by " + what, 0, drops(world, pos));
    }

    private static void checkBrokenClockwork(WorldServer world, BlockPos pos, String what,
                                             List<String> failures) {
        world.setBlockState(pos, AllBlocks.CLOCKWORK_BEARING.getDefaultState()
            .withProperty(BearingBlock.FACING, EnumFacing.UP));
        buildMotor(world, pos.down(), EnumFacing.UP);
        buildSlab(world, pos.up(), EnumFacing.Axis.Y);
        drive(world, pos.down(), SLOW);
        run(world, pos, 15);
        expect(failures, "structures moved by " + what, 1, contraptions(world, pos).size());
        world.setBlockToAir(pos);
        expect(failures, "structures left by " + what, 0, contraptions(world, pos).size());
        expectSlab(world, pos.up(), EnumFacing.Axis.Y, what, failures);
    }

    /** Half a turn, with a chest held level on a second bearing at one edge of the slab. */
    private static void checkStabilized(WorldServer world, BlockPos pos, String what,
                                        List<String> failures) {
        IBlockState bearing = AllBlocks.MECHANICAL_BEARING.getDefaultState()
            .withProperty(BearingBlock.FACING, EnumFacing.UP);
        world.setBlockState(pos, bearing);
        buildMotor(world, pos.down(), EnumFacing.UP);
        buildSlab(world, pos.up(), EnumFacing.Axis.Y);
        BlockPos edge = pos.up().east();
        world.setBlockState(edge.up(), bearing);
        glue(world, edge, edge.up());
        buildChest(world, edge.up(2));

        drive(world, pos.down(), 30);
        run(world, pos, 10);
        MechanicalBearingBlockEntity mover = (MechanicalBearingBlockEntity) world.getTileEntity(pos);
        expect(failures, "structures moved by " + what, 2, contraptions(world, pos).size());
        if (mover.getMovedContraption() == null) {
            return;
        }
        reload(world, pos, mover.getMovedContraption());
        MechanicalBearingBlockEntity reloaded = (MechanicalBearingBlockEntity) world.getTileEntity(pos);
        run(world, pos, 1);
        expect(failures, "structures riding " + what + " after a reload", 1,
            reloaded.getMovedContraption() == null ? 0
                : reloaded.getMovedContraption().getPassengers().size());
        expectWithin(world, pos, 30, () -> Math.abs(reloaded.getInterpolatedAngle(0)) >= 179.9F,
            what + " never turned", failures);
        drive(world, pos.down(), 0);
        run(world, pos, 2);

        expect(failures, "structures after " + what, 0, contraptions(world, pos).size());
        expectChest(world, pos.up().add(1, 0, 1), what, failures);
        expectChest(world, pos.up(3).west(), what + ", held level", failures);
        if (world.getBlockState(pos.up(2).west()) != bearing) {
            failures.add(what + " landed as " + world.getBlockState(pos.up(2).west()));
        }
        expect(failures, "items dropped by " + what, 0, drops(world, pos));
    }

    /** From one assembler to another and back, on a cart that is pushed off each time. */
    private static void checkCart(WorldServer world, BlockPos pos, String what, List<String> failures) {
        BlockPos other = pos.south(6);
        for (BlockPos rail : BlockPos.getAllInBox(pos.north(), other.south())) {
            world.setBlockState(rail.down(), Blocks.STONE.getDefaultState());
            world.setBlockState(rail, rail.equals(pos) || rail.equals(other)
                ? AllBlocks.CART_ASSEMBLER.getDefaultState()
                    .withProperty(CartAssemblerBlock.RAIL_TYPE, CartAssembleRailType.REGULAR)
                : Blocks.RAIL.getDefaultState());
        }
        buildSlab(world, pos.up(), EnumFacing.Axis.Y);
        EntityMinecart cart = EntityMinecart.create(world, pos.getX() + 0.5, pos.getY(),
            pos.getZ() + 0.5, EntityMinecart.Type.RIDEABLE);
        world.spawnEntity(cart);

        cart = ride(world, pos, cart, pos, other, what + ", there", failures);
        ride(world, pos, cart, other, pos, what + ", back", failures);
        expect(failures, "items dropped by " + what, 0, drops(world, pos));
    }

    private static EntityMinecart ride(WorldServer world, BlockPos pos, EntityMinecart cart, BlockPos from,
                                       BlockPos to, String what, List<String> failures) {
        world.setBlockState(from.west(), Blocks.REDSTONE_BLOCK.getDefaultState());
        run(world, pos, 10);
        expect(failures, "structures moved by " + what, 1, contraptions(world, pos).size());
        world.setBlockToAir(from.west());
        cart.motionZ = to.getZ() > from.getZ() ? 0.35 : -0.35;
        run(world, pos, 6);
        cart = (EntityMinecart) reload(world, null, cart);
        run(world, pos, 30);
        expect(failures, "structures after " + what, 0, contraptions(world, pos).size());
        expectSlab(world, to.up(), EnumFacing.Axis.Y, what, failures);
        cart.motionZ = 0;
        cart.setPosition(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
        return cart;
    }

    /** A base facing east with its poles behind it, and a motor under it that does not turn yet. */
    private static void buildPiston(WorldServer world, BlockPos pos, int poles, boolean sticky) {
        world.setBlockState(pos, (sticky ? AllBlocks.STICKY_MECHANICAL_PISTON
            : AllBlocks.MECHANICAL_PISTON).getDefaultState()
            .withProperty(MechanicalPistonBlock.FACING, EnumFacing.EAST)
            .withProperty(MechanicalPistonBlock.AXIS_ALONG_FIRST_COORDINATE, true));
        for (int x = 1; x <= poles; x++) {
            world.setBlockState(pos.west(x), pole());
        }
        buildMotor(world, pos.down(), EnumFacing.UP);
    }

    private static void buildPulley(WorldServer world, BlockPos pos) {
        world.setBlockState(pos, AllBlocks.ROPE_PULLEY.getDefaultState()
            .withProperty(PulleyBlock.HORIZONTAL_AXIS, EnumFacing.Axis.Z));
        buildMotor(world, pos.north(), EnumFacing.SOUTH);
    }

    private static void buildMotor(WorldServer world, BlockPos pos, EnumFacing facing) {
        world.setBlockState(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, facing));
        drive(world, pos, 0);
    }

    /** Three by three planks across {@code normal}, glued together, with a chest in the low corner. */
    private static void buildSlab(WorldServer world, BlockPos center, EnumFacing.Axis normal) {
        for (BlockPos pos : slab(center, normal)) {
            world.setBlockState(pos, Blocks.PLANKS.getDefaultState());
        }
        BlockPos corner = slab(center, normal).iterator().next();
        buildChest(world, corner);
        glue(world, corner, center.add(center.subtract(corner)));
    }

    private static void buildChest(WorldServer world, BlockPos pos) {
        world.setBlockState(pos, Blocks.CHEST.getDefaultState());
        handler(world, pos).insertItem(3, new ItemStack(Items.DIAMOND, DIAMONDS), false);
    }

    private static Iterable<BlockPos> slab(BlockPos center, EnumFacing.Axis normal) {
        BlockPos reach = new BlockPos(normal == EnumFacing.Axis.X ? 0 : 1,
            normal == EnumFacing.Axis.Y ? 0 : 1, normal == EnumFacing.Axis.Z ? 0 : 1);
        return BlockPos.getAllInBox(center.subtract(reach), center.add(reach));
    }

    private static void glue(WorldServer world, BlockPos from, BlockPos to) {
        world.spawnEntity(new SuperGlueEntity(world, SuperGlueEntity.span(from, to)));
    }

    private static IBlockState pole() {
        return AllBlocks.PISTON_EXTENSION_POLE.getDefaultState()
            .withProperty(PistonExtensionPoleBlock.FACING, EnumFacing.EAST);
    }

    private static IBlockState contact(EnumFacing facing) {
        return AllBlocks.REDSTONE_CONTACT.getDefaultState()
            .withProperty(RedstoneContactBlock.FACING, facing);
    }

    private static void drive(WorldServer world, BlockPos motor, int speed) {
        ((CreativeMotorBlockEntity) world.getTileEntity(motor)).setGeneratedSpeed(speed);
    }

    private static void breakAs(WorldServer world, BlockPos pos, boolean creative) {
        FakePlayer player = player(world);
        player.capabilities.isCreativeMode = creative;
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.DIAMOND_AXE));
        IBlockState state = world.getBlockState(pos);
        state.getBlock().removedByPlayer(state, world, pos, player, !creative);
        if (!creative) {
            state.getBlock().harvestBlock(world, player, pos, state, null, player.getHeldItemMainhand());
        }
    }

    private static FakePlayer player(WorldServer world) {
        return new FakePlayer(world, new GameProfile(UUID.randomUUID(), "[Prompt check]"));
    }

    /** Entities first and block entities after, which is the order the world has them in. */
    private static void run(WorldServer world, BlockPos pos, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            for (Entity entity : world.getEntities(Entity.class, entity -> !entity.isDead
                && !entity.isRiding()                && area(pos).contains(entity.getPositionVector())
                && (entity instanceof AbstractContraptionEntity || entity instanceof EntityMinecart))) {
                world.updateEntity(entity);
            }
            for (TileEntity blockEntity : blockEntities(world, pos)) {
                if (blockEntity instanceof ITickable tickable && !blockEntity.isInvalid()) {
                    tickable.update();
                }
            }
        }
    }

    private static void expectWithin(WorldServer world, BlockPos pos, int ticks, BooleanSupplier done,
                                     String failure, List<String> failures) {
        for (int tick = 0; tick < ticks; tick++) {
            run(world, pos, 1);
            if (done.getAsBoolean()) {
                return;
            }
        }
        failures.add(failure);
    }

    /**
     * Puts an entity, whatever rides it and the block entity moving it through a save and back.
     *
     * @return the entity that came back
     */
    private static Entity reload(WorldServer world, @Nullable BlockPos controller, Entity entity) {
        NBTTagCompound entityTag = new NBTTagCompound();
        entity.writeToNBTOptional(entityTag);
        entityTag = entityTag.copy();
        List<Entity> riders = new ArrayList<>(entity.getRecursivePassengers());

        NBTTagCompound blockTag = null;
        if (controller != null) {
            TileEntity blockEntity = world.getTileEntity(controller);
            blockTag = blockEntity.writeToNBT(new NBTTagCompound());
            blockEntity.onChunkUnload();
            world.removeTileEntity(controller);
        }
        riders.forEach(world::removeEntityDangerously);
        world.removeEntityDangerously(entity);

        if (controller != null) {
            world.setTileEntity(controller, TileEntity.create(world, blockTag));
        }
        Entity reloaded = AnvilChunkLoader.readWorldEntity(entityTag, world, true);
        if (reloaded == null) {
            throw new IllegalStateException(entity + " did not come back from its save");
        }
        return reloaded;
    }

    private static List<AbstractContraptionEntity> contraptions(WorldServer world, BlockPos pos) {
        return world.getEntities(AbstractContraptionEntity.class,
            entity -> !entity.isDead && area(pos).contains(entity.getPositionVector()));
    }

    private static List<TileEntity> blockEntities(WorldServer world, BlockPos pos) {
        AxisAlignedBB area = area(pos);
        List<TileEntity> found = new ArrayList<>();
        for (TileEntity blockEntity : world.loadedTileEntityList) {
            if (!blockEntity.isInvalid() && area.contains(VecHelper.getCenterOf(blockEntity.getPos()))) {
                found.add(blockEntity);
            }
        }
        return found;
    }

    private static void attempt(WorldServer world, BlockPos pos, String what, List<String> failures,
                                Consumer<String> check) {
        try {
            check.accept(what);
            clear(world, pos);
        } catch (RuntimeException e) {
            LOGGER.error("{} threw", what, e);
            failures.add(what + " threw " + e);
        }
    }

    private static void clear(WorldServer world, BlockPos pos) {
        // The first sweep can set a moving structure down behind itself.
        for (int sweep = 0; sweep < 2; sweep++) {
            for (BlockPos at : BlockPos.getAllInBox(pos.add(-11, -12, -11), pos.add(12, 6, 12))) {
                if (!world.isAirBlock(at)) {
                    world.setBlockState(at, Blocks.AIR.getDefaultState(), 2);
                }
            }
            for (Entity entity : world.getEntitiesWithinAABB(Entity.class, area(pos))) {
                entity.setDead();
            }
        }
    }

    private static AxisAlignedBB area(BlockPos pos) {
        return new AxisAlignedBB(pos.add(-11, -12, -11), pos.add(13, 7, 13));
    }

    private static void expectPiston(WorldServer world, BlockPos pos, PistonState state, int inFront,
                                     int behind, String what, List<String> failures) {
        if (MechanicalPistonBlock.stateOf(world, pos) != state) {
            failures.add(what + ", has its base " + MechanicalPistonBlock.stateOf(world, pos));
        }
        for (int x = -behind - 1; x <= inFront + 1; x++) {
            Block expected = null;
            if (x == 0) {
                expected = world.getBlockState(pos).getBlock() instanceof MechanicalPistonBlock piston
                    ? piston : AllBlocks.MECHANICAL_PISTON.get();
            } else if (x > 0 && x == inFront) {
                expected = AllBlocks.MECHANICAL_PISTON_HEAD.get();
            } else if (x >= -behind && x < inFront) {
                expected = AllBlocks.PISTON_EXTENSION_POLE.get();
            }
            IBlockState found = world.getBlockState(pos.east(x));
            boolean wrong = expected == null
                ? MechanicalPistonBlock.isExtensionPole(found) || MechanicalPistonBlock.isPistonHead(found)
                : found.getBlock() != expected;
            if (wrong) {
                failures.add(what + ", has " + found + " at " + x);
            }
        }
    }

    private static void expectRope(WorldServer world, BlockPos pos, int length, String what,
                                   List<String> failures) {
        for (int y = 1; y <= 8; y++) {
            Block expected = y == length ? AllBlocks.PULLEY_MAGNET.get()
                : y < length ? AllBlocks.ROPE.get() : null;
            Block found = world.getBlockState(pos.down(y)).getBlock();
            if (expected == null ? PulleyBlock.isRope(found) : found != expected) {
                failures.add(what + ", has " + found.getRegistryName() + " " + y + " below the pulley");
            }
        }
    }

    private static void expectSlab(WorldServer world, BlockPos center, EnumFacing.Axis normal, String what,
                                   List<String> failures) {
        BlockPos corner = slab(center, normal).iterator().next();
        Map<Block, Integer> found = new HashMap<>();
        for (BlockPos pos : slab(center, normal)) {
            Block block = world.getBlockState(pos).getBlock();
            found.merge(block == AllBlocks.REDSTONE_CONTACT.get() ? Blocks.PLANKS : block, 1, Integer::sum);
        }
        if (found.getOrDefault(Blocks.PLANKS, 0) != 8) {
            failures.add(what + ", has " + found + " where its slab goes");
        }
        expectChest(world, corner, what, failures);
    }

    private static void expectChest(WorldServer world, BlockPos pos, String what, List<String> failures) {
        if (world.getBlockState(pos).getBlock() != Blocks.CHEST) {
            failures.add(what + ", has " + world.getBlockState(pos) + " for a chest");
            return;
        }
        expect(failures, "diamonds on " + what, DIAMONDS, handler(world, pos).getStackInSlot(3).getCount());
    }

    private static IItemHandler handler(WorldServer world, BlockPos pos) {
        return world.getTileEntity(pos).getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
    }

    private static int drops(WorldServer world, BlockPos pos) {
        return drops(world, pos, null);
    }

    /** Counts the items lying around, of one kind or of any, and clears them all. */
    private static int drops(WorldServer world, BlockPos pos, @Nullable Item item) {
        int count = 0;
        for (EntityItem drop : world.getEntitiesWithinAABB(EntityItem.class, area(pos),
            entity -> !entity.isDead)) {
            count += item == null || drop.getItem().getItem() == item ? drop.getItem().getCount() : 0;
            drop.setDead();
        }
        return count;
    }

    private static void expect(List<String> failures, String what, int expected, int found) {
        if (expected != found) {
            failures.add(what + ": expected " + expected + ", found " + found);
        }
    }

    private static BlockPos livePiston(BlockPos plot) {
        return plot.add(5, 3, 3);
    }

    private static BlockPos livePulley(BlockPos plot) {
        return plot.add(16, 9, 4);
    }
}
