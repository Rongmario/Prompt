/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagePort.postbox;

import net.minecraft.block.state.IBlockState;
import zone.rong.prompt.content.logistics.packagePort.PackagePortBlockEntity;

/**
 * A postbox. It holds the packages addressed to it until a player takes them.
 */
public class PostboxBlockEntity extends PackagePortBlockEntity {

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.world.isRemote) {
            return;
        }
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof PostboxBlock)) {
            return;
        }
        boolean full = !this.inventory.isEmpty();
        if (state.getValue(PostboxBlock.OPEN) != full) {
            this.world.setBlockState(this.pos, state.withProperty(PostboxBlock.OPEN, full), 3);
        }
    }
}
