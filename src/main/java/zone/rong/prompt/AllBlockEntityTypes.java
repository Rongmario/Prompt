/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import zone.rong.prompt.content.kinetics.steamWhistle.WhistleBlockEntity;
import zone.rong.prompt.content.schematics.cannon.SchematicannonBlockEntity;
import zone.rong.prompt.content.schematics.SchematicTableBlockEntity;
import zone.rong.prompt.content.decoration.slidingDoor.SlidingDoorBlockEntity;
import zone.rong.prompt.content.redstone.link.controller.LecternControllerBlockEntity;
import zone.rong.prompt.content.redstone.lectern.LecternBlockEntity;
import zone.rong.prompt.content.trains.track.TrackBlockEntity;
import zone.rong.prompt.content.trains.track.TrackPortalBlockEntity;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlockEntity;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsBlockEntity;
import zone.rong.prompt.content.fluids.pipes.FluidPipeBlockEntity;
import zone.rong.prompt.content.fluids.pipes.StraightPipeBlockEntity;
import zone.rong.prompt.backport.registrate.BlockEntityEntry;
import zone.rong.prompt.content.logistics.crate.CreativeCrateBlockEntity;
import zone.rong.prompt.content.logistics.chute.ChuteBlockEntity;
import zone.rong.prompt.content.logistics.chute.SmartChuteBlockEntity;
import zone.rong.prompt.content.logistics.depot.DepotBlockEntity;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlockEntity;
import zone.rong.prompt.content.logistics.packagePort.frogport.FrogportBlockEntity;
import zone.rong.prompt.content.logistics.packagePort.postbox.PostboxBlockEntity;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import zone.rong.prompt.content.kinetics.flywheel.FlywheelBlockEntity;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmBlockEntity;
import zone.rong.prompt.content.fluids.drain.ItemDrainBlockEntity;
import zone.rong.prompt.content.kinetics.fan.NozzleBlockEntity;
import zone.rong.prompt.content.kinetics.gauge.SpeedGaugeBlockEntity;
import zone.rong.prompt.content.kinetics.gauge.StressGaugeBlockEntity;
import zone.rong.prompt.content.kinetics.turntable.TurntableBlockEntity;
import zone.rong.prompt.content.contraptions.actors.psi.PortableFluidInterfaceBlockEntity;
import zone.rong.prompt.content.contraptions.actors.psi.PortableStorageInterfaceBlockEntity;
import zone.rong.prompt.content.decoration.copycat.CopycatBlockEntity;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.content.decoration.placard.PlacardBlockEntity;
import zone.rong.prompt.content.fluids.hosePulley.HosePulleyBlockEntity;
import zone.rong.prompt.content.kinetics.clock.CuckooClockBlockEntity;
import zone.rong.prompt.content.kinetics.steamEngine.PoweredShaftBlockEntity;
import zone.rong.prompt.content.kinetics.steamEngine.SteamEngineBlockEntity;
import zone.rong.prompt.content.fluids.pipes.SmartFluidPipeBlockEntity;
import zone.rong.prompt.content.fluids.valve.FluidValveBlockEntity;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlockEntity;
import zone.rong.prompt.content.fluids.pump.PumpBlockEntity;
import zone.rong.prompt.content.fluids.spout.SpoutBlockEntity;
import zone.rong.prompt.content.fluids.tank.CreativeFluidTankBlockEntity;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.content.trains.display.FlapDisplayBlockEntity;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packager.repackager.RepackagerBlockEntity;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterBlockEntity;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlockEntity;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;
import zone.rong.prompt.content.redstone.deskBell.DeskBellBlockEntity;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlockEntity;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlockEntity;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlockEntity;
import zone.rong.prompt.content.redstone.diodes.PoweredLatchBlockEntity;
import zone.rong.prompt.content.redstone.diodes.PulseExtenderBlockEntity;
import zone.rong.prompt.content.redstone.diodes.PulseRepeaterBlockEntity;
import zone.rong.prompt.content.redstone.diodes.PulseTimerBlockEntity;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlockEntity;
import zone.rong.prompt.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import zone.rong.prompt.content.logistics.depot.EjectorBlockEntity;
import zone.rong.prompt.content.logistics.itemHatch.ItemHatchBlockEntity;
import zone.rong.prompt.content.logistics.tunnel.BeltTunnelBlockEntity;
import zone.rong.prompt.content.logistics.tunnel.BrassTunnelBlockEntity;
import zone.rong.prompt.content.logistics.funnel.FunnelBlockEntity;
import zone.rong.prompt.content.logistics.vault.ItemVaultBlockEntity;
import zone.rong.prompt.content.kinetics.base.SimpleKineticBlockEntity;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.chainDrive.ChainDriveBlockEntity;
import zone.rong.prompt.content.kinetics.chainDrive.ChainGearshiftBlockEntity;
import zone.rong.prompt.content.kinetics.crank.HandCrankBlockEntity;
import zone.rong.prompt.content.kinetics.crank.ValveHandleBlockEntity;
import zone.rong.prompt.content.kinetics.crusher.CrushingWheelBlockEntity;
import zone.rong.prompt.content.kinetics.crusher.CrushingWheelControllerBlockEntity;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlockEntity;
import zone.rong.prompt.content.kinetics.drill.DrillBlockEntity;
import zone.rong.prompt.content.contraptions.actors.harvester.HarvesterBlockEntity;
import zone.rong.prompt.content.contraptions.actors.roller.RollerBlockEntity;
import zone.rong.prompt.content.kinetics.fan.EncasedFanBlockEntity;
import zone.rong.prompt.content.kinetics.speedController.SpeedControllerBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity;
import zone.rong.prompt.content.kinetics.millstone.MillstoneBlockEntity;
import zone.rong.prompt.content.kinetics.gearbox.GearboxBlockEntity;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.kinetics.mixer.MechanicalMixerBlockEntity;
import zone.rong.prompt.content.kinetics.press.MechanicalPressBlockEntity;
import zone.rong.prompt.content.kinetics.saw.SawBlockEntity;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.ClutchBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.GearshiftBlockEntity;
import zone.rong.prompt.content.kinetics.waterwheel.LargeWaterWheelBlockEntity;
import zone.rong.prompt.content.kinetics.waterwheel.WaterWheelBlockEntity;
import zone.rong.prompt.content.contraptions.chassis.ChassisBlockEntity;
import zone.rong.prompt.content.contraptions.bearing.ClockworkBearingBlockEntity;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlockEntity;
import zone.rong.prompt.content.contraptions.bearing.MechanicalBearingBlockEntity;
import zone.rong.prompt.content.contraptions.bearing.WindmillBearingBlockEntity;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContactBlockEntity;
import zone.rong.prompt.content.contraptions.elevator.ElevatorPulleyBlockEntity;
import zone.rong.prompt.content.contraptions.gantry.GantryCarriageBlockEntity;
import zone.rong.prompt.content.kinetics.gantry.GantryShaftBlockEntity;
import zone.rong.prompt.content.redstone.rail.ControllerRailBlockEntity;
import zone.rong.prompt.content.contraptions.chassis.StickerBlockEntity;
import zone.rong.prompt.content.trains.bogey.StandardBogeyBlockEntity;
import zone.rong.prompt.content.trains.observer.TrackObserverBlockEntity;
import zone.rong.prompt.content.trains.signal.SignalBlockEntity;
import zone.rong.prompt.content.trains.station.StationBlockEntity;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlockEntity;
import zone.rong.prompt.backport.registrate.BlockEntry;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlockEntity;
import zone.rong.prompt.content.equipment.armor.BacktankBlockEntity;
import zone.rong.prompt.content.equipment.bell.HauntedBellBlockEntity;
import zone.rong.prompt.content.equipment.bell.PeculiarBellBlockEntity;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlockEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;

