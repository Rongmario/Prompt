/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.deployer;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlockEntity.Mode;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.item.ItemHelper;

/**
 * A deployer riding a contraption, which clicks or punches two blocks ahead of itself.
 *
 * <p>The fake player is the actor's {@link MovementContext#temporaryData}, built on first use from
 * the captured block entity's own inventory and handed back to it when the structure stops.
 *
 * <p>An empty hand refills from the structure's own inventories, and anything the deployer picks
 * up goes back into them. Create also prints a schematic when one is in its filter; there are no
 * schematics, so that mode is absent.
 */
public class DeployerMovementBehaviour implements MovementBehaviour {

    @Override
    public Vec3d getActiveAreaOffset(MovementContext context) {
        return new Vec3d(context.state.getValue(DeployerBlock.FACING).getDirectionVec()).scale(2);
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        if (context.world.isRemote) {
            return;
        }
        DeployerFakePlayer player = getPlayer(context);
        if (player == null) {
            return;
        }

        this.disposeOfExcess(context, player);
        this.refill(context, player);

        Mode mode = this.getMode(context);
        if (mode == Mode.USE
            && !DeployerHandler.shouldActivate(player.getHeldItemMainhand(), context.world, pos,
                null)) {
            return;
        }

        this.activate(context, pos, player, mode);
        context.stall = player.breakingPos != null;
    }

    /** A hand that ran empty takes the next item the filter lets through off the structure. */
    private void refill(MovementContext context, DeployerFakePlayer player) {
        if (!player.getHeldItemMainhand().isEmpty()) {
            return;
        }
        player.setHeldItem(EnumHand.MAIN_HAND, ItemHelper.extract(
            context.contraption.getStorage().getItems(), context.getFilterFromBE()::test,
            ExtractionCountMode.UPTO, 1, false));
    }

    /**
     * Whatever the deployer picked up goes into the structure's inventories, or on the floor. The
     * hand keeps what the filter lets through.
     */
    private void disposeOfExcess(MovementContext context, DeployerFakePlayer player) {
        IItemHandlerModifiable items = context.contraption.getStorage().getItems();
        for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (stack.isEmpty() || slot == player.inventory.currentItem
                && context.getFilterFromBE().test(stack)) {
                continue;
            }
            player.inventory.setInventorySlotContents(slot, ItemStack.EMPTY);
            this.collectOrDropItem(context, ItemHandlerHelper.insertItemStacked(items, stack, false));
        }
    }

    public void activate(MovementContext context, BlockPos pos, DeployerFakePlayer player, Mode mode) {
        Vec3d facing = context.rotation.apply(
            new Vec3d(context.state.getValue(DeployerBlock.FACING).getDirectionVec()));
        Vec3d center = context.position == null ? null : context.position.subtract(facing.scale(2));
        if (center == null) {
            return;
        }

        player.rotationYaw = AbstractContraptionEntity.yawFromVector(facing);
        player.rotationPitch = AbstractContraptionEntity.pitchFromVector(facing) - 90;

        DeployerHandler.activate(player, center, pos, facing, mode);
        this.disposeOfExcess(context, player);
    }

    @Override
    public void tick(MovementContext context) {
        if (context.world.isRemote || !context.stall) {
            return;
        }
        DeployerFakePlayer player = getPlayer(context);
        if (player == null) {
            return;
        }

        if (player.breakingPos != null) {
            // Create waits a second between swings on the same block, so a stalled deployer does
            // not chew through it in a tick.
            int timer = context.data.getInteger("Timer");
            if (timer < 20) {
                context.data.setInteger("Timer", timer + 1);
                return;
            }
            context.data.removeTag("Timer");
            this.activate(context, player.breakingPos, player, this.getMode(context));
        }

        context.stall = player.breakingPos != null;
    }

    @Override
    public void cancelStall(MovementContext context) {
        MovementBehaviour.super.cancelStall(context);
        if (context.world.isRemote) {
            return;
        }
        DeployerFakePlayer player = getPlayer(context);
        if (player != null) {
            player.clearBreakingProgress();
        }
    }

    @Override
    public void stopMoving(MovementContext context) {
        if (context.world.isRemote) {
            return;
        }
        DeployerFakePlayer player = getPlayer(context);
        if (player == null) {
            return;
        }

        this.cancelStall(context);
        if (context.blockEntityData != null) {
            context.blockEntityData.setTag("Inventory",
                player.inventory.writeToNBT(new NBTTagList()));
            context.blockEntityData.setTag("HeldItem",
                player.getHeldItemMainhand().writeToNBT(new NBTTagCompound()));

            // The copy from the last save is stale by now, and would win over the block's.
            context.data.removeTag("HeldItem");
        }
        player.setDead();
        context.temporaryData = null;
    }

    @Override
    public void writeExtraData(MovementContext context) {
        DeployerFakePlayer player = getPlayer(context);
        if (player != null) {
            context.data.setTag("HeldItem",
                player.getHeldItemMainhand().writeToNBT(new NBTTagCompound()));
        }
    }

    static @Nullable DeployerFakePlayer getPlayer(MovementContext context) {
        if (context.temporaryData instanceof DeployerFakePlayer player) {
            return player;
        }
        if (!(context.world instanceof WorldServer server)) {
            return null;
        }

        DeployerFakePlayer player = new DeployerFakePlayer(server);
        NBTTagCompound data = context.blockEntityData;
        if (data != null) {
            player.inventory.readFromNBT(data.getTagList("Inventory", 10));
            // Taken over by the actor, so disassembly does not hand the block entity a second copy.
            data.removeTag("Inventory");
        }

        NBTTagCompound held = context.data.hasKey("HeldItem") ? context.data.getCompoundTag("HeldItem")
            : data != null ? data.getCompoundTag("HeldItem") : null;
        if (held != null) {
            player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(held));
        }

        context.temporaryData = player;
        return player;
    }

    private Mode getMode(MovementContext context) {
        return context.blockEntityData == null ? Mode.USE
            : Mode.values()[context.blockEntityData.getInteger("Mode")];
    }
}
