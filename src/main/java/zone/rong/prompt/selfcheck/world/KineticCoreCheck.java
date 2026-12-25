/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundEventAccessor;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.api.stress.BlockStressValues;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmBlockEntity;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmInteractionPoint;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.kinetics.speedController.SpeedControllerBlockEntity;
import zone.rong.prompt.content.kinetics.steamEngine.PoweredShaftBlock;
import zone.rong.prompt.content.kinetics.steamEngine.SteamEngineBlock;
import zone.rong.prompt.content.kinetics.steamEngine.SteamEngineBlockEntity;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.infrastructure.config.AllConfigs;
import zone.rong.prompt.infrastructure.config.ConfigSyncPacket;
import zone.rong.prompt.infrastructure.config.KineticsConfig;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * Steam engines and their shafts, stress numbers, the machines that are cogwheels, the arm, and
 * what a broken component leaves turning.
 */
public final class KineticCoreCheck implements WorldCheck {

    /** Create's impact for every block here that has one. */
    private static final Map<String, Double> IMPACTS = Map.ofEntries(
        Map.entry("belt", 0.0D), Map.entry("chain_conveyor", 1.0D),
        Map.entry("clockwork_bearing", 4.0D), Map.entry("copper_backtank", 4.0D),
        Map.entry("crushing_wheel", 8.0D), Map.entry("cuckoo_clock", 1.0D),
        Map.entry("deployer", 4.0D), Map.entry("elevator_pulley", 4.0D),
        Map.entry("encased_fan", 2.0D), Map.entry("hose_pulley", 4.0D),
        Map.entry("mechanical_arm", 2.0D), Map.entry("mechanical_bearing", 4.0D),
        Map.entry("mechanical_crafter", 2.0D), Map.entry("mechanical_drill", 4.0D),
        Map.entry("mechanical_mixer", 4.0D), Map.entry("mechanical_piston", 4.0D),
        Map.entry("mechanical_press", 8.0D), Map.entry("mechanical_pump", 4.0D),
        Map.entry("mechanical_saw", 4.0D), Map.entry("millstone", 4.0D),
        Map.entry("mysterious_cuckoo_clock", 1.0D), Map.entry("netherite_backtank", 4.0D),
        Map.entry("rope_pulley", 4.0D), Map.entry("shaft", 0.0D),
        Map.entry("sticky_mechanical_piston", 4.0D), Map.entry("turntable", 4.0D),
        Map.entry("weighted_ejector", 2.0D));

    /** Create's capacity for every generator here. */
    private static final Map<String, Double> CAPACITIES = Map.of(
        "copper_valve_handle", 8.0D, "creative_motor", 16384.0D, "hand_crank", 8.0D,
        "large_water_wheel", 128.0D, "steam_engine", 1024.0D, "water_wheel", 32.0D,
        "windmill_bearing", 512.0D);

    @Override
    public void build(WorldServer world, BlockPos plot) {
        // Two engines face the same shaft from either side.
        engine(world, plot.add(2, 1, 1), EnumFacing.EAST, shaft(EnumFacing.Axis.Z), 2);
        world.setBlockState(plot.add(4, 1, 2), shaft(EnumFacing.Axis.Z));
        engine(world, plot.add(6, 1, 1), EnumFacing.WEST, null, 2);
        engine(world, plot.add(12, 1, 1), EnumFacing.EAST, AllBlocks.POWERED_SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Z), 1);

        motor(world, plot.add(1, 0, 5), EnumFacing.UP);
        world.setBlockState(plot.add(1, 1, 5), AllBlocks.TURNTABLE.getDefaultState());

