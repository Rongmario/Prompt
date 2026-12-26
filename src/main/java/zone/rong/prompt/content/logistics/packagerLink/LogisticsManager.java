/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagerLink;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.apache.commons.lang3.mutable.MutableInt;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packager.InventorySummary;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packager.PackagingRequest;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;

/**
 * What a logistics network holds, and how a request for some of it is split across the packagers
 * that can fill it.
 */
public final class LogisticsManager {

    private LogisticsManager() {}

    private static final Map<UUID, InventorySummary> SUMMARIES = new HashMap<>();

    private static int ticks;

    /** How long a summary is reused, unless an order or a packed box changes it sooner. */
    private static final int SUMMARY_LIFETIME = 20;

    static void tick() {
        if (++ticks % SUMMARY_LIFETIME == 0) {
            SUMMARIES.clear();
        }
    }

    static void clearCaches() {
        SUMMARIES.clear();
    }

    /** A summary that may be a second old, for screens and gauges that poll. */
    public static InventorySummary getCachedSummaryOfNetwork(UUID freqId) {
        return SUMMARIES.computeIfAbsent(freqId, LogisticsManager::getSummaryOfNetwork);
    }

    /** Takes freshly boxed items out of the cached summary. */
    public static void deductFromSummary(UUID freqId, List<ItemStack> packed) {
        InventorySummary summary = SUMMARIES.get(freqId);
        if (summary != null) {
            packed.forEach(stack ->
                summary.add(stack, -Math.min(summary.getCountOf(stack), stack.getCount())));
        }
    }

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
        return getStockOf(freqId, stack, null);
    }

    public static int getStockOf(UUID freqId, ItemStack stack,
                                 @Nullable PackagerBlockEntity ignored) {
        int sum = 0;
        Set<IItemHandler> counted = ignoring(ignored);
        for (LogisticallyLinkedBehaviour link
            : LogisticallyLinkedBehaviour.getAllPresent(freqId, false)) {
            InventorySummary linkSummary = link.getSummary();
            if (!linkSummary.isEmpty() && isFirstOn(counted, link)) {
                sum += linkSummary.getCountOf(stack);
            }
        }
        return sum;
    }

    /** Who is asking, which decides how long a packager's queue may get first. */
    public enum RequestType {
        RESTOCK(10), REDSTONE(20), PLAYER(50);

        public final int queueLimit;

        RequestType(int queueLimit) {
            this.queueLimit = queueLimit;
        }
    }

    /**
     * Asks the network for the given order. Each packager is handed the part of the order it can
     * fill, taking the lowest powered links first.
     *
     * @return whether anything at all was requested
     */
    public static boolean broadcastPackageRequest(UUID freqId, RequestType type,
                                                  PackageOrderWithCrafts order, String address) {
        return broadcastPackageRequest(freqId, type, order, address, null);
    }

    /** @param ignored a packager whose own inventory must not supply the order */
    public static boolean broadcastPackageRequest(UUID freqId, RequestType type,
                                                  PackageOrderWithCrafts order, String address,
                                                  @Nullable PackagerBlockEntity ignored) {
        Map<PackagerBlockEntity, List<PackagingRequest>> requests =
            findPackagersForRequest(freqId, order, address, ignored);
        if (requests.isEmpty() || isTooBusy(requests, type)) {
            return false;
        }
        performPackageRequests(requests);
        return true;
    }

    public static boolean isTooBusy(Map<PackagerBlockEntity, List<PackagingRequest>> requests,
                                    RequestType type) {
        return requests.keySet().stream()
            .anyMatch(packager -> packager.getQueuedExitingPackages().size() >= type.queueLimit);
    }

    public static void performPackageRequests(
        Map<PackagerBlockEntity, List<PackagingRequest>> requests) {

        requests.forEach((packager, list) -> {
            // One call packs one box. The limit guards against an inventory that gives nothing up.
            for (int box = 0; box < 100 && !list.isEmpty(); box++) {
                packager.attemptToSend(list);
            }
            packager.markDirty();
            packager.sendData();
        });
    }

    public static Map<PackagerBlockEntity, List<PackagingRequest>> findPackagersForRequest(
        UUID freqId, PackageOrderWithCrafts order, String address,
        @Nullable PackagerBlockEntity ignored) {

        List<BigItemStack> wanted = order.stacks().stream()
            .filter(entry -> !entry.stack.isEmpty() && entry.count > 0)
            .toList();

        List<LogisticallyLinkedBehaviour> links = new ArrayList<>();
        Set<IItemHandler> counted = ignoring(ignored);
        for (LogisticallyLinkedBehaviour link
            : LogisticallyLinkedBehaviour.getAllPresent(freqId, true)) {
            if (link.blockEntity instanceof PackagerLinkBlockEntity linkEntity
                && linkEntity.getPackager() != null && isFirstOn(counted, link)) {
                links.add(link);
            }
        }

        // Insertion order is the order the links were first used, which numbers them
        Map<PackagerBlockEntity, List<PackagingRequest>> requests = new LinkedHashMap<>();
        Map<PackagerBlockEntity, InventorySummary> stock = new HashMap<>();
        List<PackagerBlockEntity> used = new ArrayList<>();
        MutableBoolean finalLink = new MutableBoolean();
        int orderId = ThreadLocalRandom.current().nextInt(Integer.MAX_VALUE);
        // Only the first box of an order carries the patterns
        PackageOrderWithCrafts context = order;

        for (int index = 0; index < wanted.size(); index++) {
            BigItemStack entry = wanted.get(index);
            int remaining = entry.count;
            for (LogisticallyLinkedBehaviour link : links) {
                PackagerBlockEntity packager =
                    ((PackagerLinkBlockEntity) link.blockEntity).getPackager();
                InventorySummary available =
                    stock.computeIfAbsent(packager, p -> p.getAvailableItems().copy());
                int taken = Math.min(available.getCountOf(entry.stack), remaining);
                if (taken <= 0) {
                    continue;
                }
                available.add(entry.stack, -taken);

                int linkIndex = used.indexOf(packager);
                MutableBoolean isFinalLink;
                if (linkIndex == -1) {
                    linkIndex = used.size();
                    used.add(packager);
                    isFinalLink = finalLink = new MutableBoolean();
                } else {
                    isFinalLink = requests.get(packager).get(0).finalLink();
                }
                requests.computeIfAbsent(packager, $ -> new ArrayList<>())
                    .add(new PackagingRequest(entry.stack.copy(), new MutableInt(taken), address,
                        linkIndex, isFinalLink, new MutableInt(), orderId, context));
                context = null;

                remaining -= taken;
                if (remaining <= 0) {
                    break;
                }
            }
        }
        finalLink.setTrue();
        return requests;
    }

    /** The inventories to start out as already counted. */
    private static Set<IItemHandler> ignoring(@Nullable PackagerBlockEntity ignored) {
        Set<IItemHandler> counted = new HashSet<>();
        IItemHandler inventory = ignored == null ? null : ignored.getTargetHandler();
        if (inventory != null) {
            counted.add(inventory);
        }
        return counted;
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