public final class AllBlockEntityTypes {

    public static final BlockEntityEntry<BacktankBlockEntity> BACKTANK = Prompt.REGISTRATE
        .blockEntity("backtank", BacktankBlockEntity.class, BacktankBlockEntity::new)
        .validBlocks(AllBlocks.COPPER_BACKTANK, AllBlocks.NETHERITE_BACKTANK)
        .register();

    public static final BlockEntityEntry<PeculiarBellBlockEntity> PECULIAR_BELL =
        Prompt.REGISTRATE
            .blockEntity("peculiar_bell", PeculiarBellBlockEntity.class,
                PeculiarBellBlockEntity::new)
            .validBlocks(AllBlocks.PECULIAR_BELL)
            .register();

    public static final BlockEntityEntry<HauntedBellBlockEntity> HAUNTED_BELL = Prompt.REGISTRATE
        .blockEntity("haunted_bell", HauntedBellBlockEntity.class, HauntedBellBlockEntity::new)
        .validBlocks(AllBlocks.HAUNTED_BELL)
        .register();

    public static final BlockEntityEntry<WhistleBlockEntity> STEAM_WHISTLE = Prompt.REGISTRATE
        .blockEntity("steam_whistle", WhistleBlockEntity.class, WhistleBlockEntity::new)
        .validBlocks(AllBlocks.STEAM_WHISTLE)
        .register();

    public static final BlockEntityEntry<ClipboardBlockEntity> CLIPBOARD = Prompt.REGISTRATE
        .blockEntity("clipboard", ClipboardBlockEntity.class, ClipboardBlockEntity::new)
        .validBlocks(AllBlocks.CLIPBOARD)
        .register();

    public static final BlockEntityEntry<ToolboxBlockEntity> TOOLBOX = Prompt.REGISTRATE
        .blockEntity("toolbox", ToolboxBlockEntity.class, ToolboxBlockEntity::new)
        .validBlocks(AllBlocks.allToolboxes().toArray(new BlockEntry[0]))
        .register();

    /**
     * Shared by every component that only passes rotation along, which is why its name is not a
     * block's.
     */
    public static final BlockEntityEntry<SimpleKineticBlockEntity> SIMPLE_KINETIC = Prompt.REGISTRATE
        .blockEntity("simple_kinetic", SimpleKineticBlockEntity.class, SimpleKineticBlockEntity::new)
        .validBlocks(AllBlocks.SHAFT, AllBlocks.COGWHEEL, AllBlocks.LARGE_COGWHEEL,
            AllBlocks.ANDESITE_ENCASED_SHAFT, AllBlocks.BRASS_ENCASED_SHAFT,
            AllBlocks.ANDESITE_ENCASED_COGWHEEL, AllBlocks.BRASS_ENCASED_COGWHEEL,
            AllBlocks.ANDESITE_ENCASED_LARGE_COGWHEEL, AllBlocks.BRASS_ENCASED_LARGE_COGWHEEL,
            AllBlocks.METAL_GIRDER_ENCASED_SHAFT)
        .register();

    public static final BlockEntityEntry<CreativeMotorBlockEntity> CREATIVE_MOTOR = Prompt.REGISTRATE
        .blockEntity("creative_motor", CreativeMotorBlockEntity.class, CreativeMotorBlockEntity::new)
        .validBlocks(AllBlocks.CREATIVE_MOTOR)
        .register();

    public static final BlockEntityEntry<GearboxBlockEntity> GEARBOX = Prompt.REGISTRATE
        .blockEntity("gearbox", GearboxBlockEntity.class, GearboxBlockEntity::new)
        .validBlocks(AllBlocks.GEARBOX)
        .register();

    public static final BlockEntityEntry<ClutchBlockEntity> CLUTCH = Prompt.REGISTRATE
        .blockEntity("clutch", ClutchBlockEntity.class, ClutchBlockEntity::new)
        .validBlocks(AllBlocks.CLUTCH)
        .register();

