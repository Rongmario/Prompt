/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterBlockItem;
import zone.rong.prompt.content.logistics.redstoneRequester.RedstoneRequesterBlockEntity;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.actors.seat.SeatBlock;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.packager.PackagerBlock;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlock;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlockEntity;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderRequestPacket;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerInteractionHandler;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A ticker with a seated villager as its keeper, taking an order as the screen sends it. */
public final class StockKeeperCheck implements WorldCheck {

    private static final GameProfile PROFILE =
        new GameProfile(UUID.fromString("0b6e2f4a-6f0e-4f37-9f55-1c6f0c2d8a41"), "shopper");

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
        items(world, chest).insertItem(0, new ItemStack(Items.IRON_INGOT, 64), false);
        items(world, chest).insertItem(1, new ItemStack(Items.IRON_INGOT, 64), false);
        items(world, chest).insertItem(2, new ItemStack(Items.GOLD_INGOT, 8), false);

        BlockPos ticker = plot.add(8, 1, 4);
        world.setBlockState(ticker, AllBlocks.STOCK_TICKER.getDefaultState());
        ((StockTickerBlockEntity) world.getTileEntity(ticker)).behaviour
            .setFrequency(this.network);
        BlockPos seat = ticker.east();
        world.setBlockState(seat.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(seat, AllBlocks.seat(EnumDyeColor.WHITE).getDefaultState());
        EntityVillager villager = new EntityVillager(world);
        villager.setPosition(seat.getX() + 0.5, seat.getY(), seat.getZ() + 0.5);
        world.spawnEntity(villager);
        SeatBlock.sitDown(world, seat, villager);

        BlockPos requester = plot.add(12, 1, 4);
        world.setBlockState(requester, AllBlocks.REDSTONE_REQUESTER.getDefaultState());
        ((RedstoneRequesterBlockEntity) world.getTileEntity(requester)).behaviour
            .setFrequency(this.network);
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos pos = plot.add(8, 1, 4);
        StockTickerBlockEntity ticker = (StockTickerBlockEntity) world.getTileEntity(pos);
        expect(failures, "keeper beside the ticker", ticker.isKeeperPresent(), true);
        List<EntityVillager> villagers = world.getEntitiesWithinAABB(EntityVillager.class,
            new AxisAlignedBB(pos.east()).grow(1));
        expect(failures, "ticker the villager works at", String.valueOf(villagers.isEmpty() ? null
            : StockTickerInteractionHandler.getStockTickerPosition(villagers.get(0))),
            pos.toString());

        ticker.receiveStock(List.of(new BigItemStack(new ItemStack(Items.IRON_INGOT), 3)), false);
        expect(failures, "stock list before its last part", ticker.getClientStock() == null, true);
        ticker.receiveStock(List.of(), true);
        expect(failures, "stacks in the finished list", ticker.getClientStock().size(), 1);

        FakePlayer player = FakePlayerFactory.get(world, PROFILE);
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 1.5);
        PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
        new PackageOrderRequestPacket(pos, PackageOrderWithCrafts.simple(List.of(
            new BigItemStack(new ItemStack(Items.IRON_INGOT), 100),
            new BigItemStack(new ItemStack(Items.GOLD_INGOT), 5))), "Shop", false).write(buffer);
        PackageOrderRequestPacket packet = new PackageOrderRequestPacket();
        packet.read(buffer);
        packet.handle(player);

        expect(failures, "address the ticker remembers", ticker.getPreviouslyUsedAddress(), "Shop");
        PackagerBlockEntity packager = (PackagerBlockEntity) world.getTileEntity(plot.add(2, 2, 2));
        List<ItemStack> boxes = new ArrayList<>();
        boxes.add(packager.heldBox);
        packager.queuedExitingPackages.forEach(queued -> boxes.add(queued.stack));
        int iron = 0;
        int gold = 0;
        for (ItemStack box : boxes) {
            for (ItemStack stack : PackageItem.getContentsAsList(box)) {
                iron += stack.getItem() == Items.IRON_INGOT ? stack.getCount() : 0;
                gold += stack.getItem() == Items.GOLD_INGOT ? stack.getCount() : 0;
            }
        }
        expect(failures, "iron boxed for the order", iron, 100);
        expect(failures, "gold boxed for the order", gold, 5);
        this.readRequester(world, plot.add(12, 1, 4), failures);
    }

    private void readRequester(WorldServer world, BlockPos pos, List<String> failures) {
        RedstoneRequesterBlockEntity requester =
            (RedstoneRequesterBlockEntity) world.getTileEntity(pos);
        ItemStack item = new ItemStack(AllBlocks.REDSTONE_REQUESTER.asItem());
        RedstoneRequesterBlockItem.program(item, this.network, PackageOrderWithCrafts.simple(
            List.of(new BigItemStack(new ItemStack(Items.GOLD_INGOT), 40))), "Home");
        RedstoneRequesterBlockItem.load(item, requester);
        expect(failures, "amount written onto the requester", requester.getAmount(0), 40);
        expect(failures, "address written onto the requester", requester.getAddress(), "Home");

        requester.triggerRequest();
        expect(failures, "short order sent whole", requester.lastRequestSucceeded, false);
        requester.configure("Home", true, List.of(40));
        requester.triggerRequest();
        expect(failures, "short order sent in part", requester.lastRequestSucceeded, true);

        NBTTagCompound saved = requester.writeToNBT(new NBTTagCompound());
        requester.setStack(0, ItemStack.EMPTY);
        requester.readFromNBT(saved);
        expect(failures, "order after saving and loading",
            requester.getOrder().stacks().size() * requester.getAmount(0), 40);
    }

    private static IItemHandler items(WorldServer world, BlockPos pos) {
        return world.getTileEntity(pos)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
    }

    private static void expect(List<String> failures, String what, Object found, Object wanted) {
        if (!found.equals(wanted)) {
            failures.add(what + ": " + found + " instead of " + wanted);
        }
    }
}
