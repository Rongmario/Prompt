/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.BlockEntityRenderers;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.base.SimpleKineticBlockEntity;
import zone.rong.prompt.content.kinetics.flywheel.FlywheelBlockEntity;
import zone.rong.prompt.content.kinetics.gauge.SpeedGaugeBlockEntity;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import zone.rong.prompt.content.kinetics.transmission.GearshiftBlock;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Every relay in one drive train, what its renderer draws, and what the gauges on it read. */
public final class RelayRenderingCheck implements WorldCheck {

    /** Off the plot, where the player is stood to feel a turntable turn. */
    public static volatile BlockPos turntable;

    /** The middle of the plot's front edge. */
    public static volatile BlockPos front;

    private static final int SPEED = 64;

    private static final Map<BlockPos, String> TURNING = new LinkedHashMap<>();

    private static BlockPos stillShaft;

    private WorldServer world;

    private BlockPos plot;

    private BlockPos speedometer;

    private BlockPos stressometer;

    private EntityItem passenger;

    private float passengerYaw;

    @Override
    public void build(WorldServer world, BlockPos plot) {
        this.world = world;
        this.plot = plot;
        front = plot.add(7, 0, 9);

        this.motor(0, 1, 0, EnumFacing.EAST);
        this.turning(1, 1, 0, "a shaft", axis(AllBlocks.SHAFT.getDefaultState(), EnumFacing.Axis.X));
        this.turning(2, 1, 0, "a cogwheel",
            axis(AllBlocks.COGWHEEL.getDefaultState(), EnumFacing.Axis.X));
        this.turning(2, 2, 0, "a meshing cogwheel",
            axis(AllBlocks.COGWHEEL.getDefaultState(), EnumFacing.Axis.X));
        this.speedometer = this.turning(3, 1, 0, "a speedometer", gauge(
            AllBlocks.SPEEDOMETER.getDefaultState()));
        this.turning(4, 1, 0, "a clutch",
            axis(AllBlocks.CLUTCH.getDefaultState(), EnumFacing.Axis.X));
        this.turning(5, 1, 0, "an encased shaft",
            axis(AllBlocks.ANDESITE_ENCASED_SHAFT.getDefaultState(), EnumFacing.Axis.X));
        this.turning(6, 1, 0, "a gearshift", axis(AllBlocks.GEARSHIFT.getDefaultState(),
            EnumFacing.Axis.X).withProperty(GearshiftBlock.POWERED, true));
        world.setBlockState(this.plot.add(6, 0, 0), Blocks.REDSTONE_BLOCK.getDefaultState());
        this.turning(7, 1, 0, "a shaft past a gearshift",
            axis(AllBlocks.SHAFT.getDefaultState(), EnumFacing.Axis.X));
        this.turning(8, 1, 0, "a large cogwheel",
            axis(AllBlocks.LARGE_COGWHEEL.getDefaultState(), EnumFacing.Axis.X));
        this.turning(8, 2, 1, "a cogwheel on a large one",
            axis(AllBlocks.COGWHEEL.getDefaultState(), EnumFacing.Axis.X));
        this.turning(9, 1, 0, "a gearbox",
            axis(AllBlocks.GEARBOX.getDefaultState(), EnumFacing.Axis.Z));
        this.turning(9, 2, 0, "a shaft up from a gearbox",
            axis(AllBlocks.SHAFT.getDefaultState(), EnumFacing.Axis.Y));
        this.turning(9, 3, 0, "a turntable", AllBlocks.TURNTABLE.getDefaultState());
        this.turning(10, 1, 0, "an encased cogwheel", encasedCog(
            AllBlocks.ANDESITE_ENCASED_COGWHEEL.getDefaultState()));
        this.turning(11, 1, 0, "an encased large cogwheel", encasedCog(
            AllBlocks.BRASS_ENCASED_LARGE_COGWHEEL.getDefaultState()));
        this.turning(12, 1, 0, "an encased chain drive",
            axis(AllBlocks.ENCASED_CHAIN_DRIVE.getDefaultState(), EnumFacing.Axis.X));
        this.turning(14, 1, 0, "a flywheel",
            axis(AllBlocks.FLYWHEEL.getDefaultState(), EnumFacing.Axis.X));
        this.turning(13, 1, 0, "a shaft into a flywheel",
            axis(AllBlocks.SHAFT.getDefaultState(), EnumFacing.Axis.X));

        this.motor(0, 1, 4, EnumFacing.EAST);
        this.stressometer = this.turning(1, 1, 4, "a stressometer", gauge(
            AllBlocks.STRESSOMETER.getDefaultState()));
        world.setBlockState(this.plot.add(2, 0, 4), Blocks.REDSTONE_BLOCK.getDefaultState());
        this.turning(2, 1, 4, "a powered clutch", axis(AllBlocks.CLUTCH.getDefaultState(),
            EnumFacing.Axis.X).withProperty(GearshiftBlock.POWERED, true));
        stillShaft = this.plot.add(3, 1, 4);
        world.setBlockState(stillShaft,
            axis(AllBlocks.SHAFT.getDefaultState(), EnumFacing.Axis.X));

        // A powered run holds its carriage still and hands it the rotation instead.
        this.motor(5, 1, 4, EnumFacing.EAST);
        world.setBlockState(this.plot.add(6, 0, 4), Blocks.REDSTONE_BLOCK.getDefaultState());
        for (int x = 6; x <= 8; x++) {
            this.turning(x, 1, 4, "a gantry shaft", AllBlocks.GANTRY_SHAFT.getDefaultState()
                .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST)
                .withProperty(GearshiftBlock.POWERED, true));
        }
        this.turning(7, 2, 4, "a gantry carriage", AllBlocks.GANTRY_CARRIAGE.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP)
            .withProperty(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, false));

        this.motor(10, 1, 3, EnumFacing.SOUTH);
        this.turning(10, 1, 4, "a cuckoo clock", AllBlocks.CUCKOO_CLOCK.getDefaultState()
            .withProperty(HorizontalKineticBlock.HORIZONTAL_FACING, EnumFacing.SOUTH));
        this.motor(12, 0, 4, EnumFacing.UP);
        this.turning(12, 1, 4, "an upright cogwheel",
            axis(AllBlocks.COGWHEEL.getDefaultState(), EnumFacing.Axis.Y));
        this.turning(13, 1, 4, "a mechanical arm", AllBlocks.MECHANICAL_ARM.getDefaultState());

        this.motor(15, 0, 5, EnumFacing.UP);
        turntable = this.turning(15, 1, 5, "a turntable on a motor",
            AllBlocks.TURNTABLE.getDefaultState());
        this.motor(3, 0, 7, EnumFacing.UP);
        BlockPos carrier = this.turning(3, 1, 7, "a turntable under an item",
            AllBlocks.TURNTABLE.getDefaultState());
        this.passenger = new EntityItem(world, carrier.getX() + 0.5, carrier.getY() + 0.5,
            carrier.getZ() + 0.5, new ItemStack(Blocks.STONE));
        this.passenger.motionX = this.passenger.motionY = this.passenger.motionZ = 0;
        this.passenger.setInfinitePickupDelay();
        this.passengerYaw = this.passenger.rotationYaw;
        world.spawnEntity(this.passenger);
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        TURNING.forEach((pos, what) -> {
            if (!(world.getTileEntity(pos) instanceof KineticBlockEntity kinetic)
                || kinetic.getSpeed() == 0) {
                failures.add(what + " in the relay train does not turn");
            }
        });
        this.gauges(failures);
        if (this.passenger.rotationYaw == this.passengerYaw) {
            failures.add("a turntable does not turn the item lying on it");
        }
    }

    private void gauges(List<String> failures) {
        float[][] scale = { { 0, 0 }, { 15, 0.225F }, { 30, 0.45F }, { -65, 0.6F }, { 100, 0.75F },
            { 256, 1.125F } };
        for (float[] point : scale) {
            float dial = SpeedGaugeBlockEntity.dialTargetFor(point[0]);
            if (Math.abs(dial - point[1]) > 1.0E-4F) {
                failures.add("a speedometer's dial sits at " + dial + " for " + point[0] + " rpm, not "
                    + point[1]);
            }
        }

        IBlockState state = this.world.getBlockState(this.speedometer);
        int power = state.getComparatorInputOverride(this.world, this.speedometer);
        if (power != 9) {
            failures.add("a comparator reads " + power + " from a speedometer at " + SPEED + " rpm, not 9");
        }

        KineticBlockEntity stress = (KineticBlockEntity) this.world.getTileEntity(this.stressometer);
        int size = stress.getOrCreateNetwork().getSize();
        stress.onSpeedChanged(0);
        if (stress.getNetworkSize() != size) {
            failures.add("a stressometer calls its network " + stress.getNetworkSize() + " parts, not "
                + size);
        }
    }

    /** What every renderer in the train writes. Call on the client thread with the plot loaded. */
    public static void readClient(List<String> failures) {
        World client = Minecraft.getMinecraft().world;
        TURNING.forEach((pos, what) -> {
            TileEntity blockEntity = client.getTileEntity(pos);
            List<float[]> now = blockEntity == null ? List.of() : drawn(blockEntity, 0);
            if (now.isEmpty()) {
                failures.add(what + " draws nothing");
            } else if (same(now, drawn(blockEntity, 0.5F))) {
                failures.add(what + " is drawn standing still");
            }
        });
        TileEntity still = client.getTileEntity(stillShaft);
        if (!same(drawn(still, 0), drawn(still, 0.5F))) {
            failures.add("a shaft past a powered clutch is drawn turning");
        }

        flash(client, stillShaft, failures);
        ease(client, failures);
    }

    /** A network that has just been overstressed turns its parts red. */
    private static void flash(World client, BlockPos pos, List<String> failures) {
        NBTTagCompound network = new NBTTagCompound();
        network.setFloat("Stress", 2);
        network.setFloat("Capacity", 1);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setFloat("Speed", SPEED);
        tag.setTag("Network", network);

        SimpleKineticBlockEntity shaft = new SimpleKineticBlockEntity();
        shaft.setWorld(client);
        shaft.onDataPacket(null, new SPacketUpdateTileEntity(pos, 0, tag));
        shaft.setPos(pos);
        shaft.tick();
        shaft.tick();
        float[] vertex = drawn(shaft, 0).get(0);
        if (vertex[4] > vertex[3] * 0.5F) {
            failures.add("an overstressed shaft is drawn " + Arrays.toString(vertex) + ", not red");
        }
    }

    /** A flywheel gathers speed instead of starting at its shaft's. */
    private static void ease(World client, List<String> failures) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setFloat("Speed", SPEED);
        FlywheelBlockEntity flywheel = new FlywheelBlockEntity();
        flywheel.setWorld(client);
        flywheel.handleUpdateTag(tag);
        flywheel.tick();
        float angle = flywheel.getAngle(0);
        if (Math.abs(angle - 0.3F) > 1.0E-3F) {
            failures.add("a flywheel starts by turning " + angle + " degrees, not 0.3");
        }
    }

    private static List<float[]> drawn(TileEntity blockEntity, float partialTick) {
        BlockEntityRenderer<TileEntity> renderer = BlockEntityRenderers.rendererFor(blockEntity);
        ClientBaseCheck.Vertices vertices = new ClientBaseCheck.Vertices();
        if (renderer != null) {
            renderer.render(blockEntity, partialTick, new PoseStack(), type -> vertices, 0xF000F0, 0);
        }
        return vertices.all;
    }

    private static boolean same(List<float[]> first, List<float[]> second) {
        return Arrays.deepEquals(first.toArray(), second.toArray());
    }

    private BlockPos turning(int x, int y, int z, String what, IBlockState state) {
        BlockPos pos = this.plot.add(x, y, z);
        this.world.setBlockState(pos, state);
        TURNING.put(pos, what);
        return pos;
    }

    private void motor(int x, int y, int z, EnumFacing facing) {
        BlockPos pos = this.turning(x, y, z, "a motor", AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, facing));
        ((CreativeMotorBlockEntity) this.world.getTileEntity(pos)).setGeneratedSpeed(SPEED);
    }

    private static IBlockState gauge(IBlockState state) {
        return state.withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP)
            .withProperty(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true);
    }

    private static IBlockState encasedCog(IBlockState state) {
        return axis(state, EnumFacing.Axis.X).withProperty(EncasedCogwheelBlock.TOP_SHAFT, true)
            .withProperty(EncasedCogwheelBlock.BOTTOM_SHAFT, true);
    }

    private static IBlockState axis(IBlockState state, EnumFacing.Axis axis) {
        return state.withProperty(RotatedPillarKineticBlock.AXIS, axis);
    }
}