    public static final BlockEntityEntry<GearshiftBlockEntity> GEARSHIFT = Prompt.REGISTRATE
        .blockEntity("gearshift", GearshiftBlockEntity.class, GearshiftBlockEntity::new)
        .validBlocks(AllBlocks.GEARSHIFT)
        .register();

    public static final BlockEntityEntry<ChainDriveBlockEntity> ENCASED_CHAIN_DRIVE = Prompt.REGISTRATE
        .blockEntity("encased_chain_drive", ChainDriveBlockEntity.class, ChainDriveBlockEntity::new)
        .validBlocks(AllBlocks.ENCASED_CHAIN_DRIVE)
        .register();

    public static final BlockEntityEntry<ChainGearshiftBlockEntity> ADJUSTABLE_CHAIN_GEARSHIFT =
        Prompt.REGISTRATE
            .blockEntity("adjustable_chain_gearshift", ChainGearshiftBlockEntity.class,
                ChainGearshiftBlockEntity::new)
            .validBlocks(AllBlocks.ADJUSTABLE_CHAIN_GEARSHIFT)
            .register();

    public static final BlockEntityEntry<BeltBlockEntity> BELT = Prompt.REGISTRATE
        .blockEntity("belt", BeltBlockEntity.class, BeltBlockEntity::new)
        .validBlocks(AllBlocks.BELT, AllBlocks.BELT_UPWARD, AllBlocks.BELT_DOWNWARD,
            AllBlocks.BELT_VERTICAL, AllBlocks.BELT_SIDEWAYS)
        .register();

    public static final BlockEntityEntry<WaterWheelBlockEntity> WATER_WHEEL = Prompt.REGISTRATE
        .blockEntity("water_wheel", WaterWheelBlockEntity.class, WaterWheelBlockEntity::new)
        .validBlocks(AllBlocks.WATER_WHEEL)
        .register();

    public static final BlockEntityEntry<LargeWaterWheelBlockEntity> LARGE_WATER_WHEEL =
        Prompt.REGISTRATE
            .blockEntity("large_water_wheel", LargeWaterWheelBlockEntity.class,
                LargeWaterWheelBlockEntity::new)
            .validBlocks(AllBlocks.LARGE_WATER_WHEEL)
            .register();

    public static final BlockEntityEntry<HandCrankBlockEntity> HAND_CRANK = Prompt.REGISTRATE
        .blockEntity("hand_crank", HandCrankBlockEntity.class, HandCrankBlockEntity::new)
        .validBlocks(AllBlocks.HAND_CRANK)
        .register();

    public static final BlockEntityEntry<ValveHandleBlockEntity> VALVE_HANDLE = Prompt.REGISTRATE
        .blockEntity("valve_handle", ValveHandleBlockEntity.class, ValveHandleBlockEntity::new)
        .validBlocks(AllBlocks.valveHandles())
        .register();

    public static final BlockEntityEntry<MechanicalPressBlockEntity> MECHANICAL_PRESS = Prompt.REGISTRATE
        .blockEntity("mechanical_press", MechanicalPressBlockEntity.class, MechanicalPressBlockEntity::new)
        .validBlocks(AllBlocks.MECHANICAL_PRESS)
        .register();

    public static final BlockEntityEntry<MillstoneBlockEntity> MILLSTONE = Prompt.REGISTRATE
        .blockEntity("millstone", MillstoneBlockEntity.class, MillstoneBlockEntity::new)
        .validBlocks(AllBlocks.MILLSTONE)
        .register();

    public static final BlockEntityEntry<CrushingWheelBlockEntity> CRUSHING_WHEEL = Prompt.REGISTRATE
        .blockEntity("crushing_wheel", CrushingWheelBlockEntity.class, CrushingWheelBlockEntity::new)
        .validBlocks(AllBlocks.CRUSHING_WHEEL)
        .register();

    public static final BlockEntityEntry<CrushingWheelControllerBlockEntity> CRUSHING_WHEEL_CONTROLLER =
        Prompt.REGISTRATE
            .blockEntity("crushing_wheel_controller", CrushingWheelControllerBlockEntity.class,
                CrushingWheelControllerBlockEntity::new)
            .validBlocks(AllBlocks.CRUSHING_WHEEL_CONTROLLER)
            .register();

    public static final BlockEntityEntry<MechanicalMixerBlockEntity> MECHANICAL_MIXER = Prompt.REGISTRATE
        .blockEntity("mechanical_mixer", MechanicalMixerBlockEntity.class, MechanicalMixerBlockEntity::new)
        .validBlocks(AllBlocks.MECHANICAL_MIXER)
        .register();

    public static final BlockEntityEntry<DrillBlockEntity> MECHANICAL_DRILL = Prompt.REGISTRATE
        .blockEntity("mechanical_drill", DrillBlockEntity.class, DrillBlockEntity::new)
        .validBlocks(AllBlocks.MECHANICAL_DRILL)
        .register();

    public static final BlockEntityEntry<DeployerBlockEntity> DEPLOYER = Prompt.REGISTRATE
        .blockEntity("deployer", DeployerBlockEntity.class, DeployerBlockEntity::new)
        .validBlocks(AllBlocks.DEPLOYER)
        .register();

    public static final BlockEntityEntry<EncasedFanBlockEntity> ENCASED_FAN = Prompt.REGISTRATE
        .blockEntity("encased_fan", EncasedFanBlockEntity.class, EncasedFanBlockEntity::new)
        .validBlocks(AllBlocks.ENCASED_FAN)
        .register();

    public static final BlockEntityEntry<SequencedGearshiftBlockEntity> SEQUENCED_GEARSHIFT =
        Prompt.REGISTRATE
            .blockEntity("sequenced_gearshift", SequencedGearshiftBlockEntity.class,
                SequencedGearshiftBlockEntity::new)
            .validBlocks(AllBlocks.SEQUENCED_GEARSHIFT)
            .register();

