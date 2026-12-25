/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.mechanicalArm;

import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraft.world.World;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * One block the arm works with, as an inventory it reaches into from above.
 *
 * <p>Create has a registry of point types, so a belt is grabbed at a segment, a deployer at its
 * held item, a crafter at its one slot, a blaze burner by dropping fuel in, and so on. Prompt
 * takes any block with an item handler and reaches into it from the top. See
 * {@code docs/divergences.md}.
 */
public class ArmInteractionPoint {

    public final BlockPos pos;

    public ArmInteractionPoint(BlockPos pos) {
        this.pos = pos;
    }

    public BlockPos getPos() {
        return this.pos;
    }

    @Nullable
    private IItemHandler getHandler(World world) {
        TileEntity blockEntity = world.getTileEntity(this.pos);
        if (blockEntity == null) {
            return null;
        }
        for (EnumFacing side : new EnumFacing[] {EnumFacing.UP, EnumFacing.DOWN,
            EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST, EnumFacing.EAST}) {
            if (blockEntity.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side)) {
                return blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,
                    side);
            }
        }
        return null;
    }

    public boolean isValid(World world) {
        return this.getHandler(world) != null;
    }

    public int getSlotCount(World world) {
        IItemHandler handler = this.getHandler(world);
        return handler == null ? 0 : handler.getSlots();
    }

    public ItemStack extract(World world, int slot, int amount, boolean simulate) {
        IItemHandler handler = this.getHandler(world);
        return handler == null ? ItemStack.EMPTY : handler.extractItem(slot, amount, simulate);
    }

    public ItemStack insert(World world, ItemStack stack, boolean simulate) {
        IItemHandler handler = this.getHandler(world);
        if (handler == null) {
            return stack;
        }
        ItemStack remainder = stack;
        for (int slot = 0; slot < handler.getSlots() && !remainder.isEmpty(); slot++) {
            remainder = handler.insertItem(slot, remainder, simulate);
        }
        return remainder;
    }

    /** The claw comes down onto the block from above. */
    public ArmAngleTarget getTargetAngles(BlockPos armPos, boolean ceiling) {
        Vec3d target = VecHelper.getCenterOf(this.pos).add(0, ceiling ? -0.25D : 0.25D, 0);
        return new ArmAngleTarget(armPos, target, ceiling ? EnumFacing.DOWN : EnumFacing.UP,
            ceiling);
    }

    /** Saved as an offset from the arm, so an arm set down elsewhere still reaches its neighbours. */
    public NBTTagCompound write(BlockPos armPos) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("Offset", this.pos.subtract(armPos).toLong());
        return tag;
    }

    public static ArmInteractionPoint read(NBTTagCompound tag, BlockPos armPos) {
        // Older saves hold the position itself.
        return new ArmInteractionPoint(tag.hasKey("Offset")
            ? armPos.add(BlockPos.fromLong(tag.getLong("Offset")))
            : BlockPos.fromLong(tag.getLong("Pos")));
    }
}
