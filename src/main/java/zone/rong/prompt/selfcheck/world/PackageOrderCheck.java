/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.selfcheck.world;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.content.logistics.itemHatch.ItemHatchBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import java.util.ArrayList;
import zone.rong.prompt.content.logistics.stockTicker.CraftableBigItemStack;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.logistics.stockTicker.StockKeeperCategoryContainer;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;
import java.util.Objects;
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBlockItem;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.content.logistics.filter.FilterItemStack;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.kinetics.crafter.ConnectedInput;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.box.PackageEntity;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.packager.PackagerBlock;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packager.repackager.PackageRepackageHelper;
import zone.rong.prompt.content.logistics.packagerLink.GlobalLogisticsManager;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsNetwork;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlock;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlockEntity;
import zone.rong.prompt.content.logistics.packagerLink.RequestPromise;
import zone.rong.prompt.content.logistics.packagerLink.RequestPromiseQueue;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Orders split over several packagers, put back together, and unpacked. */
public final class PackageOrderCheck implements WorldCheck {

    private static final GameProfile PROFILE =
        new GameProfile(UUID.fromString("7f1c0b52-9d2e-4d0c-8a0e-5b7a2c9e4d13"), "packer");

    private final UUID network = UUID.randomUUID();

    @Override
    public void build(WorldServer world, BlockPos plot) {
        for (BlockPos chest : new BlockPos[] { plot.add(2, 1, 2), plot.add(4, 1, 2) }) {
            world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            world.setBlockState(chest.up(), AllBlocks.PACKAGER.getDefaultState()
                .withProperty(PackagerBlock.FACING, EnumFacing.UP));
            world.setBlockState(chest.up(2), AllBlocks.STOCK_LINK.getDefaultState()
                .withProperty(PackagerLinkBlock.FACING, EnumFacing.DOWN));
            ((PackagerLinkBlockEntity) world.getTileEntity(chest.up(2))).behaviour
                .setFrequency(this.network);
        }
        items(world, plot.add(2, 1, 2)).insertItem(0, new ItemStack(Items.IRON_INGOT, 64), false);
        items(world, plot.add(4, 1, 2)).insertItem(0, new ItemStack(Items.IRON_INGOT, 64), false);

        // A crafter pair with a packager on its west side
        BlockPos crafter = plot.add(8, 1, 2);
        world.setBlockState(crafter, AllBlocks.MECHANICAL_CRAFTER.getDefaultState());
        world.setBlockState(crafter.east(), AllBlocks.MECHANICAL_CRAFTER.getDefaultState());
        ConnectedInput.toggleConnection(world, crafter, crafter.east());
        world.setBlockState(crafter.west(), AllBlocks.PACKAGER.getDefaultState()
            .withProperty(PackagerBlock.FACING, EnumFacing.WEST));

        world.setBlockState(plot.add(2, 0, 8), Blocks.STONE.getDefaultState());
        world.setBlockState(plot.add(16, 1, 9), Blocks.CHEST.getDefaultState());
        world.setBlockState(plot.add(16, 1, 8), AllBlocks.ITEM_HATCH.getDefaultState()
            .withProperty(ItemHatchBlock.FACING, EnumFacing.SOUTH));
        world.setBlockState(plot.add(12, 1, 8), AllBlocks.STOCK_TICKER.getDefaultState());
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.readOrder(world, plot, failures);
        readCrafter(world, plot.add(8, 1, 2), failures);
        readHandling(world, plot.add(2, 1, 8), failures);
        readPromises(failures);
        readPackageFilter(failures);
        this.readLock(world, failures);
        readRecipeOrder(failures);
        readHatch(world, plot.add(16, 1, 8), failures);
        readCategories(world, plot.add(12, 1, 8), failures);
    }