    public static final BlockEntityEntry<SpeedControllerBlockEntity> ROTATION_SPEED_CONTROLLER =
        Prompt.REGISTRATE
            .blockEntity("rotation_speed_controller", SpeedControllerBlockEntity.class,
                SpeedControllerBlockEntity::new)
            .validBlocks(AllBlocks.ROTATION_SPEED_CONTROLLER)
            .register();

    public static final BlockEntityEntry<HarvesterBlockEntity> MECHANICAL_HARVESTER = Prompt.REGISTRATE
        .blockEntity("mechanical_harvester", HarvesterBlockEntity.class, HarvesterBlockEntity::new)
        .validBlocks(AllBlocks.MECHANICAL_HARVESTER)
        .register();

    public static final BlockEntityEntry<RollerBlockEntity> MECHANICAL_ROLLER = Prompt.REGISTRATE
        .blockEntity("mechanical_roller", RollerBlockEntity.class, RollerBlockEntity::new)
        .validBlocks(AllBlocks.MECHANICAL_ROLLER)
        .register();

    public static final BlockEntityEntry<SawBlockEntity> MECHANICAL_SAW = Prompt.REGISTRATE
        .blockEntity("mechanical_saw", SawBlockEntity.class, SawBlockEntity::new)
        .validBlocks(AllBlocks.MECHANICAL_SAW)
        .register();

    public static final BlockEntityEntry<BasinBlockEntity> BASIN = Prompt.REGISTRATE
        .blockEntity("basin", BasinBlockEntity.class, BasinBlockEntity::new)
        .validBlocks(AllBlocks.BASIN)
        .register();

    public static final BlockEntityEntry<ChassisBlockEntity> CHASSIS = Prompt.REGISTRATE
        .blockEntity("chassis", ChassisBlockEntity.class, ChassisBlockEntity::new)
        .validBlocks(AllBlocks.LINEAR_CHASSIS, AllBlocks.SECONDARY_LINEAR_CHASSIS,
            AllBlocks.RADIAL_CHASSIS)
        .register();

    public static final BlockEntityEntry<MechanicalPistonBlockEntity> MECHANICAL_PISTON =
        Prompt.REGISTRATE
            .blockEntity("mechanical_piston", MechanicalPistonBlockEntity.class,
                MechanicalPistonBlockEntity::new)
            .validBlocks(AllBlocks.MECHANICAL_PISTON, AllBlocks.STICKY_MECHANICAL_PISTON)
            .register();

    public static final BlockEntityEntry<PulleyBlockEntity> ROPE_PULLEY = Prompt.REGISTRATE
        .blockEntity("rope_pulley", PulleyBlockEntity.class, PulleyBlockEntity::new)
        .validBlocks(AllBlocks.ROPE_PULLEY)
        .register();

    public static final BlockEntityEntry<MechanicalBearingBlockEntity> MECHANICAL_BEARING =
        Prompt.REGISTRATE
            .blockEntity("mechanical_bearing", MechanicalBearingBlockEntity.class,
                MechanicalBearingBlockEntity::new)
            .validBlocks(AllBlocks.MECHANICAL_BEARING)
            .register();

    public static final BlockEntityEntry<CartAssemblerBlockEntity> CART_ASSEMBLER =
        Prompt.REGISTRATE
            .blockEntity("cart_assembler", CartAssemblerBlockEntity.class,
                CartAssemblerBlockEntity::new)
            .validBlocks(AllBlocks.CART_ASSEMBLER, AllBlocks.CONTROLLER_CART_ASSEMBLER)
            .register();

    public static final BlockEntityEntry<ElevatorPulleyBlockEntity> ELEVATOR_PULLEY =
        Prompt.REGISTRATE
            .blockEntity("elevator_pulley", ElevatorPulleyBlockEntity.class,
                ElevatorPulleyBlockEntity::new)
            .validBlocks(AllBlocks.ELEVATOR_PULLEY)
            .register();

    public static final BlockEntityEntry<ControllerRailBlockEntity> CONTROLLER_RAIL =
        Prompt.REGISTRATE
            .blockEntity("controller_rail", ControllerRailBlockEntity.class,
                ControllerRailBlockEntity::new)
            .validBlocks(AllBlocks.CONTROLLER_RAIL)
            .register();

    public static final BlockEntityEntry<ElevatorContactBlockEntity> ELEVATOR_CONTACT =
        Prompt.REGISTRATE
            .blockEntity("elevator_contact", ElevatorContactBlockEntity.class,
                ElevatorContactBlockEntity::new)
            .validBlocks(AllBlocks.ELEVATOR_CONTACT)
            .register();

    public static final BlockEntityEntry<GantryShaftBlockEntity> GANTRY_SHAFT = Prompt.REGISTRATE
        .blockEntity("gantry_shaft", GantryShaftBlockEntity.class, GantryShaftBlockEntity::new)
        .validBlocks(AllBlocks.GANTRY_SHAFT)
        .register();

    public static final BlockEntityEntry<GantryCarriageBlockEntity> GANTRY_PINION =
        Prompt.REGISTRATE
            .blockEntity("gantry_pinion", GantryCarriageBlockEntity.class,
                GantryCarriageBlockEntity::new)
            .validBlocks(AllBlocks.GANTRY_CARRIAGE)
            .register();

    public static final BlockEntityEntry<ClockworkBearingBlockEntity> CLOCKWORK_BEARING =
        Prompt.REGISTRATE
            .blockEntity("clockwork_bearing", ClockworkBearingBlockEntity.class,
                ClockworkBearingBlockEntity::new)
            .validBlocks(AllBlocks.CLOCKWORK_BEARING)
            .register();

