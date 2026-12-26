/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.toolbox;

import zone.rong.prompt.infrastructure.network.PromptNetwork;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.infrastructure.config.EquipmentConfig;

/**
 * Keeps track of which toolbox a player borrowed each hotbar slot from. The binding lives in the
 * player's own data, so it survives a relog, and is checked against the world now and then.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class ToolboxHandler {

    public static final String DATA = "PromptToolboxData";

    /** Both sides of a single player game reach this, each through its own world. */
    private static final Map<World, WeakHashMap<BlockPos, ToolboxBlockEntity>> TOOLBOXES =
        Collections.synchronizedMap(new WeakHashMap<>());

    private static final int VALIDATION_TIMER = 20;

    private ToolboxHandler() {}

    public static void onLoad(ToolboxBlockEntity toolbox) {
        TOOLBOXES.computeIfAbsent(toolbox.getWorld(), world -> new WeakHashMap<>())
            .put(toolbox.getPos(), toolbox);
    }

    public static void onUnload(ToolboxBlockEntity toolbox) {
        WeakHashMap<BlockPos, ToolboxBlockEntity> known = TOOLBOXES.get(toolbox.getWorld());
        if (known != null) {
            known.remove(toolbox.getPos());
        }
    }

    public static boolean withinRange(EntityPlayer player, ToolboxBlockEntity toolbox) {
        if (player.world != toolbox.getWorld()) {
            return false;
        }
        return withinRange(player, toolbox.getPos());
    }

    public static boolean withinRange(EntityPlayer player, BlockPos pos) {
        return distanceSq(player, pos) < (double) EquipmentConfig.TOOLBOX_RANGE * EquipmentConfig.TOOLBOX_RANGE;
    }

    private static double distanceSq(EntityPlayer player, BlockPos pos) {
        return player.getDistanceSq(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
    }

    public static List<ToolboxBlockEntity> getNearest(World world, EntityPlayer player, int limit) {
        WeakHashMap<BlockPos, ToolboxBlockEntity> known = TOOLBOXES.get(world);
        if (known == null) {
            return new ArrayList<>();
        }
        List<ToolboxBlockEntity> nearby = new ArrayList<>();
        known.values().forEach(toolbox -> {
            if (withinRange(player, toolbox)) {
                nearby.add(toolbox);
            }
        });
        nearby.sort(Comparator.comparingDouble(toolbox -> distanceSq(player, toolbox.getPos())));
        return nearby.size() > limit ? nearby.subList(0, limit) : nearby;
    }

    /** What each player's client was last told. */
    private static final Map<EntityPlayer, NBTTagCompound> SENT = new WeakHashMap<>();

    public static NBTTagCompound data(EntityPlayer player) {
        NBTTagCompound persisted = player.getEntityData()
            .getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!player.getEntityData().hasKey(EntityPlayer.PERSISTED_NBT_TAG)) {
            player.getEntityData().setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
        }
        if (!persisted.hasKey(DATA)) {
            persisted.setTag(DATA, new NBTTagCompound());
        }
        return persisted.getCompoundTag(DATA);
    }

    public static void equip(EntityPlayer player, int hotbarSlot, BlockPos pos, int compartment) {
        NBTTagCompound slot = new NBTTagCompound();
        slot.setLong("Pos", pos.toLong());
        slot.setInteger("Compartment", compartment);
        data(player).setTag(String.valueOf(hotbarSlot), slot);
    }

    /**
     * Drops the binding. The borrowed stack goes back to the toolbox unless the player is keeping
     * what is in that slot, or is too far away to hand it over.
     */
    public static void unequip(EntityPlayer player, int hotbarSlot, boolean keepItems) {
        NBTTagCompound data = data(player);
        String key = String.valueOf(hotbarSlot);
        if (!data.hasKey(key)) {
            return;
        }

        NBTTagCompound slot = data.getCompoundTag(key);
        data.removeTag(key);

        if (player.world.isRemote) {
            return;
        }

        BlockPos pos = BlockPos.fromLong(slot.getLong("Pos"));
        TileEntity blockEntity = player.world.getTileEntity(pos);
        if (!(blockEntity instanceof ToolboxBlockEntity toolbox)) {
            return;
        }

        int compartment = slot.getInteger("Compartment");
        toolbox.removePlayer(compartment, player);
        if (keepItems || !withinRange(player, toolbox)) {
            return;
        }

        ItemStack held = player.inventory.getStackInSlot(hotbarSlot);
        if (held.isEmpty()) {
            return;
        }
        ItemStack left = toolbox.inventory.distributeToCompartment(held, compartment, false);
        player.inventory.setInventorySlotContents(hotbarSlot, left);
    }

    /**
     * Re-attaches a player to the toolboxes their data names, and forgets the ones that are gone.
     */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || player.world.isRemote) {
            return;
        }
        if (player instanceof EntityPlayerMP client && !(player instanceof FakePlayer)
            && !data(player).equals(SENT.get(player))) {
            SENT.put(player, data(player).copy());
            PromptNetwork.sendToClient(client, new ToolboxSyncPacket(data(player).copy()));
        }
        if (player.ticksExisted % VALIDATION_TIMER != 0) {
            return;
        }

        NBTTagCompound data = data(player);
        for (int hotbarSlot = 0; hotbarSlot < 9; hotbarSlot++) {
            String key = String.valueOf(hotbarSlot);
            if (!data.hasKey(key)) {
                continue;
            }

            NBTTagCompound slot = data.getCompoundTag(key);
            BlockPos pos = BlockPos.fromLong(slot.getLong("Pos"));
            if (!player.world.isBlockLoaded(pos)) {
                continue;
            }

            TileEntity blockEntity = player.world.getTileEntity(pos);
            if (blockEntity instanceof ToolboxBlockEntity toolbox) {
                toolbox.connectPlayer(slot.getInteger("Compartment"), player, hotbarSlot);
            } else {
                data.removeTag(key);
            }
        }
    }
}