    /** Pistons, ordered by recipe from a stock that is short of iron for more than eight. */
    private static void readRecipeOrder(List<String> failures) {
        List<ItemStack> planks = List.of(new ItemStack(Blocks.PLANKS));
        List<ItemStack> cobble = List.of(new ItemStack(Blocks.COBBLESTONE));
        CraftableBigItemStack piston = new CraftableBigItemStack(new ItemStack(Blocks.PISTON),
            List.of(planks, planks, planks, cobble, List.of(new ItemStack(Items.IRON_INGOT)),
                cobble, cobble, List.of(new ItemStack(Items.REDSTONE)), cobble));
        List<BigItemStack> stock = List.of(
            new BigItemStack(new ItemStack(Blocks.PLANKS), 64),
            new BigItemStack(new ItemStack(Blocks.COBBLESTONE), 64),
            new BigItemStack(new ItemStack(Items.IRON_INGOT), 8),
            new BigItemStack(new ItemStack(Items.REDSTONE), 64));
        List<BigItemStack> order = new ArrayList<>();
        List<BigItemStack> recipes = new ArrayList<>(List.of(piston));
        for (int craft = 0; craft < 10; craft++) {
            piston.addCraft(order, stock, 9);
        }
        expect(failures, "pistons the stock allows", piston.count, 8);
        PackageOrderWithCrafts sent = CraftableBigItemStack.toOrder(recipes, order);
        expect(failures, "ingredients ordered",
            sent.stacks().stream().mapToInt(entry -> entry.count).sum(), 72);
        expect(failures, "crafts sent",
            sent.crafts().stream().mapToInt(PackageOrderWithCrafts.CraftingEntry::count).sum(), 8);
        piston.removeCraft(order);
        expect(failures, "ingredients after taking one back",
            order.stream().mapToInt(entry -> entry.count).sum(), 63);
        order.add(new BigItemStack(new ItemStack(Items.DIAMOND), 1));
        expect(failures, "patterns sent with an extra item on the order",
            CraftableBigItemStack.toOrder(recipes, order).crafts().size(), 0);
    }

    private static void readHatch(WorldServer world, BlockPos pos, List<String> failures) {
        FilteringBehaviour filtering =
            BlockEntityBehaviour.get(world, pos, FilteringBehaviour.TYPE);
        IBlockState state = world.getBlockState(pos);
        Vec3d eyes = new Vec3d(pos.getX() + 0.5, pos.getY() + 0.45, pos.getZ() - 1);
        RayTraceResult look =
            state.collisionRayTrace(world, pos, eyes, eyes.add(0, -0.1, 3));
        expect(failures, "hatch filter under the crosshair", look != null
            && filtering.testHit(filtering, look.hitVec, look.sideHit), true);

        filtering.setFilter(new ItemStack(Items.IRON_INGOT));
        FakePlayer player = FakePlayerFactory.get(world, PROFILE);
        player.inventory.clear();
        player.inventory.setInventorySlotContents(9, new ItemStack(Items.IRON_INGOT, 5));
        player.inventory.setInventorySlotContents(10, new ItemStack(Items.DIAMOND, 2));
        player.setSneaking(true);
        state.getBlock().onBlockActivated(world, pos, state, player, EnumHand.MAIN_HAND,
            EnumFacing.NORTH, 0.5F, 0.5F, 0.5F);
        player.setSneaking(false);
        expect(failures, "iron posted through the hatch",
            items(world, pos.south()).getStackInSlot(0).getCount(), 5);
        expect(failures, "diamonds left behind",
            player.inventory.getStackInSlot(10).getCount(), 2);
    }

