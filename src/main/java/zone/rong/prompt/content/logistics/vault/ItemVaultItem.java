/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.vault;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Placed on the end of a wide vault, fills the whole face unless the player sneaks. */
public class ItemVaultItem extends ItemBlock {

    static final String SILENCED = "PromptSilenceVault";

    public ItemVaultItem(Block block) {
        super(block);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos clicked, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        boolean replacing = world.getBlockState(clicked).getBlock().isReplaceable(world, clicked);
        EnumActionResult result =
            super.onItemUse(player, world, clicked, hand, facing, hitX, hitY, hitZ);
        if (result == EnumActionResult.SUCCESS && !replacing && !player.isSneaking()) {
            this.fillFace(player, world, clicked, hand, facing);
        }
        return result;
    }

    private void fillFace(EntityPlayer player, World world, BlockPos placedOn, EnumHand hand,
                          EnumFacing face) {
        EnumFacing.Axis axis = ItemVaultBlock.getVaultAxis(world.getBlockState(placedOn));
        if (face.getAxis() != axis
            || !(world.getTileEntity(placedOn) instanceof ItemVaultBlockEntity vault)) {
            return;
        }
        ItemVaultBlockEntity controller = vault.getControllerBlockEntity();
        if (controller == null || controller.getWidth() == 1) {
            return;
        }
        int width = controller.getWidth();
        BlockPos start = face.getAxisDirection() == EnumFacing.AxisDirection.NEGATIVE
            ? controller.getPos().offset(face) : controller.getPos().offset(face, controller.getHeight());
        BlockPos placed = placedOn.offset(face);
        if (axis == EnumFacing.Axis.X ? start.getX() != placed.getX() : start.getZ() != placed.getZ()) {
            return;
        }
        BlockPos end = axis == EnumFacing.Axis.X
            ? start.add(0, width - 1, width - 1) : start.add(width - 1, width - 1, 0);
        int missing = 0;
        for (BlockPos pos : BlockPos.getAllInBox(start, end)) {
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() == this.block) {
                continue;
            }
            if (!state.getBlock().isReplaceable(world, pos)) {
                return;
            }
            missing++;
        }
        ItemStack stack = player.getHeldItem(hand);
        if (!player.isCreative() && stack.getCount() < missing) {
            return;
        }
        player.getEntityData().setBoolean(SILENCED, true);
        for (BlockPos pos : BlockPos.getAllInBox(start, end)) {
            if (world.getBlockState(pos).getBlock() != this.block) {
                super.onItemUse(player, world, pos, hand, face, 0.5F, 0.5F, 0.5F);
            }
        }
        player.getEntityData().removeTag(SILENCED);
    }

    /** A vault kept with its data comes back as one unmerged block. */
    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos,
                                EnumFacing side, float hitX, float hitY, float hitZ, IBlockState state) {
        NBTTagCompound data = stack.getSubCompound("BlockEntityTag");
        if (data != null) {
            data.removeTag("Size");
            data.removeTag("Length");
            data.removeTag("Controller");
            data.removeTag("LastKnownPos");
        }
        return super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ, state);
    }
}
