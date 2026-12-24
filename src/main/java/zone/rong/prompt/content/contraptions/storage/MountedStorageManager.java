/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.storage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.CombinedInvWrapper;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.fluids.tank.CreativeFluidTankBlockEntity;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.foundation.fluid.CombinedTankWrapper;

/**
 * Every inventory a contraption is carrying, reachable as one handler.
 *
 * <p>The combined view is rebuilt whenever the set of inventories changes rather than kept in step,
 * because that only happens at assembly and when a block is swapped mid-flight.
 */
public class MountedStorageManager {

    private static final String ITEMS_KEY = "Items";
    private static final String FLUIDS_KEY = "Fluids";
    private static final String POS_KEY = "Pos";
    private static final String CONTENTS_KEY = "Contents";

    private final Map<BlockPos, MountedStorage> items = new HashMap<>();
    private final Map<BlockPos, MountedFluidStorage> fluids = new HashMap<>();

    /**
     * Inventories that are not blocks: the chest cart under a cart contraption. Live references,
     * so they are re-attached on load rather than saved.
     */
    private final List<IItemHandlerModifiable> external = new ArrayList<>();

    private @Nullable IItemHandlerModifiable itemView;
    private @Nullable IFluidHandler fluidView;

    /** Picks up what the block itself holds, if it is a kind of storage that can ride along. */
    public void capture(BlockPos localPos, @Nullable TileEntity blockEntity) {
        if (blockEntity == null) {
            return;
        }
        if (MountedStorage.canUseAsStorage(blockEntity)) {
            this.items.put(localPos, new MountedStorage(blockEntity));
            this.itemView = null;
        }
        if (blockEntity instanceof FluidTankBlockEntity tank && tank.isController()) {
            this.fluids.put(localPos, new MountedFluidStorage(tank));
            this.fluidView = null;
        }
    }

    public void attachExternal(IItemHandlerModifiable handler) {
        this.external.add(handler);
        this.itemView = null;
    }

    public boolean isEmpty() {
        return this.items.isEmpty() && this.fluids.isEmpty();
    }

    public IItemHandlerModifiable getItems() {
        if (this.itemView == null) {
            IItemHandlerModifiable[] handlers =
                new IItemHandlerModifiable[this.items.size() + this.external.size()];
            int index = 0;
            for (MountedStorage storage : this.items.values()) {
                handlers[index++] = storage.getHandler();
            }
            for (IItemHandlerModifiable handler : this.external) {
                handlers[index++] = handler;
            }
            // A combined wrapper over nothing has no slots to answer with, so an empty handler
            // stands in for a structure carrying no inventories.
            this.itemView = handlers.length == 0 ? new ItemStackHandler(0)
                : new CombinedInvWrapper(handlers);
        }
        return this.itemView;
    }

    public IFluidHandler getFluids() {
        if (this.fluidView == null) {
            List<FluidTank> tanks = new ArrayList<>();
            for (MountedFluidStorage storage : this.fluids.values()) {
                IFluidHandler handler = storage.getHandler();
                if (handler instanceof CombinedTankWrapper combined) {
                    for (int tank = 0; tank < combined.getTanks(); tank++) {
                        tanks.add(combined.getTank(tank));
                    }
                }
            }
            this.fluidView = new CombinedTankWrapper(tanks.toArray(new FluidTank[0]));
        }
        return this.fluidView;
    }

    public @Nullable MountedStorage getItemsAt(BlockPos localPos) {
        return this.items.get(localPos);
    }

    public @Nullable MountedFluidStorage getFluidsAt(BlockPos localPos) {
        return this.fluids.get(localPos);
    }

    /**
     * Hands the moved items back to the block that has just been placed. A tank is only emptied of
     * the fluid it was captured with, since {@link #unmountFluids} needs the whole column.
     */
    public void unmount(BlockPos localPos, TileEntity blockEntity) {
        MountedStorage storage = this.items.get(localPos);
        if (storage != null) {
            storage.unmount(blockEntity);
        }
        if (this.fluids.containsKey(localPos) && blockEntity instanceof FluidTankBlockEntity tank
            && !(tank instanceof CreativeFluidTankBlockEntity)) {
            tank.getTank().setFluid(null);
        }
    }

    /**
     * Hands the moved fluids back, once every block has been placed. What a column has no room for
     * goes to the other tanks of the structure.
     */
    public void unmountFluids(World world, StructureTransform transform) {
        Map<BlockPos, FluidStack> leftovers = new HashMap<>();
        this.fluids.forEach((localPos, storage) ->
            leftovers.put(localPos, storage.unmount(world, localPos, transform)));
        leftovers.forEach((localPos, leftover) -> {
            if (leftover == null) {
                return;
            }
            this.fluids.forEach((otherPos, other) ->
                other.pour(world, otherPos, transform, leftover));
            this.fluids.get(localPos).keep(world, localPos, transform, leftover);
        });
    }

    public void write(NBTTagCompound tag) {
        if (!this.items.isEmpty()) {
            tag.setTag(ITEMS_KEY, this.writeMap(this.items, storage -> storage.write()));
        }
        if (!this.fluids.isEmpty()) {
            tag.setTag(FLUIDS_KEY, this.writeMap(this.fluids, storage -> storage.write()));
        }
    }

    public void read(NBTTagCompound tag) {
        this.items.clear();
        this.fluids.clear();
        this.external.clear();
        this.itemView = null;
        this.fluidView = null;

        NBTTagList itemList = tag.getTagList(ITEMS_KEY, 10);
        for (int index = 0; index < itemList.tagCount(); index++) {
            NBTTagCompound entry = itemList.getCompoundTagAt(index);
            this.items.put(NBTUtil.getPosFromTag(entry.getCompoundTag(POS_KEY)),
                MountedStorage.read(entry.getCompoundTag(CONTENTS_KEY)));
        }

        NBTTagList fluidList = tag.getTagList(FLUIDS_KEY, 10);
        for (int index = 0; index < fluidList.tagCount(); index++) {
            NBTTagCompound entry = fluidList.getCompoundTagAt(index);
            this.fluids.put(NBTUtil.getPosFromTag(entry.getCompoundTag(POS_KEY)),
                MountedFluidStorage.read(entry.getTagList(CONTENTS_KEY, 10)));
        }
    }

    private <T> NBTTagList writeMap(Map<BlockPos, T> source, Function<T, NBTBase> writer) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<BlockPos, T> mapEntry : source.entrySet()) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setTag(POS_KEY, NBTUtil.createPosTag(mapEntry.getKey()));
            entry.setTag(CONTENTS_KEY, writer.apply(mapEntry.getValue()));
            list.appendTag(entry);
        }
        return list;
    }
}