    private static void readCategories(WorldServer world, BlockPos pos, List<String> failures) {
        StockTickerBlockEntity ticker = (StockTickerBlockEntity) world.getTileEntity(pos);
        FakePlayer player = FakePlayerFactory.get(world, PROFILE);
        player.inventory.clear();
        StockKeeperCategoryContainer menu = new StockKeeperCategoryContainer(player, ticker);

        menu.startEditing(-1);
        menu.slot.setStackInSlot(0, new ItemStack(AllItems.FILTER.get()));
        menu.finishEditing("Metals");
        menu.startEditing(-1);
        menu.slot.setStackInSlot(0, new ItemStack(AllItems.PACKAGE_FILTER.get()));
        menu.finishEditing("");
        expect(failures, "categories added", ticker.getCategories().size(), 2);
        menu.move(1, 0);
        ticker.setHiddenCategories(player.getUniqueID(), List.of(1, -1));

        StockTickerBlockEntity loaded = new StockTickerBlockEntity();
        loaded.setWorld(world);
        loaded.readFromNBT(ticker.writeToNBT(new NBTTagCompound()));
        expect(failures, "second category after moving and reloading",
            loaded.getCategories().get(1).getDisplayName(), "Metals");
        expect(failures, "folded categories after reloading",
            loaded.getHiddenCategories(player.getUniqueID()), List.of(1, -1));

        menu.delete(0);
        expect(failures, "filter handed back", player.inventory.clearMatchingItems(
            AllItems.PACKAGE_FILTER.get(), -1, -1, null), 1);
        menu.startEditing(0);
        expect(failures, "filter in the editor's slot",
            menu.slot.getStackInSlot(0).getDisplayName(), "Metals");
        menu.onContainerClosed(player);
        expect(failures, "category after closing mid-edit",
            ticker.getCategories().get(0).getDisplayName(), "Metals");
    }

    private void readLock(WorldServer world, List<String> failures) {
        LogisticsNetwork saved = GlobalLogisticsManager.get(this.network);
        FakePlayer stranger = FakePlayerFactory.get(world, PROFILE);
        ItemStack held = new ItemStack(AllBlocks.STOCK_LINK.get());
        saved.owner = UUID.randomUUID();
        saved.locked = true;
        LogisticallyLinkedBlockItem.tune(held, this.network, stranger);
        expect(failures, "a stranger tuning to a locked network",
            LogisticallyLinkedBlockItem.getFrequency(held), null);
        saved.locked = false;
        LogisticallyLinkedBlockItem.tune(held, this.network, stranger);
        expect(failures, "a stranger tuning to an open network",
            LogisticallyLinkedBlockItem.getFrequency(held), this.network);
    }

    private void readOrder(WorldServer world, BlockPos plot, List<String> failures) {
        LogisticsNetwork saved = GlobalLogisticsManager.get(this.network);
        expect(failures, "links the network remembers",
            saved == null ? 0 : saved.totalLinks.size(), 2);
        if (saved != null) {
            expect(failures, "links after saving and loading",
                LogisticsNetwork.read(saved.write()).totalLinks, saved.totalLinks);
        }

        PackagerBlockEntity first = (PackagerBlockEntity) world.getTileEntity(plot.add(2, 2, 2));
        PackagerBlockEntity second = (PackagerBlockEntity) world.getTileEntity(plot.add(4, 2, 2));
        first.activate();
        expect(failures, "box from a pulse on a linked packager", first.heldBox.isEmpty(), true);

        LogisticsManager.broadcastPackageRequest(this.network, LogisticsManager.RequestType.PLAYER,
            PackageOrderWithCrafts.simple(
                List.of(new BigItemStack(new ItemStack(Items.IRON_INGOT), 100))), "Base");
        ItemStack one = first.heldBox;
        ItemStack two = second.heldBox;
        expect(failures, "both packagers sent a box", !one.isEmpty() && !two.isEmpty(), true);
        expect(failures, "shared order id",
            PackageItem.getOrderId(one), PackageItem.getOrderId(two));
        expect(failures, "final links",
            (PackageItem.isFinalLink(one) ? 1 : 0) + (PackageItem.isFinalLink(two) ? 1 : 0), 1);
        expect(failures, "link indices",
            PackageItem.getLinkIndex(one) + PackageItem.getLinkIndex(two), 1);

        PackageRepackageHelper helper = new PackageRepackageHelper();
        expect(failures, "order after one box", helper.addPackageFragment(one), -1);
        int id = helper.addPackageFragment(two);
        expect(failures, "order after both boxes", id, PackageItem.getOrderId(one));
        if (id == -1) {
            return;
        }
        List<BigItemStack> merged = helper.repack(id, world.rand);
        expect(failures, "boxes after repacking", merged.size(), 1);
        expect(failures, "iron in the repacked box", PackageItem.getContentsAsList(
            merged.get(0).stack).stream().mapToInt(ItemStack::getCount).sum(), 100);
        expect(failures, "address kept", PackageItem.getAddress(merged.get(0).stack), "Base");
    }