    public static final BlockEntityEntry<WindmillBearingBlockEntity> WINDMILL_BEARING =
        Prompt.REGISTRATE
            .blockEntity("windmill_bearing", WindmillBearingBlockEntity.class,
                WindmillBearingBlockEntity::new)
            .validBlocks(AllBlocks.WINDMILL_BEARING)
            .register();

    public static final BlockEntityEntry<StickerBlockEntity> STICKER = Prompt.REGISTRATE
        .blockEntity("sticker", StickerBlockEntity.class, StickerBlockEntity::new)
        .validBlocks(AllBlocks.STICKER)
        .register();

    public static final BlockEntityEntry<StandardBogeyBlockEntity> BOGEY = Prompt.REGISTRATE
        .blockEntity("bogey", StandardBogeyBlockEntity.class, StandardBogeyBlockEntity::new)
        .validBlocks(AllBlocks.SMALL_BOGEY, AllBlocks.LARGE_BOGEY)
        .register();

    public static final BlockEntityEntry<TrackBlockEntity> TRACK = Prompt.REGISTRATE
        .blockEntity("track", TrackBlockEntity.class, TrackBlockEntity::new)
        .validBlocks(AllBlocks.TRACK_TURN)
        .register();

    public static final BlockEntityEntry<TrackPortalBlockEntity> TRACK_PORTAL = Prompt.REGISTRATE
        .blockEntity("track_portal", TrackPortalBlockEntity.class, TrackPortalBlockEntity::new)
        .validBlocks(AllBlocks.TRACK_PORTAL)
        .register();

    public static final BlockEntityEntry<StationBlockEntity> TRACK_STATION = Prompt.REGISTRATE
        .blockEntity("track_station", StationBlockEntity.class, StationBlockEntity::new)
        .validBlocks(AllBlocks.TRACK_STATION)
        .register();

    public static final BlockEntityEntry<SignalBlockEntity> TRACK_SIGNAL = Prompt.REGISTRATE
        .blockEntity("track_signal", SignalBlockEntity.class, SignalBlockEntity::new)
        .validBlocks(AllBlocks.TRACK_SIGNAL)
        .register();

    public static final BlockEntityEntry<TrackObserverBlockEntity> TRACK_OBSERVER =
        Prompt.REGISTRATE
            .blockEntity("track_observer", TrackObserverBlockEntity.class,
                TrackObserverBlockEntity::new)
            .validBlocks(AllBlocks.TRACK_OBSERVER)
            .register();

    public static final BlockEntityEntry<ItemVaultBlockEntity> ITEM_VAULT = Prompt.REGISTRATE
        .blockEntity("item_vault", ItemVaultBlockEntity.class, ItemVaultBlockEntity::new)
        .validBlocks(AllBlocks.ITEM_VAULT)
        .register();

    public static final BlockEntityEntry<CreativeCrateBlockEntity> CREATIVE_CRATE =
        Prompt.REGISTRATE
            .blockEntity("creative_crate", CreativeCrateBlockEntity.class,
                CreativeCrateBlockEntity::new)
            .validBlocks(AllBlocks.CREATIVE_CRATE)
            .register();

    public static final BlockEntityEntry<DepotBlockEntity> DEPOT = Prompt.REGISTRATE
        .blockEntity("depot", DepotBlockEntity.class, DepotBlockEntity::new)
        .validBlocks(AllBlocks.DEPOT)
        .register();

    public static final BlockEntityEntry<FunnelBlockEntity> FUNNEL = Prompt.REGISTRATE
        .blockEntity("funnel", FunnelBlockEntity.class, FunnelBlockEntity::new)
        .validBlocks(AllBlocks.ANDESITE_FUNNEL, AllBlocks.ANDESITE_BELT_FUNNEL,
            AllBlocks.BRASS_FUNNEL, AllBlocks.BRASS_BELT_FUNNEL)
        .register();

    public static final BlockEntityEntry<AnalogLeverBlockEntity> ANALOG_LEVER = Prompt.REGISTRATE
        .blockEntity("analog_lever", AnalogLeverBlockEntity.class, AnalogLeverBlockEntity::new)
        .validBlocks(AllBlocks.ANALOG_LEVER)
        .register();

    public static final BlockEntityEntry<PulseRepeaterBlockEntity> PULSE_REPEATER = Prompt.REGISTRATE
        .blockEntity("pulse_repeater", PulseRepeaterBlockEntity.class,
            PulseRepeaterBlockEntity::new)
        .validBlocks(AllBlocks.PULSE_REPEATER)
        .register();

    public static final BlockEntityEntry<PulseExtenderBlockEntity> PULSE_EXTENDER = Prompt.REGISTRATE
        .blockEntity("pulse_extender", PulseExtenderBlockEntity.class,
            PulseExtenderBlockEntity::new)
        .validBlocks(AllBlocks.PULSE_EXTENDER)
        .register();

    public static final BlockEntityEntry<PulseTimerBlockEntity> PULSE_TIMER = Prompt.REGISTRATE
        .blockEntity("pulse_timer", PulseTimerBlockEntity.class, PulseTimerBlockEntity::new)
        .validBlocks(AllBlocks.PULSE_TIMER)
        .register();

    public static final BlockEntityEntry<PackagerBlockEntity> PACKAGER = Prompt.REGISTRATE
        .blockEntity("packager", PackagerBlockEntity.class, PackagerBlockEntity::new)
        .validBlocks(AllBlocks.PACKAGER)
        .register();

    public static final BlockEntityEntry<FrogportBlockEntity> PACKAGE_FROGPORT = Prompt.REGISTRATE
        .blockEntity("package_frogport", FrogportBlockEntity.class, FrogportBlockEntity::new)
        .validBlocks(AllBlocks.PACKAGE_FROGPORT)
        .register();

    public static final BlockEntityEntry<PostboxBlockEntity> PACKAGE_POSTBOX = Prompt.REGISTRATE
        .blockEntity("package_postbox", PostboxBlockEntity.class, PostboxBlockEntity::new)
        .validBlocks(AllBlocks.allPostboxes().toArray(new BlockEntry[0]))
        .register();

