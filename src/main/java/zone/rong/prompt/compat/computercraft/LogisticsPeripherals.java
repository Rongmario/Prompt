/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.computercraft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dan200.computercraft.api.lua.LuaException;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import static dan200.computercraft.api.lua.ArgumentHelper.getInt;
import static dan200.computercraft.api.lua.ArgumentHelper.getString;
import static dan200.computercraft.api.lua.ArgumentHelper.getTable;
import static dan200.computercraft.api.lua.ArgumentHelper.optBoolean;
import static dan200.computercraft.api.lua.ArgumentHelper.optInt;
import static dan200.computercraft.api.lua.ArgumentHelper.optString;

import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.packagePort.PackagePortBlockEntity;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager.RequestType;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterBlockEntity;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts.CraftingEntry;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlockEntity;

/** The peripherals of packages, stock and shops. */
final class LogisticsPeripherals {

    private LogisticsPeripherals() {}

    static PromptPeripheral of(String type, PackagerBlockEntity packager) {
        PromptPeripheral peripheral = new PromptPeripheral(type, packager);
        peripheral.act("makePackage", arguments -> {
            if (!packager.heldBox.isEmpty()) {
                return LuaMethods.of(false);
            }
            packager.activate();
            return LuaMethods.of(!packager.heldBox.isEmpty());
        });
        peripheral.act("list", arguments -> LuaMethods.of(LuaItems.list(packager.getTargetHandler())));
        peripheral.act("getItemDetail", arguments ->
            LuaMethods.of(LuaItems.detail(packager.getTargetHandler(), getInt(arguments, 0))));
        peripheral.act("getAddress", arguments -> {
            packager.updateSignAddress();
            return LuaMethods.of(packager.getSignAddress());
        });
        peripheral.act("setAddress", arguments -> {
            packager.computerAddress = optString(arguments, 0, null);
            packager.updateSignAddress();
            return null;
        });
        peripheral.act("getPackage", arguments -> LuaMethods.of(
            packager.heldBox.isEmpty() ? null : new PackageLuaObject(packager, packager.heldBox)));
        return peripheral;
    }

    static PromptPeripheral of(String type, PackagePortBlockEntity port) {
        PromptPeripheral peripheral = new PromptPeripheral(type, port);
        peripheral.act("setAddress", arguments -> {
            port.configure(getString(arguments, 0), port.acceptsPackages);
            return null;
        });
        peripheral.act("getAddress", arguments -> LuaMethods.of(port.addressFilter));
        peripheral.act("list", arguments -> LuaMethods.of(LuaItems.list(port.inventory)));
        peripheral.act("getItemDetail", arguments ->
            LuaMethods.of(LuaItems.detail(port.inventory, getInt(arguments, 0))));
        peripheral.act("getConfiguration", arguments -> LuaMethods.of(
            port.target == null ? null : port.acceptsPackages ? "send_recieve" : "send"));
        peripheral.act("setConfiguration", arguments -> {
            String configuration = getString(arguments, 0);
            if (port.target == null) {
                return LuaMethods.of(false);
            }
            if (!configuration.equals("send_recieve") && !configuration.equals("send")) {
                throw new LuaException("Unknown configuration: \"" + configuration
                    + "\" Possible configurations are: \"send_recieve\" and \"send\".");
            }
            port.configure(port.addressFilter, configuration.equals("send_recieve"));
            return LuaMethods.of(true);
        });
        return peripheral;
    }