    private static void readCrafter(WorldServer world, BlockPos crafter, List<String> failures) {
        ItemStack box = PackageItem.containing(List.of(new ItemStack(Blocks.PLANKS, 2)));
        ItemStack plank = new ItemStack(Blocks.PLANKS);
        PackageItem.setOrder(box, 5, 0, true, 0, true, PackageOrderWithCrafts.singleRecipe(
            List.of(new BigItemStack(plank), new BigItemStack(plank))));
        PackagerBlockEntity packager =
            (PackagerBlockEntity) world.getTileEntity(crafter.west());
        expect(failures, "box unpacked into crafters", packager.unwrapBox(box, false), true);
        IItemHandler grid = items(world, crafter);
        expect(failures, "planks in each crafter",
            grid.getStackInSlot(0).getCount() * 10 + grid.getStackInSlot(1).getCount(), 11);
    }

    private static void readHandling(WorldServer world, BlockPos pos, List<String> failures) {
        FakePlayer player = FakePlayerFactory.get(world, PROFILE);
        player.setPosition(pos.getX() + 2.5, pos.getY(), pos.getZ() + 0.5);
        player.inventory.clear();
        ItemStack box = PackageItem.containing(List.of(new ItemStack(Items.DIAMOND, 3)));
        player.setHeldItem(EnumHand.MAIN_HAND, box.copy());
        box.getItem().onItemUse(player, world, pos.down(), EnumHand.MAIN_HAND, EnumFacing.UP,
            0.5F, 1, 0.5F);
        List<PackageEntity> placed =
            world.getEntitiesWithinAABB(PackageEntity.class, new AxisAlignedBB(pos).grow(0.5));
        expect(failures, "box set down", placed.size(), 1);
        placed.forEach(PackageEntity::setDead);

        player.setHeldItem(EnumHand.MAIN_HAND, box.copy());
        player.setSneaking(true);
        box.getItem().onItemRightClick(world, player, EnumHand.MAIN_HAND);
        player.setSneaking(false);
        expect(failures, "diamonds from an opened box",
            player.inventory.clearMatchingItems(Items.DIAMOND, -1, -1, null), 3);
    }

    private static void readPromises(List<String> failures) {
        RequestPromiseQueue queue = new RequestPromiseQueue(() -> {});
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        queue.add(new RequestPromise(new BigItemStack(iron.copy(), 10)));
        queue.itemEnteredSystem(iron, 4);
        RequestPromiseQueue loaded = new RequestPromiseQueue(() -> {});
        loaded.read(queue.write());
        expect(failures, "promised after part arrived",
            loaded.getTotalPromisedAndRemoveExpired(iron, -1), 6);
        loaded.tick();
        expect(failures, "promised after expiry",
            loaded.getTotalPromisedAndRemoveExpired(iron, 1), 0);
    }

    private static void readPackageFilter(List<String> failures) {
        ItemStack filter = new ItemStack(AllItems.PACKAGE_FILTER.get());
        FilterItem.setAddress(filter, "Base*");
        ItemStack box = PackageItem.containing(List.of(new ItemStack(Items.DIAMOND)));
        PackageItem.addAddress(box, "Base 1");
        FilterItemStack test = FilterItemStack.of(filter);
        expect(failures, "box for Base 1 let by", test.test(box), true);
        PackageItem.addAddress(box, "Mine 1");
        expect(failures, "box for Mine 1 let by", test.test(box), false);
        expect(failures, "loose item let by", test.test(new ItemStack(Items.DIAMOND)), false);
    }

    private static IItemHandler items(WorldServer world, BlockPos pos) {
        return world.getTileEntity(pos)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
    }

    private static void expect(List<String> failures, String what, Object found, Object wanted) {
        if (!Objects.equals(found, wanted)) {
            failures.add(what + ": " + found + " instead of " + wanted);
        }
    }
}
