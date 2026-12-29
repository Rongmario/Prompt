/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.network;

import zone.rong.prompt.content.logistics.tableCloth.ClothStockRequestPacket;
import zone.rong.prompt.content.logistics.tableCloth.ClothStockPacket;
import zone.rong.prompt.content.equipment.wrench.RadialWrenchPacket;
import zone.rong.prompt.content.equipment.zapper.ZapperBeamPacket;
import zone.rong.prompt.content.fluids.transfer.FluidSplashPacket;
import zone.rong.prompt.content.kinetics.base.RotationIndicatorPacket;
import zone.rong.prompt.content.trains.entity.TrainPromptPacket;
import zone.rong.prompt.content.trains.entity.TrainRelocationPacket;
import zone.rong.prompt.content.trains.entity.TrainRelocationPreviewPacket;
import zone.rong.prompt.content.trains.entity.TrainHudPacket;
import zone.rong.prompt.foundation.utility.ServerSpeedPacket;
import zone.rong.prompt.content.trains.TrainHonkEffectPacket;
import zone.rong.prompt.content.trains.TrainHonkPacket;
import zone.rong.prompt.content.logistics.depot.EjectorAwardPacket;
import zone.rong.prompt.content.kinetics.gauge.GaugeObservedPacket;
import zone.rong.prompt.compat.trainmap.TrainMapRequestPacket;
import zone.rong.prompt.compat.trainmap.TrainMapPacket;
import zone.rong.prompt.content.trains.station.StationMapPacket;
import zone.rong.prompt.infrastructure.command.ClientCommandPacket;
import zone.rong.prompt.content.schematics.cannon.ConfigureSchematicannonPacket;
import zone.rong.prompt.content.schematics.SchematicInstantPacket;
import zone.rong.prompt.content.schematics.SchematicPlacePacket;
import zone.rong.prompt.content.schematics.SchematicSyncPacket;
import zone.rong.prompt.content.schematics.SchematicUploadPacket;
import zone.rong.prompt.content.equipment.toolbox.ToolboxSyncPacket;
import zone.rong.prompt.content.equipment.toolbox.ToolboxDisposeAllPacket;
import zone.rong.prompt.content.redstone.link.controller.LecternControllerStopPacket;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerBindPacket;
import zone.rong.prompt.content.redstone.lectern.LecternPacket;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkConfigurationPacket;
import zone.rong.prompt.content.equipment.extendoGrip.ExtendoGripInteractionPacket;
import zone.rong.prompt.content.equipment.bell.SoulPulseEffectPacket;
import zone.rong.prompt.content.trains.RailwaySyncPacket;
import zone.rong.prompt.content.trains.station.StationActionPacket;
import zone.rong.prompt.content.trains.station.StationScreenPacket;
import zone.rong.prompt.content.trains.schedule.ScheduleEditPacket;
import zone.rong.prompt.content.trains.schedule.ScheduleScreenPacket;
import zone.rong.prompt.content.trains.entity.ControlsThrottlePacket;
import zone.rong.prompt.content.contraptions.sync.TrainCollisionPacket;
import zone.rong.prompt.content.trains.track.CurvedTrackSelectionPacket;
import zone.rong.prompt.content.trains.track.CurvedTrackDestroyPacket;
import zone.rong.prompt.content.trains.track.PlaceExtendedCurvePacket;
import zone.rong.prompt.content.logistics.stockTicker.StockKeeperCategoryPacket;
import zone.rong.prompt.content.logistics.stockTicker.StockKeeperHidingPacket;
import zone.rong.prompt.content.logistics.stockTicker.StockKeeperLockPacket;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorRidingPacket;
import zone.rong.prompt.content.logistics.packagerLink.WiFiEffectPacket;
import zone.rong.prompt.content.logistics.packagePort.PackagePortConfigurationPacket;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorConnectionPacket;
import zone.rong.prompt.content.logistics.chainConveyor.ChainPackageInteractionPacket;
import zone.rong.prompt.content.logistics.packagePort.PackagePortPlacementPacket;
import zone.rong.prompt.content.logistics.packagePort.PackagePortPlacementRequestPacket;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelConnectionPacket;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelConfigurationPacket;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelEffectPacket;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterConfigurationPacket;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterEffectPacket;
import zone.rong.prompt.content.logistics.stockTicker.LogisticalStockRequestPacket;
import zone.rong.prompt.content.logistics.stockTicker.LogisticalStockResponsePacket;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderRequestPacket;
import zone.rong.prompt.content.contraptions.sync.ContraptionColliderLockRequestPacket;
import zone.rong.prompt.content.contraptions.sync.ContraptionColliderLockPacket;
import zone.rong.prompt.content.contraptions.sync.LimbSwingUpdatePacket;
import zone.rong.prompt.content.contraptions.elevator.ElevatorFloorListPacket;
import zone.rong.prompt.content.contraptions.elevator.ElevatorTargetFloorPacket;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContactEditPacket;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionDisableActorPacket;
import zone.rong.prompt.content.contraptions.sync.ContraptionSeatMappingPacket;
import zone.rong.prompt.content.contraptions.storage.MountedStorageSyncPacket;
import zone.rong.prompt.content.contraptions.glue.GlueEffectPacket;
import zone.rong.prompt.content.contraptions.glue.SuperGlueRemovalPacket;
import zone.rong.prompt.content.contraptions.glue.SuperGlueSelectionPacket;
import zone.rong.prompt.content.kinetics.transmission.sequencer.ConfigureSequencedGearshiftPacket;
import zone.rong.prompt.content.redstone.thresholdSwitch.ConfigureThresholdSwitchPacket;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmPlacementPacket;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmPlacementRequestPacket;
import zone.rong.prompt.content.logistics.depot.EjectorPlacementPacket;
import zone.rong.prompt.content.logistics.depot.EjectorElytraPacket;
import zone.rong.prompt.content.logistics.depot.EjectorTargetRequestPacket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsPacket;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.sync.ClientMotionPacket;
import zone.rong.prompt.content.contraptions.sync.ContraptionBlockChangedPacket;
import zone.rong.prompt.content.contraptions.sync.ContraptionDisassemblyPacket;
import zone.rong.prompt.content.contraptions.sync.ContraptionInteractionPacket;
import zone.rong.prompt.content.contraptions.sync.ContraptionStallPacket;
import zone.rong.prompt.content.contraptions.sync.CouplingCreationPacket;
import zone.rong.prompt.content.contraptions.sync.GantryContraptionUpdatePacket;
import zone.rong.prompt.content.contraptions.sync.MinecartControllerUpdatePacket;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEditPacket;
import zone.rong.prompt.content.equipment.symmetryWand.ConfigureSymmetryWandPacket;
import zone.rong.prompt.content.equipment.symmetryWand.SymmetryEffectPacket;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.ConfigureWorldshaperPacket;
import zone.rong.prompt.content.logistics.filter.FilterScreenPacket;
import zone.rong.prompt.foundation.gui.menu.GhostItemSubmitPacket;
import zone.rong.prompt.content.equipment.toolbox.ToolboxEquipPacket;
import zone.rong.prompt.content.logistics.depot.EjectorTriggerPacket;
import zone.rong.prompt.content.logistics.funnel.FunnelFlapPacket;
import zone.rong.prompt.content.logistics.tunnel.TunnelFlapPacket;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerInputPacket;
import zone.rong.prompt.infrastructure.config.ConfigSyncPacket;

