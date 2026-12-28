/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.ILuaTask;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.shared.Peripherals;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.Loader;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.compat.computercraft.LuaNbt;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlock;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlockEntity;
import zone.rong.prompt.content.trains.schedule.Schedule;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A computer's view of the machines. Skipped without ComputerCraft, see {@code -Pcompatmods}. */
public final class ComputerCraftCheck implements WorldCheck {

    private final List<String> events = new ArrayList<>();

    @Override
    public void build(WorldServer world, BlockPos plot) {
        world.setBlockState(plot.add(2, 1, 2), AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        world.setBlockState(plot.add(3, 1, 2), AllBlocks.SPEEDOMETER.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP)
            .withProperty(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
        for (int x = 2; x <= 3; x++) {
            world.setBlockState(plot.add(x, 1, 5), AllBlocks.ORANGE_NIXIE_TUBE.get().getDefaultState()
                .withProperty(NixieTubeBlock.FACING, EnumFacing.EAST));
        }
        world.setBlockState(plot.add(2, 1, 8), AllBlocks.REDSTONE_REQUESTER.getDefaultState());
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        if (!Loader.isModLoaded("computercraft")) {
            return;
        }
        try {
            this.turns(world, plot, failures);
            this.writes(world, plot, failures);
            this.orders(world, plot, failures);
            schedules(failures);
        } catch (Exception failure) {
            // A wider catch than the calls need, so that the class loads without ComputerCraft.
            failures.add("a peripheral call failed: " + failure.getMessage());
        }
    }

    private void turns(WorldServer world, BlockPos plot, List<String> failures)
        throws LuaException, InterruptedException {
        IPeripheral gauge = peripheral(world, plot.add(3, 1, 2));
        IPeripheral motor = peripheral(world, plot.add(2, 1, 2));
        IComputerAccess computer = this.computer();
        gauge.attach(computer);
        call(motor, "setGeneratedSpeed", 64.0);
        Object speed = call(gauge, "getSpeed")[0];
        if (Math.abs(((Number) speed).floatValue()) != 64) {
            failures.add("a speedometer on a motor set to 64 tells a computer " + speed);
        }
        if (!this.events.contains("speed_change")) {
            failures.add("an attached computer heard " + this.events + " and no speed_change");
        }
        gauge.detach(computer);
    }

    private void writes(WorldServer world, BlockPos plot, List<String> failures)
        throws LuaException, InterruptedException {
        BlockPos first = plot.add(2, 1, 5);
        IPeripheral nixie = peripheral(world, first);
        IComputerAccess computer = this.computer();
        nixie.attach(computer);
        call(nixie, "setText", "HI", "red");
        if (world.getBlockState(first).getBlock() != AllBlocks.nixieTube(EnumDyeColor.RED)
            || !(world.getTileEntity(first) instanceof NixieTubeBlockEntity tube)
            || !tube.getFirstCharacter().equals("H")) {
            failures.add("a computer could not write HI in red on a row of nixie tubes");
            return;
        }
        call(nixie, "setSignal", Map.of("r", 200.0, "g", 0.0, "b", 0.0), Map.of("glowWidth", 3.0));
        byte[] lamps = tube.getComputerSignal();
        if (lamps == null || (lamps[0] & 0xFF) != 200 || lamps[12] != 3) {
            failures.add("a computer could not set the lamps of a nixie tube");
        }
        nixie.detach(computer);
        if (tube.getComputerSignal() != null || !tube.reactsToRedstone()) {
            failures.add("a nixie tube stays the computer's after it detaches");
        }
    }

    private void orders(WorldServer world, BlockPos plot, List<String> failures)
        throws LuaException, InterruptedException {
        IPeripheral requester = peripheral(world, plot.add(2, 1, 8));
        call(requester, "setRequest", Map.of("name", "minecraft:dirt", "count", 3.0));
        Map<?, ?> first = (Map<?, ?>) ((Map<?, ?>) call(requester, "getRequest")[0]).get(1);
        if (first == null || !"minecraft:dirt".equals(first.get("name")) || !Integer.valueOf(3).equals(first.get("count"))) {
            failures.add("a redstone requester set to 3 dirt answers " + first);
        }
    }

    private static void schedules(List<String> failures) throws LuaException {
        Map<?, ?> table = asLua(Map.of("cyclic", true, "entries", Map.of(1, Map.of(
            "instruction", Map.of("id", "prompt:destination", "data", Map.of("text", "Home")),
            "conditions", Map.of(1, Map.of(1, Map.of("id", "prompt:item_threshold", "data", Map.of(
                "item", Map.of("id", "minecraft:wool", "count", 1, "damage", 14),
                "threshold", "4"))))))));
        Schedule schedule = Schedule.fromTag(LuaNbt.fromLua(table));
        NBTTagCompound again = LuaNbt.fromLua(asLua((Map<?, ?>) LuaNbt.toLua(schedule.write())));
        ItemStack item = new ItemStack(again.getTagList("Entries", 10).getCompoundTagAt(0)
            .getTagList("Conditions", 9).get(0) instanceof NBTTagList column
            ? column.getCompoundTagAt(0).getCompoundTag("Data").getCompoundTag("Item")
            : new NBTTagCompound());
        if (schedule.entries.size() != 1 || !again.equals(LuaNbt.fromLua(asLua(
            (Map<?, ?>) LuaNbt.toLua(Schedule.fromTag(again).write()))))
            || item.getItem() != Item.getItemFromBlock(Blocks.WOOL) || item.getMetadata() != 14) {
            failures.add("a schedule does not survive the trip through Lua: " + again);
        }
    }

    /** As ComputerCraft hands a table over, with every number a double. */
    private static Map<?, ?> asLua(Map<?, ?> table) {
        Map<Object, Object> lua = new HashMap<>();
        table.forEach((key, value) -> lua.put(
            key instanceof Number number ? (Object) number.doubleValue() : key,
            value instanceof Map<?, ?> inner ? asLua(inner)
                : value instanceof Number number ? (Object) number.doubleValue() : value));
        return lua;
    }

    private static IPeripheral peripheral(WorldServer world, BlockPos pos) {
        IPeripheral peripheral = Peripherals.getPeripheral(world, pos, EnumFacing.UP);
        if (peripheral == null) {
            throw new IllegalStateException("no peripheral on " + world.getBlockState(pos).getBlock().getRegistryName());
        }
        return peripheral;
    }

    private static Object[] call(IPeripheral peripheral, String method, Object... arguments)
        throws LuaException, InterruptedException {
        ILuaContext context = (ILuaContext) Proxy.newProxyInstance(ILuaContext.class.getClassLoader(),
            new Class<?>[] { ILuaContext.class },
            (proxy, invoked, passed) -> ((ILuaTask) passed[0]).execute());
        return peripheral.callMethod(null, context,
            List.of(peripheral.getMethodNames()).indexOf(method), arguments);
    }

    /** A computer that only remembers the names of the events it was sent. */
    private IComputerAccess computer() {
        return (IComputerAccess) Proxy.newProxyInstance(IComputerAccess.class.getClassLoader(),
            new Class<?>[] { IComputerAccess.class }, (proxy, invoked, passed) -> switch (invoked.getName()) {
                case "queueEvent" -> {
                    this.events.add((String) passed[0]);
                    yield null;
                }
                case "getAttachmentName" -> "top";
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == passed[0];
                default -> null;
            });
    }
}