    public static final BlockEntityEntry<RedstoneRequesterBlockEntity> REDSTONE_REQUESTER =
        Prompt.REGISTRATE
            .blockEntity("redstone_requester", RedstoneRequesterBlockEntity.class,
                RedstoneRequesterBlockEntity::new)
            .validBlocks(AllBlocks.REDSTONE_REQUESTER)
            .register();

    public static final BlockEntityEntry<FactoryPanelBlockEntity> FACTORY_GAUGE = Prompt.REGISTRATE
        .blockEntity("factory_gauge", FactoryPanelBlockEntity.class, FactoryPanelBlockEntity::new)
        .validBlocks(AllBlocks.FACTORY_GAUGE)
        .register();

    public static final BlockEntityEntry<RepackagerBlockEntity> REPACKAGER = Prompt.REGISTRATE
        .blockEntity("repackager", RepackagerBlockEntity.class, RepackagerBlockEntity::new)
        .validBlocks(AllBlocks.REPACKAGER)
        .register();

    public static final BlockEntityEntry<SpeedGaugeBlockEntity> SPEEDOMETER = Prompt.REGISTRATE
        .blockEntity("speedometer", SpeedGaugeBlockEntity.class, SpeedGaugeBlockEntity::new)
        .validBlocks(AllBlocks.SPEEDOMETER)
        .register();

    public static final BlockEntityEntry<StressGaugeBlockEntity> STRESSOMETER = Prompt.REGISTRATE
        .blockEntity("stressometer", StressGaugeBlockEntity.class, StressGaugeBlockEntity::new)
        .validBlocks(AllBlocks.STRESSOMETER)
        .register();

    public static final BlockEntityEntry<TurntableBlockEntity> TURNTABLE = Prompt.REGISTRATE
        .blockEntity("turntable", TurntableBlockEntity.class, TurntableBlockEntity::new)
        .validBlocks(AllBlocks.TURNTABLE)
        .register();

    public static final BlockEntityEntry<NozzleBlockEntity> NOZZLE = Prompt.REGISTRATE
        .blockEntity("nozzle", NozzleBlockEntity.class, NozzleBlockEntity::new)
        .validBlocks(AllBlocks.NOZZLE)
        .register();

    public static final BlockEntityEntry<CuckooClockBlockEntity> CUCKOO_CLOCK = Prompt.REGISTRATE
        .blockEntity("cuckoo_clock", CuckooClockBlockEntity.class, CuckooClockBlockEntity::new)
        .validBlocks(AllBlocks.CUCKOO_CLOCK, AllBlocks.MYSTERIOUS_CUCKOO_CLOCK)
        .register();

    public static final BlockEntityEntry<SchematicTableBlockEntity> SCHEMATIC_TABLE = Prompt.REGISTRATE
        .blockEntity("schematic_table", SchematicTableBlockEntity.class, SchematicTableBlockEntity::new)
        .validBlocks(AllBlocks.SCHEMATIC_TABLE)
        .register();

    public static final BlockEntityEntry<SchematicannonBlockEntity> SCHEMATICANNON = Prompt.REGISTRATE
        .blockEntity("schematicannon", SchematicannonBlockEntity.class, SchematicannonBlockEntity::new)
        .validBlocks(AllBlocks.SCHEMATICANNON)
        .register();

    public static final BlockEntityEntry<SlidingDoorBlockEntity> SLIDING_DOOR = Prompt.REGISTRATE
        .blockEntity("sliding_door", SlidingDoorBlockEntity.class, SlidingDoorBlockEntity::new)
        .validBlocks(AllBlocks.allMetalworkBlocks().stream()
            .filter(entry -> entry.getName().endsWith("_door"))
            .toArray(BlockEntry<?>[]::new))
        .register();

    public static final BlockEntityEntry<FlywheelBlockEntity> FLYWHEEL = Prompt.REGISTRATE
        .blockEntity("flywheel", FlywheelBlockEntity.class, FlywheelBlockEntity::new)
        .validBlocks(AllBlocks.FLYWHEEL)
        .register();

    public static final BlockEntityEntry<PoweredShaftBlockEntity> POWERED_SHAFT =
        Prompt.REGISTRATE
            .blockEntity("powered_shaft", PoweredShaftBlockEntity.class,
                PoweredShaftBlockEntity::new)
            .validBlocks(AllBlocks.POWERED_SHAFT)
            .register();

    public static final BlockEntityEntry<SteamEngineBlockEntity> STEAM_ENGINE = Prompt.REGISTRATE
        .blockEntity("steam_engine", SteamEngineBlockEntity.class, SteamEngineBlockEntity::new)
        .validBlocks(AllBlocks.STEAM_ENGINE)
        .register();

    public static final BlockEntityEntry<FluidPipeBlockEntity> FLUID_PIPE = Prompt.REGISTRATE
        .blockEntity("fluid_pipe", FluidPipeBlockEntity.class, FluidPipeBlockEntity::new)
        .validBlocks(AllBlocks.FLUID_PIPE)
        .validBlocks(AllBlocks.ENCASED_FLUID_PIPE)
        .register();

    public static final BlockEntityEntry<StraightPipeBlockEntity> GLASS_FLUID_PIPE = Prompt.REGISTRATE
        .blockEntity("glass_fluid_pipe", StraightPipeBlockEntity.class, StraightPipeBlockEntity::new)
        .validBlocks(AllBlocks.GLASS_FLUID_PIPE)
        .register();

    public static final BlockEntityEntry<SmartFluidPipeBlockEntity> SMART_FLUID_PIPE =
        Prompt.REGISTRATE
            .blockEntity("smart_fluid_pipe", SmartFluidPipeBlockEntity.class,
                SmartFluidPipeBlockEntity::new)
            .validBlocks(AllBlocks.SMART_FLUID_PIPE)
            .register();

