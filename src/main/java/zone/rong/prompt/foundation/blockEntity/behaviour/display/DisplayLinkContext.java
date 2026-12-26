/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.display;

import java.util.List;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelPosition;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlockEntity;

public record DisplayLinkContext(DisplayLinkBlockEntity link) {

    public World world() {
        return this.link.getWorld();
    }

    public BlockPos sourcePos() {
        return this.link.getSourcePosition();
    }

    public BlockPos targetPos() {
        return this.link.getTargetPosition();
    }

    public List<FactoryPanelPosition> panels() {
        return this.link.panelSupport.getLinkedPanels();
    }

    public NBTTagCompound config() {
        return this.link.getSourceConfig();
    }

    public TileEntity getSourceBlockEntity() {
        return this.world().getTileEntity(this.sourcePos());
    }

    public TileEntity getTargetBlockEntity() {
        return this.world().getTileEntity(this.targetPos());
    }
}
