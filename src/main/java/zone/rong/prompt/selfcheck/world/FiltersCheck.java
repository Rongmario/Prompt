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
import net.minecraft.init.Enchantments;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.logistics.filter.AbstractFilterContainer;
import zone.rong.prompt.content.logistics.filter.FilterItemStack;
import zone.rong.prompt.content.logistics.filter.FilterScreenPacket;
import zone.rong.prompt.content.logistics.filter.attribute.AttributeMode;
import zone.rong.prompt.content.logistics.filter.attribute.ItemAttribute;
import zone.rong.prompt.content.logistics.filter.attribute.ItemAttributeType;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.ForgeHooks;
import zone.rong.prompt.content.logistics.funnel.FunnelBlock;
import zone.rong.prompt.content.logistics.funnel.AbstractFunnelBlock;
import net.minecraft.entity.player.EntityPlayer;
import zone.rong.prompt.content.logistics.funnel.FunnelBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettings;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueSettingsPacket;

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
        world.setBlockState(plot.add(10, 1, 7), Blocks.CHEST.getDefaultState());
        world.setBlockState(plot.add(10, 1, 6), AllBlocks.BRASS_FUNNEL.getDefaultState()
            .withProperty(FunnelBlock.FACING, EnumFacing.NORTH)
            .withProperty(FunnelBlock.EXTRACTING, true));
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.checkObservers(world, plot, failures);
        this.checkGhosts(player(world, plot), failures);
        BlockPos chute = plot.add(1, 0, 6);
        this.checkMatching(filter(world, chute), failures);
        this.checkSwapping(player(world, plot), filter(world, chute), failures);
        this.checkBeltFunnel(world, plot.add(4, 1, 6), plot.add(7, 1, 6), failures);
        this.checkAmount(world, plot.add(10, 1, 6), failures);
        this.checkAttributes(failures);
        this.checkAttributeMenu(player(world, plot), failures);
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
        slot.onShortInteract(player, EnumHand.MAIN_HAND, EnumFacing.UP);
        expect(failures, "filters with the player after a swap", 1, filters(player));
        expect(failures, "the swapped in filter accepts coal", true,
            slot.test(new ItemStack(Items.COAL)));

        player.inventory.clear();
        slot.withPredicate(FilterItem::isFilter);
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Blocks.DIRT));
        slot.onShortInteract(player, EnumHand.MAIN_HAND, EnumFacing.UP);
        expect(failures, "filters given back for a refused click", 0, filters(player));
        expect(failures, "a refused click leaves the filter in its slot", true,
            FilterItem.isFilter(slot.getFilter()));

        player.inventory.clear();
        slot.onShortInteract(player, EnumHand.MAIN_HAND, EnumFacing.UP);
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

    private void checkAttributes(List<String> failures) {
        ItemStack stick = new ItemStack(Items.STICK);
        ItemStack sword = new ItemStack(Items.IRON_SWORD, 1, 200);
        sword.addEnchantment(Enchantments.SHARPNESS, 1);
        sword.setStackDisplayName("Sting");
        NBTTagCompound book = new NBTTagCompound();
        book.setString("author", "Bilbo");
        book.setInteger("generation", 1);
        ItemStack copy = new ItemStack(Items.WRITTEN_BOOK);
        copy.setTagCompound(book);
        ItemStack shulker = new ItemStack(Blocks.PURPLE_SHULKER_BOX);

        attribute(failures, ItemAttributeType.PLACEABLE, "", RED_WOOL, stick);
        attribute(failures, ItemAttributeType.CONSUMABLE, "", new ItemStack(Items.BREAD), stick);
        attribute(failures, ItemAttributeType.FLUID_CONTAINER, "",
            new ItemStack(Items.WATER_BUCKET), stick);
        attribute(failures, ItemAttributeType.ENCHANTED, "", sword, stick);
        attribute(failures, ItemAttributeType.MAX_ENCHANTED, "", enchanted(5), sword);
        attribute(failures, ItemAttributeType.RENAMED, "", sword, stick);
        attribute(failures, ItemAttributeType.DAMAGED, "", sword, stick);
        attribute(failures, ItemAttributeType.BADLY_DAMAGED, "", sword,
            new ItemStack(Items.IRON_SWORD, 1, 10));
        attribute(failures, ItemAttributeType.NOT_STACKABLE, "", sword, stick);
        attribute(failures, ItemAttributeType.EQUIPABLE, "",
            new ItemStack(Items.IRON_HELMET), stick);
        attribute(failures, ItemAttributeType.FURNACE_FUEL, "", new ItemStack(Items.COAL),
            new ItemStack(Items.DIAMOND));
        attribute(failures, ItemAttributeType.WASHABLE, "",
            new ItemStack(Blocks.WOOL, 1, 14), stick);
        attribute(failures, ItemAttributeType.HAUNTABLE, "", new ItemStack(Blocks.SAND), stick);
        attribute(failures, ItemAttributeType.CRUSHABLE, "", new ItemStack(Blocks.GRAVEL), stick);
        attribute(failures, ItemAttributeType.SMELTABLE, "", new ItemStack(Blocks.IRON_ORE), stick);
        attribute(failures, ItemAttributeType.IN_TAG, "plankWood",
            new ItemStack(Blocks.PLANKS), stick);
        attribute(failures, ItemAttributeType.IN_ITEM_GROUP, "buildingBlocks",
            new ItemStack(Blocks.STONE), stick);
        attribute(failures, ItemAttributeType.ADDED_BY, "prompt",
            AllBlocks.DEPOT.asStack(), stick);
        attribute(failures, ItemAttributeType.HAS_ENCHANT, "minecraft:sharpness", sword, stick);
        attribute(failures, ItemAttributeType.SHULKER_LEVEL, "empty", shulker, stick);
        attribute(failures, ItemAttributeType.COLOR, "red", RED_WOOL, WHITE_WOOL);
        attribute(failures, ItemAttributeType.HAS_FLUID, "water",
            new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.BUCKET));
        attribute(failures, ItemAttributeType.HAS_NAME, "Sting", sword, stick);
        attribute(failures, ItemAttributeType.BOOK_AUTHOR, "Bilbo", copy, stick);
        attribute(failures, ItemAttributeType.BOOK_COPY, "1", copy, stick);

        List<ItemAttribute.Entry> two = List.of(
            new ItemAttribute.Entry(new ItemAttribute(ItemAttributeType.DAMAGED, ""), false),
            new ItemAttribute.Entry(new ItemAttribute(ItemAttributeType.PLACEABLE, ""), true));
        ItemStack worn = new ItemStack(Items.IRON_SWORD, 1, 5);
        // The stick meets one of the two, the worn sword both, the wool neither.
        boolean[][] expected = { { true, true, false }, { false, true, false }, { false, false, true } };
        for (AttributeMode mode : AttributeMode.values()) {
            ItemStack filter = new ItemStack(AllItems.ATTRIBUTE_FILTER.get());
            FilterItem.setAttributes(filter, mode, two);
            FilterItemStack read = FilterItemStack.of(new ItemStack(filter.writeToNBT(new NBTTagCompound())));
            boolean[] found = { read.test(stick), read.test(worn), read.test(RED_WOOL) };
            expect(failures, mode + " of damaged and not placeable over stick, worn sword, wool",
                Arrays.toString(expected[mode.ordinal()]), Arrays.toString(found));
        }
    }

    private static void attribute(List<String> failures, ItemAttributeType type, String value,
                                  ItemStack has, ItemStack lacks) {
        ItemAttribute attribute = new ItemAttribute(type, value);
        expect(failures, type + " applies to " + has, true, attribute.appliesTo(has));
        expect(failures, type + " applies to " + lacks, false, attribute.appliesTo(lacks));
    }

    private static ItemStack enchanted(int level) {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.addEnchantment(Enchantments.SHARPNESS, level);
        return sword;
    }

    private void checkAttributeMenu(FakePlayer player, List<String> failures) {
        ItemStack filter = new ItemStack(AllItems.ATTRIBUTE_FILTER.get());
        player.setHeldItem(EnumHand.MAIN_HAND, filter);
        AbstractFilterContainer menu =
            AbstractFilterContainer.of(player.inventory, EnumHand.MAIN_HAND);

        menu.configure(FilterScreenPacket.Option.ADD,
            new ItemAttribute(ItemAttributeType.PLACEABLE, "").write());
        menu.configure(FilterScreenPacket.Option.ADD_INVERTED,
            new ItemAttribute(ItemAttributeType.PLACEABLE, "").write());
        expect(failures, "entries after adding one attribute twice", 1,
            FilterItem.getAttributes(filter).size());
        menu.configure(FilterScreenPacket.Option.CLEAR, new NBTTagCompound());
        expect(failures, "a cleared attribute filter carries data", false, filter.hasTagCompound());

        int held = menu.inventorySlots.size() - 9 + player.inventory.currentItem;
        menu.slotClick(held, 0, ClickType.PICKUP, player);
        menu.slotClick(menu.ghostSlots(), player.inventory.currentItem, ClickType.SWAP, player);
        expect(failures, "the open filter can be taken out of its slot", true,
            player.getHeldItemMainhand() == filter && player.inventory.getItemStack().isEmpty());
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

    /** A right click on the filter slot, as the server sees the client's two messages. */
    static boolean click(WorldServer world, BlockPos pos, EntityPlayer player) {
        IBlockState state = world.getBlockState(pos);
        EnumFacing facing = AbstractFunnelBlock.getFunnelFacing(state);
        if (facing == null) {
            throw new IllegalStateException("no funnel at " + pos + " but " + state);
        }
        FilteringBehaviour filtering = filter(world, pos);
        EnumFacing side = facing.getAxis().isVertical() ? EnumFacing.NORTH : facing;
        Vec3d slot = filtering.getSlotPositioning().getLocalOffset(state, side);
        boolean taken = ForgeHooks.onRightClickBlock(player, EnumHand.MAIN_HAND, pos, side,
            new Vec3d(pos).add(slot)).isCanceled();
        if (taken) {
            ValueSettingsPacket.click(pos, filtering.netId(), EnumHand.MAIN_HAND, side)
                .handle(player);
        }
        return taken;
    }

    /** A brass funnel set to exactly 16 moves stacks of 16 and waits below that. */
    private void checkAmount(WorldServer world, BlockPos pos, List<String> failures) {
        FunnelBlockEntity funnel = (FunnelBlockEntity) world.getTileEntity(pos);
        TileEntityChest chest = (TileEntityChest) world.getTileEntity(pos.south());
        ValueSettingsPacket.set(pos, funnel.getBehaviour(FilteringBehaviour.TYPE).netId(),
            EnumFacing.NORTH, new ValueSettings(1, 16), false).handle(player(world, pos));
        expect(failures, "amount taken after picking exactly 16", 16, funnel.getAmountToExtract());

        chest.setInventorySlotContents(0, new ItemStack(Items.BRICK, 10));
        funnel.tick();
        expect(failures, "bricks left while there are fewer than 16", 10,
            chest.getStackInSlot(0).getCount());
        chest.setInventorySlotContents(0, new ItemStack(Items.BRICK, 20));
        for (int tick = 0; tick < 10; tick++) {
            funnel.tick();
        }
        expect(failures, "bricks left of 20 after one extraction", 4,
            chest.getStackInSlot(0).getCount());
    }

    private static boolean powered(WorldServer world, BlockPos pos) {
        return world.getBlockState(pos)
            .getActualState(world, pos).getValue(SmartObserverBlock.POWERED);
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
