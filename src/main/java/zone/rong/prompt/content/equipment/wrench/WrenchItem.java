/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.wrench;

import zone.rong.prompt.AllOreDictionary;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBasePressurePlate;
import net.minecraft.block.BlockButton;
import net.minecraft.block.BlockDaylightDetector;
import net.minecraft.block.BlockHopper;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockObserver;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockRedstoneDiode;
import net.minecraft.block.BlockRedstoneLight;
import net.minecraft.block.BlockRedstoneTorch;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.BlockTripWire;
import net.minecraft.block.BlockTripWireHook;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.Prompt;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Turns an {@link IWrenchable} block, or picks it up when the player sneaks.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public class WrenchItem extends Item {

    /** Sneak picks up a vanilla redstone part as it does a block of Prompt's. */
    private static final IWrenchable PICKUP = new IWrenchable() {};


    public WrenchItem() {
        this.setMaxStackSize(1);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!player.canPlayerEdit(pos, facing, player.getHeldItem(hand))) {
            return EnumActionResult.PASS;
        }

        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof IWrenchable wrenchable)) {
            return player.isSneaking()
                && (isRedstonePart(state.getBlock()) || AllOreDictionary.WRENCH_PICKUP.matches(state))
                ? PICKUP.onSneakWrenched(state, world, pos, player) : EnumActionResult.PASS;
        }

        return player.isSneaking()
            ? wrenchable.onSneakWrenched(state, world, pos, player)
            : wrenchable.onWrenched(state, world, pos, facing, player);
    }

    private static boolean isRedstonePart(Block block) {
        return block instanceof BlockRailBase || block instanceof BlockRedstoneDiode
            || block instanceof BlockRedstoneWire || block instanceof BlockRedstoneTorch
            || block instanceof BlockRedstoneLight || block instanceof BlockLever
            || block instanceof BlockButton || block instanceof BlockBasePressurePlate
            || block instanceof BlockTripWire || block instanceof BlockTripWireHook
            || block instanceof BlockPistonBase || block instanceof BlockObserver
            || block instanceof BlockDaylightDetector || block instanceof BlockHopper;
    }

    /** One hit takes a minecart apart. */
    @SubscribeEvent
    public static void breakMinecarts(AttackEntityEvent event) {
        EntityPlayer player = event.getEntityPlayer();
        if (event.getTarget() instanceof EntityMinecart cart && !player.isCreative()
            && player.getHeldItemMainhand().getItem() instanceof WrenchItem) {
            cart.attackEntityFrom(DamageSource.causePlayerDamage(player), 100.0F);
        }
    }
}
