/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.basin;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.items.ItemStackHandler;

import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;

/** A basin turned upside down spills what it holds. */
public class BasinMovementBehaviour implements MovementBehaviour {

    @Override
    public void tick(MovementContext context) {
        if (context.blockEntityData == null || context.position == null) {
            return;
        }
        Vec3d up = context.rotation.apply(new Vec3d(EnumFacing.UP.getDirectionVec()));
        if (EnumFacing.getFacingFromVector((float) up.x, (float) up.y, (float) up.z) == EnumFacing.DOWN) {
            spill(context, up);
        }
    }

    private static void spill(MovementContext context, Vec3d towards) {
        boolean spilled = false;
        for (String key : new String[] { "InputItems", "OutputItems" }) {
            NBTTagCompound saved = context.blockEntityData.getCompoundTag(key);
            ItemStackHandler held = new ItemStackHandler();
            held.deserializeNBT(saved);
            for (int slot = 0; slot < held.getSlots(); slot++) {
                ItemStack stack = held.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                spilled = true;
                held.setStackInSlot(slot, ItemStack.EMPTY);
                if (!context.world.isRemote) {
                    EntityItem item = new EntityItem(context.world, context.position.x, context.position.y,
                        context.position.z, stack);
                    item.motionX = towards.x * 0.05;
                    item.motionY = towards.y * 0.05;
                    item.motionZ = towards.z * 0.05;
                    context.world.spawnEntity(item);
                }
            }
            if (spilled) {
                context.blockEntityData.setTag(key, held.serializeNBT());
            }
        }
        // The client draws the basin from this data, so it is drawn again.
        if (spilled && context.world.isRemote) {
            context.contraption.redraw();
        }
    }
}
