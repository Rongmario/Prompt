/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagePort.postbox;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.content.logistics.packagePort.PackagePortBlockEntity;

/** A port that raises its flag while it holds mail and stands open while looked into. */
public class PostboxBlockEntity extends PackagePortBlockEntity {

    /** Client only. */
    public final LerpedFloat flag = LerpedFloat.linear();

    @Override
    public void tick() {
        super.tick();
        if (!this.world.isRemote) {
            return;
        }
        float chasing = this.flag.getChaseTarget();
        if (chasing == 0 || this.flag.settled()) {
            int target = this.inventory.isEmpty() ? 0 : 1;
            if (target != chasing) {
                this.flag.chase(target, 0.1, LerpedFloat.Chaser.LINEAR);
                if (target == 1) {
                    AllSoundEvents.CONTRAPTION_ASSEMBLE.playAt(this.world, this.pos, 1, 2, true);
                }
            }
        }
        boolean raised = this.flag.getValue() > 0.15F;
        this.flag.tickChaser();
        if (chasing == 0 && raised != this.flag.getValue() > 0.15F) {
            AllSoundEvents.CONTRAPTION_DISASSEMBLE.playAt(this.world, this.pos, 0.75F, 1.5F, true);
        }
    }

    @Override
    protected void onOpenChange(boolean opened) {
        IBlockState state = this.world.getBlockState(this.pos);
        if (!(state.getBlock() instanceof PostboxBlock)) {
            return;
        }
        this.world.setBlockState(this.pos, state.withProperty(PostboxBlock.OPEN, opened), 3);
        this.world.playSound(null, this.pos,
            opened ? SoundEvents.BLOCK_CHEST_OPEN : SoundEvents.BLOCK_CHEST_CLOSE,
            SoundCategory.BLOCKS, 0.5F, 1.0F);
    }
}
