/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.copycat;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.level.block.PropertyLookup;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.TransformableBlockEntity;
import zone.rong.prompt.content.redstone.RoseQuartzLampBlock;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Holds the block a copycat is wearing and the item it came from. The look is applied at bake time
 * from this state, so a change has to reach the client and ask for a chunk rebuild.
 */
public class CopycatBlockEntity extends SmartBlockEntity implements TransformableBlockEntity {

    private IBlockState material = Blocks.AIR.getDefaultState();

    private ItemStack consumedItem = ItemStack.EMPTY;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public IBlockState getMaterial() {
        return this.material;
    }

    public boolean hasMaterial() {
        return this.material.getBlock() != Blocks.AIR;
    }

    /** A block put on beside a copycat already wearing it lies the same way round. */
    public void setMaterial(IBlockState material) {
        if (!CopycatBlock.isSameMaterial(this.material, material)) {
            IBlockState state = this.getBlockState();
            for (EnumFacing side : EnumFacing.VALUES) {
                BlockPos neighbour = this.pos.offset(side);
                if (this.world.getBlockState(neighbour) == state
                    && this.world.getTileEntity(neighbour) instanceof CopycatBlockEntity other
                    && CopycatBlock.isSameMaterial(other.material, material)) {
                    material = other.material;
                    break;
                }
            }
        }
        this.material = material;
        this.notifyUpdate();
        this.redraw();
    }

    /** Turns the material to its next orientation. False when it only has one. */
    public boolean cycleMaterial() {
        IBlockState material = this.material;
        PropertyDirection facing = PropertyLookup.direction(material, "facing");
        IProperty<?> axis = PropertyLookup.find(material, "axis");
        if (material.getBlock() instanceof BlockTrapDoor && material.getValue(BlockTrapDoor.OPEN)) {
            this.setMaterial(material.cycleProperty(BlockTrapDoor.HALF));
        } else if (facing != null) {
            this.setMaterial(facing.getAllowedValues().contains(EnumFacing.UP)
                ? material.cycleProperty(facing)
                : material.withProperty(facing, material.getValue(facing).rotateY()));
        } else if (axis != null) {
            IBlockState turned = material.cycleProperty(axis);
            this.setMaterial(turned.getValue(axis) == BlockLog.EnumAxis.NONE
                ? turned.cycleProperty(axis) : turned);
        } else if (material.getBlock() instanceof RoseQuartzLampBlock) {
            this.setMaterial(material.cycleProperty(RoseQuartzLampBlock.POWERING));
        } else {
            return false;
        }
        return true;
    }

    public ItemStack getConsumedItem() {
        return this.consumedItem;
    }

    public void setConsumedItem(ItemStack stack) {
        this.consumedItem = ItemHandlerHelper.copyStackWithSize(stack, 1);
        this.markDirty();
    }

    /** A structure placed back sets the block before it hands the material over. */
    @Override
    public void initialize() {
        super.initialize();
        if (this.material.getLightValue(this.world, this.pos) > 0) {
            this.world.checkLight(this.pos);
        }
    }

    private void redraw() {
        this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        this.world.checkLight(this.pos);
    }

    @Override
    public void transform(TileEntity blockEntity, StructureTransform transform) {
        this.material = transform.apply(this.material);
        this.notifyUpdate();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setTag("Item", this.consumedItem.writeToNBT(new NBTTagCompound()));
        tag.setTag("Material", NBTUtil.writeBlockState(new NBTTagCompound(), this.material));
        return super.write(tag, clientPacket);
    }

    /** The material is paid for by the schematic's requirements. */
    @Override
    public void writeSafe(NBTTagCompound tag) {
        super.writeSafe(tag);
        tag.setTag("Item", this.consumedItem.writeToNBT(new NBTTagCompound()));
        tag.setTag("Material", NBTUtil.writeBlockState(new NBTTagCompound(), this.material));
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        IBlockState previous = this.material;
        if (tag.hasKey("Material", Constants.NBT.TAG_INT)) {
            // Older saves hold a state id and leave the item to be worked out from it.
            this.material = Block.getStateById(tag.getInteger("Material"));
            Block block = this.material.getBlock();
            this.consumedItem = new ItemStack(block, 1, block.damageDropped(this.material));
        } else {
            this.consumedItem = new ItemStack(tag.getCompoundTag("Item"));
            this.material = NBTUtil.readBlockState(tag.getCompoundTag("Material"));
        }
        if (clientPacket) {
            if (previous != this.material) {
                this.redraw();
            }
            return;
        }

        // The item is what drops, so a material that did not come from it is not kept.
        IBlockState accepted = CopycatBlock.materialOf(this.consumedItem);
        if (accepted == null || !CopycatBlock.isSameMaterial(accepted, this.material)) {
            this.material = Blocks.AIR.getDefaultState();
            this.consumedItem = ItemStack.EMPTY;
        }
    }
}
