/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import zone.rong.prompt.content.decoration.palettes.RoofingBlock;
import zone.rong.prompt.content.decoration.copper.CopperWeathering;
import zone.rong.prompt.content.schematics.cannon.SchematicannonBlock;
import zone.rong.prompt.content.materials.ExperienceBlock;
import zone.rong.prompt.content.decoration.CardboardBlock;
import zone.rong.prompt.content.redstone.link.controller.LecternControllerBlock;
import zone.rong.prompt.content.redstone.lectern.LecternBlock;
import zone.rong.prompt.content.redstone.contact.RedstoneContactItem;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.track.TrackTargetingBlockItem;
import zone.rong.prompt.content.trains.track.TrackTurnBlock;
import zone.rong.prompt.content.logistics.chute.ChuteItem;
import zone.rong.prompt.content.logistics.vault.ItemVaultItem;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlockItem;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBlockItem;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterBlockItem;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsBlock;
import zone.rong.prompt.content.contraptions.mounted.ControllerCartAssemblerBlock;
import zone.rong.prompt.content.contraptions.actors.roller.RollerBlockItem;
import zone.rong.prompt.content.fluids.tank.FluidTankItem;
import zone.rong.prompt.content.logistics.depot.EjectorItem;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSlab;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.registrate.BlockBuilder;
import zone.rong.prompt.backport.registrate.BlockEntry;
import zone.rong.prompt.backport.registrate.ItemEntry;
import zone.rong.prompt.content.contraptions.bearing.SailBlock;
import zone.rong.prompt.content.contraptions.chassis.LinearChassisBlock;
import zone.rong.prompt.content.contraptions.chassis.RadialChassisBlock;
import zone.rong.prompt.content.contraptions.bearing.ClockworkBearingBlock;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlock;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlockItem;
import zone.rong.prompt.content.contraptions.mounted.MinecartAnchorBlock;
import zone.rong.prompt.content.contraptions.bearing.MechanicalBearingBlock;
import zone.rong.prompt.content.contraptions.bearing.WindmillBearingBlock;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContactBlock;
import zone.rong.prompt.content.contraptions.elevator.ElevatorPulleyBlock;
import zone.rong.prompt.content.logistics.packagePort.PackagePortItem;
import zone.rong.prompt.content.logistics.packagePort.frogport.FrogportBlock;
import zone.rong.prompt.content.logistics.packagePort.postbox.PostboxBlock;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBlock;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlock;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmBlock;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmItem;
import zone.rong.prompt.content.fluids.drain.ItemDrainBlock;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.content.contraptions.actors.seat.SeatBlock;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsBlock;
import zone.rong.prompt.content.contraptions.actors.plough.PloughBlock;
import zone.rong.prompt.content.decoration.copycat.CopycatBarsBlock;
import zone.rong.prompt.content.decoration.copycat.CopycatPanelBlock;
import zone.rong.prompt.content.decoration.copycat.CopycatStepBlock;
import zone.rong.prompt.content.decoration.girder.BracketBlock;
import zone.rong.prompt.content.decoration.girder.BracketBlockItem;
import zone.rong.prompt.content.decoration.girder.GirderBlock;
import zone.rong.prompt.content.decoration.girder.GirderEncasedShaftBlock;
import zone.rong.prompt.content.decoration.palettes.GlassBlock;
import zone.rong.prompt.content.decoration.placard.PlacardBlock;
import zone.rong.prompt.content.decoration.palettes.MetalBarsBlock;
import zone.rong.prompt.content.decoration.palettes.MetalDoorBlock;
import zone.rong.prompt.content.decoration.palettes.MetalDoorItem;
import zone.rong.prompt.content.decoration.palettes.MetalLadderBlock;
import zone.rong.prompt.content.decoration.palettes.MetalTrapDoorBlock;
import zone.rong.prompt.content.decoration.palettes.ScaffoldBlock;
import zone.rong.prompt.content.decoration.palettes.LayeredBlock;
import zone.rong.prompt.content.decoration.palettes.PaletteSlabBlock;
import zone.rong.prompt.content.decoration.palettes.PaletteStairsBlock;
import zone.rong.prompt.content.decoration.palettes.PaletteWallBlock;
import zone.rong.prompt.content.decoration.palettes.WindowPaneBlock;
import zone.rong.prompt.content.kinetics.fan.NozzleBlock;
import zone.rong.prompt.content.kinetics.gauge.GaugeBlock;
import zone.rong.prompt.content.kinetics.turntable.TurntableBlock;
import zone.rong.prompt.content.processing.AssemblyOperatorBlockItem;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.fluids.pipes.EncasedFluidPipeBlock;
import zone.rong.prompt.content.contraptions.actors.psi.PortableStorageInterfaceBlock;
import zone.rong.prompt.content.fluids.hosePulley.HosePulleyBlock;
import zone.rong.prompt.content.kinetics.clock.CuckooClockBlock;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlock;
import zone.rong.prompt.content.processing.burner.LitBlazeBurnerBlock;
import zone.rong.prompt.content.schematics.SchematicTableBlock;
import zone.rong.prompt.content.kinetics.flywheel.FlywheelBlock;
import zone.rong.prompt.content.kinetics.steamEngine.PoweredShaftBlock;
import zone.rong.prompt.content.kinetics.steamEngine.SteamEngineBlock;
import zone.rong.prompt.content.kinetics.steamWhistle.WhistleBlock;
import zone.rong.prompt.content.kinetics.steamWhistle.WhistleExtensionBlock;
import zone.rong.prompt.content.fluids.pipes.FluidPipeBlock;
import zone.rong.prompt.content.fluids.pipes.SmartFluidPipeBlock;
import zone.rong.prompt.content.fluids.valve.FluidValveBlock;
import zone.rong.prompt.content.fluids.pipes.GlassFluidPipeBlock;
import zone.rong.prompt.content.fluids.pump.PumpBlock;
import zone.rong.prompt.content.fluids.spout.SpoutBlock;
import zone.rong.prompt.content.fluids.tank.FluidTankBlock;
import zone.rong.prompt.content.trains.display.FlapDisplayBlock;
import zone.rong.prompt.content.logistics.packager.PackagerBlock;
import zone.rong.prompt.content.logistics.packager.repackager.RepackagerBlock;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlock;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterBlock;
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBlockItem;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlock;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlock;
import zone.rong.prompt.content.redstone.RoseQuartzLampBlock;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlock;
import zone.rong.prompt.content.redstone.contact.RedstoneContactBlock;
import zone.rong.prompt.content.redstone.deskBell.DeskBellBlock;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlock;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlockItem;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlock;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlock;
import zone.rong.prompt.content.redstone.diodes.BrassDiodeBlock;
import zone.rong.prompt.content.redstone.diodes.PoweredLatchBlock;
import zone.rong.prompt.content.redstone.diodes.PulseExtenderBlockEntity;
import zone.rong.prompt.content.redstone.diodes.PulseRepeaterBlockEntity;
import zone.rong.prompt.content.redstone.diodes.PulseTimerBlockEntity;
import zone.rong.prompt.content.redstone.diodes.ToggleLatchBlock;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlock;
import zone.rong.prompt.content.redstone.thresholdSwitch.ThresholdSwitchBlock;
import zone.rong.prompt.content.redstone.rail.ControllerRailBlock;
import zone.rong.prompt.content.equipment.armor.BacktankBlock;
import zone.rong.prompt.content.equipment.bell.HauntedBellBlock;
import zone.rong.prompt.content.equipment.bell.PeculiarBellBlock;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlock;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlockItem;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlock;
import zone.rong.prompt.content.trains.track.TrackBlock;
import zone.rong.prompt.content.trains.track.TrackBlockItem;
import zone.rong.prompt.content.trains.track.TrackPortalBlock;
import zone.rong.prompt.content.trains.track.TrackSwitchBlock;
import zone.rong.prompt.content.contraptions.gantry.GantryCarriageBlock;
import zone.rong.prompt.content.kinetics.gantry.GantryShaftBlock;
import zone.rong.prompt.content.contraptions.chassis.StickerBlock;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonHeadBlock;
import zone.rong.prompt.content.contraptions.piston.PistonExtensionPoleBlock;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlock;
import zone.rong.prompt.content.decoration.encasing.CasingBlock;
import zone.rong.prompt.content.trains.bogey.BogeySizes;
import zone.rong.prompt.content.trains.observer.TrackObserverBlock;
import zone.rong.prompt.content.trains.signal.SignalBlock;
import zone.rong.prompt.content.trains.station.StationBlock;
import zone.rong.prompt.content.trains.bogey.BogeySizes.BogeySize;
import zone.rong.prompt.content.trains.bogey.StandardBogeyBlock;
import zone.rong.prompt.content.logistics.crate.CreativeCrateBlock;
import zone.rong.prompt.content.logistics.chute.ChuteBlock;
import zone.rong.prompt.content.logistics.chute.SmartChuteBlock;
import zone.rong.prompt.content.logistics.depot.DepotBlock;
import zone.rong.prompt.content.logistics.depot.EjectorBlock;
import zone.rong.prompt.content.logistics.itemHatch.ItemHatchBlock;
import zone.rong.prompt.content.logistics.tunnel.BeltTunnelBlock;
import zone.rong.prompt.content.logistics.tunnel.BrassTunnelBlock;
import zone.rong.prompt.content.logistics.funnel.AndesiteFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.BeltFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.BrassFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.FunnelItem;
import zone.rong.prompt.content.logistics.vault.ItemVaultBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltSlope;
import zone.rong.prompt.content.kinetics.crusher.CrushingWheelBlock;
import zone.rong.prompt.content.kinetics.crusher.CrushingWheelControllerBlock;
import zone.rong.prompt.content.kinetics.chainDrive.ChainDriveBlock;
import zone.rong.prompt.content.kinetics.chainDrive.ChainGearshiftBlock;
import zone.rong.prompt.content.kinetics.crank.HandCrankBlock;
import zone.rong.prompt.content.kinetics.crank.ValveHandleBlock;
import zone.rong.prompt.content.kinetics.gearbox.GearboxBlock;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlock;
import zone.rong.prompt.content.kinetics.drill.DrillBlock;
import zone.rong.prompt.content.contraptions.actors.harvester.HarvesterBlock;
import zone.rong.prompt.content.contraptions.actors.roller.RollerBlock;
import zone.rong.prompt.content.kinetics.fan.EncasedFanBlock;
import zone.rong.prompt.content.kinetics.speedController.SpeedControllerBlock;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencedGearshiftBlock;
import zone.rong.prompt.content.kinetics.millstone.MillstoneBlock;
import zone.rong.prompt.content.kinetics.saw.SawBlock;
import zone.rong.prompt.content.kinetics.mixer.MechanicalMixerBlock;
import zone.rong.prompt.content.processing.basin.BasinBlock;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlock;
import zone.rong.prompt.content.kinetics.press.MechanicalPressBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.CogWheelBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.CogwheelBlockItem;
import zone.rong.prompt.content.kinetics.simpleRelays.ShaftBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.encased.EncasedShaftBlock;
import zone.rong.prompt.content.kinetics.transmission.ClutchBlock;
import zone.rong.prompt.content.kinetics.transmission.GearshiftBlock;
import zone.rong.prompt.content.kinetics.waterwheel.LargeWaterWheelBlock;
import zone.rong.prompt.content.kinetics.waterwheel.LargeWaterWheelBlockItem;
import zone.rong.prompt.content.kinetics.waterwheel.WaterWheelBlock;
import zone.rong.prompt.content.kinetics.waterwheel.WaterWheelStructuralBlock;
import zone.rong.prompt.foundation.utility.DyeNames;
import zone.rong.prompt.infrastructure.config.StressConfig;

