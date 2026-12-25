/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.mounted;

import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.items.wrapper.InvWrapper;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllContraptionTypes;
import zone.rong.prompt.api.contraption.ContraptionType;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;

/**
 * What a cart assembler builds: everything standing on the rail, carried by the minecart below.
 *
 * <p>The assembler itself does not travel. It is swapped for a minecart anchor, an invisible block
 * that holds the structure together and is put back as an assembler on disassembly.
 */
public class MountedContraption extends Contraption {

    public CartMovementMode rotationMode = CartMovementMode.ROTATE;

    /** A second cart on the same axis, which makes this a two-cart structure. */
    public @Nullable EntityMinecart connectedCart;

    public MountedContraption() {}

    public MountedContraption(CartMovementMode mode) {
        this.rotationMode = mode;
    }

    @Override
    public ContraptionType getType() {
        return AllContraptionTypes.MOUNTED;
    }

    @Override
    public boolean assemble(World world, BlockPos pos) throws AssemblyException {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof CartAssemblerBlock)) {
            return false;
        }
        if (!this.searchMovedStructure(world, pos, null)) {
            return false;
        }

        this.addBlock(pos, new StructureBlockInfo(pos,
            CartAssemblerBlock.createAnchor(state), null));
        return this.blocks.size() > 1;
    }

    /** The search starts above the rail, because the rail itself is never part of the structure. */
    @Override
    protected boolean addToInitialFrontier(World world, BlockPos pos,
                                           @Nullable EnumFacing direction,
                                           Set<BlockPos> frontier) {
        frontier.clear();
        frontier.add(pos.up());
        return true;
    }

    /** A second assembler on the same axis is only allowed when a cart is sitting on it. */
    @Override
    protected boolean movementAllowed(IBlockState state, World world, BlockPos pos) {
        if (!pos.equals(this.anchor) && state.getBlock() instanceof CartAssemblerBlock) {
            return this.findCartOn(world, pos) != null;
        }
        return super.movementAllowed(state, world, pos);
    }

    /**
     * A captured assembler becomes an anchor, and the cart standing on a second one is pulled onto
     * the rail's centre so the two ends of the structure line up.
     */
    @Override
    protected StructureBlockInfo capture(World world, BlockPos pos) {
        StructureBlockInfo captured = super.capture(world, pos);
        if (!(captured.state().getBlock() instanceof CartAssemblerBlock)) {
            return captured;
        }

        StructureBlockInfo anchored = new StructureBlockInfo(pos,
            CartAssemblerBlock.createAnchor(captured.state()), null);
        if (pos.equals(this.anchor) || this.connectedCart != null) {
            return anchored;
        }

        EntityMinecart cart = this.findCartOn(world, pos);
        if (cart != null) {
            this.connectedCart = cart;
            cart.setPosition(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        }
        return anchored;
    }

    private @Nullable EntityMinecart findCartOn(World world, BlockPos pos) {
        if (this.anchor == null) {
            return null;
        }
        boolean sameAxis = pos.getX() == this.anchor.getX() || pos.getZ() == this.anchor.getZ();
        if (!sameAxis) {
            return null;
        }
        for (EntityMinecart cart : world.getEntitiesWithinAABB(EntityMinecart.class,
            new AxisAlignedBB(pos))) {
            if (CartAssemblerBlock.canAssembleTo(cart)) {
                return cart;
            }
        }
        return null;
    }

    /** The anchor is Prompt's own block, so it is placed and removed by the contraption, not the world. */
    @Override
    protected boolean customBlockPlacement(World world, BlockPos pos, IBlockState state) {
        return state.getBlock() == AllBlocks.MINECART_ANCHOR.get();
    }

    @Override
    protected boolean customBlockRemoval(World world, BlockPos pos, IBlockState state) {
        return state.getBlock() == AllBlocks.MINECART_ANCHOR.get();
    }

    /** A cart turns under its structure, so a bearing on it always has something to level against. */
    @Override
    public boolean canBeStabilized(EnumFacing facing, BlockPos localPos) {
        return true;
    }

    /** The chest or furnace cart under the structure counts as one of its inventories. */
    public void addExtraInventories(EntityMinecart cart) {
        if (cart instanceof IInventory inventory) {
            this.storage.attachExternal(new InvWrapper(inventory));
        }
    }

    @Override
    public NBTTagCompound writeNBT(NBTTagCompound tag, boolean spawnPacket) {
        NBTTagCompound written = super.writeNBT(tag, spawnPacket);
        written.setInteger("RotationMode", this.rotationMode.ordinal());
        return written;
    }

    @Override
    public void readNBT(World world, NBTTagCompound tag, boolean spawnPacket) {
        this.rotationMode = CartMovementMode.values()[tag.getInteger("RotationMode")];
        super.readNBT(world, tag, spawnPacket);
    }

    /** Which way the rail under the assembler runs, as the structure's starting orientation. */
    public static EnumFacing.Axis railAxis(IBlockState state) {
        return state.getValue(CartAssemblerBlock.RAIL_SHAPE)
            == BlockRailBase.EnumRailDirection.NORTH_SOUTH
            ? EnumFacing.Axis.Z : EnumFacing.Axis.X;
    }
}
