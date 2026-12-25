/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagerLink;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packager.PackagingRequest;

/**
 * What a logistics network holds, and how a request for some of it is split across the packagers
 * that can fill it.
 */
public final class LogisticsManager {

    private LogisticsManager() {}

    public static InventorySummary getSummaryOfNetwork(UUID freqId) {
        InventorySummary summary = new InventorySummary();
        Set<IItemHandler> counted = new HashSet<>();
        for (LogisticallyLinkedBehaviour link
            : LogisticallyLinkedBehaviour.getAllPresent(freqId, false)) {
            InventorySummary linkSummary = link.getSummary();
            if (!linkSummary.isEmpty() && isFirstOn(counted, link)) {
                summary.contributingLinks++;
                summary.add(linkSummary);
            }
        }
        return summary;
    }

    public static int getStockOf(UUID freqId, ItemStack stack) {
        int sum = 0;
        Set<IItemHandler> counted = new HashSet<>();
        for (LogisticallyLinkedBehaviour link
            : LogisticallyLinkedBehaviour.getAllPresent(freqId, false)) {
            InventorySummary linkSummary = link.getSummary();
            if (!linkSummary.isEmpty() && isFirstOn(counted, link)) {
                sum += linkSummary.getCountOf(stack);
            }
        }
        return sum;
    }

    /**
     * Asks the network for the given stacks. Each packager is handed the part of the order it can
     * fill, taking the lowest powered links first.
     *
     * @return whether anything at all was requested
     */
    public static boolean broadcastPackageRequest(UUID freqId, List<BigItemStack> order,
                                                  String address) {
        Map<PackagerBlockEntity, List<PackagingRequest>> requests =
            findPackagersForRequest(freqId, order, address);
        if (requests.isEmpty()) {
            return false;
        }
        requests.forEach((packager, list) -> {
            // One call packs one box. The limit guards against an inventory that gives nothing up.
            for (int box = 0; box < 100 && !list.isEmpty(); box++) {
                packager.attemptToSend(list);
            }
        });
        return true;
    }

    private static Map<PackagerBlockEntity, List<PackagingRequest>> findPackagersForRequest(
        UUID freqId, List<BigItemStack> order, String address) {

        List<BigItemStack> remaining = new ArrayList<>();
        for (BigItemStack entry : order) {
            if (!entry.stack.isEmpty() && entry.count > 0) {
                remaining.add(new BigItemStack(entry.stack.copy(), entry.count));
            }
        }

        Map<PackagerBlockEntity, List<PackagingRequest>> requests = new HashMap<>();
        Set<IItemHandler> counted = new HashSet<>();
        for (LogisticallyLinkedBehaviour link
            : LogisticallyLinkedBehaviour.getAllPresent(freqId, true)) {
            if (!(link.blockEntity instanceof PackagerLinkBlockEntity linkEntity)) {
                continue;
            }
            PackagerBlockEntity packager = linkEntity.getPackager();
            if (packager == null || !isFirstOn(counted, link)) {
                continue;
            }
            InventorySummary summary = packager.getAvailableItems();

            for (BigItemStack entry : remaining) {
                if (entry.count <= 0) {
                    continue;
                }
                int available = summary.getCountOf(entry.stack);
                if (available <= 0) {
                    continue;
                }
                int taken = Math.min(available, entry.count);
                entry.count -= taken;
                requests.computeIfAbsent(packager, $ -> new ArrayList<>())
                    .add(new PackagingRequest(entry.stack.copy(), taken, address));
            }
        }
        return requests;
    }

    /** Two links on one inventory see the same items, so only the first of them counts. */
    private static boolean isFirstOn(Set<IItemHandler> counted, LogisticallyLinkedBehaviour link) {
        if (!(link.blockEntity instanceof PackagerLinkBlockEntity linkEntity)) {
            return true;
        }
        PackagerBlockEntity packager = linkEntity.getPackager();
        IItemHandler inventory = packager == null ? null : packager.getTargetHandler();
        return inventory == null || counted.add(inventory);
    }
}