/**
 * Prompt's packet channel. Mirrors Create's {@code AllPackets}.
 *
 * <p>Vanilla's block entity update packet is enough to sync a machine that sits still. A moving
 * structure is an entity whose blocks a client has to be
 * told about, and a player standing on one has to tell the server where it put them, so the
 * contraptions need a channel of their own.
 *
 * <p>Ids are positional and must never be reordered: a client and server that disagree on them
 * read one packet as another.
 */
public final class PromptNetwork {

    private static final SimpleNetworkWrapper CHANNEL =
        NetworkRegistry.INSTANCE.newSimpleChannel(Prompt.ID);

    private static final List<Class<? extends PromptPacket>> TYPES = new ArrayList<>();

    private PromptNetwork() {}

    /** Every registered packet, in the order of its id. */
    public static List<Class<? extends PromptPacket>> types() {
        return Collections.unmodifiableList(TYPES);
    }

    public static void register() {
        int id = 0;
        toClient(ContraptionStallPacket.class, id++);
        toClient(ContraptionSeatMappingPacket.class, id++);
        toClient(ContraptionBlockChangedPacket.class, id++);
        toClient(ContraptionDisassemblyPacket.class, id++);
        toClient(GantryContraptionUpdatePacket.class, id++);
        toClient(MinecartControllerUpdatePacket.class, id++);
        toServer(ContraptionInteractionPacket.class, id++);
        toServer(ClientMotionPacket.class, id++);
        toServer(CouplingCreationPacket.class, id++);
        toServer(ToolboxEquipPacket.class, id++);
        toServer(ToolboxDisposeAllPacket.class, id++);
        toClient(ToolboxSyncPacket.class, id++);
        toServer(ClipboardEditPacket.class, id++);
        toServer(ConfigureSymmetryWandPacket.class, id++);
        toServer(ConfigureWorldshaperPacket.class, id++);
        toServer(FilterScreenPacket.class, id++);
        toServer(LinkedControllerInputPacket.class, id++);
        toClient(FunnelFlapPacket.class, id++);
        toClient(TunnelFlapPacket.class, id++);
        toServer(EjectorTriggerPacket.class, id++);
        toClient(SymmetryEffectPacket.class, id++);
        toClient(RemoveBlockEntityPacket.class, id++);
        toServer(LeftClickPacket.class, id++);
        toClient(ConfigSyncPacket.class, id++);
        toServer(ValueSettingsPacket.class, id++);
        toServer(PlaceExtendedCurvePacket.class, id++);
        toServer(CurvedTrackDestroyPacket.class, id++);
        toServer(TrainCollisionPacket.class, id++);
        toServer(CurvedTrackSelectionPacket.class, id++);
        toServer(GhostItemSubmitPacket.class, id++);
        toServer(EjectorPlacementPacket.class, id++);
        toServer(EjectorElytraPacket.class, id++);
        toClient(EjectorTargetRequestPacket.class, id++);
        toServer(ArmPlacementPacket.class, id++);
        toClient(ArmPlacementRequestPacket.class, id++);
        toServer(ConfigureSequencedGearshiftPacket.class, id++);
        toServer(ConfigureThresholdSwitchPacket.class, id++);
        toServer(DisplayLinkConfigurationPacket.class, id++);
        toServer(LecternPacket.class, id++);
        toServer(LinkedControllerBindPacket.class, id++);
        toServer(LecternControllerStopPacket.class, id++);
        toServer(SuperGlueSelectionPacket.class, id++);
        toServer(SuperGlueRemovalPacket.class, id++);
        toClient(GlueEffectPacket.class, id++);
        toClient(SoulPulseEffectPacket.class, id++);
        toClient(ContraptionDisableActorPacket.class, id++);
        toClient(ElevatorFloorListPacket.class, id++);
        toServer(ElevatorTargetFloorPacket.class, id++);
        toServer(ElevatorContactEditPacket.class, id++);
        toServer(ContraptionColliderLockRequestPacket.class, id++);
        toClient(ContraptionColliderLockPacket.class, id++);
        toClient(LimbSwingUpdatePacket.class, id++);
        toClient(MountedStorageSyncPacket.class, id++);
        toServer(LogisticalStockRequestPacket.class, id++);
        toClient(LogisticalStockResponsePacket.class, id++);
        toServer(PackageOrderRequestPacket.class, id++);
        toServer(RedstoneRequesterConfigurationPacket.class, id++);
        toClient(RedstoneRequesterEffectPacket.class, id++);
        toServer(FactoryPanelConnectionPacket.class, id++);
        toServer(FactoryPanelConfigurationPacket.class, id++);
        toClient(FactoryPanelEffectPacket.class, id++);
        toServer(ChainConveyorConnectionPacket.class, id++);
        toServer(ChainPackageInteractionPacket.class, id++);
        toServer(PackagePortPlacementPacket.class, id++);
        toClient(PackagePortPlacementRequestPacket.class, id++);
        toServer(PackagePortConfigurationPacket.class, id++);
        toClient(WiFiEffectPacket.class, id++);
        toServer(ChainConveyorRidingPacket.class, id++);
        toServer(StockKeeperCategoryPacket.class, id++);
        toServer(StockKeeperHidingPacket.class, id++);
        toServer(StockKeeperLockPacket.class, id++);
        toServer(ControlsThrottlePacket.class, id++);
        toClient(ScheduleScreenPacket.class, id++);
        toServer(ScheduleEditPacket.class, id++);
        toClient(StationScreenPacket.class, id++);
        toServer(StationActionPacket.class, id++);
        toServer(ExtendoGripInteractionPacket.class, id++);
        toClient(RailwaySyncPacket.class, id++);
        toServer(SchematicUploadPacket.class, id++);
        toServer(SchematicSyncPacket.class, id++);
        toServer(SchematicPlacePacket.class, id++);
        toServer(SchematicInstantPacket.class, id++);
        toServer(ConfigureSchematicannonPacket.class, id++);
        toClient(ClientCommandPacket.class, id++);
        toClient(StationMapPacket.class, id++);
        toServer(TrainMapRequestPacket.class, id++);
        toClient(TrainMapPacket.class, id++);
        toServer(GaugeObservedPacket.class, id++);
        toServer(EjectorAwardPacket.class, id++);
        toServer(TrainHonkPacket.class, id++);
        toClient(TrainHonkEffectPacket.class, id++);
        toClient(TrainHudPacket.class, id++);
        toClient(TrainPromptPacket.class, id++);
        toClient(RotationIndicatorPacket.class, id++);
        toClient(FluidSplashPacket.class, id++);
        toClient(ZapperBeamPacket.class, id++);
        toServer(RadialWrenchPacket.class, id++);
        toServer(ClothStockRequestPacket.class, id++);
        toClient(ClothStockPacket.class, id++);
        toClient(ServerSpeedPacket.class, id++);
        toServer(TrainRelocationPacket.class, id++);
        toClient(TrainRelocationPreviewPacket.class, id);
    }

