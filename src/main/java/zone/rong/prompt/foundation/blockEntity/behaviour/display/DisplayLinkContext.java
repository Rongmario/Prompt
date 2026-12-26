/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.display;

import java.util.List;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelPosition;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * What a source reads from and what a target writes to, for one gather.
 */
public record DisplayLinkContext(World world, BlockPos sourcePos, BlockPos targetPos,
                                 List<FactoryPanelPosition> panels) {

    public DisplayLinkContext(World world, BlockPos sourcePos, BlockPos targetPos) {
        this(world, sourcePos, targetPos, List.of());
    }

    public TileEntity getSourceBlockEntity() {
        return this.world.getTileEntity(this.sourcePos);
    }

    public TileEntity getTargetBlockEntity() {
        return this.world.getTileEntity(this.targetPos);
    }
}
