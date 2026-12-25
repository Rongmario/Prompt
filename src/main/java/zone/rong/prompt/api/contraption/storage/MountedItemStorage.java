/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.api.contraption.storage;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.storage.MountedStorageInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.items.IItemHandlerModifiable;

/** One inventory riding a contraption. */
public abstract class MountedItemStorage implements IItemHandlerModifiable {

    private final MountedItemStorageType type;

    protected MountedItemStorage(MountedItemStorageType type) {
        this.type = type;
    }

    public final MountedItemStorageType type() {
        return this.type;
    }

    /**
     * A player clicked the block on a moving contraption. Opens a chest screen over anything that
     * fills between one and six rows.
     *
     * @return whether a screen opened
     */
    public boolean handleInteraction(EntityPlayerMP player, AbstractContraptionEntity entity, BlockPos localPos) {
        IItemHandlerModifiable handler = this.handlerForMenu(entity.getContraption(), localPos);
        int slots = handler.getSlots();
        if (slots == 0 || slots % 9 != 0 || slots > 54) {
            return false;
        }
        player.displayGUIChest(new MountedStorageInventory(handler, entity, localPos));
        return true;
    }

    /** What the screen shows, which for a block that is half of a larger one takes in the other half. */
    protected IItemHandlerModifiable handlerForMenu(Contraption contraption, BlockPos localPos) {
        return this;
    }

    /** Hands the contents back to the block that has just been placed. */
    public abstract void unmount(TileEntity blockEntity);

    public abstract NBTTagCompound write();
}