    public static final BlockEntityEntry<FluidValveBlockEntity> FLUID_VALVE = Prompt.REGISTRATE
        .blockEntity("fluid_valve", FluidValveBlockEntity.class, FluidValveBlockEntity::new)
        .validBlocks(AllBlocks.FLUID_VALVE)
        .register();

    public static final BlockEntityEntry<HosePulleyBlockEntity> HOSE_PULLEY = Prompt.REGISTRATE
        .blockEntity("hose_pulley", HosePulleyBlockEntity.class, HosePulleyBlockEntity::new)
        .validBlocks(AllBlocks.HOSE_PULLEY)
        .register();

    public static final BlockEntityEntry<PortableStorageInterfaceBlockEntity>
        PORTABLE_STORAGE_INTERFACE = Prompt.REGISTRATE
            .blockEntity("portable_storage_interface",
                PortableStorageInterfaceBlockEntity.class,
                PortableStorageInterfaceBlockEntity::new)
            .validBlocks(AllBlocks.PORTABLE_STORAGE_INTERFACE)
            .register();

    public static final BlockEntityEntry<PortableFluidInterfaceBlockEntity>
        PORTABLE_FLUID_INTERFACE = Prompt.REGISTRATE
            .blockEntity("portable_fluid_interface",
                PortableFluidInterfaceBlockEntity.class,
                PortableFluidInterfaceBlockEntity::new)
            .validBlocks(AllBlocks.PORTABLE_FLUID_INTERFACE)
            .register();

    public static final BlockEntityEntry<PlacardBlockEntity> PLACARD = Prompt.REGISTRATE
        .blockEntity("placard", PlacardBlockEntity.class, PlacardBlockEntity::new)
        .validBlocks(AllBlocks.PLACARD)
        .register();

    public static final BlockEntityEntry<ChainConveyorBlockEntity> CHAIN_CONVEYOR =
        Prompt.REGISTRATE
            .blockEntity("chain_conveyor", ChainConveyorBlockEntity.class,
                ChainConveyorBlockEntity::new)
            .validBlocks(AllBlocks.CHAIN_CONVEYOR)
            .register();

    public static final BlockEntityEntry<CopycatBlockEntity> COPYCAT = Prompt.REGISTRATE
        .blockEntity("copycat", CopycatBlockEntity.class, CopycatBlockEntity::new)
        .validBlocks(AllBlocks.COPYCAT_PANEL, AllBlocks.COPYCAT_STEP, AllBlocks.COPYCAT_BARS)
        .register();

    public static final BlockEntityEntry<BlazeBurnerBlockEntity> BLAZE_BURNER = Prompt.REGISTRATE
        .blockEntity("blaze_burner", BlazeBurnerBlockEntity.class, BlazeBurnerBlockEntity::new)
        .validBlocks(AllBlocks.BLAZE_BURNER)
        .register();

    public static final BlockEntityEntry<PumpBlockEntity> MECHANICAL_PUMP = Prompt.REGISTRATE
        .blockEntity("mechanical_pump", PumpBlockEntity.class, PumpBlockEntity::new)
        .validBlocks(AllBlocks.MECHANICAL_PUMP)
        .register();

    public static final BlockEntityEntry<FluidTankBlockEntity> FLUID_TANK = Prompt.REGISTRATE
        .blockEntity("fluid_tank", FluidTankBlockEntity.class, FluidTankBlockEntity::new)
        .validBlocks(AllBlocks.FLUID_TANK)
        .register();

    public static final BlockEntityEntry<CreativeFluidTankBlockEntity> CREATIVE_FLUID_TANK =
        Prompt.REGISTRATE
            .blockEntity("creative_fluid_tank", CreativeFluidTankBlockEntity.class,
                CreativeFluidTankBlockEntity::new)
            .validBlocks(AllBlocks.CREATIVE_FLUID_TANK)
            .register();

    public static final BlockEntityEntry<SpoutBlockEntity> SPOUT = Prompt.REGISTRATE
        .blockEntity("spout", SpoutBlockEntity.class, SpoutBlockEntity::new)
        .validBlocks(AllBlocks.SPOUT)
        .register();

    public static final BlockEntityEntry<ItemDrainBlockEntity> ITEM_DRAIN = Prompt.REGISTRATE
        .blockEntity("item_drain", ItemDrainBlockEntity.class, ItemDrainBlockEntity::new)
        .validBlocks(AllBlocks.ITEM_DRAIN)
        .register();

    public static final BlockEntityEntry<FlapDisplayBlockEntity> DISPLAY_BOARD = Prompt.REGISTRATE
        .blockEntity("display_board", FlapDisplayBlockEntity.class, FlapDisplayBlockEntity::new)
        .validBlocks(AllBlocks.DISPLAY_BOARD)
        .register();

    public static final BlockEntityEntry<ArmBlockEntity> MECHANICAL_ARM = Prompt.REGISTRATE
        .blockEntity("mechanical_arm", ArmBlockEntity.class, ArmBlockEntity::new)
        .validBlocks(AllBlocks.MECHANICAL_ARM)
        .register();

    public static final BlockEntityEntry<MechanicalCrafterBlockEntity> MECHANICAL_CRAFTER =
        Prompt.REGISTRATE
            .blockEntity("mechanical_crafter", MechanicalCrafterBlockEntity.class,
                MechanicalCrafterBlockEntity::new)
            .validBlocks(AllBlocks.MECHANICAL_CRAFTER)
            .register();

    public static final BlockEntityEntry<PackagerLinkBlockEntity> STOCK_LINK = Prompt.REGISTRATE
        .blockEntity("stock_link", PackagerLinkBlockEntity.class, PackagerLinkBlockEntity::new)
        .validBlocks(AllBlocks.STOCK_LINK)
        .register();

