/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.clipboard;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;

/** A setting a clipboard can carry from one block to another. */
public interface ClipboardCloneable {

    /** Which part of the copied values this setting reads and writes. */
    String getClipboardKey();

    /** @return false when there is nothing to copy */
    boolean writeToClipboard(NBTTagCompound tag, EnumFacing side);

    /**
     * @param simulate only ask whether the values fit
     * @return false when the values were not taken
     */
    boolean readFromClipboard(NBTTagCompound tag, EntityPlayer player, EnumFacing side,
                              boolean simulate);
}