/**
 * Every block Prompt registers. Mirrors Create's own {@code AllBlocks}, which is where the
 * declaration style comes from.
 */
public final class AllBlocks {

    public static final BlockEntry<ShaftBlock> SHAFT = Prompt.REGISTRATE
        .block("shaft", ShaftBlock::new)
        .transform(kinetic(SoundType.METAL, 0.8F))
        .transform(seeThrough())
        .transform(noStressImpact())
        .simpleItem()
        .register();

    public static final BlockEntry<CogWheelBlock> COGWHEEL = Prompt.REGISTRATE
        .block("cogwheel", CogWheelBlock::small)
        .transform(kinetic(SoundType.WOOD, 0.5F))
        .transform(seeThrough())
        .transform(noStressImpact())
        .item((block, properties) -> new CogwheelBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<CogWheelBlock> LARGE_COGWHEEL = Prompt.REGISTRATE
        .block("large_cogwheel", CogWheelBlock::large)
        .transform(kinetic(SoundType.WOOD, 0.5F))
        .transform(seeThrough())
        .transform(noStressImpact())
        .item((block, properties) -> new CogwheelBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<CreativeMotorBlock> CREATIVE_MOTOR = Prompt.REGISTRATE
        .block("creative_motor", CreativeMotorBlock::new)
        .transform(kinetic(SoundType.METAL, 0.8F))
        .properties(BlockProperties::noOcclusion)
        .transform(generatorCapacity(16384.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<GearboxBlock> GEARBOX = Prompt.REGISTRATE
        .block("gearbox", GearboxBlock::new)
        .transform(kinetic(SoundType.METAL, 0.8F))
        .properties(BlockProperties::noOcclusion)
        .transform(noStressImpact())
        .simpleItem()
        .register();

    public static final BlockEntry<ClutchBlock> CLUTCH = Prompt.REGISTRATE
        .block("clutch", ClutchBlock::new)
        .transform(kinetic(SoundType.METAL, 0.8F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .transform(noStressImpact())
        .simpleItem()
        .register();

    public static final BlockEntry<GearshiftBlock> GEARSHIFT = Prompt.REGISTRATE
        .block("gearshift", GearshiftBlock::new)
        .transform(kinetic(SoundType.METAL, 0.8F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .transform(noStressImpact())
        .simpleItem()
        .register();

    public static final BlockEntry<CasingBlock> ANDESITE_CASING = Prompt.REGISTRATE
        .block("andesite_casing", CasingBlock::new)
        .transform(casing())
        .simpleItem()
        .register();

    public static final BlockEntry<CasingBlock> BRASS_CASING = Prompt.REGISTRATE
        .block("brass_casing", CasingBlock::new)
        .transform(casing())
        .simpleItem()
        .register();

    public static final BlockEntry<EncasedShaftBlock> ANDESITE_ENCASED_SHAFT = Prompt.REGISTRATE
        .block("andesite_encased_shaft", p -> new EncasedShaftBlock(p, ANDESITE_CASING::get))
        .transform(encased())
        .properties(properties -> properties.drops(only(() -> List.of(SHAFT.asStack()))))
        .onRegister(block -> block.setCreativeTab(null))
        .simpleItem()
        .register();

    public static final BlockEntry<EncasedShaftBlock> BRASS_ENCASED_SHAFT = Prompt.REGISTRATE
        .block("brass_encased_shaft", p -> new EncasedShaftBlock(p, BRASS_CASING::get))
        .transform(encased())
        .properties(properties -> properties.drops(only(() -> List.of(SHAFT.asStack()))))
        .onRegister(block -> block.setCreativeTab(null))
        .simpleItem()
        .register();

    public static final BlockEntry<EncasedCogwheelBlock> ANDESITE_ENCASED_COGWHEEL = Prompt.REGISTRATE
        .block("andesite_encased_cogwheel", p -> new EncasedCogwheelBlock(p, false, ANDESITE_CASING::get))
        .transform(encasedCogwheel())
        .properties(properties -> properties.drops(only(() -> List.of(COGWHEEL.asStack()))))
        .onRegister(block -> block.setCreativeTab(null))
        .simpleItem()
        .register();

    public static final BlockEntry<EncasedCogwheelBlock> BRASS_ENCASED_COGWHEEL = Prompt.REGISTRATE
        .block("brass_encased_cogwheel", p -> new EncasedCogwheelBlock(p, false, BRASS_CASING::get))
        .transform(encasedCogwheel())
        .properties(properties -> properties.drops(only(() -> List.of(COGWHEEL.asStack()))))
        .onRegister(block -> block.setCreativeTab(null))
        .simpleItem()
        .register();

    public static final BlockEntry<EncasedCogwheelBlock> ANDESITE_ENCASED_LARGE_COGWHEEL = Prompt.REGISTRATE
        .block("andesite_encased_large_cogwheel", p -> new EncasedCogwheelBlock(p, true, ANDESITE_CASING::get))
        .transform(encasedCogwheel())
        .properties(properties -> properties.drops(only(() -> List.of(LARGE_COGWHEEL.asStack()))))
        .onRegister(block -> block.setCreativeTab(null))
        .simpleItem()
        .register();

    public static final BlockEntry<EncasedCogwheelBlock> BRASS_ENCASED_LARGE_COGWHEEL = Prompt.REGISTRATE
        .block("brass_encased_large_cogwheel", p -> new EncasedCogwheelBlock(p, true, BRASS_CASING::get))
        .transform(encasedCogwheel())
        .properties(properties -> properties.drops(only(() -> List.of(LARGE_COGWHEEL.asStack()))))
        .onRegister(block -> block.setCreativeTab(null))
        .simpleItem()
        .register();

    public static final BlockEntry<ChainDriveBlock> ENCASED_CHAIN_DRIVE = Prompt.REGISTRATE
        .block("encased_chain_drive", ChainDriveBlock::new)
        .transform(encased())
        .simpleItem()
        .register();

    public static final BlockEntry<ChainGearshiftBlock> ADJUSTABLE_CHAIN_GEARSHIFT = Prompt.REGISTRATE
        .block("adjustable_chain_gearshift", ChainGearshiftBlock::new)
        .transform(encased())
        .simpleItem()
        .register();

    /**
     * One belt block per slope. Create keeps the slope in the block state, which with the facing
     * and the part is eighty states, and 1.12.2 stores four bits per block. Splitting on the slope
     * leaves facing and part filling those four bits exactly, and nothing user facing changes,
     * because a belt has no item of its own and is always made by the connector.
     */
    public static final BlockEntry<BeltBlock> BELT = belt("belt", BeltSlope.HORIZONTAL);

    public static final BlockEntry<BeltBlock> BELT_UPWARD = belt("belt_upward", BeltSlope.UPWARD);

    public static final BlockEntry<BeltBlock> BELT_DOWNWARD = belt("belt_downward", BeltSlope.DOWNWARD);

    public static final BlockEntry<BeltBlock> BELT_VERTICAL = belt("belt_vertical", BeltSlope.VERTICAL);

    public static final BlockEntry<BeltBlock> BELT_SIDEWAYS = belt("belt_sideways", BeltSlope.SIDEWAYS);

    public static final BlockEntry<WaterWheelBlock> WATER_WHEEL = Prompt.REGISTRATE
        .block("water_wheel", WaterWheelBlock::new)
        .transform(kinetic(SoundType.WOOD, 2.0F))
        .transform(generatorCapacity(32.0D))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<LargeWaterWheelBlock> LARGE_WATER_WHEEL = Prompt.REGISTRATE
        .block("large_water_wheel", LargeWaterWheelBlock::new)
        .transform(kinetic(SoundType.WOOD, 2.0F))
        .transform(generatorCapacity(128.0D))
        .properties(BlockProperties::noOcclusion)
        .item((block, properties) -> new LargeWaterWheelBlockItem(block))
        .build()
        .register();

    /**
     * Has no item. It is only ever placed by the wheel filling the ring around itself.
     */
    public static final BlockEntry<WaterWheelStructuralBlock> WATER_WHEEL_STRUCTURAL = Prompt.REGISTRATE
        .block("water_wheel_structural", WaterWheelStructuralBlock::new)
        .transform(kinetic(SoundType.WOOD, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .register();

    public static final BlockEntry<HandCrankBlock> HAND_CRANK = Prompt.REGISTRATE
        .block("hand_crank", HandCrankBlock::new)
        .transform(kinetic(SoundType.WOOD, 0.8F))
        .properties(BlockProperties::noOcclusion)
        .transform(generatorCapacity(8.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<MillstoneBlock> MILLSTONE = Prompt.REGISTRATE
        .block("millstone", MillstoneBlock::new)
        .transform(kinetic(SoundType.STONE, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(stressImpact(4.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<CrushingWheelBlock> CRUSHING_WHEEL = Prompt.REGISTRATE
        .block("crushing_wheel", CrushingWheelBlock::new)
        .transform(kinetic(SoundType.STONE, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .transform(stressImpact(8.0D))
        .simpleItem()
        .register();

    /**
     * Placed by the wheels, never by a player, so it has no item and no creative tab entry.
     */
    public static final BlockEntry<CrushingWheelControllerBlock> CRUSHING_WHEEL_CONTROLLER =
        Prompt.REGISTRATE
            .block("crushing_wheel_controller", CrushingWheelControllerBlock::new)
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.strength(-1.0F))
            .properties(BlockProperties::noOcclusion)
            .register();

    public static final BlockEntry<MechanicalMixerBlock> MECHANICAL_MIXER = Prompt.REGISTRATE
        .block("mechanical_mixer", MechanicalMixerBlock::new)
        .transform(kinetic(SoundType.STONE, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .transform(stressImpact(4.0D))
        .item((block, properties) -> new AssemblyOperatorBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<DrillBlock> MECHANICAL_DRILL = Prompt.REGISTRATE
        .block("mechanical_drill", DrillBlock::new)
        .transform(kinetic(SoundType.METAL, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(stressImpact(4.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<DeployerBlock> DEPLOYER = Prompt.REGISTRATE
        .block("deployer", DeployerBlock::new)
        .transform(kinetic(SoundType.METAL, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(stressImpact(4.0D))
        .item((block, properties) -> new AssemblyOperatorBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<EncasedFanBlock> ENCASED_FAN = Prompt.REGISTRATE
        .block("encased_fan", EncasedFanBlock::new)
        .transform(kinetic(SoundType.METAL, 2.0F))
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .transform(stressImpact(2.0D))
        .item((block, properties) -> new EjectorItem(block))
        .build()
        .register();

    public static final BlockEntry<SequencedGearshiftBlock> SEQUENCED_GEARSHIFT = Prompt.REGISTRATE
        .block("sequenced_gearshift", SequencedGearshiftBlock::new)
        .transform(kinetic(SoundType.METAL, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .simpleItem()
        .register();

    public static final BlockEntry<SpeedControllerBlock> ROTATION_SPEED_CONTROLLER = Prompt.REGISTRATE
        .block("rotation_speed_controller", SpeedControllerBlock::new)
        .transform(kinetic(SoundType.METAL, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .simpleItem()
        .register();

    public static final BlockEntry<HarvesterBlock> MECHANICAL_HARVESTER = Prompt.REGISTRATE
        .block("mechanical_harvester", HarvesterBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(2.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<RollerBlock> MECHANICAL_ROLLER = Prompt.REGISTRATE
        .block("mechanical_roller", RollerBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(2.0F))
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new RollerBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<CartAssemblerBlock> CART_ASSEMBLER = Prompt.REGISTRATE
        .block("cart_assembler", CartAssemblerBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(2.0F))
        .properties(BlockProperties::noOcclusion)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new CartAssemblerBlockItem(block)).build()
        .register();

    /** No item: the cart assembler's item places it over a controller rail. */
    public static final BlockEntry<ControllerCartAssemblerBlock> CONTROLLER_CART_ASSEMBLER =
        Prompt.REGISTRATE
            .block("controller_cart_assembler", ControllerCartAssemblerBlock::new)
            .properties(properties -> properties.sound(SoundType.METAL).strength(2.0F))
            .properties(BlockProperties::noOcclusion)
            .register();

    /** No item: it only ever exists inside a moving structure, placed by the contraption itself. */
    public static final BlockEntry<MinecartAnchorBlock> MINECART_ANCHOR = Prompt.REGISTRATE
        .block("minecart_anchor", MinecartAnchorBlock::new)
        .properties(properties -> properties.sound(SoundType.STONE).strength(2.0F))
        .properties(BlockProperties::noOcclusion)
        .register();

    public static final BlockEntry<LinearChassisBlock> LINEAR_CHASSIS = Prompt.REGISTRATE
        .block("linear_chassis", LinearChassisBlock::new)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(2.0F))
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<LinearChassisBlock> SECONDARY_LINEAR_CHASSIS = Prompt.REGISTRATE
        .block("secondary_linear_chassis", LinearChassisBlock::new)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(2.0F))
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<RadialChassisBlock> RADIAL_CHASSIS = Prompt.REGISTRATE
        .block("radial_chassis", RadialChassisBlock::new)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(2.0F))
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<StickerBlock> STICKER = Prompt.REGISTRATE
        .block("sticker", StickerBlock::new)
        .properties(properties -> properties.sound(SoundType.STONE).strength(0.5F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<SawBlock> MECHANICAL_SAW = Prompt.REGISTRATE
        .block("mechanical_saw", SawBlock::new)
        .transform(kinetic(SoundType.METAL, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .transform(stressImpact(4.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<BasinBlock> BASIN = Prompt.REGISTRATE
        .block("basin", BasinBlock::new)
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.strength(1.0F).sound(SoundType.STONE))
        .properties(BlockProperties::noOcclusion)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<MechanicalPressBlock> MECHANICAL_PRESS = Prompt.REGISTRATE
        .block("mechanical_press", MechanicalPressBlock::new)
        .transform(kinetic(SoundType.STONE, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(stressImpact(8.0D))
        .item((block, properties) -> new AssemblyOperatorBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<ValveHandleBlock> COPPER_VALVE_HANDLE = Prompt.REGISTRATE
        .block("copper_valve_handle", ValveHandleBlock::copper)
        .transform(kinetic(SoundType.METAL, 0.8F))
        .properties(BlockProperties::noOcclusion)
        .transform(generatorCapacity(8.0D))
        .simpleItem()
        .register();

    /**
     * Every colour is its own item here, unlike the sails, because Create crafts a dyed handle
     * from copper and a dye rather than painting one already placed.
     */
    private static final Map<EnumDyeColor, BlockEntry<ValveHandleBlock>> DYED_VALVE_HANDLES =
        dyedValveHandles();

    private static final Map<EnumDyeColor, BlockEntry<ToolboxBlock>> TOOLBOXES = toolboxes();

    private static final Map<EnumDyeColor, BlockEntry<PostboxBlock>> POSTBOXES = postboxes();

    private static final List<BlockEntry<TableClothBlock>> TABLE_CLOTHS = tableCloths();

    public static final BlockEntry<BacktankBlock> COPPER_BACKTANK = Prompt.REGISTRATE
        .block("copper_backtank", properties -> new BacktankBlock(properties, false))
        .transform(kinetic(SoundType.METAL, 3.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(stressImpact(4.0D))
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .register();

    public static final BlockEntry<BacktankBlock> NETHERITE_BACKTANK = Prompt.REGISTRATE
        .block("netherite_backtank", properties -> new BacktankBlock(properties, true))
        .transform(kinetic(SoundType.METAL, 3.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(stressImpact(4.0D))
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .register();

    public static final BlockEntry<PeculiarBellBlock> PECULIAR_BELL = Prompt.REGISTRATE
        .block("peculiar_bell", PeculiarBellBlock::new)
        .properties(properties -> properties.sound(SoundType.ANVIL).strength(2.0F)
            .harvestTool("pickaxe", 0))
        .properties(BlockProperties::noOcclusion)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<HauntedBellBlock> HAUNTED_BELL = Prompt.REGISTRATE
        .block("haunted_bell", HauntedBellBlock::new)
        .properties(properties -> properties.sound(SoundType.ANVIL).strength(2.0F)
            .harvestTool("pickaxe", 0))
        .properties(BlockProperties::noOcclusion)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<ClipboardBlock> CLIPBOARD = Prompt.REGISTRATE
        .block("clipboard", ClipboardBlock::new)
        .initialProperties(Material.WOOD)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(0.5F))
        .properties(BlockProperties::noOcclusion)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new ClipboardBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<EjectorBlock> WEIGHTED_EJECTOR = Prompt.REGISTRATE
        .block("weighted_ejector", EjectorBlock::new)
        .transform(funnel())
        .transform(stressImpact(2.0D))
        .item((block, properties) -> new EjectorItem(block))
        .build()
        .register();

    public static final BlockEntry<BeltTunnelBlock> ANDESITE_TUNNEL = Prompt.REGISTRATE
        .block("andesite_tunnel", BeltTunnelBlock::new)
        .transform(funnel())
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<BrassTunnelBlock> BRASS_TUNNEL = Prompt.REGISTRATE
        .block("brass_tunnel", BrassTunnelBlock::new)
        .transform(funnel())
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<ChuteBlock> CHUTE = Prompt.REGISTRATE
        .block("chute", ChuteBlock::new)
        .transform(chute())
        .item((block, properties) -> new ChuteItem(block))
        .build()
        .register();

    public static final BlockEntry<SmartChuteBlock> SMART_CHUTE = Prompt.REGISTRATE
        .block("smart_chute", SmartChuteBlock::new)
        .transform(chute())
        .simpleItem()
        .register();

    public static final BlockEntry<ItemHatchBlock> ITEM_HATCH = Prompt.REGISTRATE
        .block("item_hatch", ItemHatchBlock::new)
        .transform(chute())
        .simpleItem()
        .register();

    public static final BlockEntry<AndesiteFunnelBlock> ANDESITE_FUNNEL = Prompt.REGISTRATE
        .block("andesite_funnel", AndesiteFunnelBlock::new)
        .transform(funnel())
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .item((block, properties) -> new FunnelItem(block))
        .build()
        .register();

    public static final BlockEntry<BeltFunnelBlock> ANDESITE_BELT_FUNNEL = Prompt.REGISTRATE
        .block("andesite_belt_funnel",
            properties -> new BeltFunnelBlock(() -> ANDESITE_FUNNEL.get(), properties))
        .transform(funnel())
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .register();

    public static final BlockEntry<BrassFunnelBlock> BRASS_FUNNEL = Prompt.REGISTRATE
        .block("brass_funnel", BrassFunnelBlock::new)
        .transform(funnel())
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .item((block, properties) -> new FunnelItem(block))
        .build()
        .register();

    public static final BlockEntry<BeltFunnelBlock> BRASS_BELT_FUNNEL = Prompt.REGISTRATE
        .block("brass_belt_funnel",
            properties -> new BeltFunnelBlock(() -> BRASS_FUNNEL.get(), properties))
        .transform(funnel())
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .register();

    public static final BlockEntry<DepotBlock> DEPOT = Prompt.REGISTRATE
        .block("depot", DepotBlock::new)
        .initialProperties(() -> Blocks.STONE)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(1.5F, 6.0F)
            .harvestTool("pickaxe", 0))
        .properties(BlockProperties::noOcclusion)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<ItemVaultBlock> ITEM_VAULT = Prompt.REGISTRATE
        .block("item_vault", ItemVaultBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.sound(SoundType.METAL).strength(3.0F, 8.0F)
            .harvestTool("pickaxe", 1))
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new ItemVaultItem(block))
        .build()
        .register();

    public static final BlockEntry<CreativeCrateBlock> CREATIVE_CRATE = Prompt.REGISTRATE
        .block("creative_crate", CreativeCrateBlock::new)
        .initialProperties(() -> Blocks.STONE)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(1.0F, 6.0F))
        .properties(BlockProperties::noOcclusion)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<MechanicalPistonBlock> MECHANICAL_PISTON = Prompt.REGISTRATE
        .block("mechanical_piston", MechanicalPistonBlock::normal)
        .transform(kinetic(SoundType.WOOD, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(stressImpact(4.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<MechanicalPistonBlock> STICKY_MECHANICAL_PISTON =
        Prompt.REGISTRATE
            .block("sticky_mechanical_piston", MechanicalPistonBlock::sticky)
            .transform(kinetic(SoundType.WOOD, 2.0F))
            .properties(BlockProperties::noOcclusion)
            .transform(stressImpact(4.0D))
            .simpleItem()
            .register();

    public static final BlockEntry<PistonExtensionPoleBlock> PISTON_EXTENSION_POLE =
        Prompt.REGISTRATE
            .block("piston_extension_pole", PistonExtensionPoleBlock::new)
            .initialProperties(Material.WOOD)
            .properties(properties -> properties.sound(SoundType.WOOD).strength(0.5F)
                .harvestTool("axe", 0))
            .transform(seeThrough())
            .onRegister(block -> block.setCreativeTab(Prompt.TAB))
            .simpleItem()
            .register();

    /**
     * Has no item. It only exists on the end of a piston's poles, and breaking it drops a pole.
     */
    public static final BlockEntry<MechanicalPistonHeadBlock> MECHANICAL_PISTON_HEAD =
        Prompt.REGISTRATE
            .block("mechanical_piston_head", MechanicalPistonHeadBlock::new)
            .initialProperties(Material.WOOD)
            .properties(properties -> properties.sound(SoundType.WOOD).strength(0.5F)
                .harvestTool("axe", 0))
            .transform(seeThrough())
            .register();

    public static final BlockEntry<PulleyBlock> ROPE_PULLEY = Prompt.REGISTRATE
        .block("rope_pulley", PulleyBlock::new)
        .transform(kinetic(SoundType.WOOD, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .transform(stressImpact(4.0D))
        .simpleItem()
        .register();

    /** Has no item, like the magnet. Both are written by the pulley as it pays rope out. */
    public static final BlockEntry<PulleyBlock.RopeBlock> ROPE = Prompt.REGISTRATE
        .block("rope", PulleyBlock.RopeBlock::new)
        .properties(properties -> properties.sound(SoundType.CLOTH).strength(0.5F))
        .transform(seeThrough())
        .register();

    public static final BlockEntry<PulleyBlock.MagnetBlock> PULLEY_MAGNET = Prompt.REGISTRATE
        .block("pulley_magnet", PulleyBlock.MagnetBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(0.5F))
        .transform(seeThrough())
        .register();

    public static final BlockEntry<MechanicalBearingBlock> MECHANICAL_BEARING = Prompt.REGISTRATE
        .block("mechanical_bearing", MechanicalBearingBlock::new)
        .transform(kinetic(SoundType.WOOD, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(stressImpact(4.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<TrackBlock> TRACK = Prompt.REGISTRATE
        .block("track", TrackBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(0.8F)
            .harvestTool("pickaxe", 0))
        .properties(BlockProperties::noOcclusion)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new TrackBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<TrackTurnBlock> TRACK_TURN = Prompt.REGISTRATE
        .block("track_turn", TrackTurnBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(0.8F)
            .harvestTool("pickaxe", 0))
        .properties(BlockProperties::noOcclusion)
        .register();

    public static final BlockEntry<TrackPortalBlock> TRACK_PORTAL = Prompt.REGISTRATE
        .block("track_portal", TrackPortalBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(0.8F)
            .harvestTool("pickaxe", 0))
        .properties(BlockProperties::noOcclusion)
        .register();

    public static final BlockEntry<TrackSwitchBlock> TRACK_SWITCH = Prompt.REGISTRATE
        .block("track_switch", TrackSwitchBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(0.8F)
            .harvestTool("pickaxe", 0))
        .properties(BlockProperties::noOcclusion)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<ControllerRailBlock> CONTROLLER_RAIL = Prompt.REGISTRATE
        .block("controller_rail", ControllerRailBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(0.7F)
            .harvestTool("pickaxe", 0))
        .properties(BlockProperties::noOcclusion)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<CasingBlock> RAILWAY_CASING = Prompt.REGISTRATE
        .block("railway_casing", CasingBlock::new)
        .transform(casing())
        .simpleItem()
        .register();

    /**
     * The bogeys have no item of their own. A railway casing placed on track becomes one, and
     * either size drops the casing back.
     */
    public static final BlockEntry<StandardBogeyBlock> SMALL_BOGEY = bogey("small_bogey",
        BogeySizes.SMALL);
    public static final BlockEntry<StandardBogeyBlock> LARGE_BOGEY = bogey("large_bogey",
        BogeySizes.LARGE);

    public static final BlockEntry<StationBlock> TRACK_STATION = Prompt.REGISTRATE
        .block("track_station", StationBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(2.0F)
            .harvestTool("pickaxe", 0))
        .properties(BlockProperties::noOcclusion)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new TrackTargetingBlockItem(block, EdgePointType.STATION))
        .build()
        .register();

    public static final BlockEntry<SignalBlock> TRACK_SIGNAL = Prompt.REGISTRATE
        .block("track_signal", SignalBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(2.0F)
            .harvestTool("pickaxe", 0))
        .properties(BlockProperties::noOcclusion)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new TrackTargetingBlockItem(block, EdgePointType.SIGNAL))
        .build()
        .register();

    public static final BlockEntry<TrackObserverBlock> TRACK_OBSERVER = Prompt.REGISTRATE
        .block("track_observer", TrackObserverBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(2.0F)
            .harvestTool("pickaxe", 0))
        .properties(BlockProperties::noOcclusion)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new TrackTargetingBlockItem(block, EdgePointType.OBSERVER))
        .build()
        .register();

    public static final BlockEntry<AnalogLeverBlock> ANALOG_LEVER = Prompt.REGISTRATE
        .block("analog_lever", AnalogLeverBlock::new)
        .initialProperties(() -> Blocks.LEVER)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(0.5F)
            .noOcclusion())
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<BrassDiodeBlock> PULSE_REPEATER = Prompt.REGISTRATE
        .block("pulse_repeater",
            properties -> new BrassDiodeBlock(properties, PulseRepeaterBlockEntity::new))
        .transform(diode())
        .simpleItem()
        .register();

    public static final BlockEntry<BrassDiodeBlock> PULSE_EXTENDER = Prompt.REGISTRATE
        .block("pulse_extender",
            properties -> new BrassDiodeBlock(properties, PulseExtenderBlockEntity::new))
        .transform(diode())
        .simpleItem()
        .register();

    public static final BlockEntry<BrassDiodeBlock> PULSE_TIMER = Prompt.REGISTRATE
        .block("pulse_timer",
            properties -> new BrassDiodeBlock(properties, PulseTimerBlockEntity::new))
        .transform(diode())
        .simpleItem()
        .register();

    public static final BlockEntry<PoweredLatchBlock> POWERED_LATCH = Prompt.REGISTRATE
        .block("powered_latch", PoweredLatchBlock::new)
        .transform(diode())
        .simpleItem()
        .register();

    public static final BlockEntry<ToggleLatchBlock> POWERED_TOGGLE_LATCH = Prompt.REGISTRATE
        .block("powered_toggle_latch", ToggleLatchBlock::new)
        .transform(diode())
        .simpleItem()
        .register();

    public static final BlockEntry<PackagerBlock> PACKAGER = Prompt.REGISTRATE
        .block("packager", PackagerBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(2.0F)
            .harvestTool("pickaxe", 0).noOcclusion())
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<FrogportBlock> PACKAGE_FROGPORT = Prompt.REGISTRATE
        .block("package_frogport", FrogportBlock::new)
        .initialProperties(Material.WOOD)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(2.0F)
            .harvestTool("axe", 0).noOcclusion())
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new PackagePortItem(block))
        .build()
        .register();

    public static final BlockEntry<RedstoneRequesterBlock> REDSTONE_REQUESTER = Prompt.REGISTRATE
        .block("redstone_requester", RedstoneRequesterBlock::new)
        .initialProperties(Material.WOOD)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(2.0F)
            .harvestTool("axe", 0).noOcclusion())
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new RedstoneRequesterBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<FactoryPanelBlock> FACTORY_GAUGE = Prompt.REGISTRATE
        .block("factory_gauge", FactoryPanelBlock::new)
        .initialProperties(Material.WOOD)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(2.0F)
            .harvestTool("axe", 0).noOcclusion())
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new FactoryPanelBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<RepackagerBlock> REPACKAGER = Prompt.REGISTRATE
        .block("repackager", RepackagerBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(2.0F)
            .harvestTool("pickaxe", 0).noOcclusion())
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<BaseBlock> COPYCAT_BASE = Prompt.REGISTRATE
        .block("copycat_base", BaseBlock::new)
        .transform(metal())
        .properties(BlockProperties::noOcclusion)
        .properties(properties -> properties.drops(only(List::of)))
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .onRegister(block -> block.setCreativeTab(null))
        .simpleItem()
        .register();

    public static final BlockEntry<CopycatPanelBlock> COPYCAT_PANEL = Prompt.REGISTRATE
        .block("copycat_panel", CopycatPanelBlock::new)
        .transform(metal())
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<CopycatStepBlock> COPYCAT_STEP = Prompt.REGISTRATE
        .block("copycat_step", CopycatStepBlock::new)
        .transform(metal())
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<CopycatBarsBlock> COPYCAT_BARS = Prompt.REGISTRATE
        .block("copycat_bars", CopycatBarsBlock::new)
        .transform(metal())
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .properties(properties -> properties.drops(only(List::of)))
        .simpleItem()
        .register();

    public static final BlockEntry<CuckooClockBlock> CUCKOO_CLOCK = Prompt.REGISTRATE
        .block("cuckoo_clock", CuckooClockBlock::new)
        .transform(kinetic(SoundType.WOOD, 0.5F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .transform(stressImpact(1.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<CuckooClockBlock> MYSTERIOUS_CUCKOO_CLOCK = Prompt.REGISTRATE
        .block("mysterious_cuckoo_clock", CuckooClockBlock::new)
        .transform(kinetic(SoundType.WOOD, 0.5F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .transform(stressImpact(1.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<GirderBlock> METAL_GIRDER = Prompt.REGISTRATE
        .block("metal_girder", GirderBlock::new)
        .transform(metal())
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<GirderEncasedShaftBlock> METAL_GIRDER_ENCASED_SHAFT =
        Prompt.REGISTRATE
            .block("metal_girder_encased_shaft", GirderEncasedShaftBlock::new)
            .transform(kinetic(SoundType.METAL, 0.0F))
            .properties(BlockProperties::noOcclusion)
            .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
            .properties(properties -> properties.drops(only(() -> List.of(METAL_GIRDER.asStack(), SHAFT.asStack()))))
            .onRegister(block -> block.setCreativeTab(null))
            .simpleItem()
            .register();

    public static final BlockEntry<BracketBlock> METAL_BRACKET = Prompt.REGISTRATE
        .block("metal_bracket", BracketBlock::new)
        .transform(metal())
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .item((block, properties) -> new BracketBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<BracketBlock> WOODEN_BRACKET = Prompt.REGISTRATE
        .block("wooden_bracket", BracketBlock::new)
        .initialProperties(() -> Blocks.OAK_FENCE)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(1.0F)
            .harvestTool("axe", 0))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new BracketBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<PlacardBlock> PLACARD = Prompt.REGISTRATE
        .block("placard", PlacardBlock::new)
        .transform(metal())
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<CasingBlock> COPPER_CASING = Prompt.REGISTRATE
        .block("copper_casing", CasingBlock::new)
        .transform(casing())
        .simpleItem()
        .register();

    public static final BlockEntry<CasingBlock> REFINED_RADIANCE_CASING = Prompt.REGISTRATE
        .block("refined_radiance_casing", CasingBlock::new)
        .transform(casing())
        .properties(p -> p.lightLevel(12))
        .simpleItem()
        .register();

    public static final BlockEntry<CasingBlock> SHADOW_STEEL_CASING = Prompt.REGISTRATE
        .block("shadow_steel_casing", CasingBlock::new)
        .transform(casing())
        .simpleItem()
        .register();

    public static final BlockEntry<GlassBlock> FRAMED_GLASS = Prompt.REGISTRATE
        .block("framed_glass", GlassBlock::new)
        .transform(glass())
        .simpleItem()
        .register();

    public static final BlockEntry<GlassBlock> HORIZONTAL_FRAMED_GLASS = Prompt.REGISTRATE
        .block("horizontal_framed_glass", GlassBlock::new)
        .transform(glass())
        .simpleItem()
        .register();

    public static final BlockEntry<GlassBlock> VERTICAL_FRAMED_GLASS = Prompt.REGISTRATE
        .block("vertical_framed_glass", GlassBlock::new)
        .transform(glass())
        .simpleItem()
        .register();

    public static final BlockEntry<GlassBlock> TILED_GLASS = Prompt.REGISTRATE
        .block("tiled_glass", GlassBlock::new)
        .transform(glass())
        .simpleItem()
        .register();

    public static final BlockEntry<BaseBlock> COPPER_ORE = Prompt.REGISTRATE
        .block("copper_ore", BaseBlock::new)
        .transform(stone(3.0F, 3.0F, 1))
        .properties(properties -> properties.drops(fortune -> ore(AllItems.RAW_COPPER, 3, fortune)))
        .simpleItem()
        .register();

    public static final BlockEntry<BaseBlock> COPPER_BLOCK = Prompt.REGISTRATE
        .block("copper_block", BaseBlock::new)
        .transform(metal())
        .simpleItem()
        .register();

    public static final BlockEntry<BaseBlock> ZINC_ORE = Prompt.REGISTRATE
        .block("zinc_ore", BaseBlock::new)
        .transform(stone(3.0F, 3.0F, 1))
        .properties(properties -> properties.drops(fortune -> ore(AllItems.RAW_ZINC, 1, fortune)))
        .simpleItem()
        .register();

    public static final BlockEntry<BaseBlock> DEEPSLATE_ZINC_ORE = Prompt.REGISTRATE
        .block("deepslate_zinc_ore", BaseBlock::new)
        .transform(stone(4.5F, 3.0F, 1))
        .properties(properties -> properties.drops(fortune -> ore(AllItems.RAW_ZINC, 1, fortune)))
        .simpleItem()
        .register();

    public static final BlockEntry<BaseBlock> ZINC_BLOCK = Prompt.REGISTRATE
        .block("zinc_block", BaseBlock::new)
        .transform(metal())
        .properties(BlockProperties::beaconBase)
        .simpleItem()
        .register();

    public static final BlockEntry<BaseBlock> BRASS_BLOCK = Prompt.REGISTRATE
        .block("brass_block", BaseBlock::new)
        .transform(metal())
        .properties(BlockProperties::beaconBase)
        .simpleItem()
        .register();

    public static final BlockEntry<BaseBlock> ANDESITE_ALLOY_BLOCK = Prompt.REGISTRATE
        .block("andesite_alloy_block", BaseBlock::new)
        .transform(metal())
        .simpleItem()
        .register();

    public static final BlockEntry<BaseBlock> INDUSTRIAL_IRON_BLOCK = Prompt.REGISTRATE
        .block("industrial_iron_block", BaseBlock::new)
        .transform(metal())
        .simpleItem()
        .register();

    public static final BlockEntry<BaseBlock> WEATHERED_IRON_BLOCK = Prompt.REGISTRATE
        .block("weathered_iron_block", BaseBlock::new)
        .transform(metal())
        .simpleItem()
        .register();

    public static final BlockEntry<BaseBlock> RAW_ZINC_BLOCK = Prompt.REGISTRATE
        .block("raw_zinc_block", BaseBlock::new)
        .transform(metal())
        .simpleItem()
        .register();

    public static final BlockEntry<ExperienceBlock> EXPERIENCE_BLOCK = Prompt.REGISTRATE
        .block("experience_block", ExperienceBlock::new)
        .transform(stone(3.0F, 3.0F, 1))
        .properties(p -> p.sound(SoundType.GLASS).lightLevel(15).beaconBase())
        .simpleItem()
        .register();

    public static final BlockEntry<LayeredBlock> ROSE_QUARTZ_BLOCK = Prompt.REGISTRATE
        .block("rose_quartz_block", LayeredBlock::new)
        .transform(stone(1.5F, 6.0F, 0))
        .simpleItem()
        .register();

    public static final BlockEntry<BaseBlock> ROSE_QUARTZ_TILES = Prompt.REGISTRATE
        .block("rose_quartz_tiles", BaseBlock::new)
        .transform(stone(1.5F, 6.0F, 0))
        .simpleItem()
        .register();

    public static final BlockEntry<BaseBlock> SMALL_ROSE_QUARTZ_TILES = Prompt.REGISTRATE
        .block("small_rose_quartz_tiles", BaseBlock::new)
        .transform(stone(1.5F, 6.0F, 0))
        .simpleItem()
        .register();

    public static final BlockEntry<GaugeBlock.Speed> SPEEDOMETER = Prompt.REGISTRATE
        .block("speedometer", GaugeBlock.Speed::new)
        .transform(kinetic(SoundType.WOOD, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<GaugeBlock.Stress> STRESSOMETER = Prompt.REGISTRATE
        .block("stressometer", GaugeBlock.Stress::new)
        .transform(kinetic(SoundType.WOOD, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<TurntableBlock> TURNTABLE = Prompt.REGISTRATE
        .block("turntable", TurntableBlock::new)
        .transform(kinetic(SoundType.WOOD, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(stressImpact(4.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<NozzleBlock> NOZZLE = Prompt.REGISTRATE
        .block("nozzle", NozzleBlock::new)
        .initialProperties(() -> Blocks.STONE)
        .properties(properties -> properties.sound(SoundType.METAL).strength(1.5F, 6.0F)
            .harvestTool("pickaxe", 0))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<BlazeBurnerBlock> BLAZE_BURNER = Prompt.REGISTRATE
        .block("blaze_burner", BlazeBurnerBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.sound(SoundType.METAL).strength(3.0F, 6.0F)
            .harvestTool("pickaxe", 1))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    /** Pipes and the pump are copper, so they take copper's own hardness. */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> pipe() {
        return builder -> builder
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.sound(SoundType.METAL)
                .strength(3.0F, 6.0F)
                .harvestTool("pickaxe", 1))
            .properties(BlockProperties::noOcclusion)
            .onRegister(block -> block.setCreativeTab(Prompt.TAB));
    }

    public static final BlockEntry<FluidPipeBlock> FLUID_PIPE = Prompt.REGISTRATE
        .block("fluid_pipe", FluidPipeBlock::new)
        .transform(pipe())
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<GlassFluidPipeBlock> GLASS_FLUID_PIPE = Prompt.REGISTRATE
        .block("glass_fluid_pipe", GlassFluidPipeBlock::new)
        .transform(pipe())
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .properties(properties -> properties.drops(only(() -> List.of(FLUID_PIPE.asStack()))))
        .onRegister(block -> block.setCreativeTab(null))
        .simpleItem()
        .register();

    public static final BlockEntry<EncasedFluidPipeBlock> ENCASED_FLUID_PIPE = Prompt.REGISTRATE
        .block("encased_fluid_pipe", EncasedFluidPipeBlock::new)
        .transform(casing())
        .properties(properties -> properties.drops(only(() -> List.of(FLUID_PIPE.asStack()))))
        .onRegister(block -> block.setCreativeTab(null))
        .simpleItem()
        .register();

    public static final BlockEntry<SchematicTableBlock> SCHEMATIC_TABLE = Prompt.REGISTRATE
        .block("schematic_table", SchematicTableBlock::new)
        .initialProperties(() -> Blocks.PLANKS)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(2.0F)
            .harvestTool("axe", 0))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<SchematicannonBlock> SCHEMATICANNON = Prompt.REGISTRATE
        .block("schematicannon", SchematicannonBlock::new)
        .transform(metal())
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<LitBlazeBurnerBlock> LIT_BLAZE_BURNER = Prompt.REGISTRATE
        .block("lit_blaze_burner", LitBlazeBurnerBlock::new)
        .transform(metal())
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .register();

    public static final BlockEntry<CardboardBlock> CARDBOARD_BLOCK = Prompt.REGISTRATE
        .block("cardboard_block", CardboardBlock::new)
        .initialProperties(() -> Blocks.WOOL)
        .properties(properties -> properties.sound(SoundType.CLOTH).strength(0.8F))
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<CardboardBlock> BOUND_CARDBOARD_BLOCK = Prompt.REGISTRATE
        .block("bound_cardboard_block", CardboardBlock::new)
        .initialProperties(() -> Blocks.WOOL)
        .properties(properties -> properties.sound(SoundType.CLOTH).strength(1.2F))
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .properties(properties -> properties.drops(only(() -> List.of(CARDBOARD_BLOCK.asStack(), new ItemStack(Items.STRING)))))
        .simpleItem()
        .register();

    public static final BlockEntry<ControlsBlock> CONTROLS = Prompt.REGISTRATE
        .block("controls", ControlsBlock::new)
        .transform(metal())
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<ContraptionControlsBlock> CONTRAPTION_CONTROLS = Prompt.REGISTRATE
        .block("contraption_controls", ContraptionControlsBlock::new)
        .transform(metal())
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<PloughBlock> MECHANICAL_PLOUGH = Prompt.REGISTRATE
        .block("mechanical_plough", PloughBlock::new)
        .transform(metal())
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<ChainConveyorBlock> CHAIN_CONVEYOR = Prompt.REGISTRATE
        .block("chain_conveyor", ChainConveyorBlock::new)
        .transform(kinetic(SoundType.METAL, 1.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .transform(stressImpact(1.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<PoweredShaftBlock> POWERED_SHAFT = Prompt.REGISTRATE
        .block("powered_shaft", PoweredShaftBlock::new)
        .transform(kinetic(SoundType.METAL, 0.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .register();

    public static final BlockEntry<SteamEngineBlock> STEAM_ENGINE = Prompt.REGISTRATE
        .block("steam_engine", SteamEngineBlock::new)
        .transform(metal())
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .transform(generatorCapacity(1024.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<FlywheelBlock> FLYWHEEL = Prompt.REGISTRATE
        .block("flywheel", FlywheelBlock::new)
        .transform(kinetic(SoundType.METAL, 0.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<WhistleBlock> STEAM_WHISTLE = Prompt.REGISTRATE
        .block("steam_whistle", WhistleBlock::new)
        .transform(metal())
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<WhistleExtensionBlock> STEAM_WHISTLE_EXTENSION =
        Prompt.REGISTRATE
            .block("steam_whistle_extension", WhistleExtensionBlock::new)
            .transform(metal())
            .properties(BlockProperties::noOcclusion)
            .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
            .properties(properties -> properties.drops(only(List::of)))
            .onRegister(block -> block.setCreativeTab(null))
            .simpleItem()
            .register();

    public static final BlockEntry<AllFluids.FluidBlock> HONEY = Prompt.REGISTRATE
        .block("honey", properties -> new AllFluids.FluidBlock(properties, AllFluids.HONEY))
        .initialProperties(() -> Blocks.WATER)
        .properties(properties -> properties.strength(100.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.TRANSLUCENT)
        .register();

    public static final BlockEntry<AllFluids.FluidBlock> CHOCOLATE = Prompt.REGISTRATE
        .block("chocolate", properties -> new AllFluids.FluidBlock(properties,
            AllFluids.CHOCOLATE))
        .initialProperties(() -> Blocks.WATER)
        .properties(properties -> properties.strength(100.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.TRANSLUCENT)
        .register();

    public static final BlockEntry<SmartFluidPipeBlock> SMART_FLUID_PIPE = Prompt.REGISTRATE
        .block("smart_fluid_pipe", SmartFluidPipeBlock::new)
        .transform(casing())
        .properties(BlockProperties::noOcclusion)
        .simpleItem()
        .register();

    public static final BlockEntry<FluidValveBlock> FLUID_VALVE = Prompt.REGISTRATE
        .block("fluid_valve", FluidValveBlock::new)
        .transform(kinetic(SoundType.METAL, 1.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<HosePulleyBlock> HOSE_PULLEY = Prompt.REGISTRATE
        .block("hose_pulley", HosePulleyBlock::new)
        .transform(kinetic(SoundType.METAL, 4.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .transform(stressImpact(4.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<PortableStorageInterfaceBlock> PORTABLE_STORAGE_INTERFACE =
        Prompt.REGISTRATE
            .block("portable_storage_interface",
                properties -> new PortableStorageInterfaceBlock(properties, false))
            .transform(casing())
            .properties(BlockProperties::noOcclusion)
            .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
            .simpleItem()
            .register();

    public static final BlockEntry<PortableStorageInterfaceBlock> PORTABLE_FLUID_INTERFACE =
        Prompt.REGISTRATE
            .block("portable_fluid_interface",
                properties -> new PortableStorageInterfaceBlock(properties, true))
            .transform(casing())
            .properties(BlockProperties::noOcclusion)
            .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
            .simpleItem()
            .register();

    public static final BlockEntry<PumpBlock> MECHANICAL_PUMP = Prompt.REGISTRATE
        .block("mechanical_pump", PumpBlock::new)
        .transform(kinetic(SoundType.METAL, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .transform(stressImpact(4.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<FluidTankBlock> FLUID_TANK = Prompt.REGISTRATE
        .block("fluid_tank", FluidTankBlock::new)
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.sound(SoundType.METAL).strength(3.0F, 6.0F)
            .harvestTool("pickaxe", 1))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new FluidTankItem(block))
        .build()
        .register();

    public static final BlockEntry<FluidTankBlock> CREATIVE_FLUID_TANK = Prompt.REGISTRATE
        .block("creative_fluid_tank", properties -> new FluidTankBlock(properties, true))
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(properties -> properties.sound(SoundType.METAL).strength(3.0F, 6.0F)
            .harvestTool("pickaxe", 1))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new FluidTankItem(block))
        .build()
        .register();

    public static final BlockEntry<SpoutBlock> SPOUT = Prompt.REGISTRATE
        .block("spout", SpoutBlock::new)
        .transform(pipe())
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .item((block, properties) -> new AssemblyOperatorBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<ItemDrainBlock> ITEM_DRAIN = Prompt.REGISTRATE
        .block("item_drain", ItemDrainBlock::new)
        .transform(pipe())
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<FlapDisplayBlock> DISPLAY_BOARD = Prompt.REGISTRATE
        .block("display_board", FlapDisplayBlock::new)
        .transform(kinetic(SoundType.WOOD, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<ArmBlock> MECHANICAL_ARM = Prompt.REGISTRATE
        .block("mechanical_arm", ArmBlock::new)
        .transform(kinetic(SoundType.METAL, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(stressImpact(2.0D))
        .item((block, properties) -> new ArmItem(block))
        .build()
        .register();

    public static final BlockEntry<MechanicalCrafterBlock> MECHANICAL_CRAFTER = Prompt.REGISTRATE
        .block("mechanical_crafter", MechanicalCrafterBlock::new)
        .transform(kinetic(SoundType.METAL, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(stressImpact(2.0D))
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<PackagerLinkBlock> STOCK_LINK = Prompt.REGISTRATE
        .block("stock_link", PackagerLinkBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(2.0F)
            .harvestTool("pickaxe", 0).noOcclusion())
        .addLayer(() -> BlockRenderLayer.CUTOUT)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new LogisticallyLinkedBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<StockTickerBlock> STOCK_TICKER = Prompt.REGISTRATE
        .block("stock_ticker", StockTickerBlock::new)
        .initialProperties(Material.WOOD)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(2.0F)
            .harvestTool("axe", 0).noOcclusion())
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new LogisticallyLinkedBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<DisplayLinkBlock> DISPLAY_LINK = Prompt.REGISTRATE
        .block("display_link", DisplayLinkBlock::new)
        .properties(properties -> properties.sound(SoundType.STONE).strength(1.5F)
            .harvestTool("pickaxe", 0).noOcclusion())
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .addLayer(() -> BlockRenderLayer.TRANSLUCENT)
        .item((block, properties) -> new DisplayLinkBlockItem(block))
        .build()
        .register();

    public static final BlockEntry<LecternBlock> LECTERN = Prompt.REGISTRATE
        .block("lectern", LecternBlock::new)
        .initialProperties(Material.WOOD)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(2.5F)
            .harvestTool("axe", 0).noOcclusion())
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .addLayer(() -> BlockRenderLayer.CUTOUT)
        .simpleItem()
        .register();

    /** Has no item. A lectern becomes one when a linked controller is put on it. */
    public static final BlockEntry<LecternControllerBlock> LECTERN_CONTROLLER = Prompt.REGISTRATE
        .block("lectern_controller", LecternControllerBlock::new)
        .initialProperties(Material.WOOD)
        .properties(properties -> properties.sound(SoundType.WOOD).strength(2.5F)
            .harvestTool("axe", 0).noOcclusion())
        .addLayer(() -> BlockRenderLayer.CUTOUT)
        .register();

    public static final BlockEntry<NixieTubeBlock> ORANGE_NIXIE_TUBE = Prompt.REGISTRATE
        .block("nixie_tube", properties -> new NixieTubeBlock(properties, EnumDyeColor.ORANGE))
        .properties(properties -> properties.sound(SoundType.METAL).strength(1.0F)
            .harvestTool("pickaxe", 0).noOcclusion().lightLevel(5))
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    /** The other fifteen colours, which only dyeing reaches. */
    private static final Map<EnumDyeColor, BlockEntry<NixieTubeBlock>> DYED_NIXIE_TUBES =
        dyedNixieTubes();

    private static Map<EnumDyeColor, BlockEntry<NixieTubeBlock>> dyedNixieTubes() {
        Map<EnumDyeColor, BlockEntry<NixieTubeBlock>> tubes = new EnumMap<>(EnumDyeColor.class);
        for (EnumDyeColor color : EnumDyeColor.values()) {
            if (color == EnumDyeColor.ORANGE) {
                continue;
            }
            tubes.put(color, Prompt.REGISTRATE
                .block(DyeNames.of(color) + "_nixie_tube",
                    properties -> new NixieTubeBlock(properties, color))
                .properties(properties -> properties.sound(SoundType.METAL).strength(1.0F)
                    .harvestTool("pickaxe", 0).noOcclusion().lightLevel(5))
                .register());
        }
        return tubes;
    }

    public static NixieTubeBlock nixieTube(EnumDyeColor color) {
        return color == EnumDyeColor.ORANGE
            ? ORANGE_NIXIE_TUBE.get() : DYED_NIXIE_TUBES.get(color).get();
    }

    public static List<BlockEntry<NixieTubeBlock>> allNixieTubes() {
        List<BlockEntry<NixieTubeBlock>> tubes = new ArrayList<>(DYED_NIXIE_TUBES.values());
        tubes.add(ORANGE_NIXIE_TUBE);
        return tubes;
    }

    public static final BlockEntry<RedstoneLinkBlock> REDSTONE_LINK = Prompt.REGISTRATE
        .block("redstone_link", RedstoneLinkBlock::new)
        .properties(properties -> properties.sound(SoundType.STONE).strength(1.5F)
            .harvestTool("pickaxe", 0).noOcclusion())
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
        .simpleItem()
        .register();

    public static final BlockEntry<ThresholdSwitchBlock> THRESHOLD_SWITCH = Prompt.REGISTRATE
        .block("stockpile_switch", ThresholdSwitchBlock::new)
        .properties(properties -> properties.sound(SoundType.STONE).strength(1.5F)
            .harvestTool("pickaxe", 0))
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<RoseQuartzLampBlock> ROSE_QUARTZ_LAMP = Prompt.REGISTRATE
        .block("rose_quartz_lamp", RoseQuartzLampBlock::new)
        .properties(properties -> properties.sound(SoundType.STONE).strength(1.0F)
            .harvestTool("pickaxe", 0))
        .properties(p -> p.lightLevel(state -> state.getValue(RoseQuartzLampBlock.POWERING) ? 15 : 0))
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<DeskBellBlock> DESK_BELL = Prompt.REGISTRATE
        .block("desk_bell", DeskBellBlock::new)
        .properties(properties -> properties.sound(SoundType.METAL).strength(1.0F)
            .harvestTool("pickaxe", 0).noOcclusion())
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<SmartObserverBlock> CONTENT_OBSERVER = Prompt.REGISTRATE
        .block("content_observer", SmartObserverBlock::new)
        .properties(properties -> properties.sound(SoundType.STONE).strength(1.5F)
            .harvestTool("pickaxe", 0))
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    public static final BlockEntry<RedstoneContactBlock> REDSTONE_CONTACT = Prompt.REGISTRATE
        .block("redstone_contact", RedstoneContactBlock::new)
        .properties(properties -> properties.sound(SoundType.STONE).strength(1.5F)
            .harvestTool("pickaxe", 0))
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .item((block, properties) -> new RedstoneContactItem(block))
        .build()
        .register();

    /**
     * Has no item. A redstone contact becomes one of these when an elevator claims its column, and
     * breaking it drops the plain contact back.
     */
    public static final BlockEntry<ElevatorContactBlock> ELEVATOR_CONTACT = Prompt.REGISTRATE
        .block("elevator_contact", ElevatorContactBlock::new)
        .properties(properties -> properties.sound(SoundType.STONE).strength(1.5F)
            .harvestTool("pickaxe", 0))
        .properties(p -> p.lightLevel(state -> state.getValue(ElevatorContactBlock.POWERING) ? 10 : 0))
        .register();

    public static final BlockEntry<ElevatorPulleyBlock> ELEVATOR_PULLEY = Prompt.REGISTRATE
        .block("elevator_pulley", ElevatorPulleyBlock::new)
        .transform(kinetic(SoundType.WOOD, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(stressImpact(4.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<GantryShaftBlock> GANTRY_SHAFT = Prompt.REGISTRATE
        .block("gantry_shaft", GantryShaftBlock::new)
        .transform(kinetic(SoundType.STONE, 2.0F))
        .transform(seeThrough())
        .transform(noStressImpact())
        .simpleItem()
        .register();

    public static final BlockEntry<GantryCarriageBlock> GANTRY_CARRIAGE = Prompt.REGISTRATE
        .block("gantry_carriage", GantryCarriageBlock::new)
        .transform(kinetic(SoundType.STONE, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(noStressImpact())
        .simpleItem()
        .register();

    public static final BlockEntry<ClockworkBearingBlock> CLOCKWORK_BEARING = Prompt.REGISTRATE
        .block("clockwork_bearing", ClockworkBearingBlock::new)
        .transform(kinetic(SoundType.WOOD, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(stressImpact(4.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<WindmillBearingBlock> WINDMILL_BEARING = Prompt.REGISTRATE
        .block("windmill_bearing", WindmillBearingBlock::new)
        .transform(kinetic(SoundType.WOOD, 2.0F))
        .properties(BlockProperties::noOcclusion)
        .transform(generatorCapacity(512.0D))
        .simpleItem()
        .register();

    public static final BlockEntry<SailBlock> SAIL_FRAME = Prompt.REGISTRATE
        .block("sail_frame", SailBlock::frame)
        .transform(sail())
        .simpleItem()
        .register();

    public static final BlockEntry<SailBlock> SAIL = Prompt.REGISTRATE
        .block("white_sail", p -> SailBlock.withCanvas(p, EnumDyeColor.WHITE))
        .transform(sail())
        .simpleItem()
        .register();

    /**
     * The other fifteen colours have no item. A sail is always placed white and dyed in place, so
     * the dyed blocks only ever exist in the world.
     */
    private static final Map<EnumDyeColor, BlockEntry<SailBlock>> DYED_SAILS = dyedSails();

    private AllBlocks() {}

    public static BlockEntry<ValveHandleBlock> dyedValveHandle(EnumDyeColor color) {
        return DYED_VALVE_HANDLES.get(color);
    }

    /**
     * Every valve handle, copper and dyed, for the one block entity type they share.
     */
    public static net.minecraft.block.Block[] valveHandles() {
        net.minecraft.block.Block[] blocks = new net.minecraft.block.Block[DYED_VALVE_HANDLES.size() + 1];
        int index = 0;
        blocks[index++] = COPPER_VALVE_HANDLE.get();
        for (BlockEntry<ValveHandleBlock> handle : DYED_VALVE_HANDLES.values()) {
            blocks[index++] = handle.get();
        }
        return blocks;
    }

    public static BlockEntry<SailBlock> dyedSail(EnumDyeColor color) {
        return color == EnumDyeColor.WHITE ? SAIL : DYED_SAILS.get(color);
    }

    public static BlockEntry<ToolboxBlock> toolbox(EnumDyeColor color) {
        return TOOLBOXES.get(color);
    }

    public static Collection<BlockEntry<ToolboxBlock>> allToolboxes() {
        return TOOLBOXES.values();
    }

    private static Map<EnumDyeColor, BlockEntry<ToolboxBlock>> toolboxes() {
        Map<EnumDyeColor, BlockEntry<ToolboxBlock>> boxes = new EnumMap<>(EnumDyeColor.class);
        for (EnumDyeColor color : EnumDyeColor.values()) {
            boxes.put(color, Prompt.REGISTRATE
                .block(DyeNames.of(color) + "_toolbox", p -> new ToolboxBlock(p, color))
                .initialProperties(Material.WOOD)
                .properties(properties -> properties.sound(SoundType.WOOD).strength(2.0F)
                    .harvestTool("axe", 0))
                .properties(BlockProperties::noOcclusion)
                .onRegister(block -> block.setCreativeTab(Prompt.TAB))
                .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
                .item()
                .properties(properties -> properties.stacksTo(1))
                .build()
                .register());
        }
        return boxes;
    }

    public static BlockEntry<PostboxBlock> postbox(EnumDyeColor color) {
        return POSTBOXES.get(color);
    }

    public static Collection<BlockEntry<PostboxBlock>> allPostboxes() {
        return POSTBOXES.values();
    }


    /** The fourteen stones Create cuts, and the shapes it cuts them into. */
    public static final String[] PALETTES = {
        "andesite", "asurine", "calcite", "crimsite", "deepslate", "diorite", "dripstone",
        "granite", "limestone", "ochrum", "scorchia", "scoria", "tuff", "veridium" };

    /** The stones of those that 1.12.2 lacks, and so need the raw block too. */
    public static final String[] RAW_STONES = {
        "asurine", "calcite", "crimsite", "deepslate", "dripstone_block", "limestone", "ochrum",
        "scorchia", "scoria", "tuff", "veridium" };

    private static final List<BlockEntry<? extends net.minecraft.block.Block>> PALETTE_BLOCKS =
        palettes();

    public static BlockEntry<?> rawStone(String name) {
        return PALETTE_BLOCKS.stream().filter(block -> block.getName().equals(name)).findFirst().orElseThrow();
    }

    public static Collection<BlockEntry<? extends net.minecraft.block.Block>> allPaletteBlocks() {
        return PALETTE_BLOCKS;
    }

    /**
     * Every cut stone, its bricks, its small bricks and its polished form, each with a slab, a
     * stair and a wall, plus the layered and pillar blocks and the raw stones Create adds.
     */
    private static List<BlockEntry<? extends net.minecraft.block.Block>> palettes() {
        List<BlockEntry<? extends net.minecraft.block.Block>> blocks = new ArrayList<>();
        for (String stone : RAW_STONES) {
            blocks.add(Prompt.REGISTRATE
                .block(stone, BaseBlock::new)
                .transform(stone(1.5F, 6.0F, 0))
                .simpleItem()
                .register());
        }
        for (String palette : PALETTES) {
            blocks.add(Prompt.REGISTRATE
                .block("layered_" + palette, LayeredBlock::new)
                .transform(stone(1.5F, 6.0F, 0))
                .simpleItem()
                .register());
            blocks.add(Prompt.REGISTRATE
                .block(palette + "_pillar", LayeredBlock::new)
                .transform(stone(1.5F, 6.0F, 0))
                .simpleItem()
                .register());
            for (String base : new String[] {
                "cut_" + palette, "cut_" + palette + "_bricks",
                "small_" + palette + "_bricks", "polished_cut_" + palette }) {
                blocks.addAll(paletteShapes(base));
            }
        }
        return blocks;
    }

    /** A cut stone and the slab, stair and wall cut from it. */
    private static List<BlockEntry<? extends net.minecraft.block.Block>> paletteShapes(String base) {
        List<BlockEntry<? extends net.minecraft.block.Block>> blocks = new ArrayList<>();
        BlockEntry<BaseBlock> full = Prompt.REGISTRATE
            .block(base, BaseBlock::new)
            .transform(stone(1.5F, 6.0F, 0))
            .simpleItem()
            .register();
        blocks.add(full);

        String singular = base.endsWith("bricks") ? base.substring(0, base.length() - 1) : base;
        BlockEntry<PaletteSlabBlock.Half> slab = Prompt.REGISTRATE
            .block(singular + "_slab", PaletteSlabBlock.Half::new)
            .transform(stone(1.5F, 6.0F, 0))
            .register();
        blocks.add(slab);
        BlockEntry<PaletteSlabBlock.Double> doubleSlab = Prompt.REGISTRATE
            .block(singular + "_slab_double", p -> new PaletteSlabBlock.Double(p, slab.get()))
            .transform(stone(1.5F, 6.0F, 0))
            .register();
        blocks.add(doubleSlab);
        slabItem(singular + "_slab", slab, doubleSlab);
        blocks.add(Prompt.REGISTRATE
            .block(singular + "_stairs",
                p -> new PaletteStairsBlock(p, full.get().getDefaultState()))
            .transform(stone(1.5F, 6.0F, 0))
            .simpleItem()
            .register());
        blocks.add(Prompt.REGISTRATE
            .block(singular + "_wall", p -> new PaletteWallBlock(p, full.get()))
            .transform(stone(1.5F, 6.0F, 0))
            .simpleItem()
            .register());
        return blocks;
    }

    /** Declared after both blocks, because the item turns a half into its double. */
    private static void slabItem(String name, BlockEntry<PaletteSlabBlock.Half> half,
                                 BlockEntry<PaletteSlabBlock.Double> doubleSlab) {
        Prompt.REGISTRATE
            .item(name, properties -> new ItemSlab(half.get(), half.get(), doubleSlab.get()))
            .register();
    }

    /** The woods and metals Create cuts a window from, by the name its textures use. */
    public static final String[] WINDOWS = {
        "oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo",
        "crimson", "warped", "industrial_iron", "ornate_iron", "weathered_iron" };

    /** The copper roofing, by how far it has weathered. Each stage also has a waxed copy. */
    public static final String[] COPPER_AGES = {
        "copper", "exposed_copper", "weathered_copper", "oxidized_copper" };

    private static final List<BlockEntry<? extends net.minecraft.block.Block>> ROOFING_BLOCKS =
        roofing();

    private static final List<BlockEntry<? extends net.minecraft.block.Block>> WINDOW_BLOCKS =
        windows();

    public static Collection<BlockEntry<? extends net.minecraft.block.Block>> allRoofingBlocks() {
        return ROOFING_BLOCKS;
    }

    public static Collection<BlockEntry<? extends net.minecraft.block.Block>> allWindowBlocks() {
        return WINDOW_BLOCKS;
    }

    /** Copper shingles and tiles, each with a slab and a stair. */
    private static List<BlockEntry<? extends net.minecraft.block.Block>> roofing() {
        List<BlockEntry<? extends net.minecraft.block.Block>> blocks = new ArrayList<>();
        for (String age : COPPER_AGES) {
            for (String cover : new String[] { "shingle", "tile", "waxed_shingle", "waxed_tile" }) {
                boolean waxed = cover.startsWith("waxed_");
                String name = waxed ? "waxed_" + age + "_" + cover.substring(6) : age + "_" + cover;
                boolean weathers = !waxed && !age.equals("oxidized_copper");
                BlockEntry<RoofingBlock> full = Prompt.REGISTRATE
                    .block(name + "s", p -> weathers ? new CopperWeathering.Full(p) : new RoofingBlock(p))
                    .transform(metal())
                    .simpleItem()
                    .register();
                blocks.add(full);
                BlockEntry<PaletteSlabBlock.Half> slab = Prompt.REGISTRATE
                    .block(name + "_slab",
                        p -> weathers ? new CopperWeathering.Slab(p) : new PaletteSlabBlock.Half(p))
                    .transform(metal())
                    .register();
                blocks.add(slab);
                BlockEntry<PaletteSlabBlock.Double> doubleSlab = Prompt.REGISTRATE
                    .block(name + "_slab_double", p -> weathers
                        ? new CopperWeathering.DoubleSlab(p, slab.get())
                        : new PaletteSlabBlock.Double(p, slab.get()))
                    .transform(metal())
                    .register();
                blocks.add(doubleSlab);
                slabItem(name + "_slab", slab, doubleSlab);
                blocks.add(Prompt.REGISTRATE
                    .block(name + "_stairs", p -> weathers
                        ? new CopperWeathering.Stairs(p, full.get().getDefaultState())
                        : new PaletteStairsBlock(p, full.get().getDefaultState()))
                    .transform(metal())
                    .simpleItem()
                    .register());
            }
        }
        return blocks;
    }

    /** Each window and the pane cut from it, including the panes of the four glass blocks. */
    private static List<BlockEntry<? extends net.minecraft.block.Block>> windows() {
        List<BlockEntry<? extends net.minecraft.block.Block>> blocks = new ArrayList<>();
        for (String window : WINDOWS) {
            blocks.add(Prompt.REGISTRATE
                .block(window + "_window", GlassBlock::new)
                .transform(glass())
                .simpleItem()
                .register());
            blocks.add(Prompt.REGISTRATE
                .block(window + "_window_pane", WindowPaneBlock::new)
                .transform(glass())
                .simpleItem()
                .register());
        }
        for (String glass : new String[] {
            "framed_glass", "horizontal_framed_glass", "vertical_framed_glass", "tiled_glass" }) {
            blocks.add(Prompt.REGISTRATE
                .block(glass + "_pane", WindowPaneBlock::new)
                .transform(glass())
                .simpleItem()
                .register());
        }
        return blocks;
    }


    private static final Map<EnumDyeColor, BlockEntry<SeatBlock>> SEATS = seats();

    public static BlockEntry<SeatBlock> seat(EnumDyeColor colour) {
        return SEATS.get(colour);
    }

    public static Collection<BlockEntry<SeatBlock>> allSeats() {
        return SEATS.values();
    }

    private static Map<EnumDyeColor, BlockEntry<SeatBlock>> seats() {
        Map<EnumDyeColor, BlockEntry<SeatBlock>> seats = new EnumMap<>(EnumDyeColor.class);
        for (EnumDyeColor colour : EnumDyeColor.values()) {
            seats.put(colour, Prompt.REGISTRATE
                .block(DyeNames.of(colour) + "_seat", p -> new SeatBlock(p, colour))
                .properties(properties -> properties.sound(SoundType.CLOTH).strength(0.5F))
                .properties(BlockProperties::noOcclusion)
                .onRegister(block -> block.setCreativeTab(Prompt.TAB))
                .simpleItem()
                .register());
        }
        return seats;
    }


    /** The three metals Create builds bars, ladders, scaffolding and doors from. */
    public static final String[] METALS = { "andesite", "brass", "copper" };

    private static final List<BlockEntry<? extends net.minecraft.block.Block>> METALWORK_BLOCKS =
        metalwork();

    public static Collection<BlockEntry<? extends net.minecraft.block.Block>> allMetalworkBlocks() {
        return METALWORK_BLOCKS;
    }

    /** Bars, ladders, scaffolding and doors for each metal, and the two other doors Create has. */
    private static List<BlockEntry<? extends net.minecraft.block.Block>> metalwork() {
        List<BlockEntry<? extends net.minecraft.block.Block>> blocks = new ArrayList<>();
        for (String metal : METALS) {
            blocks.add(Prompt.REGISTRATE
                .block(metal + "_bars", MetalBarsBlock::new)
                .transform(metal())
                .properties(BlockProperties::noOcclusion)
                .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
                .simpleItem()
                .register());
            blocks.add(Prompt.REGISTRATE
                .block(metal + "_ladder", MetalLadderBlock::new)
                .transform(metal())
                .properties(BlockProperties::noOcclusion)
                .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
                .simpleItem()
                .register());
            blocks.add(Prompt.REGISTRATE
                .block(metal + "_scaffolding", ScaffoldBlock::new)
                .transform(metal())
                .properties(BlockProperties::noOcclusion)
                .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
                .simpleItem()
                .register());
            blocks.add(door(metal + "_door"));
        }
        blocks.add(door("framed_glass_door"));
        blocks.add(door("train_door"));
        blocks.add(trapdoor("framed_glass_trapdoor"));
        blocks.add(trapdoor("train_trapdoor"));
        return blocks;
    }

    /** A door needs the item that places it, which is not an ordinary block item. */
    private static BlockEntry<MetalDoorBlock> door(String name) {
        return Prompt.REGISTRATE
            .block(name, p -> new MetalDoorBlock(p, name.equals("andesite_door") || name.equals("copper_door")))
            .transform(metal())
            .properties(BlockProperties::noOcclusion)
            .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
            .item((block, properties) -> new MetalDoorItem(block))
            .build()
            .register();
    }

    private static BlockEntry<MetalTrapDoorBlock> trapdoor(String name) {
        return Prompt.REGISTRATE
            .block(name, MetalTrapDoorBlock::new)
            .transform(metal())
            .properties(BlockProperties::noOcclusion)
            .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
            .simpleItem()
            .register();
    }

    public static Collection<BlockEntry<TableClothBlock>> allTableCloths() {
        return TABLE_CLOTHS;
    }

    private static List<BlockEntry<TableClothBlock>> tableCloths() {
        List<BlockEntry<TableClothBlock>> cloths = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (EnumDyeColor color : EnumDyeColor.values()) {
            names.add(DyeNames.of(color));
        }
        names.add("andesite");
        names.add("brass");
        names.add("copper");
        for (String name : names) {
            cloths.add(Prompt.REGISTRATE
                .block(name + "_table_cloth", TableClothBlock::new)
                .properties(properties -> properties.sound(SoundType.CLOTH).strength(0.5F))
                .properties(BlockProperties::noOcclusion)
                .onRegister(block -> block.setCreativeTab(Prompt.TAB))
                .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
                .item((block, properties) -> new TableClothBlockItem(block))
                .build()
                .register());
        }
        return cloths;
    }

    private static Map<EnumDyeColor, BlockEntry<PostboxBlock>> postboxes() {
        Map<EnumDyeColor, BlockEntry<PostboxBlock>> boxes = new EnumMap<>(EnumDyeColor.class);
        for (EnumDyeColor color : EnumDyeColor.values()) {
            boxes.put(color, Prompt.REGISTRATE
                .block(DyeNames.of(color) + "_postbox", p -> new PostboxBlock(p, color))
                .initialProperties(Material.WOOD)
                .properties(properties -> properties.sound(SoundType.WOOD).strength(1.0F)
                    .harvestTool("axe", 0))
                .properties(BlockProperties::noOcclusion)
                .onRegister(block -> block.setCreativeTab(Prompt.TAB))
                .item((block, properties) -> new PackagePortItem(block))
                .build()
                .register());
        }
        return boxes;
    }

    private static Map<EnumDyeColor, BlockEntry<ValveHandleBlock>> dyedValveHandles() {
        Map<EnumDyeColor, BlockEntry<ValveHandleBlock>> handles = new EnumMap<>(EnumDyeColor.class);
        for (EnumDyeColor color : EnumDyeColor.values()) {
            handles.put(color, Prompt.REGISTRATE
                .block(DyeNames.of(color) + "_valve_handle", p -> ValveHandleBlock.dyed(p, color))
                .transform(kinetic(SoundType.METAL, 0.8F))
                .properties(BlockProperties::noOcclusion)
                .transform(generatorCapacity(8.0D))
                .simpleItem()
                .register());
        }
        return handles;
    }

    private static Map<EnumDyeColor, BlockEntry<SailBlock>> dyedSails() {
        Map<EnumDyeColor, BlockEntry<SailBlock>> sails = new EnumMap<>(EnumDyeColor.class);
        for (EnumDyeColor color : EnumDyeColor.values()) {
            if (color == EnumDyeColor.WHITE) {
                continue;
            }
            sails.put(color, Prompt.REGISTRATE
                .block(DyeNames.of(color) + "_sail", p -> SailBlock.withCanvas(p, color))
                .transform(sail())
                .register());
        }
        return sails;
    }

    private static Function<BlockBuilder<SailBlock>, BlockBuilder<SailBlock>> sail() {
        return builder -> builder
            .initialProperties(() -> Blocks.WOOL)
            .properties(p -> p.sound(SoundType.CLOTH)
                .strength(0.8F)
                .harvestTool("axe", 0))
            .properties(BlockProperties::noOcclusion)
            .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
            .onRegister(block -> block.setCreativeTab(Prompt.TAB));
    }

    public static BlockEntry<BeltBlock> beltEntry(BeltSlope slope) {
        return switch (slope) {
            case HORIZONTAL -> BELT;
            case UPWARD -> BELT_UPWARD;
            case DOWNWARD -> BELT_DOWNWARD;
            case VERTICAL -> BELT_VERTICAL;
            case SIDEWAYS -> BELT_SIDEWAYS;
        };
    }

    public static BeltBlock belt(BeltSlope slope) {
        return beltEntry(slope).get();
    }

    private static BlockEntry<BeltBlock> belt(String name, BeltSlope slope) {
        return Prompt.REGISTRATE
            .block(name, properties -> new BeltBlock(properties, slope))
            .transform(kinetic(SoundType.CLOTH, 0.8F))
            .properties(BlockProperties::noOcclusion)
            .register();
    }

    /**
     * What every kinetic block shares. Named rather than repeated, which is the whole point of
     * {@code transform}. The item comes last in each declaration, because declaring one builds the
     * block and a property set afterwards would be ignored.
     */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> kinetic(
        SoundType sound, float strength) {
        return builder -> builder
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.sound(sound)
                .strength(strength)
                .harvestTool("pickaxe", 0))
            .onRegister(block -> block.setCreativeTab(Prompt.TAB));
    }

    /**
     * How much stress a generator's network can carry, per unit of the speed it generates.
     */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> stressImpact(
        double impact) {
        return builder -> builder.onRegister(block -> StressConfig.setDefaultImpact(block, impact));
    }

    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> generatorCapacity(
        double capacity) {
        return builder -> builder.onRegister(block -> StressConfig.setDefaultCapacity(block, capacity));
    }

    /**
     * A component that does not fill its cube, so neighbouring faces stay visible through it.
     */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> seeThrough() {
        return builder -> builder
            .properties(BlockProperties::noOcclusion)
            .addLayer(() -> BlockRenderLayer.CUTOUT);
    }

    /**
     * A relay costs nothing to turn, so it provides no capacity and applies no stress.
     */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> noStressImpact() {
        return stressImpact(0.0D);
    }

    /**
     * Casing blocks take stone's hardness but sound like wood, which is Create's own choice.
     */
    private static BlockEntry<StandardBogeyBlock> bogey(String name, BogeySize size) {
        return Prompt.REGISTRATE
            .block(name, properties -> new StandardBogeyBlock(properties, size))
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(properties -> properties.sound(SoundType.METAL).strength(5.0F, 6.0F)
                .harvestTool("pickaxe", 1))
            .properties(BlockProperties::noOcclusion)
            .register();
    }

    /** The diodes sit flat like a repeater and never occlude. */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> diode() {
        return builder -> builder
            .properties(properties -> properties.sound(SoundType.STONE).strength(0.5F))
            .properties(BlockProperties::noOcclusion)
            .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
            .onRegister(block -> block.setCreativeTab(Prompt.TAB));
    }

    /** Chutes and the hatch are industrial iron, so they take iron's hardness. */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> chute() {
        return builder -> builder
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.sound(SoundType.METAL)
                .strength(3.0F, 6.0F)
                .harvestTool("pickaxe", 1))
            .properties(BlockProperties::noOcclusion)
            .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
            .onRegister(block -> block.setCreativeTab(Prompt.TAB));
    }

    /** Funnels take andesite's hardness and never occlude, since their mouth cuts into the block. */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> funnel() {
        return builder -> builder
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.sound(SoundType.STONE)
                .strength(1.5F, 6.0F)
                .harvestTool("pickaxe", 0))
            .properties(BlockProperties::noOcclusion)
            .onRegister(block -> block.setCreativeTab(Prompt.TAB));
    }

    /** Create's own glass. It cuts out rather than occludes, so the frame shows through. */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> glass() {
        return builder -> builder
            .initialProperties(() -> Blocks.GLASS)
            .properties(p -> p.sound(SoundType.GLASS).strength(0.3F))
            .properties(BlockProperties::noOcclusion)
            .addLayer(() -> BlockRenderLayer.CUTOUT)
            .onRegister(block -> block.setCreativeTab(Prompt.TAB));
    }

    private static IntFunction<List<ItemStack>> only(Supplier<List<ItemStack>> drops) {
        return fortune -> drops.get();
    }

    /** Vanilla's ore formula. Each level of fortune adds a chance of one more multiple. */
    private static List<ItemStack> ore(ItemEntry<Item> raw, int count, int fortune) {
        int multiplier = Math.max(1, ThreadLocalRandom.current().nextInt(fortune + 2));
        return List.of(raw.asStack(count * multiplier));
    }

    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> metal() {
        return builder -> builder
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.sound(SoundType.METAL)
                .strength(5.0F, 6.0F)
                .harvestTool("pickaxe", 1))
            .onRegister(block -> block.setCreativeTab(Prompt.TAB));
    }

    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> stone(
        float hardness, float resistance, int harvestLevel) {
        return builder -> builder
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.sound(SoundType.STONE)
                .strength(hardness, resistance)
                .harvestTool("pickaxe", harvestLevel))
            .onRegister(block -> block.setCreativeTab(Prompt.TAB));
    }

    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> casing() {
        return builder -> builder
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.sound(SoundType.WOOD)
                .strength(1.5F, 6.0F)
                .harvestTool("pickaxe", 0))
            .onRegister(block -> block.setCreativeTab(Prompt.TAB));
    }

    /**
     * An encased relay. It keeps the casing's andesite hardness, and does not occlude, because its
     * shafts stick out past the cube.
     */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> encased() {
        return builder -> builder
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.sound(SoundType.STONE)
                .strength(1.5F, 6.0F)
                .harvestTool("pickaxe", 0))
            .properties(BlockProperties::noOcclusion)
            .transform(noStressImpact())
            .onRegister(block -> block.setCreativeTab(Prompt.TAB));
    }

    /**
     * An encased cogwheel's teeth are cut out of its side faces, so it needs the cutout layer and
     * the mipmaps a plain cutout would drop.
     */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> encasedCogwheel() {
        return builder -> AllBlocks.<T>encased().apply(builder)
            .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED);
    }
}
