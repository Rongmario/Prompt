/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.slidingDoor;

import java.util.List;

import net.minecraft.block.BlockDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Times a door's slide. The server only ever opens and shuts it. Each client eases the leaf across,
 * and while the leaf is away from shut the renderer draws it in place of the block model.
 */
public class SlidingDoorBlockEntity extends SmartBlockEntity {

    public final LerpedFloat animation = LerpedFloat.linear();

    /** Ticks the renderer keeps drawing a shut door, while its chunk is rebuilt to show it. */
    private int bridgeTicks;

    private boolean hidden;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    public void initialize() {
        super.initialize();
        this.animation.startWithValue(this.isOpen() ? 1 : 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.world.isRemote) {
            return;
        }
        boolean open = this.isOpen();
        boolean wasSettled = this.animation.settled();
        this.animation.chase(open ? 1 : 0, 0.15F, LerpedFloat.Chaser.LINEAR).tickChaser();
        if (!open && !wasSettled && this.animation.settled()) {
            this.world.playSound(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D,
                SoundEvents.BLOCK_IRON_DOOR_CLOSE, SoundCategory.BLOCKS, 0.5F, 1.0F, false);
        }

        boolean hides = this.hidesModel();
        if (hides) {
            this.bridgeTicks = 2;
        } else if (this.bridgeTicks > 0) {
            this.bridgeTicks--;
        }
        if (hides != this.hidden) {
            this.hidden = hides;
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos.up());
        }
    }

    public boolean hidesModel() {
        return this.isOpen() || this.animation.getValue() > 0;
    }

    public boolean drawsItself() {
        return this.hidesModel() || this.bridgeTicks > 0;
    }

    private boolean isOpen() {
        IBlockState state = this.world.getBlockState(this.pos);
        return state.getBlock() instanceof BlockDoor && state.getValue(BlockDoor.OPEN);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos, this.pos.add(1, 2, 1)).grow(1);
    }
}
