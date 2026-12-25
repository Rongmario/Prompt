/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import com.mojang.authlib.GameProfile;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.BlockColored;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ClickType;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.logistics.box.PackageStyles;
import zone.rong.prompt.content.logistics.filter.FilterContainer;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.content.logistics.funnel.BeltFunnelBlock;
import zone.rong.prompt.content.redstone.link.IRedstoneLinkable;
import zone.rong.prompt.content.redstone.link.RedstoneLinkNetworkHandler;
import zone.rong.prompt.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import zone.rong.prompt.content.redstone.link.RedstoneLinkNetworkHandler.FrequencyPair;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * What a filter lets through, what clicking one gives back, and which items tune two links to the
 * same network.
 */
public final class FiltersCheck implements WorldCheck {

    private static final ItemStack RED_WOOL = wool(EnumDyeColor.RED);

    private static final ItemStack WHITE_WOOL = wool(EnumDyeColor.WHITE);

    @Override
    public void build(WorldServer world, BlockPos plot) {
        observe(world, plot.add(1, 0, 1), RED_WOOL, woolBlock(EnumDyeColor.RED));
        observe(world, plot.add(4, 0, 1), RED_WOOL, woolBlock(EnumDyeColor.WHITE));
        observe(world, plot.add(7, 0, 1), WHITE_WOOL, woolBlock(EnumDyeColor.RED));
        observe(world, plot.add(10, 0, 1), new ItemStack(Items.REDSTONE),
            Blocks.REDSTONE_WIRE.getDefaultState());

        world.setBlockState(plot.add(1, 0, 6), AllBlocks.SMART_CHUTE.getDefaultState());
        belt(world, plot.add(4, 0, 6), AllBlocks.BRASS_BELT_FUNNEL.getDefaultState());
        belt(world, plot.add(7, 0, 6), AllBlocks.ANDESITE_BELT_FUNNEL.getDefaultState());
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.checkObservers(world, plot, failures);
        this.checkGhosts(player(world, plot), failures);
        BlockPos chute = plot.add(1, 0, 6);
        this.checkMatching(filter(world, chute), failures);
        this.checkSwapping(player(world, plot), filter(world, chute), failures);
        this.checkBeltFunnel(world, plot.add(4, 1, 6), plot.add(7, 1, 6), failures);
        this.checkFrequencies(failures);
        this.checkRange(world, plot, failures);
    }

    private void checkObservers(WorldServer world, BlockPos plot, List<String> failures) {
        expect(failures, "an observer filtered to red wool, facing red wool, is powered", true,
            powered(world, plot.add(1, 0, 1)));
        expect(failures, "an observer filtered to red wool, facing white wool, is powered", false,
            powered(world, plot.add(4, 0, 1)));
        expect(failures, "an observer filtered to white wool, facing red wool, is powered", false,
            powered(world, plot.add(7, 0, 1)));
        expect(failures, "an observer filtered to redstone, facing redstone wire, is powered", true,
            powered(world, plot.add(10, 0, 1)));
    }

    private void checkGhosts(FakePlayer player, List<String> failures) {
        player.setHeldItem(EnumHand.MAIN_HAND, list(new ItemStack(Items.DIAMOND)));
        FilterContainer container = new FilterContainer(player.inventory, EnumHand.MAIN_HAND);

        player.inventory.setItemStack(new ItemStack(Items.DIAMOND));
        container.slotClick(FilterItem.SLOTS, 0, ClickType.PICKUP_ALL, player);
        expect(failures, "diamonds carried after gathering over a filter", 1,
            player.inventory.getItemStack().getCount());
        expect(failures, "a filter's ghost outlives gathering", true,
            container.getSlot(0).getHasStack());

        player.inventory.setInventorySlotContents(20, new ItemStack(Items.DIAMOND, 5));
        container.slotClick(FilterItem.SLOTS, 0, ClickType.PICKUP_ALL, player);
        expect(failures, "diamonds carried after gathering the player's own", 6,
            player.inventory.getItemStack().getCount());

        // Emptied again, the filter is as good as new.
        player.inventory.setItemStack(ItemStack.EMPTY);
        container.slotClick(0, 0, ClickType.PICKUP, player);
        expect(failures, "an emptied filter still carries data", false,
            player.getHeldItemMainhand().hasTagCompound());
    }

