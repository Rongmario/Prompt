/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import net.minecraft.block.state.IBlockState;
import zone.rong.prompt.content.decoration.copycat.CopycatBlock;
import net.minecraft.client.renderer.color.BlockColors;
import net.minecraft.util.EnumHand;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraft.util.EnumHandSide;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.client.model.ModelBiped;
import zone.rong.prompt.content.kinetics.steamEngine.SteamEngineBlockEntity;
import zone.rong.prompt.content.equipment.armor.BacktankBlockEntity;
import zone.rong.prompt.content.fluids.pipes.StraightPipeBlockEntity;
import zone.rong.prompt.client.connected.ConnectedTextures;
import zone.rong.prompt.content.fluids.hosePulley.HosePulleyBlockEntity;
import zone.rong.prompt.content.redstone.deskBell.DeskBellBlockEntity;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlockEntity;
import zone.rong.prompt.content.kinetics.steamWhistle.WhistleBlockEntity;
import zone.rong.prompt.content.schematics.cannon.SchematicannonBlockEntity;
import zone.rong.prompt.content.decoration.slidingDoor.SlidingDoorBlockEntity;
import net.minecraftforge.client.event.ColorHandlerEvent;
import zone.rong.prompt.content.equipment.clipboard.ClipboardValueSettingsHandler;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.redstone.link.controller.LecternControllerBlockEntity;
import zone.rong.prompt.content.redstone.lectern.LecternBlockEntity;
import zone.rong.prompt.content.redstone.diodes.PulseExtenderBlockEntity;
import zone.rong.prompt.content.redstone.diodes.PulseRepeaterBlockEntity;
import zone.rong.prompt.content.redstone.diodes.PulseTimerBlockEntity;
import zone.rong.prompt.content.trains.station.StationBlockEntity;
import zone.rong.prompt.content.trains.signal.SignalBlockEntity;
import zone.rong.prompt.content.trains.observer.TrackObserverBlockEntity;
import zone.rong.prompt.content.trains.track.TrackBlockEntity;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packager.repackager.RepackagerBlockEntity;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlockEntity;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlockEntity;
import zone.rong.prompt.content.logistics.packagePort.postbox.PostboxBlockEntity;
import zone.rong.prompt.content.logistics.packagePort.frogport.FrogportBlockEntity;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlockEntity;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsBlockEntity;
import zone.rong.prompt.content.contraptions.actors.psi.PortableFluidInterfaceBlockEntity;
import zone.rong.prompt.content.contraptions.actors.psi.PortableStorageInterfaceBlockEntity;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import zone.rong.prompt.foundation.item.ItemDescription;
import zone.rong.prompt.foundation.item.KineticStats;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import zone.rong.prompt.backport.registrate.ItemEntry;
import java.util.Set;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.decoration.palettes.ScaffoldBlock;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.client.model.obj.OBJLoader;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.client.visual.InstancedRendering;
import zone.rong.prompt.client.visual.LightSync;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllFluids;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.client.lang.PromptLangLoader;
import zone.rong.prompt.foundation.outliner.Outliner;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEntry;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import zone.rong.prompt.content.equipment.bell.HauntedBellBlockEntity;
import zone.rong.prompt.content.equipment.bell.PeculiarBellBlockEntity;
import zone.rong.prompt.content.equipment.blueprint.BlueprintEntity;
import zone.rong.prompt.content.equipment.potatoCannon.PotatoProjectileEntity;
import zone.rong.prompt.content.logistics.box.PackageEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.logistics.chute.ChuteBlockEntity;
import zone.rong.prompt.content.logistics.tunnel.BeltTunnelBlockEntity;
import zone.rong.prompt.content.logistics.tunnel.BrassTunnelBlockEntity;
import zone.rong.prompt.content.logistics.chute.SmartChuteBlockEntity;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import zone.rong.prompt.content.kinetics.flywheel.FlywheelBlockEntity;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmBlockEntity;
import zone.rong.prompt.content.decoration.placard.PlacardBlockEntity;
import zone.rong.prompt.content.kinetics.clock.CuckooClockBlockEntity;
import zone.rong.prompt.content.fluids.drain.ItemDrainBlockEntity;
import zone.rong.prompt.content.kinetics.gauge.SpeedGaugeBlockEntity;
import zone.rong.prompt.content.kinetics.gauge.StressGaugeBlockEntity;
import zone.rong.prompt.content.fluids.pump.PumpBlockEntity;
import zone.rong.prompt.content.fluids.spout.SpoutBlockEntity;
import zone.rong.prompt.content.fluids.tank.CreativeFluidTankBlockEntity;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.content.fluids.valve.FluidValveBlockEntity;
import zone.rong.prompt.content.trains.display.FlapDisplayBlockEntity;
import zone.rong.prompt.content.logistics.depot.DepotBlockEntity;
import zone.rong.prompt.content.logistics.depot.EjectorBlockEntity;
import zone.rong.prompt.content.logistics.funnel.FunnelBlockEntity;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.render.BlockEntityRenderers;
import zone.rong.prompt.backport.render.EntityRenderers;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.content.contraptions.ContraptionHandler;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.trains.bogey.StandardBogeyBlockEntity;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.content.kinetics.steamEngine.PoweredShaftBlockEntity;
import zone.rong.prompt.content.kinetics.turntable.TurntableBlockEntity;
import zone.rong.prompt.content.kinetics.waterwheel.LargeWaterWheelBlockEntity;
import zone.rong.prompt.content.kinetics.waterwheel.WaterWheelBlockEntity;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.base.SimpleKineticBlockEntity;
import zone.rong.prompt.content.kinetics.chainDrive.ChainDriveBlockEntity;
import zone.rong.prompt.content.kinetics.chainDrive.ChainGearshiftBlockEntity;
import zone.rong.prompt.content.kinetics.crank.HandCrankBlockEntity;
import zone.rong.prompt.content.kinetics.crank.ValveHandleBlockEntity;
import zone.rong.prompt.content.kinetics.crusher.CrushingWheelBlockEntity;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlockEntity;
import zone.rong.prompt.content.kinetics.drill.DrillBlockEntity;
import zone.rong.prompt.content.contraptions.actors.harvester.HarvesterBlockEntity;
import zone.rong.prompt.content.contraptions.actors.roller.RollerBlockEntity;
import zone.rong.prompt.content.kinetics.fan.EncasedFanBlockEntity;
import zone.rong.prompt.content.kinetics.speedController.SpeedControllerBlockEntity;
import zone.rong.prompt.content.kinetics.millstone.MillstoneBlockEntity;
import zone.rong.prompt.content.kinetics.saw.SawBlockEntity;
import zone.rong.prompt.content.kinetics.mixer.MechanicalMixerBlockEntity;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;
import zone.rong.prompt.content.kinetics.gearbox.GearboxBlockEntity;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.kinetics.press.MechanicalPressBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.ClutchBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.GearshiftBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity;
import zone.rong.prompt.selfcheck.TrainWorldSelfCheck;
import zone.rong.prompt.selfcheck.gametest.GameTestSelfCheck;
import zone.rong.prompt.selfcheck.WorldSelfCheck;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.OrientedContraptionEntity;
import zone.rong.prompt.content.contraptions.elevator.ElevatorPulleyBlockEntity;
import zone.rong.prompt.content.contraptions.gantry.GantryCarriageBlockEntity;
import zone.rong.prompt.content.contraptions.gantry.GantryContraptionEntity;
import zone.rong.prompt.content.kinetics.gantry.GantryShaftBlockEntity;
import zone.rong.prompt.content.contraptions.bearing.ClockworkBearingBlockEntity;
import zone.rong.prompt.content.contraptions.bearing.MechanicalBearingBlockEntity;
import zone.rong.prompt.content.contraptions.bearing.WindmillBearingBlockEntity;
import zone.rong.prompt.content.contraptions.chassis.StickerBlockEntity;
import zone.rong.prompt.content.contraptions.minecart.capability.CapabilityMinecartController;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlockEntity;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlockEntity;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlockEntity;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlockEntity;

