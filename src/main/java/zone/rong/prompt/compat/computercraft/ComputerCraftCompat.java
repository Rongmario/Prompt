/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.computercraft;

import javax.annotation.Nullable;

import dan200.computercraft.api.ComputerCraftAPI;
import net.minecraft.tileentity.TileEntity;
import zone.rong.prompt.content.contraptions.chassis.StickerBlockEntity;
import zone.rong.prompt.content.kinetics.gauge.SpeedGaugeBlockEntity;
import zone.rong.prompt.content.kinetics.gauge.StressGaugeBlockEntity;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.kinetics.speedController.SpeedControllerBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity;
import zone.rong.prompt.content.logistics.packagePort.frogport.FrogportBlockEntity;
import zone.rong.prompt.content.logistics.packagePort.postbox.PostboxBlockEntity;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packager.repackager.RepackagerBlockEntity;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterBlockEntity;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlockEntity;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlockEntity;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlockEntity;
import zone.rong.prompt.content.trains.observer.TrackObserverBlockEntity;
import zone.rong.prompt.content.trains.signal.SignalBlockEntity;
import zone.rong.prompt.content.trains.station.StationBlockEntity;

/** Create's peripherals, for CC: Tweaked. Only loaded when ComputerCraft is. */
public final class ComputerCraftCompat {

    private ComputerCraftCompat() {}

    public static void register() {
        ComputerCraftAPI.registerPeripheralProvider(
            (world, pos, side) -> peripheral(world.getTileEntity(pos)));
    }

    private static @Nullable PromptPeripheral peripheral(@Nullable TileEntity blockEntity) {
        return switch (blockEntity) {
            case SpeedControllerBlockEntity controller -> KineticPeripherals.of(controller);
            case CreativeMotorBlockEntity motor -> KineticPeripherals.of(motor);
            case SpeedGaugeBlockEntity gauge -> KineticPeripherals.of(gauge);
            case StressGaugeBlockEntity gauge -> KineticPeripherals.of(gauge);
            case SequencedGearshiftBlockEntity gearshift -> KineticPeripherals.of(gearshift);
            case StickerBlockEntity sticker -> KineticPeripherals.of(sticker);
            case NixieTubeBlockEntity nixie -> DisplayPeripherals.of(nixie);
            case DisplayLinkBlockEntity link -> DisplayPeripherals.of(link);
            case RepackagerBlockEntity repackager ->
                LogisticsPeripherals.of("Create_Repackager", repackager);
            case PackagerBlockEntity packager -> LogisticsPeripherals.of("Create_Packager", packager);
            case FrogportBlockEntity port -> LogisticsPeripherals.of("Create_Frogport", port);
            case PostboxBlockEntity port -> LogisticsPeripherals.of("Create_Postbox", port);
            case StockTickerBlockEntity ticker -> LogisticsPeripherals.of(ticker);
            case RedstoneRequesterBlockEntity requester -> LogisticsPeripherals.of(requester);
            case TableClothBlockEntity cloth -> LogisticsPeripherals.of(cloth);
            case StationBlockEntity station -> TrainPeripherals.of(station);
            case SignalBlockEntity signal -> TrainPeripherals.of(signal);
            case TrackObserverBlockEntity observer -> TrainPeripherals.of(observer);
            case null, default -> null;
        };
    }
}
