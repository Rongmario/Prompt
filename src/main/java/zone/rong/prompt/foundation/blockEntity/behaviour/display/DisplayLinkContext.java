/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.display;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * What a source reads from and what a target writes to, for one gather.
 */
public record DisplayLinkContext(World world, BlockPos sourcePos, BlockPos targetPos) {

    public TileEntity getSourceBlockEntity() {
        return this.world.getTileEntity(this.sourcePos);
    }

    public TileEntity getTargetBlockEntity() {
        return this.world.getTileEntity(this.targetPos);
    }
}
