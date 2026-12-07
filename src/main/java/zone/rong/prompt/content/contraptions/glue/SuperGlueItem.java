/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.glue;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.backport.item.BaseItem;
import zone.rong.prompt.backport.item.ItemProperties;
import zone.rong.prompt.content.contraptions.chassis.AbstractChassisBlock;

/**
 * Glues the clicked face to the block behind it, so the two move together.
 *
 * <p>Upstream has the player drag out a selection box and apply glue to the whole thing at once,
 * which needs a packet channel and a client-side selection handler. One face per click is Create's
 * older behaviour and needs neither, so it ships first and the selection grows on top later.
 */
public class SuperGlueItem extends BaseItem {

    private static final int USES = 99;

    public SuperGlueItem(ItemProperties properties) {
        super(properties.stacksTo(1).durability(USES));
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        // A chassis handles the click itself, since glue on a chassis face is state rather than an
        // entity.
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof AbstractChassisBlock chassis
            && chassis.getGlueableSide(state, facing) != null) {
            return EnumActionResult.PASS;
        }

        if (!SuperGlueEntity.isValidFace(world, pos, facing)) {
            return EnumActionResult.FAIL;
        }
        if (SuperGlueEntity.isGlued(world, pos, facing, null)) {
            return EnumActionResult.FAIL;
        }
        if (!SuperGlueEntity.isValidFace(world, pos.offset(facing), facing.getOpposite())) {
            return EnumActionResult.FAIL;
        }

        if (!world.isRemote) {
            world.spawnEntity(new SuperGlueEntity(world,
                SuperGlueEntity.span(pos, pos.offset(facing))));
            world.playSound(null, pos, SoundEvents.ENTITY_SLIME_ATTACK, SoundCategory.BLOCKS, 0.5F,
                0.75F);
            player.getHeldItem(hand).damageItem(1, player);
        }
        return EnumActionResult.SUCCESS;
    }

    /**
     * Clicking air does nothing, rather than consuming the click, so the player can still see what
     * the item is for.
     */
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        return new ActionResult<>(EnumActionResult.PASS, player.getHeldItem(hand));
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, EntityPlayer player) {
        return true;
    }
}