    public static void sendToServer(PromptPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToAll(PromptPacket packet) {
        CHANNEL.sendToAll(packet);
    }

    public static void sendToClient(EntityPlayerMP player, PromptPacket packet) {
        CHANNEL.sendTo(packet, player);
    }

    /** Every client that has the entity loaded, which is exactly who renders a contraption. */
    public static void sendToClientsTracking(Entity entity, PromptPacket packet) {
        if (entity.world instanceof WorldServer server) {
            server.getEntityTracker().sendToTracking(entity, CHANNEL.getPacketFrom(packet));
        }
    }

    /** Every client that has the block's chunk loaded. */
    public static void sendToClientsTracking(World world, BlockPos pos, PromptPacket packet) {
        CHANNEL.sendToAllTracking(packet, new NetworkRegistry.TargetPoint(
            world.provider.getDimension(), pos.getX(), pos.getY(), pos.getZ(), 0));
    }

    // Raw, because one handler serves every packet type and the signature wants the handler's
    // message parameter to be the exact class being registered.
    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static void toClient(Class<? extends PromptPacket> type, int id) {
        TYPES.add(type);
        CHANNEL.registerMessage((Class) ClientHandler.class, (Class) type, id, Side.CLIENT);
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static void toServer(Class<? extends PromptPacket> type, int id) {
        TYPES.add(type);
        CHANNEL.registerMessage((Class) ServerHandler.class, (Class) type, id, Side.SERVER);
    }

    /**
     * One handler per side serves every packet, because the generic parameter is erased and the
     * packet itself knows what to do.
     */
    public static final class ClientHandler implements IMessageHandler<PromptPacket, IMessage> {

        @Override
        public IMessage onMessage(PromptPacket packet, MessageContext context) {
            // Netty's thread, so the work is handed to the game thread before it touches a world.
            FMLClientHandler.instance().getClient().addScheduledTask(() -> packet.handle(null));
            return null;
        }
    }

    public static final class ServerHandler implements IMessageHandler<PromptPacket, IMessage> {

        @Override
        public IMessage onMessage(PromptPacket packet, MessageContext context) {
            EntityPlayerMP sender = context.getServerHandler().player;
            sender.getServerWorld().addScheduledTask(() -> packet.handle(sender));
            return null;
        }
    }
}