    private void checkMatching(FilteringBehaviour slot, List<String> failures) {
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        ItemStack worn = new ItemStack(Items.IRON_PICKAXE, 1, 40);
        ItemStack diamond = new ItemStack(Items.DIAMOND);
        ItemStack coal = new ItemStack(Items.COAL);
        ItemStack charcoal = new ItemStack(Items.COAL, 1, 1);

        accepts(failures, "a pickaxe", slot, pickaxe, worn, true);
        accepts(failures, "a worn pickaxe", slot, worn, pickaxe, true);
        accepts(failures, "red wool", slot, RED_WOOL, WHITE_WOOL, false);
        accepts(failures, "coal", slot, coal, charcoal, false);

        accepts(failures, "a list of a pickaxe", slot, list(pickaxe), worn, true);
        ItemStack strict = list(pickaxe);
        FilterItem.setRespectNbt(strict, true);
        accepts(failures, "a list of a pickaxe matching data", slot, strict, worn, false);
        accepts(failures, "a list of a pickaxe matching data", slot, strict, pickaxe, true);
        accepts(failures, "a list of red wool", slot, list(RED_WOOL), RED_WOOL, true);
        accepts(failures, "a list of red wool", slot, list(RED_WOOL), WHITE_WOOL, false);

        ItemStack nested = list(coal, list(diamond));
        accepts(failures, "a list holding a list of diamonds", slot, nested, diamond, true);
        accepts(failures, "a list holding a list of diamonds", slot, nested, coal, true);
        accepts(failures, "a list holding a list of diamonds", slot, nested, charcoal, false);
        ItemStack denyDiamond = list(diamond);
        FilterItem.setBlacklist(denyDiamond, true);
        accepts(failures, "a list holding a deny list", slot, list(denyDiamond), diamond, false);
        accepts(failures, "a list holding a deny list", slot, list(denyDiamond), coal, true);
        ItemStack denyNested = list(list(diamond));
        FilterItem.setBlacklist(denyNested, true);
        accepts(failures, "a deny list holding a list", slot, denyNested, diamond, false);

        ItemStack unset = new ItemStack(AllItems.FILTER.get());
        accepts(failures, "a filter nobody set up", slot, unset, unset.copy(), true);
        accepts(failures, "a filter nobody set up", slot, unset, diamond, false);
        accepts(failures, "a cardboard box", slot, new ItemStack(PackageStyles.ALL_BOXES.get(0)),
            new ItemStack(PackageStyles.ALL_BOXES.get(1)), true);
    }

    private static void accepts(List<String> failures, String what, FilteringBehaviour slot,
                                ItemStack filter, ItemStack stack, boolean expected) {
        slot.setFilter(filter);
        expect(failures, what + " accepts " + stack.getDisplayName() + " at damage "
            + stack.getMetadata(), expected, slot.test(stack));
    }

