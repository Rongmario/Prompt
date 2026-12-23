/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.logistics.chute;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.logistics.funnel.AbstractFunnelBlock;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * One item falling through a chute. It drops at a fixed rate, hands itself to whatever inventory
 * or chute waits below, and falls out of the bottom when nothing does.
 *
 * <p>Create also lets a fan blow items up a chute, and draws the air stream. Nothing here reads
 * fan pressure, so a chute only ever moves items downwards. See {@code docs/divergences.md}.
 */
public class ChuteBlockEntity extends SmartBlockEntity {

    /** Blocks per tick, matching Create's gravity term at zero fan pressure. */
    private static final float ITEM_SPEED = -4.0F / 20.0F;

    protected ItemStack item = ItemStack.EMPTY;

    public final LerpedFloat itemPosition = LerpedFloat.linear();

    private final ChuteItemHandler itemHandler = new ChuteItemHandler(this);

    private boolean canPickUpItems;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this)
            .onlyInsertWhen(side -> this.canPickUpItems)
            .setInsertionHandler((stack, side, simulate) ->
                this.itemHandler.insertItem(0, stack.stack, simulate)));
    }

    public ItemStack getItem() {
        return this.item;
    }

    public float getItemMotion() {
        return ITEM_SPEED;
    }

    protected boolean canActivate() {
        return true;
    }

    protected int getExtractionAmount() {
        return 16;
    }

    protected ExtractionCountMode getExtractionMode() {
        return ExtractionCountMode.UPTO;
    }

    public boolean canAcceptItem(ItemStack stack) {
        return this.item.isEmpty() && this.canActivate();
    }

    public void setItem(ItemStack stack) {
        this.setItem(stack, 1.0F);
    }

    public void setItem(ItemStack stack, float insertionPos) {
        this.item = stack;
        this.itemPosition.startWithValue(insertionPos);
        if (!this.world.isRemote) {
            this.markDirty();
            this.sendData();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.world.isRemote) {
            this.canPickUpItems = this.canDirectlyInsert();
        }
        if (this.item.isEmpty()) {
            if (!this.world.isRemote) {
                this.handleInput(this.grabCapability(EnumFacing.UP));
            }
            return;
        }

        float nextOffset = this.itemPosition.getValue() + this.getItemMotion();
        if (nextOffset < 0.5F) {
            if (!this.handleOutput(true)) {
                nextOffset = 0.5F;
            } else if (nextOffset < 0) {
                this.handleOutput(this.world.isRemote);
                nextOffset = this.itemPosition.getValue();
            }
        }
        this.itemPosition.setValue(nextOffset);
    }

    private boolean canDirectlyInsert() {
        IBlockState state = this.getBlockState();
        if (!AbstractChuteBlock.isChute(state)) {
            return false;
        }
        if (AbstractChuteBlock.getChuteFacing(this.world.getBlockState(this.pos.up()))
            == EnumFacing.DOWN) {
            return false;
        }
        return AbstractChuteBlock.isOpenChute(state);
    }

    private void handleInput(@Nullable IItemHandler inventory) {
        if (inventory == null || !this.canActivate()) {
            return;
        }
        Predicate<ItemStack> canAccept = this::canAcceptItem;
        ItemStack extracted = ItemHelper.extract(inventory, canAccept, this.getExtractionMode(),
            this.getExtractionAmount(), false);
        if (!extracted.isEmpty()) {
            this.setItem(extracted, 1.0F);
        }
    }

    /**
     * Passes the held item on, and says whether anything took it.
     */
    private boolean handleOutput(boolean simulate) {
        IBlockState state = this.getBlockState();
        EnumFacing direction = AbstractChuteBlock.getChuteFacing(state);
        if (direction == null || !this.canActivate()) {
            return false;
        }

        IItemHandler below = this.grabCapability(EnumFacing.DOWN);
        if (below != null) {
            if (this.world.isRemote) {
                return false;
            }
            ItemStack held = this.item;
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(below, held, simulate);
            if (!simulate) {
                this.setItem(remainder, this.itemPosition.getValue());
            }
            if (remainder.getCount() != held.getCount()) {
                return true;
            }
            if (direction == EnumFacing.DOWN) {
                return false;
            }
        }

        ChuteBlockEntity target = this.getTargetChute(state);
        if (target != null) {
            boolean canInsert = target.canAcceptItem(this.item);
            if (!simulate && canInsert) {
                target.setItem(this.item, direction == EnumFacing.DOWN ? 1.0F : 0.51F);
                this.setItem(ItemStack.EMPTY);
            }
            return canInsert;
        }

        // A diagonal chute has nowhere of its own to drop into.
        if (direction.getAxis().isHorizontal()) {
            return false;
        }
        if (AbstractFunnelBlock.getFunnelFacing(this.world.getBlockState(this.pos.down()))
            == EnumFacing.DOWN) {
            return false;
        }
        if (this.world.getBlockState(this.pos.down()).isSideSolid(this.world, this.pos.down(),
            EnumFacing.UP)) {
            return false;
        }
        if (!simulate) {
            Vec3d dropVec = VecHelper.getCenterOf(this.pos).add(0, -12 / 16.0, 0);
            EntityItem dropped =
                new EntityItem(this.world, dropVec.x, dropVec.y, dropVec.z, this.item.copy());
            dropped.setDefaultPickupDelay();
            dropped.motionX = 0;
            dropped.motionY = -0.25;
            dropped.motionZ = 0;
            this.world.spawnEntity(dropped);
            this.setItem(ItemStack.EMPTY);
        }
        return true;
    }

    @Nullable
    private ChuteBlockEntity getTargetChute(IBlockState state) {
        EnumFacing facing = AbstractChuteBlock.getChuteFacing(state);
        if (facing == null) {
            return null;
        }
        BlockPos target = facing.getAxis().isHorizontal()
            ? this.pos.down().offset(facing.getOpposite()) : this.pos.down();
        TileEntity blockEntity = this.world.getTileEntity(target);
        return blockEntity instanceof ChuteBlockEntity chute ? chute : null;
    }

    /**
     * The chutes feeding this one from above, straight or diagonally.
     */
    public List<ChuteBlockEntity> getInputChutes() {
        List<ChuteBlockEntity> inputs = new ArrayList<>();
        TileEntity above = this.world.getTileEntity(this.pos.up());
        if (above instanceof ChuteBlockEntity chute
            && AbstractChuteBlock.getChuteFacing(chute.getBlockState()) == EnumFacing.DOWN) {
            inputs.add(chute);
        }
        for (EnumFacing direction : EnumFacing.Plane.HORIZONTAL) {
            TileEntity diagonal = this.world.getTileEntity(this.pos.up().offset(direction));
            if (diagonal instanceof ChuteBlockEntity chute
                && AbstractChuteBlock.getChuteFacing(chute.getBlockState()) == direction) {
                inputs.add(chute);
            }
        }
        return inputs;
    }

    @Nullable
    private IItemHandler grabCapability(EnumFacing side) {
        BlockPos pos = this.pos.offset(side);
        TileEntity blockEntity = this.world.getTileEntity(pos);
        if (blockEntity == null || blockEntity instanceof ChuteBlockEntity) {
            return null;
        }
        EnumFacing from = side.getOpposite();
        return blockEntity.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, from)
            ? blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, from) : null;
    }

    public void dropContents() {
        if (!this.item.isEmpty()) {
            Block.spawnAsEntity(this.world, this.pos, this.item);
            this.item = ItemStack.EMPTY;
        }
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            ? (T) this.itemHandler : super.getCapability(capability, side);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).expand(0, -3, 0);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Item", this.item.writeToNBT(new NBTTagCompound()));
        tag.setFloat("ItemPosition", this.itemPosition.getValue());
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.item = new ItemStack(tag.getCompoundTag("Item"));
        this.itemPosition.startWithValue(tag.getFloat("ItemPosition"));
    }
}