        motor(world, plot.add(5, 1, 5), EnumFacing.EAST);
        world.setBlockState(plot.add(6, 1, 5), cog(EnumFacing.Axis.X));
        world.setBlockState(plot.add(6, 2, 6), AllBlocks.LARGE_COGWHEEL.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.X));
        world.setBlockState(plot.add(7, 2, 6), shaft(EnumFacing.Axis.X));

        BlockPos wheel = plot.add(12, 1, 5);
        motor(world, wheel.down(), EnumFacing.UP);
        world.setBlockState(wheel, AllBlocks.CHAIN_CONVEYOR.getDefaultState());
        world.setBlockState(wheel.east(6), AllBlocks.CHAIN_CONVEYOR.getDefaultState());
        world.setBlockState(wheel.east(6).down(), shaft(EnumFacing.Axis.Y));
        ((ChainConveyorBlockEntity) world.getTileEntity(wheel)).addConnection(new BlockPos(6, 0, 0));
        ((ChainConveyorBlockEntity) world.getTileEntity(wheel.east(6)))
            .addConnection(new BlockPos(-6, 0, 0));

        BlockPos cog = plot.add(4, 0, 10);
        motor(world, cog.north(), EnumFacing.SOUTH);
        world.setBlockState(cog, cog(EnumFacing.Axis.Z));
        for (int x = 1; x <= 3; x++) {
            for (int y = 0; y < 3; y++) {
                world.setBlockState(cog.add(x, y, 0), AllBlocks.MECHANICAL_CRAFTER.getDefaultState()
                    .withProperty(HorizontalKineticBlock.HORIZONTAL_FACING, EnumFacing.SOUTH));
            }
        }
        world.setBlockState(cog.west(), AllBlocks.DISPLAY_BOARD.getDefaultState()
            .withProperty(HorizontalKineticBlock.HORIZONTAL_FACING, EnumFacing.SOUTH));

        BlockPos armCog = plot.add(12, 1, 10);
        motor(world, armCog.down(), EnumFacing.UP);
        world.setBlockState(armCog, cog(EnumFacing.Axis.Y));
        arm(world, armCog.east(), armCog.add(1, 0, 2), armCog.east(3));
        world.setBlockState(armCog.west().down(), Blocks.REDSTONE_BLOCK.getDefaultState());
        arm(world, armCog.west(), armCog.add(-1, 0, 2), armCog.west(3));

        BlockPos pump = plot.add(3, 0, 15);
        world.setBlockState(pump.west(2), AllBlocks.FLUID_TANK.getDefaultState());
        ((FluidTankBlockEntity) world.getTileEntity(pump.west(2))).getTank()
            .fillInternal(new FluidStack(FluidRegistry.WATER, 8000), true);
        world.setBlockState(pump.west(), AllBlocks.FLUID_PIPE.getDefaultState());
        world.setBlockState(pump, AllBlocks.MECHANICAL_PUMP.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        world.setBlockState(pump.east(), AllBlocks.FLUID_PIPE.getDefaultState());
        world.setBlockState(pump.east(2), AllBlocks.FLUID_TANK.getDefaultState());
        world.setBlockState(pump.south(), cog(EnumFacing.Axis.X));
        motor(world, pump.south().east(), EnumFacing.WEST);
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.checkEngines(world, plot, failures);
        this.checkEnginePlacement(world, plot.add(16, 0, 19), failures);
        this.checkStressValues(failures);
        this.checkConfigFile(world, plot, failures);
        this.checkConfigSync(failures);
        this.checkSoundEvents(failures);
        this.checkSoundsPlayed(world, plot.add(21, 1, 3), failures);
        this.checkReload(world, plot.add(1, 0, 5), false, failures);
        this.checkReload(world, plot.add(1, 0, 5), true, failures);
        this.checkBrokenCog(world, plot.add(6, 1, 5), failures);
        this.checkBrokenWheel(world, plot.add(12, 1, 5), failures);
        this.checkCogMachines(world, plot, failures);
        this.checkPump(world, plot, failures);
        this.checkArms(world, plot.add(12, 1, 10), failures);
        this.checkArmRange(world, plot.add(16, 1, 15), failures);
        this.checkMovedArm(world, plot.add(3, 1, 19), failures);
    }

    private void checkEngines(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos shaft = plot.add(4, 1, 1);
        BlockPos first = shaft.west(2);
        BlockPos second = shaft.east(2);
        if (!AllBlocks.POWERED_SHAFT.has(world.getBlockState(shaft))) {
            failures.add("a steam engine left the shaft in front of it as " + world.getBlockState(shaft));
            return;
        }
        expect(failures, "speed of the powered shaft", 32, speed(world, shaft));
        expect(failures, "speed of the shaft behind the powered one", 32, speed(world, shaft.south()));
        expect(failures, "capacity from the one engine that drives a shaft", 32 * 1024,
            kinetic(world, shaft).getCapacity());
        expect(failures, "speed of a shaft right against its engine", 0, speed(world, plot.add(13, 1, 1)));
        if (AllBlocks.POWERED_SHAFT.get().getItemDropped(world.getBlockState(shaft), new Random(), 0)
            != AllBlocks.SHAFT.asItem()) {
            failures.add("a powered shaft does not drop a shaft");
        }

        world.setBlockToAir(first);
        if (!world.isUpdateScheduled(shaft, AllBlocks.POWERED_SHAFT.get())) {
            failures.add("a broken engine never told its shaft to look again");
        }
        tick(world, 25, second);
        world.immediateBlockTick(shaft, world.getBlockState(shaft), world.rand);
        expect(failures, "speed of the shaft on its second engine", 32, speed(world, shaft));

        AllBlocks.POWERED_SHAFT.get().onWrenched(world.getBlockState(shaft), world, shaft,
            EnumFacing.UP, null);
        if (world.getBlockState(shaft).getValue(PoweredShaftBlock.AXIS) != EnumFacing.Axis.Z) {
            failures.add("a wrench turned a powered shaft towards its engine");
            return;
        }

        // An engine with no tank must leave a fresh shaft to the one that has one.
        engine(world, first, EnumFacing.EAST, null, 2);
        world.setBlockToAir(first.west());
        IBlockState powered = world.getBlockState(shaft);
        world.setBlockToAir(shaft);
        world.setBlockState(shaft, powered);
        ((SteamEngineBlockEntity) world.getTileEntity(first)).lazyTick();
        ((SteamEngineBlockEntity) world.getTileEntity(second)).lazyTick();
        tick(world, 2, shaft);
        expect(failures, "speed of the shaft beside an engine with no tank", 32, speed(world, shaft));
        world.setBlockToAir(first);

        world.setBlockToAir(second);
        expect(failures, "speed of the shaft with no engine left", 0, speed(world, shaft));
        world.immediateBlockTick(shaft, world.getBlockState(shaft), world.rand);
        if (world.getBlockState(shaft) != shaft(EnumFacing.Axis.Z)) {
            failures.add("without an engine the powered shaft became " + world.getBlockState(shaft));
        }
        expect(failures, "speed of the shaft that hung off it", 0, speed(world, shaft.south()));
    }

    private void checkEnginePlacement(WorldServer world, BlockPos pos, List<String> failures) {
        SteamEngineBlock engine = AllBlocks.STEAM_ENGINE.get();
        if (engine.canPlaceBlockOnSide(world, pos, EnumFacing.UP)) {
            failures.add("a steam engine can be placed without a tank");
        }
        world.setBlockState(pos.west(), AllBlocks.FLUID_TANK.getDefaultState());
        if (!engine.canPlaceBlockOnSide(world, pos, EnumFacing.EAST)) {
            failures.add("a steam engine cannot be placed on a tank");
        }
        FakePlayer player = player(world, pos);
        IBlockState placed =
            engine.getStateForPlacement(world, pos, EnumFacing.UP, 0, 0, 0, 0, player, EnumHand.MAIN_HAND);
        if (placed.getValue(SteamEngineBlock.FACING) != EnumFacing.EAST) {
            failures.add("a steam engine beside a tank was placed as " + placed);
        }

        world.setBlockState(pos, placed.withProperty(SteamEngineBlock.FACING, EnumFacing.EAST));
        for (EnumFacing side : new EnumFacing[] { EnumFacing.SOUTH, EnumFacing.EAST }) {
            IBlockState shaft = AllBlocks.SHAFT.get().getStateForPlacement(world, pos.east(2), side,
                0, 0, 0, 0, player, EnumHand.MAIN_HAND);
            if (AllBlocks.POWERED_SHAFT.has(shaft) == (side == EnumFacing.EAST)) {
                failures.add("a shaft along " + side.getAxis() + " before an engine was placed as " + shaft);
            }
        }
    }

    private void checkStressValues(List<String> failures) {
        IMPACTS.forEach((name, impact) -> expect(failures, "stress impact of " + name,
            impact.floatValue(), (float) BlockStressValues.getImpact(block(name))));
        CAPACITIES.forEach((name, capacity) -> expect(failures, "stress capacity of " + name,
            capacity.floatValue(), (float) BlockStressValues.getCapacity(block(name))));
    }

    /** Edits the file the way a player would, then has it read again. */
    private void checkConfigFile(WorldServer world, BlockPos plot, List<String> failures) {
        Path file = Loader.instance().getConfigDir().toPath().resolve("prompt/server.cfg");
        try {
            String before = Files.readString(file);
            try {
                Configuration edited = new Configuration(file.toFile());
                edited.getCategory("kinetics").get("maxRotationSpeed").set(128);
                edited.getCategory("kinetics.stressValues.impact").get("shaft").set(3.0D);
                edited.save();
                AllConfigs.load();
                expectSettings(failures, "after an edit of the file", 128, 3);
                this.checkSpeedLimit(world, plot.add(0, 100, 0), failures);
            } finally {
                Files.writeString(file, before);
                AllConfigs.load();
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        expectSettings(failures, "after the edit was undone", 256, 0);
    }

    /** With the limit at 128, a controller stops there. */
    private void checkSpeedLimit(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, AllBlocks.ROTATION_SPEED_CONTROLLER.getDefaultState());
        SpeedControllerBlockEntity controller =
            (SpeedControllerBlockEntity) world.getTileEntity(pos);
        for (boolean down : new boolean[] { false, true, false }) {
            List<Integer> steps = new ArrayList<>();
            for (int step = 0; step < 13; step++) {
                steps.add(controller.cycleTargetSpeed(down));
            }
            expect(failures, "last speed of a controller stepped " + (down ? "down" : "up"),
                down ? -128 : 128, steps.get(12));
            if (down) {
                if (!steps.equals(List.of(64, 32, 16, 8, 4, -4, -8, -16, -32, -64, -128, -128, -128))) {
                    failures.add("a controller stepped down through " + steps);
                }
            }
        }
        world.setBlockToAir(pos);
    }

    /** A client plays by the server's settings until it leaves. */
    private void checkConfigSync(List<String> failures) {
        Configuration remote = new Configuration();
        remote.get("kinetics", "maxRotationSpeed", 128);
        remote.get("kinetics.stressValues.impact", "shaft", 3.0D);
        PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
        new ConfigSyncPacket(remote).write(buffer);
        ConfigSyncPacket received = new ConfigSyncPacket();
        received.read(buffer);
        received.handle(null);
        expectSettings(failures, "after joining a server", 128, 3);
        MinecraftForge.EVENT_BUS.post(new FMLNetworkEvent.ClientDisconnectionFromServerEvent(
            new NetworkManager(EnumPacketDirection.CLIENTBOUND)));
        expectSettings(failures, "after leaving the server", 256, 0);
    }

    private static void expectSettings(List<String> failures, String when, float speed, float impact) {
        expect(failures, "highest speed " + when, speed, KineticsConfig.MAX_ROTATION_SPEED);
        expect(failures, "impact of a shaft " + when, impact,
            (float) BlockStressValues.getImpact(AllBlocks.SHAFT.get()));
    }

    /** An entry whose recording is missing loses it on load, so its weight comes up short. */
    private void checkSoundEvents(List<String> failures) {
        JsonObject entries = new JsonParser().parse(new InputStreamReader(
            KineticCoreCheck.class.getResourceAsStream("/assets/prompt/sounds.json"),
            StandardCharsets.UTF_8)).getAsJsonObject();
        int registered = 0;
        for (ResourceLocation id : ForgeRegistries.SOUND_EVENTS.getKeys()) {
            if (!id.getNamespace().equals("prompt")) {
                continue;
            }
            registered++;
            JsonObject entry = entries.getAsJsonObject(id.getPath());
            SoundEventAccessor accessor = Minecraft.getMinecraft().getSoundHandler().getAccessor(id);
            if (entry == null || accessor == null) {
                failures.add("nothing is known of the sound " + id);
                continue;
            }
            if (accessor.getWeight() < entry.getAsJsonArray("sounds").size()) {
                failures.add("the sound " + id + " has files or events missing");
            }
            if (entry.has("subtitle") && !I18n.hasKey(entry.get("subtitle").getAsString())) {
                failures.add("the subtitle of " + id + " has no text");
            }
        }
        expect(failures, "registered sounds", entries.size(), registered);
        expect(failures, "sounds in all", 79, registered);
    }

    private void checkSoundsPlayed(WorldServer world, BlockPos pos, List<String> failures) {
        SoundLog log = new SoundLog();
        MinecraftForge.EVENT_BUS.register(log);
        world.setBlockState(pos, AllBlocks.STEAM_WHISTLE.getDefaultState());
        world.setBlockState(pos.up(), Blocks.REDSTONE_BLOCK.getDefaultState());
        world.setBlockState(pos.east(2), AllBlocks.DESK_BELL.getDefaultState());
        AllBlocks.DESK_BELL.get().onBlockActivated(world, pos.east(2), world.getBlockState(pos.east(2)),
            player(world, pos), EnumHand.MAIN_HAND, EnumFacing.UP, 0, 0, 0);
        IWrenchable.playRotateSound(world, pos);
        IWrenchable.playRemoveSound(world, pos);
        MinecraftForge.EVENT_BUS.unregister(log);
        for (String name : new String[] {
            "whistle", "desk_bell", "wrench_rotate", "wrench_remove", "wrench_remove_compounded_1"
        }) {
            if (!log.heard.contains(new ResourceLocation("prompt", name))) {
                failures.add("never heard " + name + ", only " + log.heard);
            }
        }
    }

    public static final class SoundLog {

        private final List<ResourceLocation> heard = new CopyOnWriteArrayList<>();

        @SubscribeEvent
        public void onSound(PlaySoundAtEntityEvent event) {
            this.heard.add(event.getSound().getSoundName());
        }
    }

    private void checkReload(WorldServer world, BlockPos motor, boolean olderSave,
                             List<String> failures) {
        BlockPos table = motor.up();
        IBlockState[] states = { world.getBlockState(motor), world.getBlockState(table) };
        NBTTagCompound[] saved = { save(world, motor), save(world, table) };
        if (olderSave) {
            for (NBTTagCompound tag : saved) {
                tag.getCompoundTag("Network").setFloat("Capacity", Float.POSITIVE_INFINITY);
            }
            saved[0].getCompoundTag("Network").setFloat("AddedCapacity", Float.MAX_VALUE / 4);
        }
        world.setBlockToAir(table);
        world.setBlockToAir(motor);
        for (int i = 0; i < 2; i++) {
            BlockPos pos = motor.up(i);
            world.setBlockState(pos, states[i]);
            world.removeTileEntity(pos);
            world.setTileEntity(pos, TileEntity.create(world, saved[i]));
        }
        tick(world, 2, motor, table);
        kinetic(world, motor).getOrCreateNetwork().updateNetwork();
        for (BlockPos pos : new BlockPos[] { motor, table }) {
            expect(failures, "capacity of a reloaded motor network", 32 * 16384,
                kinetic(world, pos).getCapacity());
            expect(failures, "stress on a reloaded motor network", 32 * 4, kinetic(world, pos).getStress());
        }
    }

    /** Nothing ticks between a break and the reads after it, so only the break can stop anything. */
    private void checkBrokenCog(WorldServer world, BlockPos small, List<String> failures) {
        BlockPos large = small.add(0, 1, 1);
        BlockPos shaft = large.east();
        expect(failures, "speed of the large cogwheel", -16, speed(world, large));
        world.setBlockToAir(small);
        expect(failures, "speed of the large cogwheel once its drive broke", 0, speed(world, large));
        expect(failures, "speed of the shaft on that cogwheel", 0, speed(world, shaft));

        world.setBlockState(small, cog(EnumFacing.Axis.X));
        tick(world, 2, small);
        expect(failures, "speed of the large cogwheel with its drive back", -16, speed(world, large));
        world.setBlockState(small, cog(EnumFacing.Axis.Y));
        expect(failures, "speed of the large cogwheel once its drive turned away", 0, speed(world, large));
    }

    private void checkBrokenWheel(WorldServer world, BlockPos wheel, List<String> failures) {
        BlockPos far = wheel.east(6);
        expect(failures, "speed of the shaft under the far chain conveyor", speed(world, wheel),
            speed(world, far.down()));
        world.setBlockToAir(wheel);
        expect(failures, "speed of a chain conveyor whose drive broke", 0, speed(world, far));
        expect(failures, "speed of the shaft under it", 0, speed(world, far.down()));
    }

    private void checkCogMachines(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos cog = plot.add(4, 0, 10);
        for (int x = 1; x <= 3; x++) {
            for (int y = 0; y < 3; y++) {
                expect(failures, "speed of crafter " + x + ", " + y, (x + y) % 2 == 0 ? 32 : -32,
                    speed(world, cog.add(x, y, 0)));
            }
        }
        expect(failures, "speed of the display board", -32, speed(world, cog.west()));
        expect(failures, "speed of the arm", -32, speed(world, plot.add(13, 1, 10)));
    }

    private void checkPump(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos pump = plot.add(3, 0, 15);
        expect(failures, "speed of the pump", 32, speed(world, pump));
        expect(failures, "water the pump moved", 8000,
            ((FluidTankBlockEntity) world.getTileEntity(pump.east(2))).getTank().getFluidAmount());

        BlockPos pos = plot.add(19, 0, 22);
        FakePlayer player = player(world, pos);
        player.rotationPitch = 90;
        expectPump(world, pos, player, EnumFacing.UP, "over the ground", failures);
        world.setBlockState(pos.east(), AllBlocks.FLUID_PIPE.getDefaultState());
        expectPump(world, pos, player, EnumFacing.EAST, "beside a pipe", failures);
        world.setBlockState(pos.up(), AllBlocks.FLUID_PIPE.getDefaultState());
        expectPump(world, pos, player, EnumFacing.UP, "under a pipe", failures);
    }

    private static void expectPump(WorldServer world, BlockPos pos, FakePlayer player,
                                   EnumFacing expected, String where, List<String> failures) {
        EnumFacing facing = AllBlocks.MECHANICAL_PUMP.get().getStateForPlacement(world, pos,
            EnumFacing.UP, 0, 0, 0, 0, player, EnumHand.MAIN_HAND).getValue(DirectionalKineticBlock.FACING);
        if (facing != expected) {
            failures.add("a pump placed " + where + " faces " + facing + ", expected " + expected);
        }
    }

    private void checkArms(WorldServer world, BlockPos cog, List<String> failures) {
        BlockPos locked = cog.west();
        tick(world, 200, cog.east(), locked);
        expect(failures, "diamonds the arm moved", 5, diamonds(world, cog.east(3)));
        expect(failures, "diamonds a powered arm left alone", 5, diamonds(world, cog.add(-1, 0, 2)));

        world.setBlockToAir(locked.down());
        tick(world, 200, locked);
        expect(failures, "diamonds the arm moved once unpowered", 5, diamonds(world, cog.west(3)));
    }

    private void checkArmRange(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, AllBlocks.MECHANICAL_ARM.getDefaultState());
        ArmBlockEntity arm = (ArmBlockEntity) world.getTileEntity(pos);
        for (int distance : new int[] { 4, 7 }) {
            world.setBlockState(pos.east(distance), Blocks.CHEST.getDefaultState());
            if (arm.toggleTarget(player(world, pos), pos.east(distance), false) != distance < 5) {
                failures.add("an arm got its range wrong for a chest " + distance + " blocks away");
            }
        }
    }

    /** Lifts an arm that aims at a chest, turns it a quarter and sets it down eight blocks over. */
    private void checkMovedArm(WorldServer world, BlockPos pos, List<String> failures) {
        BlockPos chest = pos.add(1, 0, 2);
        arm(world, pos, chest, pos.north(2));
        BearingContraption contraption = new BearingContraption(false, EnumFacing.UP);
        try {
            contraption.assemble(world, pos.down());
        } catch (AssemblyException e) {
            throw new IllegalStateException(e);
        }
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        StructureTransform transform =
            new StructureTransform(contraption.anchor.add(8, 0, 0), 0, 90, 0);
        contraption.addBlocksToWorld(world, transform);

        ArmBlockEntity arm =
            (ArmBlockEntity) world.getTileEntity(transform.apply(pos.subtract(contraption.anchor)));
        BlockPos expected = transform.apply(chest.subtract(contraption.anchor));
        if (arm.inputs.size() != 1 || !arm.inputs.get(0).pos.equals(expected)) {
            failures.add("a moved arm aims at "
                + (arm.inputs.isEmpty() ? "nothing" : arm.inputs.get(0).pos) + ", expected " + expected);
        }

        NBTTagCompound older = new NBTTagCompound();
        older.setLong("Pos", chest.toLong());
        BlockPos olderTarget = ArmInteractionPoint.read(older, pos).pos;
        if (!olderTarget.equals(chest)) {
            failures.add("an arm from an older save aims at " + olderTarget + ", expected " + chest);
        }
    }

    /** A kindled burner, a tank on it, an engine on its side and a shaft some way out. */
    private static void engine(WorldServer world, BlockPos pos, EnumFacing facing, IBlockState shaft,
                               int distance) {
        BlockPos tank = pos.offset(facing.getOpposite());
        world.setBlockState(tank.down(), AllBlocks.BLAZE_BURNER.getDefaultState()
            .withProperty(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED));
        world.setBlockState(tank, AllBlocks.FLUID_TANK.getDefaultState());
        if (shaft != null) {
            world.setBlockState(pos.offset(facing, distance), shaft);
        }
        world.setBlockState(pos, AllBlocks.STEAM_ENGINE.getDefaultState()
            .withProperty(SteamEngineBlock.FACING, facing));
    }

    /** An arm told to move five diamonds from one chest to another. */
    private static void arm(WorldServer world, BlockPos pos, BlockPos from, BlockPos to) {
        world.setBlockState(from, Blocks.CHEST.getDefaultState());
        world.setBlockState(to, Blocks.CHEST.getDefaultState());
        chest(world, from).setInventorySlotContents(0, new ItemStack(Items.DIAMOND, 5));
        world.setBlockState(pos, AllBlocks.MECHANICAL_ARM.getDefaultState());
        ArmBlockEntity arm = (ArmBlockEntity) world.getTileEntity(pos);
        arm.toggleTarget(player(world, pos), from, false);
        arm.toggleTarget(player(world, pos), to, true);
    }

    private static TileEntityChest chest(WorldServer world, BlockPos pos) {
        return (TileEntityChest) world.getTileEntity(pos);
    }

    private static int diamonds(WorldServer world, BlockPos pos) {
        ItemStack stack = chest(world, pos).getStackInSlot(0);
        return stack.getItem() == Items.DIAMOND ? stack.getCount() : 0;
    }

    private static Block block(String name) {
        return Block.getBlockFromName(Prompt.ID + ":" + name);
    }

    private static void motor(WorldServer world, BlockPos pos, EnumFacing facing) {
        world.setBlockState(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, facing));
        ((CreativeMotorBlockEntity) world.getTileEntity(pos)).setGeneratedSpeed(32);
    }

    private static IBlockState shaft(EnumFacing.Axis axis) {
        return AllBlocks.SHAFT.getDefaultState().withProperty(RotatedPillarKineticBlock.AXIS, axis);
    }

    private static IBlockState cog(EnumFacing.Axis axis) {
        return AllBlocks.COGWHEEL.getDefaultState().withProperty(RotatedPillarKineticBlock.AXIS, axis);
    }

    private static FakePlayer player(WorldServer world, BlockPos pos) {
        FakePlayer player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "[Prompt check]"));
        player.setPosition(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
        return player;
    }

    private static NBTTagCompound save(WorldServer world, BlockPos pos) {
        return world.getTileEntity(pos).writeToNBT(new NBTTagCompound());
    }

    private static void tick(WorldServer world, int times, BlockPos... positions) {
        for (int i = 0; i < times; i++) {
            for (BlockPos pos : positions) {
                ((SmartBlockEntity) world.getTileEntity(pos)).update();
            }
        }
    }

    private static KineticBlockEntity kinetic(WorldServer world, BlockPos pos) {
        return (KineticBlockEntity) world.getTileEntity(pos);
    }

    private static float speed(WorldServer world, BlockPos pos) {
        return kinetic(world, pos).getSpeed();
    }

    /** Written so that a NaN fails too. */
    private static void expect(List<String> failures, String what, float expected, float found) {
        if (!(expected == found)) {
            failures.add(what + ": expected " + expected + ", found " + found);
        }
    }
}
