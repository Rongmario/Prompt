/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tunnel;

import zone.rong.prompt.backport.block.Surroundings;
import net.minecraft.block.state.BlockStateContainer;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * The brass tunnel. It holds an item back and splits it between every output its group can reach.
 */
public class BrassTunnelBlock extends BeltTunnelBlock {

    public BrassTunnelBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, SHAPE, HORIZONTAL_AXIS);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new BrassTunnelBlockEntity();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof BrassTunnelBlockEntity tunnel)) {
            return false;
        }
        if (!player.getHeldItem(hand).isEmpty()) {
            return false;
        }

        List<ItemStack> held = tunnel.grabAllStacksOfGroup(world.isRemote);
        if (held == null || held.isEmpty()) {
            return false;
        }
        if (!world.isRemote) {
            for (ItemStack stack : held) {
                player.inventory.placeItemBackInInventory(world, stack.copy());
            }
            world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS,
                0.2F, 1 + world.rand.nextFloat());
        }
        return true;
    }

    @Override
    public List<ItemStack> getDrops(IBlockAccess world, BlockPos pos, IBlockState state,
                                    int fortune) {
        return Collections.singletonList(new ItemStack(AllBlocks.BRASS_TUNNEL.get()));
    }
}
