/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.TransformableBlockEntity;

/**
 * The block entity for a component that only passes rotation along and holds nothing else.
 */
public class SimpleKineticBlockEntity extends KineticBlockEntity implements TransformableBlockEntity {

    private IBlockState bracket;

    /** A bare shaft or cogwheel takes one. A casing leaves no room for it. */
    public boolean canHaveBracket() {
        return this.getBlockState().getBlock() instanceof AbstractSimpleShaftBlock;
    }

    public @Nullable IBlockState getBracket() {
        return this.bracket;
    }

    public void setBracket(@Nullable IBlockState bracket) {
        this.bracket = bracket;
        this.markDirty();
        this.sendData();
    }

    @Override
    public void transform(TileEntity blockEntity, StructureTransform transform) {
        if (this.bracket != null) {
            this.setBracket(transform.apply(this.bracket));
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        if (this.bracket != null) {
            tag.setTag("Bracket", NBTUtil.writeBlockState(new NBTTagCompound(), this.bracket));
        }
        return super.write(tag, clientPacket);
    }

    @Override
    public void writeSafe(NBTTagCompound tag) {
        super.writeSafe(tag);
        if (this.bracket != null) {
            tag.setTag("Bracket", NBTUtil.writeBlockState(new NBTTagCompound(), this.bracket));
        }
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        this.bracket = tag.hasKey("Bracket") ? NBTUtil.readBlockState(tag.getCompoundTag("Bracket")) : null;
        super.read(tag, clientPacket);
    }

    @Override
    public void destroy() {
        super.destroy();
        if (this.bracket != null) {
            Block.spawnAsEntity(this.world, this.pos, new ItemStack(this.bracket.getBlock()));
            this.bracket = null;
        }
    }

    /** A large cogwheel reaches half a block past its own. */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(1.0D);
    }

    @Override
    protected boolean isNoisy() {
        return false;
    }
}
