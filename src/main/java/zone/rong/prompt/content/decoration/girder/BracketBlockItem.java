/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.girder;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.fluids.pipes.FluidPipeBlock;
import zone.rong.prompt.content.fluids.pipes.GlassFluidPipeBlock;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/** A bracket used on a shaft, cogwheel or pipe goes onto it rather than beside it. */
public class BracketBlockItem extends ItemBlock {

    public BracketBlockItem(BracketBlock block) {
        super(block);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        BracketedBlockEntityBehaviour held =
            BlockEntityBehaviour.get(world, pos, BracketedBlockEntityBehaviour.TYPE);
        Block target = world.getBlockState(pos).getBlock();
        if (held == null || !(target instanceof AbstractSimpleShaftBlock || target instanceof FluidPipeBlock
            || target instanceof GlassFluidPipeBlock)) {
            return super.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
        }
        BracketBlock block = (BracketBlock) this.block;
        IBlockState bracket = block.fitting(world, pos, facing);
        if (bracket == null) {
            bracket = block.fitting(world, pos, EnumFacing.getDirectionFromEntityLiving(pos, player));
        }
        if (bracket == null || bracket == held.getBracket()) {
            return EnumActionResult.SUCCESS;
        }
        if (!world.isRemote) {
            SoundType sound = block.getSoundType(bracket, world, pos, player);
            world.playSound(null, pos, sound.getPlaceSound(), SoundCategory.BLOCKS, 0.75F, 1.0F);
            IBlockState previous = held.getBracket();
            held.setBracket(bracket);
            if (!player.isCreative()) {
                player.getHeldItem(hand).shrink(1);
                if (previous != null) {
                    ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(previous.getBlock()));
                }
            }
        }
        return EnumActionResult.SUCCESS;
    }
}