    static PromptPeripheral of(StockTickerBlockEntity ticker) {
        PromptPeripheral peripheral = new PromptPeripheral("Create_StockTicker", ticker);
        peripheral.act("stock", arguments -> {
            boolean detailed = optBoolean(arguments, 0, false);
            Map<Integer, Object> stock = new HashMap<>();
            for (BigItemStack entry : ticker.getSummary().getStacks()) {
                stock.put(stock.size() + 1, detailed
                    ? LuaItems.detail(entry.stack, entry.count) : LuaItems.basic(entry.stack, entry.count));
            }
            return LuaMethods.of(stock);
        });
        peripheral.act("getStockItemDetail", arguments -> {
            List<BigItemStack> stacks = ticker.getSummary().getStacks();
            BigItemStack entry = stacks.get(LuaItems.check(getInt(arguments, 0), stacks.size()));
            return LuaMethods.of(LuaItems.detail(entry.stack, entry.count));
        });
        peripheral.act("requestFiltered", arguments -> LuaMethods.of(requestFiltered(ticker, arguments)));
        peripheral.act("list", arguments -> LuaMethods.of(LuaItems.list(ticker.payments)));
        peripheral.act("getItemDetail", arguments ->
            LuaMethods.of(LuaItems.detail(ticker.payments, getInt(arguments, 0))));
        return peripheral;
    }

    /** Sends to the address whatever each filter after it matches, and says how many items. */
    private static int requestFiltered(StockTickerBlockEntity ticker, Object[] arguments)
        throws LuaException {
        String address = getString(arguments, 0);
        List<BigItemStack> stock = new ArrayList<>();
        for (BigItemStack entry : ticker.getSummary().getStacks()) {
            stock.add(new BigItemStack(entry.stack, entry.count));
        }
        List<BigItemStack> order = new ArrayList<>();
        int sent = 0;
        for (int index = 1; index < arguments.length; index++) {
            Map<Object, Object> filter = new HashMap<>(getTable(arguments, index));
            Object limit = filter.remove("_requestCount");
            if (limit != null && !(limit instanceof Number number && number.intValue() >= 1)) {
                throw new LuaException("_requestCount must be a positive number or nil for no limit");
            }
            int wanted = limit instanceof Number number ? number.intValue() : Integer.MAX_VALUE;
            if (filter.get("name") instanceof String name && !name.contains(":")) {
                filter.put("name", "minecraft:" + name);
            }
            for (BigItemStack entry : stock) {
                if (wanted > 0 && entry.count > 0
                    && LuaFilter.matches(filter, LuaItems.detail(entry.stack, entry.count))) {
                    int taken = Math.min(entry.count, wanted);
                    wanted -= taken;
                    sent += taken;
                    entry.count -= taken;
                    order.add(new BigItemStack(entry.stack.copy(), taken));
                }
            }
        }
        ticker.broadcastPackageRequest(RequestType.RESTOCK, PackageOrderWithCrafts.simple(order), address);
        return sent;
    }

    static PromptPeripheral of(RedstoneRequesterBlockEntity requester) {
        PromptPeripheral peripheral = new PromptPeripheral("Create_RedstoneRequester", requester);
        peripheral.act("request", arguments -> {
            requester.triggerRequest();
            return null;
        });
        peripheral.act("setRequest", arguments -> {
            requester.setOrder(PackageOrderWithCrafts.simple(order(arguments, 0)), requester.getAddress());
            return null;
        });
        peripheral.act("setCraftingRequest", arguments -> {
            int count = getInt(arguments, 0);
            List<BigItemStack> stacks = order(arguments, 1);
            List<BigItemStack> pattern = stacks.stream()
                .map(entry -> new BigItemStack(ItemHandlerHelper.copyStackWithSize(entry.stack, 1)))
                .toList();
            requester.setOrder(new PackageOrderWithCrafts(stacks, List.of(new CraftingEntry(pattern, count))),
                requester.getAddress());
            return null;
        });
        peripheral.act("getRequest", arguments -> {
            List<BigItemStack> stacks = requester.getOrder().stacks();
            Map<Integer, Object> request = new HashMap<>();
            for (int slot = 0; slot < stacks.size(); slot++) {
                if (!stacks.get(slot).stack.isEmpty()) {
                    request.put(slot + 1, LuaItems.detail(stacks.get(slot).stack, stacks.get(slot).count));
                }
            }
            return LuaMethods.of(request);
        });
        peripheral.act("getConfiguration", arguments ->
            LuaMethods.of(requester.allowPartialRequests ? "allow_partial" : "strict"));
        peripheral.act("setConfiguration", arguments -> {
            String configuration = getString(arguments, 0);
            if (!configuration.equals("allow_partial") && !configuration.equals("strict")) {
                throw new LuaException("Unknown configuration: \"" + configuration
                    + "\" Possible configurations are: \"allow_partial\" and \"strict\".");
            }
            requester.allowPartialRequests = configuration.equals("allow_partial");
            requester.notifyUpdate();
            return null;
        });
        peripheral.act("setAddress", arguments -> {
            requester.setOrder(requester.getOrder(), getString(arguments, 0));
            return null;
        });
        peripheral.act("getAddress", arguments -> LuaMethods.of(requester.getAddress()));
        return peripheral;
    }