/**
 * Client wiring. Renderers are bound here rather than from the registry declarations, because
 * binding one loads client-only classes and those declarations run on both sides.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class PromptClient {

    /** Opens the ring of compartments the nearest toolbox offers. */
    public static final KeyBinding TOOLBOX_MENU = new KeyBinding("prompt.keyinfo.toolbelt",
        Keyboard.KEY_LMENU, "itemGroup.prompt");

    /** Held to pick among a held tool's functions. */
    public static final KeyBinding TOOL_MENU = new KeyBinding("prompt.keyinfo.toolmenu",
        Keyboard.KEY_LMENU, "itemGroup.prompt");

    /** Unbound until the player wants it. */
    public static final KeyBinding ROTATE_MENU = new KeyBinding("prompt.keyinfo.rotate_menu",
        Keyboard.KEY_NONE, "itemGroup.prompt");

    private PromptClient() {}

    private static final Set<String> COPYCATS =
        new HashSet<>(Arrays.asList("copycat_panel", "copycat_step", "copycat_bars"));

    /** The slots Create's OBJ materials name, which the blockstates fill with real textures. */
    private static final String[] OBJ_TEXTURE_SLOTS = { "#0", "#1", "#2", "#3", "#axis",
        "#axis_top", "#insert", "#plates", "#spruce_log_top" };

    /**
     * The particle sprites of models that name theirs through another of their own textures, as in
     * {@code "particle": "#0"}. 1.12.2 gives up on such a reference.
     */
    private static final Map<String, String> PARTICLES = Map.of(
        "white_sail", "prompt:block/sail/canvas_white",
        "sail_frame", "prompt:block/sail/frame",
        "gantry_shaft", "prompt:block/gantry_shaft",
        "controller_rail", "prompt:block/controller_rail_base",
        "large_water_wheel", "minecraft:block/oak_planks",
        "water_wheel_structural", "minecraft:block/oak_planks",
        "extendo_grip", "prompt:item/extendo_grip",
        "stockpile_switch", "prompt:block/threshold_switch/level_0");

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        List<String> tooltip = event.getToolTip();
        Item item = event.getItemStack().getItem();
        tooltip.addAll(Math.min(1, tooltip.size()),
            ItemDescription.linesFor(item, GuiScreen.isShiftKeyDown(), GuiScreen.isCtrlKeyDown()));
        List<String> stats = KineticStats.linesFor(item, event.getEntityPlayer());
        if (!stats.isEmpty()) {
            tooltip.add("");
            tooltip.addAll(stats);
        }
    }

    private static final LinkedControllerItemRenderer CONTROLLER = new LinkedControllerItemRenderer();

    private static final Map<ItemEntry<?>, CustomItemRenderer> CUSTOM_ITEMS = Map.of(
        AllItems.LINKED_CONTROLLER, CONTROLLER,
        AllItems.WRENCH, new WrenchItemRenderer(),
        AllItems.POTATO_CANNON, new PotatoCannonItemRenderer(),
        AllItems.EXTENDO_GRIP, new ExtendoGripItemRenderer(),
        AllItems.WAND_OF_SYMMETRY, new SymmetryWandItemRenderer(),
        AllItems.WORLDSHAPER, new WorldshaperItemRenderer(),
        AllItems.SAND_PAPER, new SandPaperItemRenderer(),
        AllItems.RED_SAND_PAPER, new SandPaperItemRenderer());

    @SubscribeEvent
    public static void onRegisterModels(ModelRegistryEvent event) {
        // The model event is the one client-side hook Prompt has during pre-init, which is when a
        // key binding has to be in place.
        ClientRegistry.registerKeyBinding(TOOLBOX_MENU);
        ClientRegistry.registerKeyBinding(TOOL_MENU);
        ClientRegistry.registerKeyBinding(ROTATE_MENU);
        ((IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager())
            .registerReloadListener(new PromptLangLoader());

        Item clipboard = Item.getItemFromBlock(AllBlocks.CLIPBOARD.get());
        clipboard.addPropertyOverride(new ResourceLocation(Prompt.ID, "written"),
            (stack, world, holder) -> ClipboardEntry.isWritten(stack)
                || stack.hasTagCompound() && stack.getTagCompound()
                    .hasKey(ClipboardValueSettingsHandler.COPIED) ? 1.0F : 0.0F);
        clipboard.addPropertyOverride(new ResourceLocation(Prompt.ID, "editing"),
            (stack, world, holder) -> stack.hasTagCompound()
                && stack.getTagCompound().hasKey("Editing") ? 1.0F : 0.0F);

        ModelLoaderRegistry.registerLoader(new CreateItemModelLoader());
        CUSTOM_ITEMS.forEach((item, renderer) -> item.get().setTileEntityItemStackRenderer(renderer));
        ClientRegistry.bindTileEntitySpecialRenderer(LecternControllerBlockEntity.class,
            new LecternControllerRenderer(CONTROLLER));
        for (Item item : ForgeRegistries.ITEMS) {
            ResourceLocation name = item.getRegistryName();
            if (name != null && Prompt.ID.equals(name.getNamespace())) {
                ModelLoader.setCustomModelResourceLocation(item, 0,
                    new ModelResourceLocation(name, "inventory"));
            }
        }

        // The water wheel is an OBJ, which only loads once its domain is opted in.
        OBJLoader.INSTANCE.addDomain(Prompt.ID);

        BlockEntityRenderers.register(ToolboxBlockEntity.class, new ToolboxRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(LecternBlockEntity.class, new LecternRenderer());
        BlockEntityRenderers.register(TableClothBlockEntity.class, new TableClothRenderer());
        BlockEntityRenderers.register(WhistleBlockEntity.class, new WhistleRenderer());
        BlockEntityRenderers.register(BacktankBlockEntity.class, new BacktankRenderer());
        BlockEntityRenderers.register(AnalogLeverBlockEntity.class, new AnalogLeverRenderer());
        BlockEntityRenderers.register(DeskBellBlockEntity.class, new DeskBellRenderer());
        BlockEntityRenderers.register(ArmBlockEntity.class, new ArmRenderer());
        BlockEntityRenderers.register(PumpBlockEntity.class, new PumpRenderer());
        BlockEntityRenderers.register(SchematicannonBlockEntity.class, new SchematicannonRenderer());
        BlockEntityRenderers.register(FluidValveBlockEntity.class, new FluidValveRenderer());
        BlockEntityRenderers.register(FlapDisplayBlockEntity.class, new FlapDisplayRenderer());
        BlockEntityRenderers.register(PlacardBlockEntity.class, new PlacardRenderer());
        BlockEntityRenderers.register(ChainConveyorBlockEntity.class, new ChainConveyorRenderer());
        BlockEntityRenderers.register(FrogportBlockEntity.class, new FrogportRenderer());
        BlockEntityRenderers.register(PackagerBlockEntity.class, new PackagerRenderer());
        BlockEntityRenderers.register(RepackagerBlockEntity.class, new PackagerRenderer());
        BlockEntityRenderers.register(PostboxBlockEntity.class, new PostboxRenderer());
        BlockEntityRenderers.register(TrackBlockEntity.class, new TrackRenderer());
        BlockEntityRenderers.register(StationBlockEntity.class, new StationRenderer());
        BlockEntityRenderers.register(SignalBlockEntity.class, new SignalRenderer());
        BlockEntityRenderers.register(TrackObserverBlockEntity.class,
            new TrackTargetRenderer<>(AllPartialModels.TRACK_OBSERVER_OVERLAY));
        BlockEntityRenderers.register(CuckooClockBlockEntity.class, new CuckooClockRenderer());
        BlockEntityRenderers.register(SlidingDoorBlockEntity.class, new SlidingDoorRenderer());
        BlockEntityRenderers.register(SpeedGaugeBlockEntity.class,
            new GaugeRenderer(AllPartialModels.GAUGE_HEAD_SPEED));
        BlockEntityRenderers.register(StressGaugeBlockEntity.class,
            new GaugeRenderer(AllPartialModels.GAUGE_HEAD_STRESS));
        BlockEntityRenderers.register(FluidTankBlockEntity.class, new FluidTankRenderer());
        BlockEntityRenderers.register(CreativeFluidTankBlockEntity.class, new FluidTankRenderer());
        BlockEntityRenderers.register(SpoutBlockEntity.class, new SpoutRenderer());
        BlockEntityRenderers.register(ItemDrainBlockEntity.class, new ItemDrainRenderer());
        BlockEntityRenderers.register(StraightPipeBlockEntity.class, new GlassPipeRenderer());
        BlockEntityRenderers.register(MechanicalCrafterBlockEntity.class,
            new MechanicalCrafterRenderer());
        BlockEntityRenderers.register(DepotBlockEntity.class, new DepotRenderer());
        BlockEntityRenderers.register(FunnelBlockEntity.class, new FunnelRenderer());
        BlockEntityRenderers.register(EjectorBlockEntity.class, new EjectorRenderer());
        BeltTunnelRenderer tunnelRenderer = new BeltTunnelRenderer();
        BlockEntityRenderers.register(BeltTunnelBlockEntity.class, tunnelRenderer);
        BlockEntityRenderers.register(BrassTunnelBlockEntity.class, tunnelRenderer);
        ChuteRenderer chuteRenderer = new ChuteRenderer();
        BlockEntityRenderers.register(ChuteBlockEntity.class, chuteRenderer);
        BlockEntityRenderers.register(SmartChuteBlockEntity.class, chuteRenderer);

        BellRenderer bellRenderer = new BellRenderer();
        BlockEntityRenderers.register(PeculiarBellBlockEntity.class, bellRenderer);
        BlockEntityRenderers.register(HauntedBellBlockEntity.class, bellRenderer);

        RenderingRegistry.registerEntityRenderingHandler(PotatoProjectileEntity.class,
            PotatoProjectileRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(PackageEntity.class,
            PackageRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(SuperGlueEntity.class, SuperGlueRenderer::new);
        RenderingRegistry.registerEntityRenderingHandler(BlueprintEntity.class,
            BlueprintRenderer::new);

        SimpleKineticRenderer simpleKinetic = new SimpleKineticRenderer();
        BlockEntityRenderers.register(SimpleKineticBlockEntity.class, simpleKinetic);
        ShaftHalvesRenderer shaftHalves = new ShaftHalvesRenderer();
        BlockEntityRenderers.register(CreativeMotorBlockEntity.class, shaftHalves);
        BlockEntityRenderers.register(GearboxBlockEntity.class, shaftHalves);
        BlockEntityRenderers.register(ClutchBlockEntity.class, shaftHalves);
        BlockEntityRenderers.register(GearshiftBlockEntity.class, shaftHalves);
        BlockEntityRenderers.register(SequencedGearshiftBlockEntity.class, shaftHalves);
        ShaftRenderer<KineticBlockEntity> shaft = new ShaftRenderer<>();
        BlockEntityRenderers.register(ChainDriveBlockEntity.class, shaft);
        BlockEntityRenderers.register(ChainGearshiftBlockEntity.class, shaft);
        KineticBlockEntityRenderer<KineticBlockEntity> wholeBlock =
            new KineticBlockEntityRenderer<>();
        BlockEntityRenderers.register(GantryShaftBlockEntity.class, wholeBlock);
        BlockEntityRenderers.register(PoweredShaftBlockEntity.class, wholeBlock);
        BlockEntityRenderers.register(SteamEngineBlockEntity.class, new SteamEngineRenderer());
        BlockEntityRenderers.register(TurntableBlockEntity.class, wholeBlock);
        BlockEntityRenderers.register(FlywheelBlockEntity.class, new FlywheelRenderer());
        BlockEntityRenderers.register(GantryCarriageBlockEntity.class, new GantryCarriageRenderer());
        BlockEntityRenderers.register(BeltBlockEntity.class, new BeltRenderer());
        WaterWheelRenderer waterWheel = new WaterWheelRenderer();
        BlockEntityRenderers.register(WaterWheelBlockEntity.class, waterWheel);
        BlockEntityRenderers.register(LargeWaterWheelBlockEntity.class, waterWheel);
        HandCrankRenderer crank = new HandCrankRenderer();
        BlockEntityRenderers.register(HandCrankBlockEntity.class, crank);
        BlockEntityRenderers.register(ValveHandleBlockEntity.class, crank);
        BlockEntityRenderers.register(MechanicalPressBlockEntity.class, new MechanicalPressRenderer());
        BlockEntityRenderers.register(MillstoneBlockEntity.class, new MillstoneRenderer());
        BlockEntityRenderers.register(BasinBlockEntity.class, new BasinRenderer());
        BlockEntityRenderers.register(MechanicalMixerBlockEntity.class, new MechanicalMixerRenderer());
        BlockEntityRenderers.register(SawBlockEntity.class, new SawRenderer());
        BlockEntityRenderers.register(ContraptionControlsBlockEntity.class, new ContraptionControlsRenderer());
        BlockEntityRenderers.register(BlazeBurnerBlockEntity.class, new BlazeBurnerRenderer());
        BlockEntityRenderers.register(DrillBlockEntity.class, new DrillRenderer());
        BlockEntityRenderers.register(DeployerBlockEntity.class, new DeployerRenderer());
        BlockEntityRenderers.register(EncasedFanBlockEntity.class, new EncasedFanRenderer());
        BlockEntityRenderers.register(StickerBlockEntity.class, new StickerRenderer());
        BlockEntityRenderers.register(SpeedControllerBlockEntity.class, new SpeedControllerRenderer());
        BlockEntityRenderers.register(HarvesterBlockEntity.class, new HarvesterRenderer());
        BlockEntityRenderers.register(PortableStorageInterfaceBlockEntity.class,
            new PortableStorageInterfaceRenderer());
        BlockEntityRenderers.register(PortableFluidInterfaceBlockEntity.class,
            new PortableStorageInterfaceRenderer());
        BlockEntityRenderers.register(RollerBlockEntity.class, new RollerRenderer());
        BlockEntityRenderers.register(CrushingWheelBlockEntity.class, new CrushingWheelRenderer());
        BlockEntityRenderers.register(MechanicalPistonBlockEntity.class,
            new MechanicalPistonRenderer());
        BlockEntityRenderers.register(PulleyBlockEntity.class, new PulleyRenderer());
        BlockEntityRenderers.register(ElevatorPulleyBlockEntity.class, new ElevatorPulleyRenderer());
        BlockEntityRenderers.register(HosePulleyBlockEntity.class, new HosePulleyRenderer());
        // One renderer serves both bearings, since the only difference is which top plate it
        // draws. Registered twice, because 1.12.2's dispatcher keys on the exact class.
        BearingRenderer<MechanicalBearingBlockEntity> bearings = new BearingRenderer<>();
        BlockEntityRenderers.register(MechanicalBearingBlockEntity.class, bearings);
        BlockEntityRenderers.register(WindmillBearingBlockEntity.class, bearings);
        BlockEntityRenderers.register(ClockworkBearingBlockEntity.class,
            new BearingRenderer<ClockworkBearingBlockEntity>());

        BlockEntityRenderers.register(NixieTubeBlockEntity.class, new NixieTubeRenderer());
        BlockEntityRenderers.register(DisplayLinkBlockEntity.class, new LinkBulbRenderer<>());
        BlockEntityRenderers.register(PulseRepeaterBlockEntity.class, new BrassDiodeRenderer());
        BlockEntityRenderers.register(PulseExtenderBlockEntity.class, new BrassDiodeRenderer());
        BlockEntityRenderers.register(PulseTimerBlockEntity.class, new BrassDiodeRenderer());
        BlockEntityRenderers.register(PackagerLinkBlockEntity.class, new LinkBulbRenderer<>());
        BlockEntityRenderers.register(FactoryPanelBlockEntity.class, new FactoryPanelRenderer());

        BlockEntityRenderers.register(StandardBogeyBlockEntity.class,
            new BogeyBlockEntityRenderer());

        InstancedRendering.register();
        // These draw only models that turn or stand still, so the backend needs no renderer for them.
        InstancedRendering.visualize(SimpleKineticBlockEntity.class, simpleKinetic);
        List.of(CreativeMotorBlockEntity.class, GearboxBlockEntity.class, ClutchBlockEntity.class,
            GearshiftBlockEntity.class, SequencedGearshiftBlockEntity.class)
            .forEach(type -> InstancedRendering.visualize(type, shaftHalves));
        List.of(ChainDriveBlockEntity.class, ChainGearshiftBlockEntity.class)
            .forEach(type -> InstancedRendering.visualize(type, shaft));
        List.of(GantryShaftBlockEntity.class, PoweredShaftBlockEntity.class, TurntableBlockEntity.class)
            .forEach(type -> InstancedRendering.visualize(type, wholeBlock));
        InstancedRendering.visualize(DrillBlockEntity.class, DrillRenderer::parts, false);
        InstancedRendering.visualize(MillstoneBlockEntity.class, MillstoneRenderer::parts, false);
        InstancedRendering.visualize(EncasedFanBlockEntity.class, EncasedFanRenderer::parts, false);

        registerContraption(ControlledContraptionEntity.class, new ControlledContraptionEntityRenderer());
        registerContraption(OrientedContraptionEntity.class,
            new OrientedContraptionEntityRenderer<OrientedContraptionEntity>());
        // A carriage turns about two axes like any oriented structure; its train, not a vehicle,
        // is what put it there.
        registerContraption(CarriageContraptionEntity.class, new CarriageContraptionEntityRenderer());
        // Nothing to turn, so the shared renderer draws it where the shaft put it.
        registerContraption(GantryContraptionEntity.class,
            new ContraptionEntityRenderer<GantryContraptionEntity>());
    }

    private static <T extends AbstractContraptionEntity> void registerContraption(
        Class<T> type, ContraptionEntityRenderer<? super T> renderer) {
        EntityRenderers.register(type, renderer);
        InstancedRendering.visualize(type, renderer);
    }

    /**
     * A partial model is in no blockstate, so nothing else asks the atlas for its textures.
     */
    @SubscribeEvent
    public static void onTextureStitch(TextureStitchEvent.Pre event) {
        AllSpriteShifts.invalidateAll();
        ConnectedTextures.stitch(event.getMap());
        for (ResourceLocation texture : AllPartialModels.textures()) {
            event.getMap().registerSprite(texture);
        }
        for (int frame = 0; frame < WiFiParticle.frames(); frame++) {
            event.getMap().registerSprite(WiFiParticle.texture(frame));
        }
        for (int frame = 0; frame < SteamJetParticle.FRAMES; frame++) {
            event.getMap().registerSprite(SteamJetParticle.sprite(frame));
        }
        for (String sprite : SoulParticle.sprites()) {
            event.getMap().registerSprite(new ResourceLocation("create", "particle/" + sprite));
        }
        for (String slot : OBJ_TEXTURE_SLOTS) {
            event.getMap().setTextureEntry(new UnfilledSlotSprite(slot));
        }
        // Tea and milk have no block, and no bucket of Prompt's, that would ask for theirs.
        for (Fluid fluid : List.of(AllFluids.TEA, AllFluids.MILK)) {
            event.getMap().registerSprite(fluid.getStill());
            event.getMap().registerSprite(fluid.getFlowing());
        }
    }

    /**
     * Bakes the partial models. Runs after the stitch, which is what their texture lookups need.
     */
    @SubscribeEvent
    public static void onItemColors(ColorHandlerEvent.Item event) {
        event.getItemColors().registerItemColorHandler(new ChromaticCompoundColor(),
            AllItems.CHROMATIC_COMPOUND.get());
    }

    /** A copycat takes the tint of the block it wears. */
    @SubscribeEvent
    public static void onBlockColors(ColorHandlerEvent.Block event) {
        BlockColors colors = event.getBlockColors();
        colors.registerBlockColorHandler((state, world, pos, tint) -> {
            IBlockState material = world == null || pos == null
                ? null : CopycatBlock.getMaterial(world, pos);
            return material == null ? -1 : colors.colorMultiplier(material, world, pos, tint);
        }, AllBlocks.COPYCAT_PANEL.get(), AllBlocks.COPYCAT_STEP.get(), AllBlocks.COPYCAT_BARS.get());
    }

    @SubscribeEvent
    public static void onModelBake(ModelBakeEvent event) {
        PartialModel.bakeAll();
        wrapCopycats(event);
        wrapTableCloths(event);
        wrapCurveEnds(event);
        ConnectedTextures.wrap(event);
        PipeAttachmentModel.wrap(event);
        CUSTOM_ITEMS.forEach((item, renderer) -> {
            ModelResourceLocation location =
                new ModelResourceLocation(item.get().getRegistryName(), "inventory");
            IBakedModel model = event.getModelRegistry().getObject(location);
            if (model != null) {
                event.getModelRegistry().putObject(location, renderer.wrap(model));
            }
        });
        fixParticles(event);
        SuperByteBufferCache.invalidate();
    }

    private static void wrapCurveEnds(ModelBakeEvent event) {
        for (ModelResourceLocation location : new ArrayList<>(event.getModelRegistry().getKeys())) {
            if (Prompt.ID.equals(location.getNamespace()) && "track_turn".equals(location.getPath())
                && !"inventory".equals(location.getVariant())) {
                IBakedModel baked = event.getModelRegistry().getObject(location);
                if (baked != null) {
                    event.getModelRegistry().putObject(location, new TiltedTrackModel(baked));
                }
            }
        }
    }

    private static void wrapTableCloths(ModelBakeEvent event) {
        for (ModelResourceLocation location : new ArrayList<>(event.getModelRegistry().getKeys())) {
            if (!Prompt.ID.equals(location.getNamespace()) || !location.getPath().endsWith("_table_cloth")
                || "inventory".equals(location.getVariant())) {
                continue;
            }
            IBakedModel baked = event.getModelRegistry().getObject(location);
            if (baked != null) {
                event.getModelRegistry().putObject(location, new TableClothModel(baked));
            }
        }
    }

    /**
     * Wraps every copycat variant so it can be drawn in the block it wears.
     */
    private static void wrapCopycats(ModelBakeEvent event) {
        for (ModelResourceLocation location : new ArrayList<>(event.getModelRegistry().getKeys())) {
            if (!Prompt.ID.equals(location.getNamespace())
                || !COPYCATS.contains(location.getPath())) {
                continue;
            }
            IBakedModel baked = event.getModelRegistry().getObject(location);
            if (baked != null && !(baked instanceof CopycatModel)) {
                event.getModelRegistry().putObject(location, new CopycatModel(baked));
            }
        }
    }

    private static void fixParticles(ModelBakeEvent event) {
        TextureMap atlas = Minecraft.getMinecraft().getTextureMapBlocks();
        for (ModelResourceLocation location : new ArrayList<>(event.getModelRegistry().getKeys())) {
            String particle = Prompt.ID.equals(location.getNamespace())
                ? PARTICLES.get(location.getPath()) : null;
            if (particle == null) {
                continue;
            }
            IBakedModel baked = event.getModelRegistry().getObject(location);
            if (baked != null && baked.getParticleTexture() == atlas.getMissingSprite()) {
                TextureAtlasSprite sprite = atlas.getAtlasSprite(particle);
                event.getModelRegistry().putObject(location, new BakedModelWrapper<>(baked) {
                    @Override
                    public TextureAtlasSprite getParticleTexture() {
                        return sprite;
                    }
                });
            }
        }
    }

    /**
     * Draws the frame's solid geometry ahead of water and glass, which would otherwise hide what
     * stands behind them.
     *
     * <p>1.12.2 has no event between the block entity pass and the translucent one, but it does set
     * the fog up again there, before the particles. The render pass still reads 0 at that point.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onSetupFog(EntityViewRenderEvent.FogDensity event) {
        if (MinecraftForgeClient.getRenderPass() != 0) {
            return;
        }
        BlockEntityRenderers.buffers().endSolidBatches();
        // The particles are lit, and drawing a batch turns the lightmap off.
        Minecraft.getMinecraft().entityRenderer.enableLightmap();
    }

    /**
     * Draws what is left of the frame's block entity geometry, which is the part that blends.
     *
     * <p>Block entities render earlier in the same pass, and their geometry is written relative to
     * the camera, which is the space this event's matrix is also in. The sort origin is therefore
     * the origin, not the camera's world position.
     */
    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        renderOutlines(event.getPartialTicks());
        GhostBlocks.render(cameraPosition());
        SchematicHandler.render(cameraPosition(), event.getPartialTicks());
        CouplingRenderer.render(cameraPosition(), event.getPartialTicks());
        CarriageCouplingRenderer.render(cameraPosition(), event.getPartialTicks());
        SymmetryMirrorRenderer.render(cameraPosition(), event.getPartialTicks());
        BlockEntityRenderers.flush(0.0D, 0.0D, 0.0D);
        ValueBoxRenderer.render(cameraPosition());
    }

    /** The point the world is drawn relative to. */
    private static Vec3d cameraPosition() {
        return new Vec3d(TileEntityRendererDispatcher.staticPlayerX,
            TileEntityRendererDispatcher.staticPlayerY,
            TileEntityRendererDispatcher.staticPlayerZ);
    }

    private static void renderOutlines(float partialTicks) {
        Entity viewer = Minecraft.getMinecraft().getRenderViewEntity();
        if (viewer == null) {
            return;
        }
        Outliner.getInstance().render(BlockEntityRenderers.pose(), BlockEntityRenderers.buffers(),
            cameraPosition(), viewer.getPositionEyes(partialTicks), partialTicks);
    }

    /**
     * Raises a player's arms to the potato cannon and worldshaper. The player renderer has chosen its
     * poses by the time this fires, so what is set here stands.
     */
    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<EntityLivingBase> event) {
        if (!(event.getEntity() instanceof EntityPlayer player) || player.isSwingInProgress
            || !(event.getRenderer().getMainModel() instanceof ModelBiped model)) {
            return;
        }
        for (EnumHand hand : EnumHand.values()) {
            Item held = player.getHeldItem(hand).getItem();
            if (held != AllItems.POTATO_CANNON.get() && held != AllItems.WORLDSHAPER.get()) {
                continue;
            }
            if (hand == EnumHand.MAIN_HAND == (player.getPrimaryHand() == EnumHandSide.RIGHT)) {
                model.rightArmPose = ModelBiped.ArmPose.BOW_AND_ARROW;
            } else {
                model.leftArmPose = ModelBiped.ArmPose.BOW_AND_ARROW;
            }
        }
    }

    /** Jump climbs scaffolding, which has nothing to walk into the way a ladder has. */
    @SubscribeEvent
    public static void onInput(InputUpdateEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (event.getMovementInput().jump && player.isOnLadder()
            && player.world.getBlockState(new BlockPos(player.posX, player.getEntityBoundingBox().minY,
                player.posZ)).getBlock() instanceof ScaffoldBlock) {
            player.motionY = 0.2D;
        }
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.KeyInputEvent event) {
        if (ROTATE_MENU.isPressed()) {
            RadialWrenchMenu.open();
        }
        if (TOOLBOX_MENU.isPressed()) {
            RadialToolboxMenu.open();
        }
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        GoggleOverlayRenderer.render(event);
        BlueprintOverlayRenderer.render(event);
        if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) {
            ValueSettingsClient.renderOverlay(event.getResolution());
            RemainingAirOverlay.render(event.getResolution());
            TrainHud.render(event.getResolution(), event.getPartialTicks());
            PlacementClient.renderOverlay(event.getResolution(), event.getPartialTicks());
            ToolboxHotbarOverlay.render(event.getResolution());
            SchematicHandler.renderOverlay(event.getResolution());
        }
    }

    @SubscribeEvent
    public static void onClientWorldLoad(WorldEvent.Load event) {
        if (event.getWorld().isRemote) {
            AnimationTickHolder.reset();
            Outliner.getInstance().clear();
            GhostBlocks.clear();
            SchematicHandler.clear();
            SchematicQuillHandler.clear();
            event.getWorld().addEventListener(new DestroyEffects());
            event.getWorld().addEventListener(new LightSync(event.getWorld()));
        }
    }

    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            TurntableHandler.onRenderFrame(event.renderTickTime);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            AnimationTickHolder.tick();
            ValueSettingsClient.tick();
            BeltConnectorHandler.tick();
            EjectorTargetHandler.tick();
            SuperGlueSelectionHandler.tick();
            ArmPointHandler.tick();
        }
        Minecraft client = Minecraft.getMinecraft();
        if (client.world != null && !client.isGamePaused()) {
            if (event.phase == TickEvent.Phase.START) {
                CapabilityMinecartController.tickCarts(client.world);
            } else {
                ContraptionHandler.tick(client.world);
                Outliner.getInstance().tick();
                WrenchItemRenderer.tick();
                PotatoCannonItemRenderer.tick();
                ExtendoGripItemRenderer.tick();
                WorldshaperItemRenderer.tick();
                WorldshaperRenderHandler.tick();
                HatLayer.tick();
                BlueprintOverlayRenderer.tick();
                TableClothOverlayRenderer.tick();
                KineticDebugger.tick();
                TrackGraphView.tick();
                SymmetryMirrorRenderer.tick();
                GhostBlocks.tick();
                PlacementClient.tick();
                SchematicHandler.tick();
                SchematicQuillHandler.tick();
                SoundScapes.tick();
                AirCurrentSounds.tick();
            }
        }
        if (client.world == null) {
            SoundScapes.invalidateAll();
        }
        // Only wired when a world self-check is asked for, so a normal launch pays nothing.
        if (TrainWorldSelfCheck.enabled()) {
            TrainWorldSelfCheck.onClientTick(event);
        }
        if (WorldSelfCheck.enabled()) {
            WorldSelfCheck.onClientTick(event);
        }
        if (GameTestSelfCheck.enabled()) {
            GameTestSelfCheck.onClientTick(event);
        }
    }

}