    private void checkSwapping(FakePlayer player, FilteringBehaviour slot, List<String> failures) {
        slot.setFilter(list(new ItemStack(Items.DIAMOND)));
        player.setHeldItem(EnumHand.MAIN_HAND, list(new ItemStack(Items.COAL)));
        slot.handleInteraction(player, EnumHand.MAIN_HAND);
        expect(failures, "filters with the player after a swap", 1, filters(player));
        expect(failures, "the swapped in filter accepts coal", true,
            slot.test(new ItemStack(Items.COAL)));

        player.inventory.clear();
        slot.withPredicate(FilterItem::isFilter);
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Blocks.DIRT));
        slot.handleInteraction(player, EnumHand.MAIN_HAND);
        expect(failures, "filters given back for a refused click", 0, filters(player));
        expect(failures, "a refused click leaves the filter in its slot", true,
            FilterItem.isFilter(slot.getFilter()));

        player.inventory.clear();
        slot.handleInteraction(player, EnumHand.MAIN_HAND);
        expect(failures, "filters given back to an empty hand", 1, filters(player));
        expect(failures, "the slot is empty afterwards", true, slot.isEmpty());
    }

    private void checkBeltFunnel(WorldServer world, BlockPos brass, BlockPos andesite,
                                 List<String> failures) {
        FakePlayer player = player(world, brass);
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.DIAMOND));
        expect(failures, "a click on a brass belt funnel is used", true, click(world, brass, player));
        expect(failures, "a clicked brass belt funnel is filtered to diamonds", true,
            filter(world, brass).getFilter().getItem() == Items.DIAMOND);
        expect(failures, "a click on an andesite belt funnel is used", false,
            click(world, andesite, player));
    }

    private void checkFrequencies(List<String> failures) {
        same(failures, "two pickaxes, one worn", new ItemStack(Items.IRON_PICKAXE),
            new ItemStack(Items.IRON_PICKAXE, 1, 40), true);
        same(failures, "red and white wool", RED_WOOL, WHITE_WOOL, false);
        same(failures, "red and blue caps", cap(0xFF0000, 0), cap(0x0000FF, 0), false);
        same(failures, "a red cap and an undyed one", cap(0xFF0000, 0),
            new ItemStack(Items.LEATHER_HELMET), false);
        same(failures, "two red caps, one worn", cap(0xFF0000, 0), cap(0xFF0000, 9), true);
    }

    private static void same(List<String> failures, String what, ItemStack first, ItemStack second,
                             boolean expected) {
        expect(failures, what + " tune to one frequency", expected,
            Frequency.of(first).equals(Frequency.of(second)));
    }

    private void checkRange(WorldServer world, BlockPos pos, List<String> failures) {
        FrequencyPair key = new FrequencyPair(Frequency.of(new ItemStack(Items.TOTEM_OF_UNDYING)),
            Frequency.of(new ItemStack(Items.CHORUS_FRUIT)));
        TestLink transmitter = new TestLink(key, pos, false);
        TestLink near = new TestLink(key, pos.east(255), true);
        TestLink far = new TestLink(key, pos.east(256), true);
        List<TestLink> links = List.of(near, far, transmitter);
        links.forEach(link -> RedstoneLinkNetworkHandler.addToNetwork(world, link));
        expect(failures, "signal 255 blocks from a link", 15, near.received);
        expect(failures, "signal 256 blocks from a link", 0, far.received);
        links.forEach(link -> RedstoneLinkNetworkHandler.removeFromNetwork(world, link));
    }

    private static void observe(WorldServer world, BlockPos pos, ItemStack filter,
                                IBlockState target) {
        world.setBlockState(pos.south(), target);
        world.setBlockState(pos, AllBlocks.CONTENT_OBSERVER.getDefaultState()
            .withProperty(SmartObserverBlock.FACING, EnumFacing.SOUTH));
        filter(world, pos).setFilter(filter);
    }

    private static void belt(WorldServer world, BlockPos pos, IBlockState funnel) {
        world.setBlockState(pos, AllBlocks.DEPOT.getDefaultState());
        world.setBlockState(pos.up(),
            funnel.withProperty(BeltFunnelBlock.SHAPE, BeltFunnelBlock.Shape.PULLING));
    }

    private static boolean click(WorldServer world, BlockPos pos, FakePlayer player) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BeltFunnelBlock)) {
            throw new IllegalStateException("no belt funnel at " + pos + " but " + state);
        }
        return state.getBlock().onBlockActivated(world, pos, state, player, EnumHand.MAIN_HAND,
            EnumFacing.NORTH, 0.5F, 0.5F, 0);
    }

    private static boolean powered(WorldServer world, BlockPos pos) {
        return world.getBlockState(pos).getValue(SmartObserverBlock.POWERED);
    }

    private static FilteringBehaviour filter(WorldServer world, BlockPos pos) {
        return BlockEntityBehaviour.get(world, pos, FilteringBehaviour.TYPE);
    }

    private static int filters(FakePlayer player) {
        return (int) player.inventory.mainInventory.stream().filter(FilterItem::isFilter).count();
    }

    private static ItemStack list(ItemStack... items) {
        ItemStack filter = new ItemStack(AllItems.FILTER.get());
        FilterItem.setItems(filter, Arrays.asList(items));
        return filter;
    }

    private static ItemStack cap(int color, int damage) {
        ItemStack cap = new ItemStack(Items.LEATHER_HELMET, 1, damage);
        Items.LEATHER_HELMET.setColor(cap, color);
        return cap;
    }

    private static ItemStack wool(EnumDyeColor color) {
        return new ItemStack(Blocks.WOOL, 1, color.getMetadata());
    }

    private static IBlockState woolBlock(EnumDyeColor color) {
        return Blocks.WOOL.getDefaultState().withProperty(BlockColored.COLOR, color);
    }

    private static FakePlayer player(WorldServer world, BlockPos pos) {
        FakePlayer player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "[Prompt check]"));
        player.setPosition(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
        player.capabilities.isCreativeMode = false;
        return player;
    }

    private static void expect(List<String> failures, String what, Object expected, Object found) {
        if (!expected.equals(found)) {
            failures.add(what + ": expected " + expected + ", found " + found);
        }
    }

    private static final class TestLink implements IRedstoneLinkable {

        private final FrequencyPair key;

        private final BlockPos pos;

        private final boolean listening;

        private int received;

        private TestLink(FrequencyPair key, BlockPos pos, boolean listening) {
            this.key = key;
            this.pos = pos;
            this.listening = listening;
        }

        @Override
        public FrequencyPair getNetworkKey() {
            return this.key;
        }

        @Override
        public BlockPos getLocation() {
            return this.pos;
        }

        @Override
        public int getTransmittedStrength() {
            return this.listening ? 0 : 15;
        }

        @Override
        public boolean isListening() {
            return this.listening;
        }

        @Override
        public void setReceivedStrength(int power) {
            this.received = power;
        }

        @Override
        public boolean isAlive() {
            return true;
        }
    }
}
