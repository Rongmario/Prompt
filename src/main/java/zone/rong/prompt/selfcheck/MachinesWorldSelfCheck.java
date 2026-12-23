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
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.EnumHand;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.api.behaviour.MovingInteractionBehaviour;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsBlock;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsMovingInteraction;
import zone.rong.prompt.content.decoration.copycat.CopycatBlock;
import zone.rong.prompt.content.decoration.copycat.CopycatBlockEntity;
import zone.rong.prompt.content.decoration.copycat.CopycatPanelBlock;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorConnections;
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

    private static final BlockPos COPYCAT = new BlockPos(-22, 5, 0);

    private static final BlockPos CONVEYOR = new BlockPos(-22, 5, -8);

    private static final BlockPos BEARING = new BlockPos(-22, 5, -16);

    private MachinesWorldSelfCheck() {}

    /** Puts every build in place. Read it back a few ticks later with {@link #read}. */
    public static void build(WorldServer world) {
        buildSteamEngine(world);
        buildValve(world);
        buildHosePulley(world);
        buildPlacard(world);
        buildClock(world);
        buildGirder(world);
        buildCopycat(world);
        buildChainConveyor(world);
        buildControls(world);
    }

    public static void read(WorldServer world, List<String> failures) {
        readSteamEngine(world, failures);
        readValve(world, failures);
        readHosePulley(world, failures);
        readPlacard(world, failures);
        readClock(world, failures);
        readGirder(world, failures);
        readCopycat(world, failures);
        readChainConveyor(world, failures);
        readControls(world, failures);
    }

    /** A burner under a tank, an engine on the tank, and a powered shaft two blocks in front of it. */
    private static void buildSteamEngine(WorldServer world) {
        world.setBlockState(ENGINE.down(), AllBlocks.BLAZE_BURNER.get().getDefaultState()
            .withProperty(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED));
        world.setBlockState(ENGINE, AllBlocks.FLUID_TANK.getDefaultState());
        world.setBlockState(ENGINE.up(), AllBlocks.STEAM_ENGINE.getDefaultState()
            .withProperty(SteamEngineBlock.FACING, EnumFacing.UP));
        world.setBlockState(ENGINE.up(3), AllBlocks.POWERED_SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.X));
        world.setBlockState(ENGINE.up(3).east(), AllBlocks.SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.X));
    }

    private static void readSteamEngine(WorldServer world, List<String> failures) {
        if (!(world.getTileEntity(ENGINE.up(3)) instanceof PoweredShaftBlockEntity shaft)) {
            failures.add("no powered shaft block entity at " + ENGINE.up(3));
            return;
        }
        if (shaft.getSpeed() == 0) {
            failures.add("the steam engine on a kindled tank turned the shaft not at all");
            return;
        }
        float driven = speed(world, ENGINE.up(3).east());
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
            failures.add("no cuckoo clock block entity at " + CLOCK + ", found "
                + world.getBlockState(CLOCK));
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

    /** A copycat panel, to be given a block to wear. */
    private static void buildCopycat(WorldServer world) {
        world.setBlockState(COPYCAT, AllBlocks.COPYCAT_PANEL.getDefaultState()
            .withProperty(CopycatPanelBlock.FACING, EnumFacing.NORTH));
    }

    private static void readCopycat(WorldServer world, List<String> failures) {
        if (!(world.getTileEntity(COPYCAT) instanceof CopycatBlockEntity copycat)) {
            failures.add("no copycat block entity at " + COPYCAT);
            return;
        }

        IBlockState bare = AllBlocks.COPYCAT_PANEL.get().getExtendedState(
            world.getBlockState(COPYCAT), world, COPYCAT);
        if (!(bare instanceof IExtendedBlockState unworn)
            || unworn.getValue(CopycatBlock.MATERIAL) != null) {
            failures.add("a copycat wearing nothing still handed the model a material");
        }

        copycat.setMaterial(Blocks.STONE.getDefaultState());
        if (!copycat.hasMaterial()) {
            failures.add("a copycat given stone to wear kept nothing");
            return;
        }

        IBlockState worn = AllBlocks.COPYCAT_PANEL.get().getExtendedState(
            world.getBlockState(COPYCAT), world, COPYCAT);
        if (!(worn instanceof IExtendedBlockState extended)
            || extended.getValue(CopycatBlock.MATERIAL) != Blocks.STONE.getDefaultState()) {
            failures.add("the copycat did not hand its material to the model");
        }
        if (CopycatBlock.materialOf(new ItemStack(Blocks.STONE)) == null) {
            failures.add("a copycat would not wear stone");
        }
        if (CopycatBlock.materialOf(new ItemStack(Blocks.OAK_STAIRS)) != null) {
            failures.add("a copycat offered to wear stairs, which do not fill their block");
        }
    }

    /** Two wheels six blocks apart, a chain between them, and a chest under the far one. */
    private static void buildChainConveyor(WorldServer world) {
        world.setBlockState(CONVEYOR, AllBlocks.CHAIN_CONVEYOR.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Z));
        world.setBlockState(CONVEYOR.west(6), AllBlocks.CHAIN_CONVEYOR.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Z));
        world.setBlockState(CONVEYOR.north(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.SOUTH));
        world.setBlockState(CONVEYOR.west(6).down(), Blocks.CHEST.getDefaultState());
    }

    private static void readChainConveyor(WorldServer world, List<String> failures) {
        if (!(world.getTileEntity(CONVEYOR) instanceof ChainConveyorBlockEntity wheel)
            || !(world.getTileEntity(CONVEYOR.west(6))
                instanceof ChainConveyorBlockEntity far)) {
            failures.add("no chain conveyor block entities at " + CONVEYOR);
            return;
        }
        if (wheel.getSpeed() == 0) {
            failures.add("the motor beside the chain conveyor turned it not at all");
            return;
        }

        String problem = ChainConveyorConnections.validate(CONVEYOR, CONVEYOR.west(6));
        if (problem != null) {
            failures.add("a six block chain was refused: " + problem);
            return;
        }
        if (ChainConveyorConnections.validate(CONVEYOR, CONVEYOR.east()) == null) {
            failures.add("a one block chain was allowed, which is below the shortest run");
        }

        wheel.addConnection(CONVEYOR.west(6).subtract(CONVEYOR));
        far.addConnection(CONVEYOR.subtract(CONVEYOR.west(6)));
        if (!wheel.put(CONVEYOR.west(6).subtract(CONVEYOR), new ItemStack(Items.IRON_INGOT))) {
            failures.add("the chain conveyor would not take a package onto its chain");
            return;
        }

        // Long enough for a six block run at the speed a creative motor gives.
        for (int i = 0; i < 600 && !wheel.getPackages().isEmpty(); i++) {
            wheel.tick();
        }
        if (!wheel.getPackages().isEmpty()) {
            failures.add("the package never reached the far end of the chain");
            return;
        }

        TileEntity chest = world.getTileEntity(CONVEYOR.west(6).down());
        IItemHandler handler = chest == null ? null
            : chest.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
        if (handler == null || !containsIron(handler)) {
            failures.add("the chain conveyor did not hand its package to the chest below");
            return;
        }

        // Leave room for four ingots, send ten, and count what comes out the other end.
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            handler.extractItem(slot, 64, false);
            handler.insertItem(slot, slot == 0 ? new ItemStack(Items.IRON_INGOT, 60)
                : new ItemStack(Blocks.COBBLESTONE, 64), false);
        }
        wheel.put(CONVEYOR.west(6).subtract(CONVEYOR), new ItemStack(Items.IRON_INGOT, 10));
        for (int i = 0; i < 600 && !wheel.getPackages().isEmpty(); i++) {
            wheel.tick();
        }
        int loose = 0;
        for (EntityItem item : world.getEntitiesWithinAABB(EntityItem.class,
            new AxisAlignedBB(CONVEYOR.west(6)).grow(3))) {
            loose += item.getItem().getItem() == Items.IRON_INGOT ? item.getItem().getCount() : 0;
        }
        int stored = handler.getStackInSlot(0).getCount();
        if (stored != 64 || loose != 6) {
            failures.add("ten ingots sent to a chest with room for four left " + (stored - 60)
                + " inside and " + loose + " outside");
        }

        wheel.put(CONVEYOR.west(6).subtract(CONVEYOR), new ItemStack(Items.GOLD_INGOT));
        wheel.removeConnection(CONVEYOR.west(6).subtract(CONVEYOR));
        if (world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(CONVEYOR).grow(3),
            item -> item.getItem().getItem() == Items.GOLD_INGOT).isEmpty()) {
            failures.add("cutting a chain destroyed the package riding it");
        }
    }

    private static boolean containsIron(IItemHandler handler) {
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (handler.getStackInSlot(slot).getItem() == Items.IRON_INGOT) {
                return true;
            }
        }
        return false;
    }

    /** A bearing with controls on the structure it swings, which a player can bind to. */
    private static void buildControls(WorldServer world) {
        world.setBlockState(BEARING, AllBlocks.MECHANICAL_BEARING.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));
        world.setBlockState(BEARING.down(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));
        world.setBlockState(BEARING.up(), AllBlocks.ANDESITE_CASING.getDefaultState());
        world.setBlockState(BEARING.up(2), AllBlocks.CONTROLS.getDefaultState()
            .withProperty(ControlsBlock.FACING, EnumFacing.NORTH));
    }

    private static void readControls(WorldServer world, List<String> failures) {
        if (!(MovingInteractionBehaviour.get(AllBlocks.CONTROLS.getDefaultState())
            instanceof ControlsMovingInteraction behaviour)) {
            failures.add("the controls have no interaction behaviour on a moving structure");
            return;
        }

        List<ControlledContraptionEntity> contraptions =
            world.getEntities(ControlledContraptionEntity.class, entity -> true);
        if (contraptions.isEmpty()) {
            failures.add("the bearing assembled no contraption to put a rider on");
            return;
        }

        ControlledContraptionEntity contraption = contraptions.get(0);
        BlockPos localPos = new BlockPos(0, 2, 0);
        EntityPlayer player = FakePlayerFactory.getMinecraft(world);

        if (!behaviour.handlePlayerInteraction(player, EnumHand.MAIN_HAND, localPos,
            contraption)) {
            failures.add("clicking the controls on a contraption bound nobody to them");
            return;
        }
        if (!localPos.equals(contraption.getControlsSeat())) {
            failures.add("the contraption kept the controls seat at "
                + contraption.getControlsSeat() + ", expected " + localPos);
        }
        if (player.getRidingEntity() != contraption) {
            failures.add("the player at the controls is not riding the contraption");
        }
        if (contraption.getPassengerPosition(player, 1.0F) == null) {
            failures.add("the contraption gave the rider at its controls no position");
        }
        // The rider is left on board. A fake player has no connection, so stepping off would
        // teleport a player that is not there.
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
