/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.decoration.copycat;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Holds the block a copycat is wearing. The look is applied at bake time from this state, so a
 * change has to reach the client and ask for a chunk rebuild.
 */
public class CopycatBlockEntity extends SmartBlockEntity {

    private IBlockState material = Blocks.AIR.getDefaultState();

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public IBlockState getMaterial() {
        return this.material;
    }

    public boolean hasMaterial() {
        return this.material.getBlock() != Blocks.AIR;
    }

    public void setMaterial(IBlockState material) {
        this.material = material;
        this.markDirty();
        this.sendData();
        if (this.world != null) {
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("Material", Block.getStateId(this.material));
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.material = Block.getStateById(tag.getInteger("Material"));
        if (clientPacket && this.world != null) {
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
    }
}