    public static final BlockEntityEntry<StockTickerBlockEntity> STOCK_TICKER = Prompt.REGISTRATE
        .blockEntity("stock_ticker", StockTickerBlockEntity.class, StockTickerBlockEntity::new)
        .validBlocks(AllBlocks.STOCK_TICKER)
        .register();

    public static final BlockEntityEntry<TableClothBlockEntity> TABLE_CLOTH = Prompt.REGISTRATE
        .blockEntity("table_cloth", TableClothBlockEntity.class, TableClothBlockEntity::new)
        .validBlocks(AllBlocks.allTableCloths().toArray(BlockEntry<?>[]::new))
        .register();

    public static final BlockEntityEntry<DisplayLinkBlockEntity> DISPLAY_LINK = Prompt.REGISTRATE
        .blockEntity("display_link", DisplayLinkBlockEntity.class, DisplayLinkBlockEntity::new)
        .validBlocks(AllBlocks.DISPLAY_LINK)
        .register();

    public static final BlockEntityEntry<LecternBlockEntity> LECTERN = Prompt.REGISTRATE
        .blockEntity("lectern", LecternBlockEntity.class, LecternBlockEntity::new)
        .validBlocks(AllBlocks.LECTERN)
        .register();

    public static final BlockEntityEntry<LecternControllerBlockEntity> LECTERN_CONTROLLER =
        Prompt.REGISTRATE
            .blockEntity("lectern_controller", LecternControllerBlockEntity.class,
                LecternControllerBlockEntity::new)
            .validBlocks(AllBlocks.LECTERN_CONTROLLER)
            .register();

    public static final BlockEntityEntry<NixieTubeBlockEntity> NIXIE_TUBE = Prompt.REGISTRATE
        .blockEntity("nixie_tube", NixieTubeBlockEntity.class, NixieTubeBlockEntity::new)
        .validBlocks(AllBlocks.allNixieTubes().toArray(BlockEntry<?>[]::new))
        .register();

    public static final BlockEntityEntry<RedstoneLinkBlockEntity> REDSTONE_LINK = Prompt.REGISTRATE
        .blockEntity("redstone_link", RedstoneLinkBlockEntity.class, RedstoneLinkBlockEntity::new)
        .validBlocks(AllBlocks.REDSTONE_LINK)
        .register();

    public static final BlockEntityEntry<ThresholdSwitchBlockEntity> THRESHOLD_SWITCH = Prompt.REGISTRATE
        .blockEntity("stockpile_switch", ThresholdSwitchBlockEntity.class,
            ThresholdSwitchBlockEntity::new)
        .validBlocks(AllBlocks.THRESHOLD_SWITCH)
        .register();

    public static final BlockEntityEntry<DeskBellBlockEntity> DESK_BELL = Prompt.REGISTRATE
        .blockEntity("desk_bell", DeskBellBlockEntity.class, DeskBellBlockEntity::new)
        .validBlocks(AllBlocks.DESK_BELL)
        .register();

    public static final BlockEntityEntry<ContraptionControlsBlockEntity> CONTRAPTION_CONTROLS = Prompt.REGISTRATE
        .blockEntity("contraption_controls", ContraptionControlsBlockEntity.class,
            ContraptionControlsBlockEntity::new)
        .validBlocks(AllBlocks.CONTRAPTION_CONTROLS)
        .register();

    public static final BlockEntityEntry<SmartObserverBlockEntity> CONTENT_OBSERVER = Prompt.REGISTRATE
        .blockEntity("content_observer", SmartObserverBlockEntity.class,
            SmartObserverBlockEntity::new)
        .validBlocks(AllBlocks.CONTENT_OBSERVER)
        .register();

    public static final BlockEntityEntry<EjectorBlockEntity> WEIGHTED_EJECTOR = Prompt.REGISTRATE
        .blockEntity("weighted_ejector", EjectorBlockEntity.class, EjectorBlockEntity::new)
        .validBlocks(AllBlocks.WEIGHTED_EJECTOR)
        .register();

    public static final BlockEntityEntry<BeltTunnelBlockEntity> ANDESITE_TUNNEL = Prompt.REGISTRATE
        .blockEntity("andesite_tunnel", BeltTunnelBlockEntity.class, BeltTunnelBlockEntity::new)
        .validBlocks(AllBlocks.ANDESITE_TUNNEL)
        .register();

    public static final BlockEntityEntry<BrassTunnelBlockEntity> BRASS_TUNNEL = Prompt.REGISTRATE
        .blockEntity("brass_tunnel", BrassTunnelBlockEntity.class, BrassTunnelBlockEntity::new)
        .validBlocks(AllBlocks.BRASS_TUNNEL)
        .register();

    public static final BlockEntityEntry<ChuteBlockEntity> CHUTE = Prompt.REGISTRATE
        .blockEntity("chute", ChuteBlockEntity.class, ChuteBlockEntity::new)
        .validBlocks(AllBlocks.CHUTE)
        .register();

    public static final BlockEntityEntry<SmartChuteBlockEntity> SMART_CHUTE = Prompt.REGISTRATE
        .blockEntity("smart_chute", SmartChuteBlockEntity.class, SmartChuteBlockEntity::new)
        .validBlocks(AllBlocks.SMART_CHUTE)
        .register();

    public static final BlockEntityEntry<ItemHatchBlockEntity> ITEM_HATCH = Prompt.REGISTRATE
        .blockEntity("item_hatch", ItemHatchBlockEntity.class, ItemHatchBlockEntity::new)
        .validBlocks(AllBlocks.ITEM_HATCH)
        .register();

    public static final BlockEntityEntry<PoweredLatchBlockEntity> POWERED_LATCH = Prompt.REGISTRATE
        .blockEntity("powered_latch", PoweredLatchBlockEntity.class, PoweredLatchBlockEntity::new)
        .validBlocks(AllBlocks.POWERED_LATCH)
        .register();

    private AllBlockEntityTypes() {}
}
