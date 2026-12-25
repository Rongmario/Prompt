/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.tank;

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

import zone.rong.prompt.infrastructure.config.FluidsConfig;

/** Placed on top of or under a wide tank, fills the whole layer unless the player sneaks. */
public class FluidTankItem extends ItemBlock {

    public FluidTankItem(Block block) {
        super(block);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos clicked, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        boolean replacing = world.getBlockState(clicked).getBlock().isReplaceable(world, clicked);
        EnumActionResult result =
            super.onItemUse(player, world, clicked, hand, facing, hitX, hitY, hitZ);
        if (result == EnumActionResult.SUCCESS && !replacing && !player.isSneaking()
            && facing.getAxis().isVertical()) {
            this.fillLayer(player, world, clicked, hand, facing);
        }
        return result;
    }

    private void fillLayer(EntityPlayer player, World world, BlockPos placedOn, EnumHand hand,
                           EnumFacing face) {
        if (!(world.getTileEntity(placedOn) instanceof FluidTankBlockEntity tank)
            || world.getBlockState(placedOn).getBlock() != this.block) {
            return;
        }
        FluidTankBlockEntity controller = tank.getControllerBlockEntity();
        if (controller == null || controller.getWidth() == 1) {
            return;
        }
        int width = controller.getWidth();
        BlockPos start = face == EnumFacing.DOWN
            ? controller.getPos().down() : controller.getPos().up(controller.getHeight());
        if (start.getY() != placedOn.offset(face).getY()) {
            return;
        }
        int missing = 0;
        for (BlockPos pos : BlockPos.getAllInBox(start, start.add(width - 1, 0, width - 1))) {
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
        for (BlockPos pos : BlockPos.getAllInBox(start, start.add(width - 1, 0, width - 1))) {
            if (world.getBlockState(pos).getBlock() != this.block) {
                super.onItemUse(player, world, pos, hand, face, 0.5F, 0.5F, 0.5F);
            }
        }
    }

    /** A tank kept with its contents comes back as one block, holding no more than one block does. */
    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos,
                                EnumFacing side, float hitX, float hitY, float hitZ, IBlockState state) {
        NBTTagCompound data = stack.getSubCompound("BlockEntityTag");
        if (data != null) {
            data.removeTag("Size");
            data.removeTag("Height");
            data.removeTag("Controller");
            data.removeTag("LastKnownPos");
            NBTTagCompound tank = data.getCompoundTag("Tank");
            if (tank.getInteger("Amount") > FluidsConfig.FLUID_TANK_CAPACITY) {
                tank.setInteger("Amount", FluidsConfig.FLUID_TANK_CAPACITY);
            }
        }
        return super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ, state);
    }
}
