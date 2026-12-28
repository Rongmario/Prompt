/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.computercraft;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import javax.annotation.Nullable;

import dan200.computercraft.api.lua.LuaException;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import static dan200.computercraft.api.lua.ArgumentHelper.getInt;
import static dan200.computercraft.api.lua.ArgumentHelper.getString;
import static dan200.computercraft.api.lua.ArgumentHelper.getTable;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.redstone.displayLink.AllDisplayBehaviours;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlockEntity;
import zone.rong.prompt.content.redstone.displayLink.source.ComputerDisplaySource;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlock;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTarget;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.utility.DyeNames;

/** The peripherals of nixie tubes and display links. */
final class DisplayPeripherals {

    /** The lines a computer wrote, in the link's settings. */
    private static final String LINES = ComputerDisplaySource.LINES;

    private DisplayPeripherals() {}

    static PromptPeripheral of(NixieTubeBlockEntity nixie) {
        PromptPeripheral peripheral = new PromptPeripheral("Create_NixieTube", nixie);
        World world = nixie.getWorld();
        BlockPos pos = nixie.getPos();
        // The row is the computer's while it is attached, and blank until written.
        peripheral.firstAttach = () -> NixieTubeBlock.walkNixies(world, pos, (current, index) -> {
            if (world.getTileEntity(current) instanceof NixieTubeBlockEntity other) {
                other.control();
            }
        });
        peripheral.lastDetach = () -> NixieTubeBlock.release(world, pos);
        peripheral.act("setText", arguments -> {
            String text = getString(arguments, 0);
            EnumDyeColor colour = arguments.length > 1 && arguments[1] != null
                ? dye(getString(arguments, 1)) : null;
            NixieTubeBlock.walkNixies(world, pos, (current, index) -> {
                if (world.getTileEntity(current) instanceof NixieTubeBlockEntity other) {
                    other.control();
                    other.displayCustomText(text, index);
                }
            });
            recolour(world, pos, colour);
            return null;
        });
        LuaMethods.Call setColour = arguments -> {
            recolour(world, pos, dye(getString(arguments, 0)));
            return null;
        };
        peripheral.act("setTextColour", setColour);
        peripheral.act("setTextColor", setColour);
        peripheral.act("setSignal", arguments -> {
            byte[] lamps = nixie.getComputerSignal() == null
                ? new byte[] { 63, 63, 63, 0, 0, 1, 1, 63, 63, 63, 0, 0, 1, 1 }
                : nixie.getComputerSignal().clone();
            for (int lamp = 0; lamp < 2; lamp++) {
                if (arguments.length > lamp && arguments[lamp] != null) {
                    lamp(lamps, lamp * 7, getTable(arguments, lamp));
                }
            }
            nixie.setComputerSignal(lamps);
            return null;
        });
        return peripheral;
    }

    /** Seven bytes of a lamp: its colour, how it blinks and how far it glows. */
    private static void lamp(byte[] lamps, int at, Map<?, ?> table) throws LuaException {
        String[] fields = { "r", "g", "b", "blinkPeriod", "blinkOffTime", "glowWidth", "glowHeight" };
        for (int field = 0; field < fields.length; field++) {
            Object value = table.get(fields[field]);
            if (value == null) {
                continue;
            }
            int min = field >= 5 ? 1 : 0;
            int max = field >= 5 ? 4 : 255;
            if (!(value instanceof Number number) || number.intValue() < min || number.intValue() > max) {
                throw new LuaException("field " + fields[field] + " must be in range " + min + "-" + max);
            }
            lamps[at + field] = (byte) number.intValue();
        }
        // A black lamp is off, and any other blinks at least every tick, which is steady.
        if (lamps[at] == 0 && lamps[at + 1] == 0 && lamps[at + 2] == 0) {
            lamps[at + 3] = 0;
            lamps[at + 4] = 0;
        } else if (lamps[at + 3] == 0) {
            lamps[at + 3] = 1;
            lamps[at + 4] = 0;
        }
    }

    private static EnumDyeColor dye(String name) throws LuaException {
        String wanted = name.equals("grey") ? "gray" : name;
        for (EnumDyeColor colour : EnumDyeColor.values()) {
            if (DyeNames.of(colour).equals(wanted)) {
                return colour;
            }
        }
        throw new LuaException("Unknown colour: " + name);
    }

