/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.logistics.chute.ChuteBlock;
import zone.rong.prompt.content.logistics.vault.ItemVaultBlock;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A wide vault grown by a face and read by comparator, and chutes continued and cased. */
public final class VaultChuteCheck implements WorldCheck {

    private static final GameProfile PROFILE =
        new GameProfile(UUID.fromString("7d1c2a90-1f0b-4d0e-9a6e-2b5a3c9f4e11"), "builder");

    @Override
    public void build(WorldServer world, BlockPos plot) {
        for (int y = 1; y <= 3; y++) {
            for (int z = 2; z <= 4; z++) {
                world.setBlockState(plot.add(2, y, z), AllBlocks.ITEM_VAULT.getDefaultState()
                    .withProperty(ItemVaultBlock.HORIZONTAL_AXIS, EnumFacing.Axis.X));
            }
        }
        world.setBlockState(plot.add(10, 1, 2), AllBlocks.CHUTE.getDefaultState());
        world.setBlockState(plot.add(14, 1, 2), AllBlocks.CHUTE.getDefaultState());
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        FakePlayer player = FakePlayerFactory.get(world, PROFILE);
        player.inventory.clear();

        ItemStack vaults = new ItemStack(AllBlocks.ITEM_VAULT.get(), 16);
        player.setHeldItem(EnumHand.MAIN_HAND, vaults);
        BlockPos middle = plot.add(2, 2, 3);
        vaults.onItemUse(player, world, middle, EnumHand.MAIN_HAND, EnumFacing.EAST, 0.5F, 0.5F,
            0.5F);
        int placed = 0;
        for (BlockPos pos : BlockPos.getAllInBox(plot.add(3, 1, 2), plot.add(3, 3, 4))) {
            if (world.getBlockState(pos).getBlock() == AllBlocks.ITEM_VAULT.get()) {
                placed++;
            }
        }
        expect(failures, "vaults placed on the face", placed, 9);
        expect(failures, "vaults left", vaults.getCount(), 7);

        ItemHandlerHelper.insertItem(world.getTileEntity(plot.add(2, 1, 2))
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null),
            new ItemStack(Items.IRON_INGOT, 64), false);
        IBlockState vault = world.getBlockState(middle);
        expect(failures, "comparator level",
            vault.getBlock().getComparatorInputOverride(vault, world, middle), 1);

        ItemStack chutes = new ItemStack(AllBlocks.CHUTE.get(), 2);
        player.setHeldItem(EnumHand.MAIN_HAND, chutes);
        chutes.onItemUse(player, world, plot.add(10, 1, 2), EnumHand.MAIN_HAND, EnumFacing.EAST,
            0.5F, 0.5F, 0.5F);
        IBlockState slope = world.getBlockState(plot.add(11, 2, 2));
        expect(failures, "chute continued diagonally", slope.getBlock() == AllBlocks.CHUTE.get()
            && slope.getValue(ChuteBlock.FACING) == EnumFacing.EAST, true);

        BlockPos lone = plot.add(14, 1, 2);
        player.setHeldItem(EnumHand.MAIN_HAND,
            new ItemStack(AllBlocks.INDUSTRIAL_IRON_BLOCK.get()));
        IBlockState chute = world.getBlockState(lone);
        chute.getBlock().onBlockActivated(world, lone, chute, player, EnumHand.MAIN_HAND,
            EnumFacing.NORTH, 0.5F, 0.5F, 0.5F);
        expect(failures, "chute cased", world.getBlockState(lone).getValue(ChuteBlock.SHAPE),
            ChuteBlock.Shape.ENCASED);

        ChuteBlock block = (ChuteBlock) AllBlocks.CHUTE.get();
        for (IBlockState state : block.getBlockState().getValidStates()) {
            if (state.getValue(ChuteBlock.SHAPE) != ChuteBlock.Shape.WINDOW
                || state.getValue(ChuteBlock.FACING) == EnumFacing.DOWN) {
                expect(failures, "chute metadata",
                    block.getStateFromMeta(block.getMetaFromState(state)), state);
            }
        }
    }

    private static void expect(List<String> failures, String what, Object actual, Object wanted) {
        if (!Objects.equals(actual, wanted)) {
            failures.add(what + ": " + actual + ", not " + wanted);
        }
    }
}
