/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.logistics.packagerLink;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.item.ItemStack;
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
        for (LogisticallyLinkedBehaviour link
            : LogisticallyLinkedBehaviour.getAllPresent(freqId, false)) {
            InventorySummary linkSummary = link.getSummary();
            if (!linkSummary.isEmpty()) {
                summary.contributingLinks++;
                summary.add(linkSummary);
            }
        }
        return summary;
    }

    public static int getStockOf(UUID freqId, ItemStack stack) {
        int sum = 0;
        for (LogisticallyLinkedBehaviour link
            : LogisticallyLinkedBehaviour.getAllPresent(freqId, false)) {
            sum += link.getSummary().getCountOf(stack);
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
            while (!list.isEmpty()) {
                int before = list.size();
                packager.attemptToSend(list);
                if (list.size() == before) {
                    break;
                }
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
        for (LogisticallyLinkedBehaviour link
            : LogisticallyLinkedBehaviour.getAllPresent(freqId, true)) {
            if (!(link.blockEntity instanceof PackagerLinkBlockEntity linkEntity)) {
                continue;
            }
            PackagerBlockEntity packager = linkEntity.getPackager();
            if (packager == null || packager.isAnimationInProgress()) {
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
}