    private static void recolour(World world, BlockPos pos, @Nullable EnumDyeColor colour) {
        if (colour == null) {
            return;
        }
        NixieTubeBlock.walkNixies(world, pos, (current, index) -> {
            IBlockState state = world.getBlockState(current);
            world.setBlockState(current, AllBlocks.nixieTube(colour).getDefaultState()
                .withProperty(NixieTubeBlock.FACE, state.getValue(NixieTubeBlock.FACE))
                .withProperty(NixieTubeBlock.FACING, state.getValue(NixieTubeBlock.FACING)));
        });
    }

    static PromptPeripheral of(DisplayLinkBlockEntity link) {
        PromptPeripheral peripheral = new PromptPeripheral("Create_DisplayLink", link);
        // Zero based.
        int[] cursor = new int[2];
        peripheral.act("setCursorPos", arguments -> {
            int x = getInt(arguments, 0);
            int y = getInt(arguments, 1);
            if (x < 1 || y < 1) {
                throw new LuaException("cursor position must be larger than 0");
            }
            cursor[0] = x - 1;
            cursor[1] = y - 1;
            return null;
        });
        peripheral.act("getCursorPos", arguments -> LuaMethods.of(cursor[0] + 1, cursor[1] + 1));
        peripheral.act("getSize", arguments -> {
            link.updateGatheredData();
            DisplayTarget target = AllDisplayBehaviours.targetFor(
                link.getWorld().getTileEntity(link.getTargetPosition()));
            if (target == null) {
                return LuaMethods.of(0, 0);
            }
            DisplayTargetStats stats = target.provideStats(new DisplayLinkContext(link));
            return LuaMethods.of(stats.maxRows(), stats.maxColumns());
        });
        peripheral.read("isColor", arguments -> LuaMethods.of(false));
        peripheral.read("isColour", arguments -> LuaMethods.of(false));
        peripheral.act("write", arguments -> {
            write(link, cursor, getString(arguments, 0));
            return null;
        });
        peripheral.act("writeBytes", arguments -> {
            write(link, cursor, new String(bytes(arguments), StandardCharsets.UTF_8));
            return null;
        });
        peripheral.act("clearLine", arguments -> {
            NBTTagList lines = lines(link);
            if (lines.tagCount() > cursor[1]) {
                lines.set(cursor[1], new NBTTagString(""));
                link.getSourceConfig().setTag(LINES, lines);
            }
            return null;
        });
        peripheral.act("clear", arguments -> {
            link.getSourceConfig().setTag(LINES, new NBTTagList());
            return null;
        });
        peripheral.act("update", arguments -> {
            link.tickSource();
            return null;
        });
        return peripheral;
    }

    private static byte[] bytes(Object[] arguments) throws LuaException {
        if (arguments.length > 0 && arguments[0] instanceof String text) {
            return text.getBytes(StandardCharsets.US_ASCII);
        }
        Map<?, ?> table = getTable(arguments, 0);
        byte[] bytes = new byte[table.size()];
        for (int index = 0; index < bytes.length; index++) {
            if (!(table.get((double) (index + 1)) instanceof Number number)) {
                throw new LuaException("string or table of numbers expected");
            }
            bytes[index] = number.byteValue();
        }
        return bytes;
    }

    private static NBTTagList lines(DisplayLinkBlockEntity link) {
        return link.getSourceConfig().getTagList(LINES, Constants.NBT.TAG_STRING);
    }

    private static void write(DisplayLinkBlockEntity link, int[] cursor, String text) {
        NBTTagList lines = lines(link);
        while (lines.tagCount() <= cursor[1]) {
            lines.appendTag(new NBTTagString(""));
        }
        StringBuilder line = new StringBuilder(lines.getStringTagAt(cursor[1]));
        line.append(" ".repeat(Math.max(0, cursor[0] - line.length())));
        line.replace(cursor[0], cursor[0] + text.length(), text);
        lines.set(cursor[1], new NBTTagString(line.toString()));
        link.getSourceConfig().setTag(LINES, lines);
        cursor[0] += text.length();
    }
}
