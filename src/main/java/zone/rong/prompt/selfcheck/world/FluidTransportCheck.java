/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.PotionTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import org.jspecify.annotations.Nullable;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllFluids;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.fluids.FluidPropagator;
import zone.rong.prompt.content.fluids.FluidTransportBehaviour;
import zone.rong.prompt.content.fluids.drain.ItemDrainBlockEntity;
import zone.rong.prompt.content.fluids.pipes.FluidPipeBlock;
import zone.rong.prompt.content.fluids.pipes.SmartFluidPipeBlock;
import zone.rong.prompt.content.fluids.pipes.SmartFluidPipeBlockEntity;
import zone.rong.prompt.content.fluids.potion.PotionFluid;
import zone.rong.prompt.content.fluids.spout.SpoutBlockEntity;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.content.fluids.valve.FluidValveBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.kinetics.steamEngine.SteamEngineBlock;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Pumped runs, read after about seven seconds. */
public class FluidTransportCheck implements WorldCheck {

    private static final int FILL = 8000;

    @Override
    public void build(WorldServer world, BlockPos plot) {
        // Ten pipes, fast, slow and turning backwards.
        run(world, plot.add(1, 1, 1), 10, 256);
        run(world, plot.add(1, 1, 5), 10, 2);
        run(world, plot.add(1, 1, 9), 10, -64);
        // Past the range of one pump, then twice as far with a second.
        run(world, plot.add(1, 1, 13), 17, 256);
        chained(world, plot.add(1, 1, 17));

        valve(world, plot.add(16, 1, 1), false);
        valve(world, plot.add(16, 1, 9), true);
        filtered(world, plot.add(14, 6, 1));

        boiler(world, plot.add(8, 8, 8));

        // Open ends: pouring into a basin of stone, and drinking a source and a full cauldron.
        BlockPos pour = plot.add(1, 4, 3);
        run(world, pour, 2, 128);
        world.setBlockToAir(pour.east(4));
        walls(world, pour.east(4));
        drink(world, plot.add(9, 4, 3), Blocks.WATER.getDefaultState());
        drink(world, plot.add(16, 4, 3), Blocks.CAULDRON.getDefaultState()
            .withProperty(BlockCauldron.LEVEL, 3));

        // One pump drawing water and lava through the same pipe.
        BlockPos meet = plot.add(2, 4, 12);
        fill(world, meet.west());
        world.setBlockState(meet.north(), AllBlocks.FLUID_TANK.getDefaultState());
        ((FluidTankBlockEntity) world.getTileEntity(meet.north())).getTank()
            .fillInternal(new FluidStack(FluidRegistry.LAVA, FILL), true);
        world.setBlockState(meet, AllBlocks.FLUID_PIPE.getDefaultState());
        pump(world, meet.east(), 128);
        world.setBlockState(meet.east(2), AllBlocks.FLUID_TANK.getDefaultState());

        spray(world, plot.add(10, 4, 14), new FluidStack(AllFluids.MILK, FILL), MobEffects.POISON);
        spray(world, plot.add(10, 4, 18), PotionFluid.of(PotionUtils.addPotionToItemStack(
            new ItemStack(Items.POTIONITEM), PotionTypes.SWIFTNESS), FILL), null);

        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                world.setBlockState(plot.add(18 + x, 4, 14 + z), AllBlocks.FLUID_TANK.getDefaultState());
            }
        }
        world.setBlockState(plot.add(2, 4, 21), AllBlocks.SPOUT.getDefaultState());
        world.setBlockState(plot.add(5, 4, 21), AllBlocks.ITEM_DRAIN.getDefaultState());
        world.setBlockState(plot.add(8, 4, 21), AllBlocks.BASIN.getDefaultState());

        // Joins: a lone neighbour, and the wall of a glass pipe.
        BlockPos glass = plot.add(2, 6, 2);
        world.setBlockState(glass, AllBlocks.GLASS_FLUID_PIPE.getDefaultState());
        world.setBlockState(glass.east(), AllBlocks.FLUID_PIPE.getDefaultState());
        world.setBlockState(glass.east(2), AllBlocks.FLUID_TANK.getDefaultState());
        world.setBlockState(glass.east().north(), AllBlocks.FLUID_TANK.getDefaultState());
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        int fast = delivered(world, plot.add(1, 1, 1), 10, failures, "a run of ten pipes at 256");
        if (fast == 0) {
            failures.add("a pump at 256 RPM delivered nothing through ten pipes");
        }
        if (delivered(world, plot.add(1, 1, 5), 10, failures, "a slow run") != 0) {
            failures.add("fluid crossed ten pipes at 2 RPM within seven seconds");
        }
        if (delivered(world, plot.add(1, 1, 9), 10, failures, "a reversed pump") == 0) {
            failures.add("a pump turning backwards did not push towards its front");
        }
        if (delivered(world, plot.add(1, 1, 13), 17, failures, "a run of seventeen") != 0) {
            failures.add("one pump delivered through seventeen pipes");
        }
        BlockPos chain = plot.add(1, 1, 17);
        if (water(world, chain.add(9, 0, 2)) == 0) {
            failures.add("two pumps did not deliver through thirty pipes");
        }

        if (water(world, plot.add(16, 1, 1).east(5)) != 0) {
            failures.add("fluid passed a shut valve");
        }
        if (water(world, plot.add(16, 1, 9).east(5)) == 0) {
            failures.add("fluid did not pass an open valve");
        }

        BlockPos branch = plot.add(14, 6, 1);
        if (water(world, branch.add(3, 0, -1).east()) != 0
            || water(world, branch.add(3, 0, 1).east()) == 0) {
            failures.add("filtered branches held " + water(world, branch.add(4, 0, -1))
                + " through the lava filter and " + water(world, branch.add(4, 0, 1))
                + " through the water filter");
        }

        readBoiler(world, plot.add(8, 8, 8), failures);

        SmartFluidPipeBlockEntity smart =
            (SmartFluidPipeBlockEntity) world.getTileEntity(branch.add(3, 0, 1));
        ItemStack healing = PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM),
            PotionTypes.HEALING);
        ItemStack poison = PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM),
            PotionTypes.POISON);
        smart.getFiltering().setFilter(healing);
        if (!smart.passes(PotionFluid.of(healing, 1000)) || smart.passes(PotionFluid.of(poison, 1000))) {
            failures.add("a potion filter did not tell healing from poison");
        }

        BlockPos pour = plot.add(1, 4, 3).east(4);
        if (world.getBlockState(pour).getMaterial() != Material.WATER) {
            failures.add("an open pipe poured " + world.getBlockState(pour) + " instead of water");
        }
        for (BlockPos drunk : new BlockPos[] {plot.add(9, 4, 3), plot.add(16, 4, 3)}) {
            IBlockState left = world.getBlockState(drunk);
            boolean empty = left.getBlock() == Blocks.CAULDRON
                ? left.getValue(BlockCauldron.LEVEL) == 0 : left.getMaterial() == Material.AIR;
            if (!empty || water(world, drunk.east(4)) != 1000) {
                failures.add("an open pipe drinking at " + drunk + " left " + left + " and delivered "
                    + water(world, drunk.east(4)));
            }
        }

        BlockPos glass = plot.add(2, 6, 2);
        IBlockState joined = world.getBlockState(glass.east()).getActualState(world, glass.east());
        if (joined.getValue(FluidPipeBlock.WEST) || !joined.getValue(FluidPipeBlock.EAST)) {
            failures.add("a pipe joined the wall of an upright glass pipe, or not the tank");
        }

        swaps(world, plot.add(3, 1, 5), failures);

        BlockPos meet = plot.add(2, 4, 12);
        if (world.getBlockState(meet).getBlock() != Blocks.COBBLESTONE) {
            failures.add("water meeting lava in a pipe left " + world.getBlockState(meet));
        }
        if (pig(world, plot.add(10, 4, 14)).isPotionActive(MobEffects.POISON)) {
            failures.add("milk from an open pipe did not clear poison");
        }
        if (!pig(world, plot.add(10, 4, 18)).isPotionActive(MobEffects.SPEED)) {
            failures.add("a potion from an open pipe gave no effect");
        }

        layer(world, plot.add(18, 4, 14), failures);

        comparators(world, plot.add(2, 4, 21), failures);

        NBTTagCompound saved = world.getTileEntity(plot.add(4, 1, 1))
            .writeToNBT(new NBTTagCompound());
        if (!saved.getCompoundTag("Transport").getCompoundTag("west").hasKey("InboundPressure")
            && !saved.getCompoundTag("Transport").getCompoundTag("west").hasKey("OutwardPressure")) {
            failures.add("a pumped pipe saved no pressure: " + saved);
        }
    }

    /** A pipe pouring over a penned pig, which may carry an effect to be rid of. */
    private static void spray(WorldServer world, BlockPos tank, FluidStack fluid,
                              @Nullable Potion carried) {
        world.setBlockState(tank, AllBlocks.FLUID_TANK.getDefaultState());
        ((FluidTankBlockEntity) world.getTileEntity(tank)).getTank().fillInternal(fluid, true);
        pump(world, tank.east(), 64);
        world.setBlockState(tank.east(2), AllBlocks.FLUID_PIPE.getDefaultState());
        walls(world, tank.east(3));
        EntityPig pig = new EntityPig(world);
        BlockPos pen = tank.east(3);
        pig.setLocationAndAngles(pen.getX() + 0.5, pen.getY(), pen.getZ() + 0.5, 0, 0);
        pig.setNoAI(true);
        if (carried != null) {
            pig.addPotionEffect(new PotionEffect(carried, 10_000));
        }
        world.spawnEntity(pig);
    }

    private static EntityPig pig(WorldServer world, BlockPos tank) {
        return world.getEntitiesWithinAABB(EntityPig.class, new AxisAlignedBB(tank.east(3)).grow(0.5))
            .get(0);
    }

    /** Four tanks in hand, clicked on the top of a two by two tank. */
    private static void layer(WorldServer world, BlockPos corner, List<String> failures) {
        FakePlayer player = FakePlayerFactory.getMinecraft(world);
        ItemStack tanks = new ItemStack(AllBlocks.FLUID_TANK.asItem(), 5);
        player.setHeldItem(EnumHand.MAIN_HAND, tanks);
        player.setPosition(corner.getX() - 2, corner.getY(), corner.getZ() - 2);
        tanks.onItemUse(player, world, corner, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1, 0.5F);
        if (tanks.getCount() != 1 || water(world, corner.add(1, 1, 1)) < 0) {
            failures.add("placing on a two by two tank left " + tanks.getCount() + " of 5 tanks in hand");
        }
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void comparators(WorldServer world, BlockPos spout, List<String> failures) {
        BlockPos drain = spout.east(3);
        BlockPos basin = spout.east(6);
        int empty = signal(world, spout) + signal(world, drain) + signal(world, basin);
        FluidStack half = new FluidStack(FluidRegistry.WATER, 500);
        ((SpoutBlockEntity) world.getTileEntity(spout)).getTank().getPrimaryHandler().fillInternal(half, true);
        ((ItemDrainBlockEntity) world.getTileEntity(drain)).getTank().getPrimaryHandler()
            .fillInternal(new FluidStack(FluidRegistry.WATER, 750), true);
        ((BasinBlockEntity) world.getTileEntity(basin)).getInputInventory()
            .setStackInSlot(0, new ItemStack(Items.DIAMOND, 64));
        if (empty != 0 || signal(world, spout) != 8 || signal(world, drain) != 8 || signal(world, basin) != 2) {
            failures.add("comparators read " + empty + " empty, then spout " + signal(world, spout)
                + ", drain " + signal(world, drain) + ", basin " + signal(world, basin));
        }
    }

    private static int signal(WorldServer world, BlockPos pos) {
        return world.getBlockState(pos).getComparatorInputOverride(world, pos);
    }

    /** Glass and back, then into copper casing and out, on a pipe with fluid in it. */
    private static void swaps(WorldServer world, BlockPos pos, List<String> failures) {
        for (Block expected : new Block[] {AllBlocks.GLASS_FLUID_PIPE.get(), AllBlocks.FLUID_PIPE.get(),
            AllBlocks.ENCASED_FLUID_PIPE.get(), AllBlocks.FLUID_PIPE.get()}) {
            if (expected == AllBlocks.ENCASED_FLUID_PIPE.get()) {
                FluidPipeBlock.encase(world, pos);
            } else {
                IBlockState state = world.getBlockState(pos);
                ((IWrenchable) state.getBlock()).onWrenched(state, world, pos, EnumFacing.UP, null);
            }
            FluidTransportBehaviour pipe = FluidPropagator.getPipe(world, pos);
            if (world.getBlockState(pos).getBlock() != expected || pipe.getConnection(EnumFacing.WEST) == null
                || pipe.getConnection(EnumFacing.WEST).getFlow() == null) {
                failures.add("swapping a running pipe left " + world.getBlockState(pos)
                    + " and no flow, expected " + expected.getRegistryName());
                return;
            }
        }
    }

    /** Three by three and eight tall over nine burners, with eighteen engines on it. */
    private static void boiler(WorldServer world, BlockPos corner) {
        for (BlockPos pos : BlockPos.getAllInBox(corner, corner.add(2, 7, 2))) {
            world.setBlockState(pos, AllBlocks.FLUID_TANK.getDefaultState());
        }
        for (BlockPos pos : BlockPos.getAllInBox(corner.down(), corner.add(2, -1, 2))) {
            world.setBlockState(pos, AllBlocks.BLAZE_BURNER.getDefaultState());
        }
        for (int i = 0; i < 18; i++) {
            EnumFacing side = i < 9 ? EnumFacing.WEST : EnumFacing.EAST;
            BlockPos engine = corner.add(i < 9 ? -1 : 3, i % 9 / 3 * 2, i % 3);
            world.setBlockState(engine, AllBlocks.STEAM_ENGINE.getDefaultState()
                .withProperty(SteamEngineBlock.FACING, side));
        }
    }

    private static void readBoiler(WorldServer world, BlockPos corner, List<String> failures) {
        for (BlockPos pos : BlockPos.getAllInBox(corner.down(), corner.add(2, -1, 2))) {
            world.setBlockState(pos, AllBlocks.BLAZE_BURNER.getDefaultState()
                .withProperty(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SEETHING), 2);
        }
        FluidTankBlockEntity tank = (FluidTankBlockEntity) world.getTileEntity(corner);
        for (int[] supply : new int[][] {{180, 100}, {90, 50}, {0, 0}}) {
            for (int tick = 0; tick < 120; tick++) {
                if (supply[0] > 0) {
                    tank.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null)
                        .fill(new FluidStack(FluidRegistry.WATER, supply[0]), true);
                }
                tank.update();
            }
            int share = Math.round(tank.getBoiler().getEngineEfficiency(72) * 100);
            if (share != supply[1]) {
                failures.add("eighteen engines on " + supply[0] + " mB of water a tick ran at "
                    + share + " percent, expected " + supply[1]);
            }
        }
    }

    private static void drink(WorldServer world, BlockPos source, IBlockState state) {
        walls(world, source);
        pump(world, source.east(2), 128);
        world.setBlockState(source.east(), AllBlocks.FLUID_PIPE.getDefaultState());
        world.setBlockState(source.east(3), AllBlocks.FLUID_PIPE.getDefaultState());
        world.setBlockState(source.east(4), AllBlocks.FLUID_TANK.getDefaultState());
        world.setBlockState(source, state);
        BlockPos end = source.east();
        world.getBlockState(end).neighborChanged(world, end, state.getBlock(), source);
    }

    /** Stone below and on the three sides the pipe does not take. */
    private static void walls(WorldServer world, BlockPos pos) {
        for (BlockPos side : new BlockPos[] {pos.down(), pos.north(), pos.south(), pos.east()}) {
            if (world.isAirBlock(side)) {
                world.setBlockState(side, Blocks.STONE.getDefaultState());
            }
        }
    }

    /** Source tank, pump, pipes and target tank in a line eastwards. */
    private static void run(WorldServer world, BlockPos source, int pipes, int speed) {
        fill(world, source);
        pump(world, source.east(), speed);
        for (int i = 0; i < pipes; i++) {
            world.setBlockState(source.east(2 + i), AllBlocks.FLUID_PIPE.getDefaultState());
        }
        world.setBlockState(source.east(2 + pipes), AllBlocks.FLUID_TANK.getDefaultState());
    }

    /** Fifteen pipes, a second pump, and fifteen more that double back. */
    private static void chained(WorldServer world, BlockPos source) {
        fill(world, source);
        pump(world, source.east(), 256);
        for (int x = 2; x < 17; x++) {
            world.setBlockState(source.east(x), AllBlocks.FLUID_PIPE.getDefaultState());
        }
        pump(world, source.east(17), 256);
        for (int x = 18; x <= 20; x++) {
            world.setBlockState(source.east(x), AllBlocks.FLUID_PIPE.getDefaultState());
        }
        world.setBlockState(source.add(20, 0, 1), AllBlocks.FLUID_PIPE.getDefaultState());
        for (int x = 20; x > 9; x--) {
            world.setBlockState(source.add(x, 0, 2), AllBlocks.FLUID_PIPE.getDefaultState());
        }
        world.setBlockState(source.add(9, 0, 2), AllBlocks.FLUID_TANK.getDefaultState());
    }

    private static void valve(WorldServer world, BlockPos source, boolean open) {
        fill(world, source);
        pump(world, source.east(), 128);
        world.setBlockState(source.east(2), AllBlocks.FLUID_PIPE.getDefaultState());
        for (IBlockState state : AllBlocks.FLUID_VALVE.get().getBlockState().getValidStates()) {
            if (!state.getValue(FluidValveBlock.ENABLED)
                && FluidValveBlock.getPipeAxis(state) == EnumFacing.Axis.X) {
                world.setBlockState(source.east(3), state);
                if (open) {
                    EnumFacing shaft = EnumFacing.getFacingFromAxis(
                        EnumFacing.AxisDirection.POSITIVE, ((IRotate) state.getBlock())
                            .getRotationAxis(state));
                    motor(world, source.east(3).offset(shaft, -1), shaft, 32);
                }
                break;
            }
        }
        world.setBlockState(source.east(4), AllBlocks.FLUID_PIPE.getDefaultState());
        world.setBlockState(source.east(5), AllBlocks.FLUID_TANK.getDefaultState());
    }

    /** One pump feeding two branches, each through a filtered smart pipe. */
    private static void filtered(WorldServer world, BlockPos source) {
        fill(world, source);
        pump(world, source.east(), 128);
        BlockPos split = source.east(2);
        world.setBlockState(split, AllBlocks.FLUID_PIPE.getDefaultState());
        for (int side : new int[] {-1, 1}) {
            world.setBlockState(split.add(0, 0, side), AllBlocks.FLUID_PIPE.getDefaultState());
            BlockPos smart = split.add(1, 0, side);
            world.setBlockState(smart, AllBlocks.SMART_FLUID_PIPE.getDefaultState()
                .withProperty(SmartFluidPipeBlock.FACING, EnumFacing.EAST));
            ((SmartFluidPipeBlockEntity) world.getTileEntity(smart)).getFiltering()
                .setFilter(new ItemStack(side < 0 ? Items.LAVA_BUCKET : Items.WATER_BUCKET));
            world.setBlockState(smart.east(), AllBlocks.FLUID_TANK.getDefaultState());
        }
    }

    private static void fill(WorldServer world, BlockPos tank) {
        world.setBlockState(tank, AllBlocks.FLUID_TANK.getDefaultState());
        ((FluidTankBlockEntity) world.getTileEntity(tank)).getTank()
            .fillInternal(new FluidStack(FluidRegistry.WATER, FILL), true);
    }

    /** An eastward pump with its cog turned from the south. */
    private static void pump(WorldServer world, BlockPos pos, int speed) {
        world.setBlockState(pos, AllBlocks.MECHANICAL_PUMP.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        world.setBlockState(pos.south(), AllBlocks.COGWHEEL.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.X));
        motor(world, pos.south().west(), EnumFacing.EAST, speed);
    }

    private static void motor(WorldServer world, BlockPos pos, EnumFacing facing, int speed) {
        world.setBlockState(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, facing));
        ((CreativeMotorBlockEntity) world.getTileEntity(pos)).setGeneratedSpeed(speed);
    }

    private static int water(WorldServer world, BlockPos tank) {
        return world.getTileEntity(tank) instanceof FluidTankBlockEntity entity
            ? entity.getTank().getFluidAmount() : -1;
    }

    private static int delivered(WorldServer world, BlockPos source, int pipes,
                                 List<String> failures, String name) {
        int target = water(world, source.east(2 + pipes));
        if (water(world, source) + target != FILL) {
            failures.add(name + " held " + water(world, source) + " at the source and " + target
                + " at the far end of " + FILL);
        }
        return target;
    }
}
