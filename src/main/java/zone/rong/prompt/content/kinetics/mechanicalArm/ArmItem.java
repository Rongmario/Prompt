/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.mechanicalArm;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import zone.rong.prompt.Prompt;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** Targets are clicked with it before placing, so a click on a target never places or opens. */
public class ArmItem extends ItemBlock {

    public ArmItem(Block block) {
        super(block);
    }

    public static boolean isTarget(World world, BlockPos pos) {
        return new ArmInteractionPoint(pos).isValid(world);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        return isTarget(world, pos) ? EnumActionResult.SUCCESS
            : super.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos,
                                EnumFacing side, float hitX, float hitY, float hitZ,
                                IBlockState newState) {
        boolean placed = super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ, newState);
        if (placed && player instanceof EntityPlayerMP serverPlayer) {
            PromptNetwork.sendToClient(serverPlayer, new ArmPlacementRequestPacket(pos));
        }
        return placed;
    }

    @Override
    public boolean canDestroyBlockInCreative(World world, BlockPos pos, ItemStack stack,
                                             EntityPlayer player) {
        return !isTarget(world, pos);
    }

    /** The client cancels the click to select, and the server has to leave the block alone too. */
    @Mod.EventBusSubscriber(modid = Prompt.ID)
    public static final class Events {

        @SubscribeEvent
        public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
            if (!event.getWorld().isRemote
                && event.getEntityPlayer().getHeldItemMainhand().getItem() instanceof ArmItem
                && isTarget(event.getWorld(), event.getPos())) {
                event.setCanceled(true);
                event.setCancellationResult(EnumActionResult.SUCCESS);
            }
        }
    }
}
