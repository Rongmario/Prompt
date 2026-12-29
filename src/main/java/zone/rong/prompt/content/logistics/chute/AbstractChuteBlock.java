/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chute;

import net.minecraft.client.particle.ParticleManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.client.DestroyEffects;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.content.logistics.box.PackageEntity;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * What the plain chute and the smart chute share. A chute either runs straight down or leans
 * diagonally into the one below it.
 */
public abstract class AbstractChuteBlock extends BaseBlock implements IWrenchable {

    protected AbstractChuteBlock(BlockProperties properties) {
        super(properties);
    }

    public static boolean isChute(IBlockState state) {
        return state.getBlock() instanceof AbstractChuteBlock;
    }

    public static boolean isOpenChute(IBlockState state) {
        return isChute(state) && ((AbstractChuteBlock) state.getBlock()).isOpen(state);
    }

    public static boolean isTransparentChute(IBlockState state) {
        return isChute(state) && ((AbstractChuteBlock) state.getBlock()).isTransparent(state);
    }

    @Nullable
    public static EnumFacing getChuteFacing(IBlockState state) {
        return isChute(state) ? ((AbstractChuteBlock) state.getBlock()).getFacing(state) : null;
    }

    public EnumFacing getFacing(IBlockState state) {
        return EnumFacing.DOWN;
    }

    public boolean isOpen(IBlockState state) {
        return true;
    }

    public boolean isTransparent(IBlockState state) {
        return false;
    }

    public abstract IBlockState updateChuteState(IBlockState state, IBlockState above,
                                                 IBlockAccess world, BlockPos pos);

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ChuteBlockEntity();
    }

    @Override
    public void onLanded(World world, Entity entity) {
        super.onLanded(world, entity);
        if (world.isRemote
            || !(entity instanceof EntityItem || entity instanceof PackageEntity)
            || entity.isDead) {
            return;
        }
        ItemStack stack = entity instanceof EntityItem item ? item.getItem()
            : ((PackageEntity) entity).getBox();
        if (stack.isEmpty()) {
            return;
        }
        BlockPos pos = new BlockPos(entity.posX, entity.posY + 0.5, entity.posZ).down();
        DirectBeltInputBehaviour input =
            BlockEntityBehaviour.get(world, pos, DirectBeltInputBehaviour.TYPE);
        if (input == null || !input.canInsertFromSide(EnumFacing.UP)) {
            return;
        }
        Vec3d opening = new Vec3d(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
        if (!PackageEntity.centerPackage(entity, opening)) {
            return;
        }
        ItemStack remainder = input.handleInsertion(stack, EnumFacing.UP, false);
        if (remainder.isEmpty()) {
            entity.setDead();
            if (entity instanceof PackageEntity box && box.tossedBy != null) {
                AllAdvancements.PACKAGE_CHUTE_THROW.awardTo(box.tossedBy);
            }
        } else if (entity instanceof EntityItem item && remainder.getCount() < stack.getCount()) {
            item.setItem(remainder);
        }
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        this.refresh(world, pos, state);
        this.updateDiagonalNeighbour(state, world, pos);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        if (pos.up().equals(fromPos) || !pos.down().equals(fromPos)) {
            this.refresh(world, pos, state);
        }
    }

    private void refresh(World world, BlockPos pos, IBlockState state) {
        IBlockState updated = this.updateChuteState(state, world.getBlockState(pos.up()), world, pos);
        if (updated != state) {
            world.setBlockState(pos, updated);
        }
    }

    /**
     * A diagonal chute's shape depends on the one it feeds, so that one is refreshed too.
     */
    protected void updateDiagonalNeighbour(IBlockState state, World world, BlockPos pos) {
        if (!isChute(state)) {
            return;
        }
        EnumFacing facing = ((AbstractChuteBlock) state.getBlock()).getFacing(state);
        BlockPos toUpdate = pos.down();
        if (facing.getAxis().isHorizontal()) {
            toUpdate = toUpdate.offset(facing.getOpposite());
        }
        IBlockState stateToUpdate = world.getBlockState(toUpdate);
        if (isChute(stateToUpdate)) {
            ((AbstractChuteBlock) stateToUpdate.getBlock())
                .refresh(world, toUpdate, stateToUpdate);
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof ChuteBlockEntity chute) {
            chute.dropContents();
        }
        super.breakBlock(world, pos, state);
        for (EnumFacing direction : EnumFacing.Plane.HORIZONTAL) {
            BlockPos toUpdate = pos.up().offset(direction);
            IBlockState stateToUpdate = world.getBlockState(toUpdate);
            if (isChute(stateToUpdate)) {
                ((AbstractChuteBlock) stateToUpdate.getBlock())
                    .refresh(world, toUpdate, stateToUpdate);
            }
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof ChuteBlockEntity chute) || chute.getItem().isEmpty()) {
            return false;
        }
        player.inventory.placeItemBackInInventory(world, chute.getItem());
        chute.setItem(ItemStack.EMPTY);
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean addDestroyEffects(World world, BlockPos pos, ParticleManager manager) {
        return DestroyEffects.addDestroyParticles(world, pos, manager);
    }
}
