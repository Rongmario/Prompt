/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.selfcheck;

import java.util.List;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraft.world.WorldServer;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.decoration.girder.GirderBlock;
import zone.rong.prompt.content.decoration.placard.PlacardBlock;
import zone.rong.prompt.content.decoration.placard.PlacardBlockEntity;
import zone.rong.prompt.content.fluids.hosePulley.HosePulleyBlockEntity;
import zone.rong.prompt.content.fluids.pipes.FluidNetwork;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.content.fluids.valve.FluidValveBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.clock.CuckooClockBlockEntity;
import zone.rong.prompt.content.kinetics.steamEngine.PoweredShaftBlockEntity;
import zone.rong.prompt.content.kinetics.steamEngine.SteamEngineBlock;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.HeatLevel;

/**
 * The machines added after the trains: steam power, the fluid valve, the hose pulley, the placard,
 * the cuckoo clock and the girder.
 *
 * <p>Each build stands on its own so one failure does not hide the next. Failures go in the list
 * {@link WorldSelfCheck} prints.
 */
public final class MachinesWorldSelfCheck {

    /** Far enough from the kinetics build that nothing meshes across. */
    private static final BlockPos ENGINE = new BlockPos(-10, 5, 0);

    private static final BlockPos VALVE = new BlockPos(-10, 5, -8);

    private static final BlockPos PULLEY = new BlockPos(-10, 5, -16);

    private static final BlockPos PLACARD = new BlockPos(-16, 5, 0);

    private static final BlockPos CLOCK = new BlockPos(-16, 5, -8);

    private static final BlockPos GIRDER = new BlockPos(-16, 5, -16);

    private MachinesWorldSelfCheck() {}

    /** Puts every build in place. Read it back a few ticks later with {@link #read}. */
    public static void build(WorldServer world) {
        buildSteamEngine(world);
        buildValve(world);
        buildHosePulley(world);
        buildPlacard(world);
        buildClock(world);
        buildGirder(world);
    }

    public static void read(WorldServer world, List<String> failures) {
        readSteamEngine(world, failures);
        readValve(world, failures);
        readHosePulley(world, failures);
        readPlacard(world, failures);
        readClock(world, failures);
        readGirder(world, failures);
    }

