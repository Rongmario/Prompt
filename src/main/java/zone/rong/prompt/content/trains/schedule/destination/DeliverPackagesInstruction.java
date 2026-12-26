/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule.destination;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.trains.entity.Carriage;
import zone.rong.prompt.content.trains.graph.DiscoveredPath;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.schedule.ScheduleRuntime;
import zone.rong.prompt.content.trains.station.GlobalStation;

/** Go to a station with a postbox some package aboard is addressed to. */
public class DeliverPackagesInstruction extends ScheduleInstruction {

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(Prompt.ID, "package_delivery");
    }

    @Override
    public boolean supportsConditions() {
        return true;
    }

    @Override
    public @Nullable DiscoveredPath start(ScheduleRuntime runtime, World world) {
        Train train = runtime.train;
        if (train.graph == null) {
            return null;
        }

        List<ItemStack> packages = new ArrayList<>();
        for (Carriage carriage : train.carriages) {
            carriage.withCargo(cargo -> {
                for (int slot = 0; slot < cargo.getSlots(); slot++) {
                    if (PackageItem.isPackage(cargo.getStackInSlot(slot))) {
                        packages.add(cargo.getStackInSlot(slot));
                    }
                }
            });
        }
        if (packages.isEmpty()) {
            runtime.skipEntry();
            return null;
        }

        List<GlobalStation> candidates = new ArrayList<>();
        for (GlobalStation station : train.graph.getPoints(EdgePointType.STATION)) {
            if (packages.stream()
                .anyMatch(box -> station.getPorts().values().stream()
                    .anyMatch(port -> port.accepts(box)))) {
                candidates.add(station);
            }
        }
        if (candidates.isEmpty()) {
            train.status.failedPackageNoTarget(PackageItem.getAddress(packages.get(0)));
            runtime.startCooldown();
            return null;
        }

        DiscoveredPath best = train.navigation.findPathTo(candidates, Double.MAX_VALUE);
        if (best == null) {
            train.status.failedNavigation();
            runtime.startCooldown();
        }
        return best;
    }
}
