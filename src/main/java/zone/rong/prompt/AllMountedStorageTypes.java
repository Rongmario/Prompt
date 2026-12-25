/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import zone.rong.prompt.content.logistics.depot.DepotMountedStorage;
import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraftforge.items.ItemStackHandler;

import zone.rong.prompt.api.contraption.storage.MountedFluidStorageType;
import zone.rong.prompt.api.contraption.storage.MountedItemStorageType;
import zone.rong.prompt.content.contraptions.storage.SimpleMountedStorage;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxInventory;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.content.fluids.tank.TankMountedStorage;
import zone.rong.prompt.content.logistics.crate.CreativeCrateBlockEntity;
import zone.rong.prompt.content.logistics.crate.CreativeCrateMountedStorage;
import zone.rong.prompt.content.logistics.depot.DepotBlockEntity;
import zone.rong.prompt.content.logistics.vault.ItemVaultBlockEntity;

/** What each block carries onto a contraption. */
public final class AllMountedStorageTypes {

    private static final Map<String, MountedItemStorageType> ITEM_TYPES = new HashMap<>();
    private static final Map<String, MountedFluidStorageType> FLUID_TYPES = new HashMap<>();
    private static final Map<Block, MountedItemStorageType> ITEMS = new HashMap<>();
    private static final Map<Block, MountedFluidStorageType> FLUIDS = new HashMap<>();

    /** Any block without a type of its own, which rides if its inventory is a plain handler. */
    public static final MountedItemStorageType FALLBACK = item("fallback", true, true,
        (type, world, state, pos, be) -> SimpleMountedStorage.copyOf(type, be));
    public static final MountedItemStorageType SIMPLE = item("simple", true, true,
        (type, world, state, pos, be) -> SimpleMountedStorage.copyOf(type, be));
    public static final MountedItemStorageType CHEST = item("chest", true, true,
        (type, world, state, pos, be) -> SimpleMountedStorage.copyOf(type, be));
    /** Carried along, but the contraption's machines leave it alone. */
    public static final MountedItemStorageType DISPENSER = item("dispenser", false, false,
        (type, world, state, pos, be) -> SimpleMountedStorage.copyOf(type, be));
    public static final MountedItemStorageType VAULT = item("vault", true, false,
        (type, world, state, pos, be) -> be instanceof ItemVaultBlockEntity
            ? SimpleMountedStorage.copyOf(type, be) : null);
    public static final MountedItemStorageType TOOLBOX = item("toolbox", true, true,
        (type, world, state, pos, be) -> {
            if (!(be instanceof ToolboxBlockEntity toolbox)) {
                return null;
            }
            ItemStackHandler copy = new ToolboxInventory(null);
            copy.deserializeNBT(toolbox.inventory.serializeNBT());
            return new SimpleMountedStorage(type, copy);
        });
    public static final MountedItemStorageType DEPOT = register(new MountedItemStorageType("depot", true, true,
        (type, world, state, pos, be) -> {
            if (!(be instanceof DepotBlockEntity depot)) {
                return null;
            }
            ItemStackHandler copy = new ItemStackHandler(1);
            copy.setStackInSlot(0, depot.getHeldItem().copy());
            return new DepotMountedStorage(type, copy);
        }, DepotMountedStorage::read));
    public static final MountedItemStorageType CREATIVE_CRATE = register(new MountedItemStorageType(
        "creative_crate", true, true,
        (type, world, state, pos, be) -> be instanceof CreativeCrateBlockEntity crate
            ? new CreativeCrateMountedStorage(type, crate.getFilter()) : null,
        CreativeCrateMountedStorage::read));

    /** A multiblock of tanks is carried once, by its controller. */
    public static final MountedFluidStorageType FLUID_TANK = register(new MountedFluidStorageType(
        "fluid_tank",
        (type, world, state, pos, be) -> be instanceof FluidTankBlockEntity tank && tank.isController()
            ? new TankMountedStorage(type, tank) : null,
        TankMountedStorage::read));

    private AllMountedStorageTypes() {}

    private static MountedItemStorageType item(String id, boolean exposed, boolean fuel,
                                               MountedItemStorageType.Mounter mounter) {
        return register(new MountedItemStorageType(id, exposed, fuel, mounter, SimpleMountedStorage::read));
    }

    public static MountedItemStorageType register(MountedItemStorageType type) {
        ITEM_TYPES.put(type.id(), type);
        return type;
    }

    public static MountedFluidStorageType register(MountedFluidStorageType type) {
        FLUID_TYPES.put(type.id(), type);
        return type;
    }

    public static void associate(Block block, MountedItemStorageType type) {
        ITEMS.put(block, type);
    }

    public static void associate(Block block, MountedFluidStorageType type) {
        FLUIDS.put(block, type);
    }

    public static MountedItemStorageType itemTypeOf(Block block) {
        return ITEMS.getOrDefault(block, FALLBACK);
    }

    public static @Nullable MountedFluidStorageType fluidTypeOf(Block block) {
        return FLUIDS.get(block);
    }

    /** A save from before types were written names none, and its contents read as simple storage. */
    public static MountedItemStorageType itemType(String id) {
        return ITEM_TYPES.getOrDefault(id, SIMPLE);
    }

    public static MountedFluidStorageType fluidType(String id) {
        return FLUID_TYPES.getOrDefault(id, FLUID_TANK);
    }

    /** Ties the types to blocks, once those exist. */
    public static void associateBlocks() {
        associate(Blocks.CHEST, CHEST);
        associate(Blocks.TRAPPED_CHEST, CHEST);
        associate(Blocks.DISPENSER, DISPENSER);
        associate(Blocks.DROPPER, DISPENSER);
        for (EnumDyeColor color : EnumDyeColor.values()) {
            associate(Block.getBlockFromName(color == EnumDyeColor.SILVER ? "silver_shulker_box"
                : color.getName() + "_shulker_box"), SIMPLE);
            associate(AllBlocks.toolbox(color).get(), TOOLBOX);
        }
        associate(AllBlocks.ITEM_VAULT.get(), VAULT);
        associate(AllBlocks.DEPOT.get(), DEPOT);
        associate(AllBlocks.CREATIVE_CRATE.get(), CREATIVE_CRATE);
        associate(AllBlocks.FLUID_TANK.get(), FLUID_TANK);
        associate(AllBlocks.CREATIVE_FLUID_TANK.get(), FLUID_TANK);
    }
}
