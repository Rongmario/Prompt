/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.storage;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import zone.rong.prompt.api.contraption.storage.SyncedMountedStorage;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
import java.util.Collections;
import net.minecraft.block.state.IBlockState;
import zone.rong.prompt.AllMountedStorageTypes;
import zone.rong.prompt.api.contraption.storage.MountedFluidStorage;
import zone.rong.prompt.api.contraption.storage.MountedFluidStorageType;
import zone.rong.prompt.api.contraption.storage.MountedItemStorage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLong;
import net.minecraftforge.common.util.Constants;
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
    private static final String TYPE_KEY = "Type";
    private static final String INTERACTABLE_KEY = "Interactable";

    private final Map<BlockPos, MountedItemStorage> items = new HashMap<>();
    private final Map<BlockPos, MountedFluidStorage> fluids = new HashMap<>();

    /**
     * Inventories that are not blocks: the chest cart under a cart contraption. Live references,
     * so they are re-attached on load rather than saved.
     */
    private final List<IItemHandlerModifiable> external = new ArrayList<>();

    /** Where a client was told there is storage, most of which it is sent nothing else about. */
    private final Set<BlockPos> interactable = new HashSet<>();

    private int syncCooldown;
    private int syncRevision;

    private @Nullable IItemHandlerModifiable itemView;
    private @Nullable IFluidHandler fluidView;

    /** Picks up what the block itself holds, if it is a kind of storage that can ride along. */
    public void capture(World world, IBlockState state, BlockPos pos, BlockPos localPos,
                        @Nullable TileEntity blockEntity) {
        if (blockEntity == null) {
            return;
        }
        MountedItemStorage items =
            AllMountedStorageTypes.itemTypeOf(state.getBlock()).mount(world, state, pos, blockEntity);
        if (items != null) {
            this.items.put(localPos, items);
            this.itemView = null;
        }
        MountedFluidStorageType fluidType = AllMountedStorageTypes.fluidTypeOf(state.getBlock());
        MountedFluidStorage fluids =
            fluidType == null ? null : fluidType.mount(world, state, pos, blockEntity);
        if (fluids != null) {
            this.fluids.put(localPos, fluids);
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

    /** Everything machines on the contraption can reach. */
    public IItemHandlerModifiable getItems() {
        if (this.itemView == null) {
            List<IItemHandlerModifiable> handlers = new ArrayList<>();
            for (MountedItemStorage storage : this.items.values()) {
                if (storage.type().exposed()) {
                    handlers.add(storage);
                }
            }
            handlers.addAll(this.external);
            this.itemView = combine(handlers);
        }
        return this.itemView;
    }

    /** What an engine may burn, or null when nothing carried can fuel one. */
    public @Nullable IItemHandlerModifiable getFuelItems() {
        List<IItemHandlerModifiable> handlers = new ArrayList<>();
        for (MountedItemStorage storage : this.items.values()) {
            if (storage.type().exposed() && storage.type().fuel()) {
                handlers.add(storage);
            }
        }
        return handlers.isEmpty() ? null : combine(handlers);
    }

    /** A combined wrapper over nothing has no slots to answer with, so an empty handler stands in. */
    private static IItemHandlerModifiable combine(List<IItemHandlerModifiable> handlers) {
        return handlers.isEmpty() ? new ItemStackHandler(0)
            : new CombinedInvWrapper(handlers.toArray(new IItemHandlerModifiable[0]));
    }

    public IFluidHandler getFluids() {
        if (this.fluidView == null) {
            List<FluidTank> tanks = new ArrayList<>();
            for (MountedFluidStorage storage : this.fluids.values()) {
                Collections.addAll(tanks, storage.getTanks());
            }
            this.fluidView = new CombinedTankWrapper(tanks.toArray(new FluidTank[0]));
        }
        return this.fluidView;
    }

    public @Nullable MountedItemStorage getItemsAt(BlockPos localPos) {
        return this.items.get(localPos);
    }

    public @Nullable MountedFluidStorage getFluidsAt(BlockPos localPos) {
        return this.fluids.get(localPos);
    }

    /** Hands the moved items back to the block that has just been placed. */
    public void unmount(BlockPos localPos, TileEntity blockEntity) {
        MountedItemStorage storage = this.items.get(localPos);
        if (storage != null) {
            storage.unmount(blockEntity);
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
        });
    }

    /** A client is told where storage is, and is sent only what it can see. */
    public void write(NBTTagCompound tag, boolean client) {
        this.writeStorages(tag, storage -> !client || storage instanceof SyncedMountedStorage);
        if (client) {
            Set<BlockPos> positions = new HashSet<>(this.items.keySet());
            positions.addAll(this.fluids.keySet());
            NBTTagList interactable = new NBTTagList();
            positions.forEach(pos -> interactable.appendTag(new NBTTagLong(pos.toLong())));
            tag.setTag(INTERACTABLE_KEY, interactable);
        }
    }

    private void writeStorages(NBTTagCompound tag, Predicate<Object> included) {
        Map<BlockPos, MountedItemStorage> items = new HashMap<>(this.items);
        items.values().removeIf(included.negate());
        Map<BlockPos, MountedFluidStorage> fluids = new HashMap<>(this.fluids);
        fluids.values().removeIf(included.negate());
        if (!items.isEmpty()) {
            tag.setTag(ITEMS_KEY,
                this.writeMap(items, storage -> storage.type().id(), MountedItemStorage::write));
        }
        if (!fluids.isEmpty()) {
            tag.setTag(FLUIDS_KEY,
                this.writeMap(fluids, storage -> storage.type().id(), MountedFluidStorage::write));
        }
    }

    /** Sends clients what has changed, no more than every eight ticks. */
    public void tick(AbstractContraptionEntity entity) {
        if (this.syncCooldown > 0) {
            this.syncCooldown--;
            return;
        }
        NBTTagCompound changes = this.takeChanges();
        if (changes != null) {
            PromptNetwork.sendToClientsTracking(entity,
                new MountedStorageSyncPacket(entity.getEntityId(), changes));
            this.syncCooldown = 8;
        }
    }

    /** The visible storages that differ from what clients were last sent, or null when none do. */
    public @Nullable NBTTagCompound takeChanges() {
        Set<Object> dirty = new HashSet<>();
        this.forEachSynced((pos, storage) -> {
            if (storage.isDirty()) {
                dirty.add(storage);
                storage.markClean();
            }
        });
        if (dirty.isEmpty()) {
            return null;
        }
        NBTTagCompound tag = new NBTTagCompound();
        this.writeStorages(tag, dirty::contains);
        return tag;
    }

    public void handleSync(NBTTagCompound tag) {
        this.readStorages(tag);
        this.itemView = null;
        this.fluidView = null;
        this.syncRevision++;
    }

    public int getSyncRevision() {
        return this.syncRevision;
    }

    public void forEachSynced(BiConsumer<BlockPos, SyncedMountedStorage> action) {
        this.items.forEach((pos, storage) -> {
            if (storage instanceof SyncedMountedStorage synced) {
                action.accept(pos, synced);
            }
        });
        this.fluids.forEach((pos, storage) -> {
            if (storage instanceof SyncedMountedStorage synced) {
                action.accept(pos, synced);
            }
        });
    }

    /** @return whether the click was meant for storage here, which a client can only guess at */
    public boolean handleInteraction(EntityPlayer player, AbstractContraptionEntity entity, BlockPos localPos) {
        if (!(player instanceof EntityPlayerMP server)) {
            return this.interactable.contains(localPos);
        }
        MountedItemStorage storage = this.items.get(localPos);
        return storage != null && storage.handleInteraction(server, entity, localPos);
    }

    public void read(NBTTagCompound tag) {
        this.items.clear();
        this.fluids.clear();
        this.external.clear();
        this.itemView = null;
        this.fluidView = null;
        this.interactable.clear();
        NBTTagList positions = tag.getTagList(INTERACTABLE_KEY, Constants.NBT.TAG_LONG);
        for (int index = 0; index < positions.tagCount(); index++) {
            this.interactable.add(BlockPos.fromLong(((NBTTagLong) positions.get(index)).getLong()));
        }
        this.readStorages(tag);
    }

    private void readStorages(NBTTagCompound tag) {
        NBTTagList itemList = tag.getTagList(ITEMS_KEY, 10);
        for (int index = 0; index < itemList.tagCount(); index++) {
            NBTTagCompound entry = itemList.getCompoundTagAt(index);
            this.items.put(NBTUtil.getPosFromTag(entry.getCompoundTag(POS_KEY)),
                AllMountedStorageTypes.itemType(entry.getString(TYPE_KEY))
                    .read(entry.getCompoundTag(CONTENTS_KEY)));
        }

        NBTTagList fluidList = tag.getTagList(FLUIDS_KEY, 10);
        for (int index = 0; index < fluidList.tagCount(); index++) {
            NBTTagCompound entry = fluidList.getCompoundTagAt(index);
            this.fluids.put(NBTUtil.getPosFromTag(entry.getCompoundTag(POS_KEY)),
                AllMountedStorageTypes.fluidType(entry.getString(TYPE_KEY))
                    .read(entry.getTag(CONTENTS_KEY)));
        }
    }

    private <T> NBTTagList writeMap(Map<BlockPos, T> source, Function<T, String> type,
                                    Function<T, NBTBase> writer) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<BlockPos, T> mapEntry : source.entrySet()) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setTag(POS_KEY, NBTUtil.createPosTag(mapEntry.getKey()));
            entry.setString(TYPE_KEY, type.apply(mapEntry.getValue()));
            entry.setTag(CONTENTS_KEY, writer.apply(mapEntry.getValue()));
            list.appendTag(entry);
        }
        return list;
    }
}
