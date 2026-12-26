/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBlockItem;

/** A gauge in item form, which places its first panel where it was aimed. */
public class FactoryPanelBlockItem extends LogisticallyLinkedBlockItem {

    public FactoryPanelBlockItem(Block block) {
        super(block);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos,
                                EnumFacing side, float hitX, float hitY, float hitZ,
                                IBlockState state) {
        if (!super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ, state)) {
            return false;
        }
        if (!world.isRemote
            && world.getTileEntity(pos) instanceof FactoryPanelBlockEntity gauge) {
            EnumFacing front = state.getValue(FactoryPanelBlock.FACING).getOpposite();
            gauge.addPanel(PanelSlot.at(front, new Vec3d(hitX, hitY, hitZ)), getFrequency(stack));
        }
        return true;
    }
}
