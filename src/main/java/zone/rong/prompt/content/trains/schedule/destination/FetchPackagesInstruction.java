/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule.destination;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.PatternSyntaxException;
import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.items.IItemHandlerModifiable;

import zone.rong.prompt.foundation.utility.Glob;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.packagePort.postbox.PostboxBlockEntity;
import zone.rong.prompt.content.trains.graph.DiscoveredPath;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.schedule.ScheduleRuntime;
import zone.rong.prompt.content.trains.station.GlobalPackagePort;
import zone.rong.prompt.content.trains.station.GlobalStation;

/** Go to a station whose postbox holds a package for elsewhere with a matching address. */
public class FetchPackagesInstruction extends ScheduleInstruction {

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(Prompt.ID, "package_retrieval");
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

        String filter = this.data.getString("Text");
        String regex = Glob.toRegexPattern(filter.trim().isEmpty() ? "*" : filter, "");
        List<GlobalStation> candidates = new ArrayList<>();
        for (GlobalStation station : train.graph.getPoints(EdgePointType.STATION)) {
            if (hasPackage(station, regex)) {
                candidates.add(station);
            }
        }
        // Nothing to collect is no reason to hold the train.
        if (candidates.isEmpty()) {
            runtime.startCooldown();
            runtime.skipEntry();
            return null;
        }

        DiscoveredPath best = train.navigation.findPathTo(candidates, Double.MAX_VALUE);
        if (best == null) {
            train.status.failedNavigation();
            runtime.startCooldown();
        }
        return best;
    }

    private static boolean hasPackage(GlobalStation station, String regex) {
        World world = DimensionManager.getWorld(station.getBlockEntityDimension());
        for (Map.Entry<BlockPos, GlobalPackagePort> entry : station.getPorts().entrySet()) {
            GlobalPackagePort port = entry.getValue();
            IItemHandlerModifiable inventory = port.offlineBuffer;
            if (world != null && world.isBlockLoaded(entry.getKey())
                && world.getTileEntity(entry.getKey()) instanceof PostboxBlockEntity box) {
                inventory = box.inventory;
            }
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (!PackageItem.isPackage(stack) || port.accepts(stack)) {
                    continue;
                }
                try {
                    if (PackageItem.getAddress(stack).matches(regex)) {
                        return true;
                    }
                } catch (PatternSyntaxException exception) {
                    return false;
                }
            }
        }
        return false;
    }
}
