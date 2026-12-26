/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import zone.rong.prompt.content.contraptions.elevator.ElevatorContraption;
import java.util.List;
import net.minecraft.item.ItemStack;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsMovement;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.gantry.GantryContraptionEntity;
import zone.rong.prompt.content.contraptions.minecart.capability.CapabilityMinecartController;
import zone.rong.prompt.content.contraptions.minecart.capability.MinecartController;

/**
 * Where the contraption packets land, client side.
 *
 * <p>Separate from the packets themselves so nothing that is loaded on a dedicated server names
 * {@link Minecraft}.
 */
@SideOnly(Side.CLIENT)
public final class ContraptionPacketHandlers {

    private ContraptionPacketHandlers() {}

    public static void seats(int entityId, Map<UUID, Integer> mapping) {
        AbstractContraptionEntity entity = contraption(entityId);
        if (entity != null && entity.getContraption() != null) {
            entity.getContraption().setSeatMapping(mapping);
        }
    }

    public static void disableActors(int entityId, ItemStack filter, boolean enable) {
        AbstractContraptionEntity entity = contraption(entityId);
        if (entity == null || entity.getContraption() == null) {
            return;
        }
        Contraption contraption = entity.getContraption();
        List<ItemStack> disabled = contraption.getDisabledActors();
        if (filter.isEmpty()) {
            disabled.clear();
        }
        if (enable) {
            disabled.removeIf(present -> present.isEmpty()
                || ContraptionControlsMovement.isSameFilter(present, filter));
        } else {
            disabled.add(filter);
        }
        contraption.setActorsActive(filter, enable);
    }

    public static void floors(int entityId, List<ElevatorContraption.Floor> floors) {
        AbstractContraptionEntity entity = contraption(entityId);
        if (entity != null && entity.getContraption() instanceof ElevatorContraption elevator) {
            elevator.setFloors(floors);
        }
    }

    public static void stalled(int entityId, double x, double y, double z, float angle) {
        AbstractContraptionEntity entity = contraption(entityId);
        if (entity != null) {
            entity.applyStallInformation(x, y, z, angle);
        }
    }

    public static void blockChanged(int entityId, BlockPos localPos, IBlockState state) {
        AbstractContraptionEntity entity = contraption(entityId);
        if (entity != null) {
            entity.applyBlockChange(localPos, state);
        }
    }

    public static void storageChanged(int entityId, NBTTagCompound storage) {
        AbstractContraptionEntity entity = contraption(entityId);
        if (entity != null && entity.getContraption() != null) {
            entity.getContraption().getStorage().handleSync(storage);
        }
    }

    public static void disassembled(int entityId, StructureTransform transform) {
        AbstractContraptionEntity entity = contraption(entityId);
        if (entity != null) {
            entity.applyDisassembly(transform);
            ContraptionAfterimage.keep(entity);
        }
    }

    public static void gantryUpdate(int entityId, double coord, double motion,
                                    double sequenceLimit) {
        if (contraption(entityId) instanceof GantryContraptionEntity gantry) {
            gantry.handleUpdate(coord, motion, sequenceLimit);
        }
    }

    public static void minecartController(int entityId, NBTTagCompound data) {
        Minecraft client = Minecraft.getMinecraft();
        if (client.world == null) {
            return;
        }
        Entity entity = client.world.getEntityByID(entityId);
        if (entity == null) {
            return;
        }
        MinecartController controller = CapabilityMinecartController.controllerOf(entity);
        if (controller != null) {
            controller.deserializeNBT(data);
        }
    }

    private static @Nullable AbstractContraptionEntity contraption(int entityId) {
        Minecraft client = Minecraft.getMinecraft();
        if (client.world == null) {
            return null;
        }
        Entity entity = client.world.getEntityByID(entityId);
        return entity instanceof AbstractContraptionEntity contraption ? contraption : null;
    }
}
