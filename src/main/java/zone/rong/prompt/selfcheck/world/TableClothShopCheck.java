/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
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
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.packager.PackagerBlock;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlock;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlockEntity;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerInteractionHandler;
import zone.rong.prompt.content.logistics.tableCloth.ShoppingList;
import zone.rong.prompt.content.logistics.tableCloth.ShoppingListItem;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlockEntity;
import zone.rong.prompt.content.logistics.tableCloth.TableClothBlockItem;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A shop selling 16 iron for a diamond, bought from twice and paid at the stock keeper. */
public final class TableClothShopCheck implements WorldCheck {

    private static final GameProfile PROFILE =
        new GameProfile(UUID.fromString("2b9b8f4e-6a57-4f43-9d0d-0f1d6a4b7c21"), "shopper");

    private final UUID network = UUID.randomUUID();

    @Override
    public void build(WorldServer world, BlockPos plot) {
        BlockPos chest = plot.add(2, 1, 2);
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        world.setBlockState(chest.up(), AllBlocks.PACKAGER.getDefaultState()
            .withProperty(PackagerBlock.FACING, EnumFacing.UP));
        world.setBlockState(chest.up(2), AllBlocks.STOCK_LINK.getDefaultState()
            .withProperty(PackagerLinkBlock.FACING, EnumFacing.DOWN));
        ((PackagerLinkBlockEntity) world.getTileEntity(chest.up(2))).behaviour
            .setFrequency(this.network);
        world.getTileEntity(chest)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null)
            .insertItem(0, new ItemStack(Items.IRON_INGOT, 64), false);

        BlockPos ticker = plot.add(8, 1, 2);
        world.setBlockState(ticker, AllBlocks.STOCK_TICKER.getDefaultState());
        ((StockTickerBlockEntity) world.getTileEntity(ticker)).behaviour
            .setFrequency(this.network);
        world.setBlockState(ticker.east(), AllBlocks.BLAZE_BURNER.getDefaultState()
            .withProperty(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING));

        world.setBlockState(plot.add(12, 0, 2), Blocks.STONE.getDefaultState());
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos tickerPos = plot.add(8, 1, 2);
        BlockPos clothPos = plot.add(12, 1, 2);
        FakePlayer player = FakePlayerFactory.get(world, PROFILE);
        player.inventory.clear();

        ItemStack written = new ItemStack(AllBlocks.allTableCloths().iterator().next().get());
        TableClothBlockItem.program(written, tickerPos, world.provider.getDimension(),
            PackageOrderWithCrafts.simple(
                List.of(new BigItemStack(new ItemStack(Items.IRON_INGOT), 16))), "Base");
        world.setBlockState(clothPos,
            AllBlocks.allTableCloths().iterator().next().get().getDefaultState());
        world.getBlockState(clothPos).getBlock().onBlockPlacedBy(world, clothPos,
            world.getBlockState(clothPos), player, written);
        TableClothBlockEntity cloth = (TableClothBlockEntity) world.getTileEntity(clothPos);
        expect(failures, "cloth is a shop", cloth.isShop(), true);
        cloth.getPrice().setFilter(new ItemStack(Items.DIAMOND));

        cloth.use(player, EnumHand.MAIN_HAND);
        cloth.use(player, EnumHand.MAIN_HAND);
        ItemStack list = player.getHeldItemMainhand();
        expect(failures, "purchases on the list", purchases(list, clothPos), 2);

        player.inventory.setInventorySlotContents(9, new ItemStack(Items.DIAMOND, 3));
        StockTickerInteractionHandler.trade(player, world, tickerPos);
        StockTickerBlockEntity ticker = (StockTickerBlockEntity) world.getTileEntity(tickerPos);
        expect(failures, "diamonds paid", ticker.payments.getStackInSlot(0).getCount(), 2);
        expect(failures, "diamonds kept", player.inventory.getStackInSlot(9).getCount(), 1);
        expect(failures, "list used up", player.getHeldItemMainhand().isEmpty(), true);
        PackagerBlockEntity packager =
            (PackagerBlockEntity) world.getTileEntity(plot.add(2, 2, 2));
        expect(failures, "iron boxed", PackageItem.getContentsAsList(packager.heldBox).stream()
            .mapToInt(ItemStack::getCount).sum(), 32);

        for (int click = 0; click < 3; click++) {
            cloth.use(player, EnumHand.MAIN_HAND);
        }
        expect(failures, "purchases the stock allows",
            purchases(player.getHeldItemMainhand(), clothPos), 2);
    }

    private static int purchases(ItemStack stack, BlockPos cloth) {
        ShoppingList list = stack.getItem() instanceof ShoppingListItem
            ? ShoppingList.read(stack) : null;
        return list == null ? 0 : list.getPurchases(cloth);
    }

    private static void expect(List<String> failures, String what, Object found, Object wanted) {
        if (!Objects.equals(found, wanted)) {
            failures.add(what + ": " + found + " instead of " + wanted);
        }
    }
}
