/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.roller;

import net.minecraft.block.Block;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import java.util.List;

import net.minecraft.util.math.AxisAlignedBB;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Holds the wheel's animation speed. Upstream also holds a pave material and a rolling mode, both
 * set through the value box UI and read by the paving behaviour. Neither is ported, so neither is
 * stored.
 */
public class RollerBlockEntity extends SmartBlockEntity {

    private float animatedSpeed;

    private FilteringBehaviour filtering;

    private ScrollOptionBehaviour<RollingMode> mode;

    /** Set while taking a neighbour's settings, so they are not handed straight back. */
    private boolean accepting;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.filtering = new FilteringBehaviour(this, new RollerValueBox(3))
            .withLabel("prompt.contraptions.mechanical_roller.pave_material")
            .withPredicate(this::isValidMaterial)
            .withCallback(stack -> this.shareValues()));
        behaviours.add(this.mode = new ScrollOptionBehaviour<>(RollingMode.class,
            "prompt.contraptions.roller_mode", this, new RollerValueBox(-3)));
        this.mode.withCallback(value -> this.shareValues());
    }

    /** Only full cubes with nothing of their own to remember can be paved with. */
    private boolean isValidMaterial(ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        IBlockState state = RollerMovementBehaviour.getStateToPaveWith(stack);
        return state.getBlock() != Blocks.AIR && !state.getBlock().hasTileEntity(state)
            && !(state.getBlock() instanceof BlockStairs) && state.isFullCube()
            && Block.FULL_BLOCK_AABB.equals(state.getCollisionBoundingBox(this.world, this.pos));
    }

    /** Takes the settings of a roller it was placed beside. */
    public void searchForSharedValues() {
        IBlockState state = this.getBlockState();
        EnumFacing side = state.getValue(AttachedActorBlock.FACING).rotateY();
        for (BlockPos beside : new BlockPos[] { this.pos.offset(side), this.pos.offset(side.getOpposite()) }) {
            if (this.world.getBlockState(beside) == state
                && this.world.getTileEntity(beside) instanceof RollerBlockEntity other) {
                this.accept(other.mode.getValue(), other.filtering.getFilter());
                this.shareValues();
                return;
            }
        }
    }

    private void accept(int value, ItemStack filter) {
        this.accepting = true;
        this.filtering.setFilter(filter.copy());
        this.mode.setValue(value);
        this.accepting = false;
        this.sendData();
    }

    /** Rollers in one row facing the same way are set as one. */
    private void shareValues() {
        if (this.accepting || this.world == null || this.world.isRemote) {
            return;
        }
        IBlockState state = this.getBlockState();
        EnumFacing right = state.getValue(AttachedActorBlock.FACING).rotateY();
        for (EnumFacing side : new EnumFacing[] { right, right.getOpposite() }) {
            for (BlockPos next = this.pos.offset(side);
                 this.world.getBlockState(next) == state
                     && this.world.getTileEntity(next) instanceof RollerBlockEntity other;
                 next = next.offset(side)) {
                other.accept(this.mode.getValue(), this.filtering.getFilter());
            }
        }
    }

    public float getAnimatedSpeed() {
        return this.animatedSpeed;
    }

    public void setAnimatedSpeed(float speed) {
        this.animatedSpeed = speed;
    }

    /**
     * The wheel hangs a block past the casing.
     */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(1.5D);
    }
}
