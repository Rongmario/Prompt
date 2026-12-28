/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crafter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;

/**
 * Crafters joined into one input. The controller lists the offsets of its members, itself
 * included, and every other member holds the one offset to its controller.
 */
public class ConnectedInput {

    boolean controller = true;
    final List<BlockPos> data = new ArrayList<>(List.of(BlockPos.ORIGIN));

    /** Whether the crafters at both places feed one grid. */
    public static boolean areConnected(IBlockAccess world, BlockPos pos, BlockPos otherPos) {
        return world.getTileEntity(pos) instanceof MechanicalCrafterBlockEntity first
            && world.getTileEntity(otherPos) instanceof MechanicalCrafterBlockEntity second
            && first.getConnectedInput().controllerOf(pos)
                .equals(second.getConnectedInput().controllerOf(otherPos));
    }

    BlockPos controllerOf(BlockPos pos) {
        return this.controller ? pos : pos.add(this.data.get(0));
    }

    void attachTo(BlockPos controllerPos, BlockPos pos) {
        this.controller = false;
        this.data.clear();
        this.data.add(controllerPos.subtract(pos));
    }

    /** Every joined slot, filled from the top row and from the left as seen from the front. */
    IItemHandlerModifiable getItemHandler(MechanicalCrafterBlockEntity crafter) {
        World world = crafter.getWorld();
        BlockPos pos = this.controllerOf(crafter.getPos());
        MechanicalCrafterBlockEntity head = RecipeGridHandler.getCrafter(world, pos);
        if (head == null || !head.getConnectedInput().controller) {
            return crafter.getInventory();
        }
        IBlockState state = head.getBlockState();
        EnumFacing facing = state.getBlock() instanceof MechanicalCrafterBlock
            ? state.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING) : EnumFacing.SOUTH;
        EnumFacing right = facing.rotateYCCW();
        Comparator<BlockPos> order = Comparator.<BlockPos>comparingInt(offset -> -offset.getY())
            .thenComparingInt(offset -> offset.getX() * right.getXOffset()
                + offset.getZ() * right.getZOffset());
        return new CombinedInvWrapper(head.getConnectedInput().data.stream()
            .sorted(order)
            .map(offset -> RecipeGridHandler.getCrafter(world, pos.add(offset)))
            .filter(Objects::nonNull)
            .map(MechanicalCrafterBlockEntity::getInventory)
            .toArray(IItemHandlerModifiable[]::new));
    }

    /** Joins two neighbouring crafters, or parts them when they are already joined. */
    public static void toggleConnection(World world, BlockPos pos, BlockPos otherPos) {
        MechanicalCrafterBlockEntity first = RecipeGridHandler.getCrafter(world, pos);
        MechanicalCrafterBlockEntity second = RecipeGridHandler.getCrafter(world, otherPos);
        if (first == null || second == null) {
            return;
        }
        BlockPos firstController = first.getConnectedInput().controllerOf(pos);
        BlockPos secondController = second.getConnectedInput().controllerOf(otherPos);
        if (firstController.equals(secondController)) {
            split(world, firstController, first, second);
            return;
        }
        MechanicalCrafterBlockEntity into = RecipeGridHandler.getCrafter(world, firstController);
        MechanicalCrafterBlockEntity from = RecipeGridHandler.getCrafter(world, secondController);
        if (into == null || from == null) {
            return;
        }
        for (BlockPos offset : List.copyOf(from.getConnectedInput().data)) {
            BlockPos member = secondController.add(offset);
            MechanicalCrafterBlockEntity crafter = RecipeGridHandler.getCrafter(world, member);
            if (crafter == null) {
                continue;
            }
            crafter.getConnectedInput().attachTo(firstController, member);
            crafter.connectivityChanged();
            into.getConnectedInput().data.add(member.subtract(firstController));
        }
        into.connectivityChanged();
    }

    /** The second crafter and everything reached from it become a group of their own. */
    private static void split(World world, BlockPos controllerPos, MechanicalCrafterBlockEntity first,
                              MechanicalCrafterBlockEntity second) {
        MechanicalCrafterBlockEntity controller = RecipeGridHandler.getCrafter(world, controllerPos);
        if (controller == null) {
            return;
        }
        List<BlockPos> remaining = new ArrayList<>();
        controller.getConnectedInput().data.forEach(offset -> remaining.add(controllerPos.add(offset)));
        remaining.remove(first.getPos());
        remaining.remove(second.getPos());

        List<BlockPos> parted = new ArrayList<>();
        List<BlockPos> frontier = new ArrayList<>(List.of(second.getPos()));
        while (!frontier.isEmpty()) {
            BlockPos current = frontier.remove(0);
            for (EnumFacing side : EnumFacing.VALUES) {
                BlockPos next = current.offset(side);
                if (remaining.remove(next)) {
                    parted.add(next);
                    frontier.add(next);
                }
            }
        }
        regroup(world, first, remaining);
        regroup(world, second, parted);
    }

    private static void regroup(World world, MechanicalCrafterBlockEntity head,
                                List<BlockPos> others) {
        ConnectedInput input = head.getConnectedInput();
        input.controller = true;
        input.data.clear();
        input.data.add(BlockPos.ORIGIN);
        for (BlockPos pos : others) {
            MechanicalCrafterBlockEntity crafter = RecipeGridHandler.getCrafter(world, pos);
            if (crafter != null) {
                crafter.getConnectedInput().attachTo(head.getPos(), pos);
                crafter.connectivityChanged();
                input.data.add(pos.subtract(head.getPos()));
            }
        }
        head.connectivityChanged();
    }

    /** Offsets turn with the blocks when a contraption sets them down. */
    void transform(UnaryOperator<BlockPos> turn) {
        this.data.replaceAll(turn);
    }

    void write(NBTTagCompound tag) {
        tag.setBoolean("Controller", this.controller);
        NBTTagList list = new NBTTagList();
        for (BlockPos offset : this.data) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("Offset", offset.toLong());
            list.appendTag(entry);
        }
        tag.setTag("Data", list);
    }

    void read(NBTTagCompound tag) {
        this.controller = tag.getBoolean("Controller");
        this.data.clear();
        NBTTagList list = tag.getTagList("Data", 10);
        for (int index = 0; index < list.tagCount(); index++) {
            this.data.add(BlockPos.fromLong(list.getCompoundTagAt(index).getLong("Offset")));
        }
        if (this.data.isEmpty()) {
            this.controller = true;
            this.data.add(BlockPos.ORIGIN);
        }
    }
}
