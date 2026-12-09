/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.obj.OBJLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.render.BlockEntityRenderers;
import zone.rong.prompt.backport.render.EntityRenderers;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.trains.bogey.StandardBogeyBlockEntity;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.content.kinetics.waterwheel.LargeWaterWheelBlockEntity;
import zone.rong.prompt.content.kinetics.waterwheel.WaterWheelBlockEntity;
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
import zone.rong.prompt.selfcheck.TrainWorldSelfCheck;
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
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlockEntity;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlockEntity;

/**
 * Client wiring. Renderers are bound here rather than from the registry declarations, because
 * binding one loads client-only classes and those declarations run on both sides. See
 * {@code docs/divergences.md}.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class PromptClient {

    private PromptClient() {}

    @SubscribeEvent
    public static void onRegisterModels(ModelRegistryEvent event) {
        itemModel(AllBlocks.SHAFT.get());
        itemModel(AllBlocks.TRACK.get());
        itemModel(AllBlocks.RAILWAY_CASING.get());
        itemModel(AllBlocks.COGWHEEL.get());
        itemModel(AllBlocks.LARGE_COGWHEEL.get());
        itemModel(AllBlocks.CREATIVE_MOTOR.get());
        itemModel(AllBlocks.GEARBOX.get());
        itemModel(AllBlocks.CLUTCH.get());
        itemModel(AllBlocks.GEARSHIFT.get());
        itemModel(AllBlocks.ANDESITE_CASING.get());
        itemModel(AllBlocks.BRASS_CASING.get());
        itemModel(AllBlocks.ANDESITE_ENCASED_SHAFT.get());
        itemModel(AllBlocks.BRASS_ENCASED_SHAFT.get());
        itemModel(AllBlocks.ANDESITE_ENCASED_COGWHEEL.get());
        itemModel(AllBlocks.BRASS_ENCASED_COGWHEEL.get());
        itemModel(AllBlocks.ANDESITE_ENCASED_LARGE_COGWHEEL.get());
        itemModel(AllBlocks.BRASS_ENCASED_LARGE_COGWHEEL.get());
        itemModel(AllBlocks.ENCASED_CHAIN_DRIVE.get());
        itemModel(AllBlocks.ADJUSTABLE_CHAIN_GEARSHIFT.get());
        // The water wheel's own item model is an OBJ Create generates at build time. Pointing the
        // item at a blockstate variant draws the housing instead and needs no new JSON.
        ModelLoader.setCustomModelResourceLocation(
            Item.getItemFromBlock(AllBlocks.WATER_WHEEL.get()), 0,
            new ModelResourceLocation(AllBlocks.WATER_WHEEL.get().getRegistryName(), "facing=up"));
        ModelLoader.setCustomModelResourceLocation(
            Item.getItemFromBlock(AllBlocks.LARGE_WATER_WHEEL.get()), 0,
            new ModelResourceLocation(AllBlocks.LARGE_WATER_WHEEL.get().getRegistryName(),
                "axis=y,extension=false"));
        itemModel(AllBlocks.HAND_CRANK.get());
        // Every valve handle's item model is the same OBJ wrapper Create's loader reads and
        // 1.12.2's does not, so the item takes the blockstate's upright variant instead.
        for (net.minecraft.block.Block handle : AllBlocks.valveHandles()) {
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(handle), 0,
                new ModelResourceLocation(handle.getRegistryName(), "facing=up"));
        }
        itemModel(AllBlocks.MECHANICAL_PRESS.get());
        itemModel(AllBlocks.MILLSTONE.get());
        itemModel(AllBlocks.BASIN.get());
        itemModel(AllBlocks.MECHANICAL_MIXER.get());
        itemModel(AllBlocks.MECHANICAL_SAW.get());
        itemModel(AllBlocks.MECHANICAL_DRILL.get());
        itemModel(AllBlocks.DEPLOYER.get());
        itemModel(AllBlocks.ENCASED_FAN.get());
        itemModel(AllBlocks.SEQUENCED_GEARSHIFT.get());
        itemModel(AllBlocks.ROTATION_SPEED_CONTROLLER.get());
        itemModel(AllBlocks.MECHANICAL_HARVESTER.get());
        itemModel(AllBlocks.MECHANICAL_ROLLER.get());
        // The wheel's own item model is another OBJ wrapper, so the item takes the blockstate's
        // upright variant.
        ModelLoader.setCustomModelResourceLocation(
            Item.getItemFromBlock(AllBlocks.CRUSHING_WHEEL.get()), 0,
            new ModelResourceLocation(AllBlocks.CRUSHING_WHEEL.get().getRegistryName(), "axis=y"));
        itemModel(AllItems.BELT_CONNECTOR.get());
        itemModel(AllItems.WRENCH.get());
        itemModel(AllItems.GOGGLES.get());
        itemModel(AllItems.SUPER_GLUE.get());

        // The water wheel is an OBJ, which only loads once its domain is opted in.
        OBJLoader.INSTANCE.addDomain(Prompt.NAMESPACE);

        KineticBlockEntityRenderer renderer = new KineticBlockEntityRenderer();
        BlockEntityRenderers.register(SimpleKineticBlockEntity.class, renderer);
        BlockEntityRenderers.register(CreativeMotorBlockEntity.class, renderer);
        BlockEntityRenderers.register(GearboxBlockEntity.class, renderer);
        BlockEntityRenderers.register(ClutchBlockEntity.class, renderer);
        BlockEntityRenderers.register(GearshiftBlockEntity.class, renderer);
        BlockEntityRenderers.register(ChainDriveBlockEntity.class, renderer);
        BlockEntityRenderers.register(ChainGearshiftBlockEntity.class, renderer);
        BlockEntityRenderers.register(GantryShaftBlockEntity.class, renderer);
        BlockEntityRenderers.register(GantryCarriageBlockEntity.class, renderer);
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
        BlockEntityRenderers.register(DrillBlockEntity.class, new DrillRenderer());
        BlockEntityRenderers.register(DeployerBlockEntity.class, new DeployerRenderer());
        BlockEntityRenderers.register(EncasedFanBlockEntity.class, new EncasedFanRenderer());
        BlockEntityRenderers.register(StickerBlockEntity.class, new StickerRenderer());
        BlockEntityRenderers.register(SpeedControllerBlockEntity.class, new SpeedControllerRenderer());
        BlockEntityRenderers.register(HarvesterBlockEntity.class, new HarvesterRenderer());
        BlockEntityRenderers.register(RollerBlockEntity.class, new RollerRenderer());
        BlockEntityRenderers.register(CrushingWheelBlockEntity.class, new CrushingWheelRenderer());
        BlockEntityRenderers.register(MechanicalPistonBlockEntity.class,
            new MechanicalPistonRenderer());
        BlockEntityRenderers.register(PulleyBlockEntity.class, new PulleyRenderer());
        BlockEntityRenderers.register(ElevatorPulleyBlockEntity.class, new PulleyRenderer());
        // One renderer serves both bearings, since the only difference is which top plate it
        // draws. Registered twice, because 1.12.2's dispatcher keys on the exact class.
        BearingRenderer<MechanicalBearingBlockEntity> bearings = new BearingRenderer<>();
        BlockEntityRenderers.register(MechanicalBearingBlockEntity.class, bearings);
        BlockEntityRenderers.register(WindmillBearingBlockEntity.class, bearings);
        BlockEntityRenderers.register(ClockworkBearingBlockEntity.class,
            new BearingRenderer<ClockworkBearingBlockEntity>());

        BlockEntityRenderers.register(StandardBogeyBlockEntity.class,
            new BogeyBlockEntityRenderer());

        EntityRenderers.register(ControlledContraptionEntity.class,
            new ControlledContraptionEntityRenderer());
        EntityRenderers.register(OrientedContraptionEntity.class,
            new OrientedContraptionEntityRenderer<OrientedContraptionEntity>());
        // A carriage turns about two axes like any oriented structure; its train, not a vehicle,
        // is what put it there.
        EntityRenderers.register(CarriageContraptionEntity.class,
            new OrientedContraptionEntityRenderer<CarriageContraptionEntity>());
        // Nothing to turn, so the shared renderer draws it where the shaft put it.
        EntityRenderers.register(GantryContraptionEntity.class,
            new ContraptionEntityRenderer<GantryContraptionEntity>());
    }

    /**
     * A partial model is in no blockstate, so nothing else asks the atlas for its textures.
     */
    @SubscribeEvent
    public static void onTextureStitch(TextureStitchEvent.Pre event) {
        AllSpriteShifts.invalidateAll();
        for (ResourceLocation texture : AllPartialModels.textures()) {
            event.getMap().registerSprite(texture);
        }
    }

    /**
     * Bakes the partial models. Runs after the stitch, which is what their texture lookups need.
     */
    @SubscribeEvent
    public static void onModelBake(ModelBakeEvent event) {
        PartialModel.bakeAll();
    }

    /**
     * Draws everything the frame's block entity renderers collected.
     *
     * <p>Block entities render earlier in the same pass, and their geometry is written relative to
     * the camera, which is the space this event's matrix is also in. The sort origin is therefore
     * the origin, not the camera's world position.
     */
    @SubscribeEvent
    public static void onRenderWorldLast(RenderWorldLastEvent event) {
        BlockEntityRenderers.flush(0.0D, 0.0D, 0.0D);
    }

    @SubscribeEvent
    public static void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        GoggleOverlayRenderer.render(event);
    }

    /**
     * Only wired when the world self-check is asked for, so a normal launch pays nothing.
     */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (TrainWorldSelfCheck.enabled()) {
            TrainWorldSelfCheck.onClientTick(event);
        }
        if (WorldSelfCheck.enabled()) {
            WorldSelfCheck.onClientTick(event);
        }
    }

    private static void itemModel(Item item) {
        ModelLoader.setCustomModelResourceLocation(item, 0,
            new ModelResourceLocation(item.getRegistryName(), "inventory"));
    }

    private static void itemModel(Block block) {
        Item item = Item.getItemFromBlock(block);
        ModelLoader.setCustomModelResourceLocation(item, 0,
            new ModelResourceLocation(item.getRegistryName(), "inventory"));
    }
}