    /** A burner under a tank, an engine on the tank, and a powered shaft in front of it. */
    private static void buildSteamEngine(WorldServer world) {
        world.setBlockState(ENGINE.down(), AllBlocks.BLAZE_BURNER.get().getDefaultState()
            .withProperty(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED));
        world.setBlockState(ENGINE, AllBlocks.FLUID_TANK.getDefaultState());
        world.setBlockState(ENGINE.up(), AllBlocks.STEAM_ENGINE.getDefaultState()
            .withProperty(SteamEngineBlock.FACING, EnumFacing.UP));
        world.setBlockState(ENGINE.up(2), AllBlocks.POWERED_SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.X));
        world.setBlockState(ENGINE.up(2).east(), AllBlocks.SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.X));
    }

    private static void readSteamEngine(WorldServer world, List<String> failures) {
        if (!(world.getTileEntity(ENGINE.up(2)) instanceof PoweredShaftBlockEntity shaft)) {
            failures.add("no powered shaft block entity at " + ENGINE.up(2));
            return;
        }
        if (shaft.getSpeed() == 0) {
            failures.add("the steam engine on a kindled tank turned the shaft not at all");
            return;
        }
        float driven = speed(world, ENGINE.up(2).east());
        if (driven != shaft.getSpeed()) {
            failures.add("the shaft beside the powered shaft turned at " + driven
                + ", expected " + shaft.getSpeed());
        }
        if (shaft.getCapacity() <= 0) {
            failures.add("the steam engine added no stress capacity");
        }
    }

    /** A filled tank, a valve, a pipe and a second tank in a row. */
    private static void buildValve(WorldServer world) {
        world.setBlockState(VALVE, AllBlocks.FLUID_TANK.getDefaultState());
        if (world.getTileEntity(VALVE) instanceof FluidTankBlockEntity tank) {
            tank.getTank().fillInternal(new FluidStack(FluidRegistry.WATER, 8000), true);
        }
        world.setBlockState(VALVE.east(), AllBlocks.FLUID_VALVE.getDefaultState()
            .withProperty(FluidValveBlock.FACING, EnumFacing.EAST)
            .withProperty(FluidValveBlock.ENABLED, false));
        world.setBlockState(VALVE.east(2), AllBlocks.FLUID_PIPE.getDefaultState());
        world.setBlockState(VALVE.east(3), AllBlocks.FLUID_TANK.getDefaultState());
    }

    /**
     * A shut valve has to break the run, and opening it has to join the two ends again.
     */
    private static void readValve(WorldServer world, List<String> failures) {
        List<IFluidHandler> shut = FluidNetwork.findHandlers(world, VALVE.east(), EnumFacing.WEST);
        if (!shut.isEmpty()) {
            failures.add("a shut valve still joined " + shut.size() + " tanks");
        }

        world.setBlockState(VALVE.east(), AllBlocks.FLUID_VALVE.getDefaultState()
            .withProperty(FluidValveBlock.FACING, EnumFacing.EAST)
            .withProperty(FluidValveBlock.ENABLED, true));
        List<IFluidHandler> open = FluidNetwork.findHandlers(world, VALVE.east(),
            EnumFacing.WEST);
        if (open.isEmpty()) {
            failures.add("an open valve joined nothing, expected the tank at the far end");
        }
    }

    /** A pulley over a pool of water, turned by a motor so the hose goes down. */
    private static void buildHosePulley(WorldServer world) {
        world.setBlockState(PULLEY, AllBlocks.HOSE_PULLEY.getDefaultState()
            .withProperty(HorizontalKineticBlock.HORIZONTAL_FACING, EnumFacing.NORTH));
        // A motor on the west side turns the pulley the way that lets the hose down.
        world.setBlockState(PULLEY.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        for (int depth = 1; depth <= 3; depth++) {
            world.setBlockState(PULLEY.down(depth), Blocks.WATER.getDefaultState());
        }
    }

    private static void readHosePulley(WorldServer world, List<String> failures) {
        if (!(world.getTileEntity(PULLEY) instanceof HosePulleyBlockEntity pulley)) {
            failures.add("no hose pulley block entity at " + PULLEY);
            return;
        }
        if (pulley.getSpeed() == 0) {
            failures.add("the motor beside the hose pulley turned it not at all");
            return;
        }
        if (pulley.getSpeed() < 0) {
            failures.add("the motor turned the hose pulley the wrong way for this check");
            return;
        }
        for (int tick = 0; tick < 200; tick++) {
            pulley.tick();
            pulley.lazyTick();
        }
        IFluidHandler handler = handler(world, PULLEY);
        FluidStack drawn = handler == null ? null : handler.drain(Integer.MAX_VALUE, false);
        if (drawn == null || drawn.amount == 0) {
            failures.add("the hose pulley drew no water out of the pool below it");
        }
        if (pulley.getOffset() <= 0) {
            failures.add("the hose never went down, offset stayed at " + pulley.getOffset());
        }
    }

    /** A placard on a wall, given an item and read back. */
    private static void buildPlacard(WorldServer world) {
        world.setBlockState(PLACARD.north(), Blocks.STONE.getDefaultState());
        world.setBlockState(PLACARD, AllBlocks.PLACARD.getDefaultState()
            .withProperty(PlacardBlock.FACING, EnumFacing.SOUTH));
    }

    private static void readPlacard(WorldServer world, List<String> failures) {
        if (!(world.getTileEntity(PLACARD) instanceof PlacardBlockEntity placard)) {
            failures.add("no placard block entity at " + PLACARD);
            return;
        }
        placard.setHeldItem(new ItemStack(Items.DIAMOND));
        placard.pulse();
        if (placard.getHeldItem().getItem() != Items.DIAMOND) {
            failures.add("the placard did not keep the item put in it");
        }
        if (!world.getBlockState(PLACARD).getValue(PlacardBlock.POWERED)) {
            failures.add("the placard sent no signal when its item changed");
        }
        if (world.getStrongPower(PLACARD) == 0 && world.getRedstonePower(PLACARD,
            EnumFacing.SOUTH) == 0) {
            failures.add("the placard's signal reached no neighbour");
        }
    }

    /** A clock on a motor, which should pick the time of day up off the world. */
    private static void buildClock(WorldServer world) {
        world.setBlockState(CLOCK, AllBlocks.CUCKOO_CLOCK.getDefaultState()
            .withProperty(HorizontalKineticBlock.HORIZONTAL_FACING, EnumFacing.SOUTH));
        world.setBlockState(CLOCK.north(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.SOUTH));
    }

    private static void readClock(WorldServer world, List<String> failures) {
        if (!(world.getTileEntity(CLOCK) instanceof CuckooClockBlockEntity clock)) {
            failures.add("no cuckoo clock block entity at " + CLOCK);
            return;
        }
        if (clock.getSpeed() == 0) {
            failures.add("the motor behind the cuckoo clock turned it not at all");
            return;
        }
        world.setWorldTime(6000L);
        clock.tick();
        if (clock.getHours() != 12) {
            failures.add("the clock read " + clock.getHours() + " o'clock at midday");
        }
    }

    /** Two girders side by side, which should grow arms towards each other. */
    private static void buildGirder(WorldServer world) {
        world.setBlockState(GIRDER, AllBlocks.METAL_GIRDER.getDefaultState());
        world.setBlockState(GIRDER.east(), AllBlocks.METAL_GIRDER.getDefaultState());
    }

    private static void readGirder(WorldServer world, List<String> failures) {
        net.minecraft.block.state.IBlockState state = world.getBlockState(GIRDER)
            .getActualState(world, GIRDER);
        if (!state.getValue(GirderBlock.X)) {
            failures.add("a girder beside another did not grow an arm towards it");
        }
        if (state.getValue(GirderBlock.Z)) {
            failures.add("a girder grew an arm where it has no neighbour");
        }
        if (!state.getValue(GirderBlock.TOP) || !state.getValue(GirderBlock.BOTTOM)) {
            failures.add("a girder standing alone in the vertical did not cap its run");
        }
    }

    private static float speed(WorldServer world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof KineticBlockEntity kinetic
            ? kinetic.getSpeed() : 0;
    }

    private static IFluidHandler handler(WorldServer world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity != null
            && blockEntity.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null)
            ? blockEntity.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null)
            : null;
    }
}