    /** Nine items from the arguments, the gaps among them kept. */
    private static List<BigItemStack> order(Object[] arguments, int first) throws LuaException {
        List<BigItemStack> order = new ArrayList<>();
        for (int slot = first; slot < first + 9; slot++) {
            order.add(LuaItems.parse(slot < arguments.length ? arguments[slot] : null));
        }
        return order;
    }

    static PromptPeripheral of(TableClothBlockEntity cloth) {
        PromptPeripheral peripheral = new PromptPeripheral("Create_TableClothShop", cloth);
        peripheral.act("isShop", arguments -> LuaMethods.of(cloth.isShop()));
        shop(peripheral, cloth, "getAddress", arguments -> LuaMethods.of(cloth.getAddress()));
        shop(peripheral, cloth, "setAddress", arguments -> {
            cloth.setShop(cloth.getOrder(), getString(arguments, 0));
            return null;
        });
        shop(peripheral, cloth, "getPriceTagItem", arguments -> {
            ItemStack price = cloth.getPrice().getFilter();
            return LuaMethods.of(LuaItems.detail(price, price.getCount()));
        });
        shop(peripheral, cloth, "setPriceTagItem", arguments -> {
            cloth.getPrice().setFilter(new ItemStack(
                LuaItems.item(optString(arguments, 0, "minecraft:air")), 1, optInt(arguments, 1, 0)));
            return null;
        });
        shop(peripheral, cloth, "getPriceTagCount", arguments -> LuaMethods.of(cloth.getPrice().getAmount()));
        shop(peripheral, cloth, "setPriceTagCount", arguments -> {
            cloth.getPrice().setPriceCount(optInt(arguments, 0, 1));
            return null;
        });
        shop(peripheral, cloth, "getWares", arguments -> {
            Map<Integer, Object> wares = new HashMap<>();
            for (BigItemStack entry : cloth.getOrder().stacks()) {
                wares.put(wares.size() + 1, LuaItems.detail(entry.stack, entry.count));
            }
            return LuaMethods.of(wares);
        });
        shop(peripheral, cloth, "setWares", arguments -> {
            List<BigItemStack> wares = new ArrayList<>();
            for (int slot = 0; slot < 9 && slot < arguments.length; slot++) {
                if (arguments[slot] != null) {
                    BigItemStack ware = LuaItems.parse(getTable(arguments, slot));
                    if (ware.stack.isEmpty()) {
                        throw new LuaException("Invalid item at index: " + (slot + 1));
                    }
                    wares.add(ware);
                }
            }
            if (wares.isEmpty()) {
                throw new LuaException("A shop needs at least one ware");
            }
            cloth.setShop(PackageOrderWithCrafts.simple(wares), cloth.getAddress());
            return null;
        });
        return peripheral;
    }

    /** A function only a cloth that is a shop answers. */
    private static void shop(PromptPeripheral peripheral, TableClothBlockEntity cloth, String name,
                             LuaMethods.Call call) {
        peripheral.act(name, arguments -> {
            if (!cloth.isShop()) {
                throw new LuaException("TableCloth is not a shop!");
            }
            return call.call(arguments);
        });
    }
}
