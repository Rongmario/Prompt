/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.mounted;

import zone.rong.prompt.foundation.advancement.AdvancementBehaviour;
import zone.rong.prompt.content.redstone.rail.ControllerRailBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Turns a straight rail that already lies there into an assembler of the same kind. */
public class CartAssemblerBlockItem extends ItemBlock {

    public CartAssemblerBlockItem(Block block) {
        super(block);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockRailBase rail)) {
            player.sendStatusMessage(
                new TextComponentTranslation("prompt.block.cart_assembler.invalid"), true);
            return EnumActionResult.FAIL;
        }

        ItemStack held = player.getHeldItem(hand);
        BlockRailBase.EnumRailDirection shape = rail.getRailDirection(world, pos, state, null);
        CartAssembleRailType type = CartAssembleRailType.forItem(Item.getItemFromBlock(rail));
        if (type == null || !CartAssemblerBlock.RAIL_SHAPE.getAllowedValues().contains(shape)
            || !player.canPlayerEdit(pos, facing, held)) {
            return EnumActionResult.FAIL;
        }

        IBlockState assembler = CartAssemblerBlock.stateFor(type, shape);
        if (type == CartAssembleRailType.CONTROLLER_RAIL) {
            assembler = assembler.withProperty(ControllerCartAssemblerBlock.BACKWARDS,
                state.getValue(ControllerRailBlock.BACKWARDS));
        }
        world.setBlockState(pos, assembler, 11);
        AdvancementBehaviour.setPlacedBy(world, pos, player);
        world.playSound(player, pos, SoundEvents.BLOCK_STONE_PLACE, SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (!player.capabilities.isCreativeMode) {
            held.shrink(1);
        }
        return EnumActionResult.SUCCESS;
    }

    /** The client would otherwise refuse the click without asking {@link #onItemUse}. */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side,
                                       EntityPlayer player, ItemStack stack) {
        return true;
    }
}
