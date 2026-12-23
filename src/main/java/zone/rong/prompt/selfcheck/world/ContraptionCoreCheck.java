/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.selfcheck.world;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.BlockChest;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.OrientedContraptionEntity;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.contraptions.bearing.MechanicalBearingBlock;
import zone.rong.prompt.content.contraptions.bearing.MechanicalBearingBlockEntity;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.content.contraptions.mounted.MinecartContraptionItem;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.belt.item.BeltConnectorItem;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.content.logistics.depot.DepotBlockEntity;
import zone.rong.prompt.content.logistics.vault.ItemVaultBlockEntity;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.selfcheck.WorldCheck;

/** What a contraption keeps of itself, of its inventories and of the structures riding it. */
public final class ContraptionCoreCheck implements WorldCheck {

    private static final int BELT_LENGTH = 4;

    private static final int WATER = 20_000;

    /** Where each inventory stands, relative to the corner of the glued floor under them. */
    private static final BlockPos CHEST = new BlockPos(0, 1, 0);
    private static final BlockPos TANK = new BlockPos(1, 1, 0);
    private static final BlockPos VAULT = new BlockPos(2, 1, 0);
    private static final BlockPos FURNACE = new BlockPos(4, 1, 0);
    private static final BlockPos TOOLBOX = new BlockPos(4, 1, 1);
    private static final BlockPos DEPOT = new BlockPos(5, 1, 0);
    private static final BlockPos DROPPER = new BlockPos(5, 1, 1);
    private static final BlockPos SHULKER_BOX = new BlockPos(6, 1, 0);

    @Override
    public void build(WorldServer world, BlockPos plot) {
        this.buildStorage(world, storage(plot));
        createBelt(world, belt(plot), BELT_LENGTH);
        this.buildWheel(world, wheel(plot));
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.checkBounds(world, plot.add(18, 1, 4), failures);
        this.checkWheel(world, wheel(plot), failures);
        this.checkStorage(world, storage(plot), failures);
        this.checkBelt(world, belt(plot), failures);
        this.checkPayloadLimits(world, plot.add(14, 1, 16), failures);
    }

    private void checkBounds(WorldServer world, BlockPos pos, List<String> failures) {
        for (int x = -4; x <= 4; x++) {
            world.setBlockState(pos.east(x), Blocks.SLIME_BLOCK.getDefaultState());
        }
        Contraption contraption = assemble(world, pos);
        for (boolean spawnPacket : new boolean[] { false, true }) {
            Contraption restored = copy(world, contraption, spawnPacket);
            if (!restored.bounds.equals(contraption.bounds)) {
                failures.add("bounds " + contraption.bounds + " came back as " + restored.bounds
                    + (spawnPacket ? " on the client" : " from the save"));
            }
        }
    }

    /**
     * A slime cross turned by a bearing, with a stabilized bearing holding one plank at the end of
     * each arm. The belt on top is there for the client to draw.
     */
    private void buildWheel(WorldServer world, BlockPos bearing) {
        BlockPos hub = bearing.up();
        world.setBlockState(hub, Blocks.SLIME_BLOCK.getDefaultState());
        for (EnumFacing arm : EnumFacing.HORIZONTALS) {
            world.setBlockState(hub.offset(arm), Blocks.SLIME_BLOCK.getDefaultState());
            world.setBlockState(hub.offset(arm, 2), bearing());
            world.setBlockState(hub.offset(arm, 2).up(), Blocks.PLANKS.getDefaultState());
        }

        BlockPos belt = hub.up().west();
        createBelt(world, belt, 3);
        tick(world, belt, 3);
        ((BeltBlockEntity) world.getTileEntity(belt)).getInventory()
            .addItem(new TransportedItemStack(new ItemStack(Items.GOLD_INGOT)));

        world.setBlockState(bearing, bearing());
        world.setBlockState(bearing.down(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));
    }

    private void checkWheel(WorldServer world, BlockPos bearing, List<String> failures) {
        AbstractContraptionEntity wheel =
            ((MechanicalBearingBlockEntity) world.getTileEntity(bearing)).getMovedContraption();
        if (wheel == null) {
            failures.add("the wheel never assembled");
            return;
        }
        expect(failures, "stabilized structures on the wheel", 4, wheel.getPassengers().size());

        for (Entity passenger : wheel.getPassengers()) {
            BlockPos connected = wheel.getContraption().getStabilizedSubContraptions()
                .get(passenger.getUniqueID()).connectedPos();
            Vec3d place = wheel.toGlobalVector(VecHelper.getCenterOf(connected), 1.0F)
                .subtract(0, 0.5, 0);
            // The wheel can be a tick of turning ahead of what rides it.
            if (place.distanceTo(passenger.getPositionVector()) > 0.5) {
                failures.add("a stabilized structure rides at " + passenger.getPositionVector()
                    + ", expected " + place);
            }
        }

        if (wheel.isStalled()) {
            failures.add("the wheel stalled with nothing in its way");
        }
        for (Entity passenger : wheel.getPassengers()) {
            ((OrientedContraptionEntity) passenger).getContraption().stalled = true;
            wheel.onUpdate();
            if (!wheel.isStalled()) {
                failures.add("the wheel kept turning with a stalled structure on it");
            }
            ((OrientedContraptionEntity) passenger).getContraption().stalled = false;
        }
    }

    private void buildStorage(WorldServer world, BlockPos floor) {
        for (BlockPos pos : BlockPos.getAllInBox(floor, floor.add(6, 0, 1))) {
            world.setBlockState(pos, Blocks.PLANKS.getDefaultState());
        }
        IBlockState chest = Blocks.CHEST.getDefaultState()
            .withProperty(BlockChest.FACING, EnumFacing.WEST);
        world.setBlockState(floor.add(CHEST), chest, 2);
        world.setBlockState(floor.add(CHEST).south(), chest, 2);
        for (int y = 0; y < 3; y++) {
            world.setBlockState(floor.add(TANK).up(y), AllBlocks.FLUID_TANK.getDefaultState());
        }
        BlockPos vault = floor.add(VAULT);
        for (BlockPos pos : BlockPos.getAllInBox(vault, vault.add(1, 1, 1))) {
            world.setBlockState(pos, AllBlocks.ITEM_VAULT.getDefaultState());
        }
        world.setBlockState(floor.add(FURNACE), Blocks.FURNACE.getDefaultState());
        world.setBlockState(floor.add(TOOLBOX),
            AllBlocks.toolbox(EnumDyeColor.BLUE).getDefaultState());
        world.setBlockState(floor.add(DEPOT), AllBlocks.DEPOT.getDefaultState());
        world.setBlockState(floor.add(DROPPER), Blocks.DROPPER.getDefaultState());
        world.setBlockState(floor.add(SHULKER_BOX), Blocks.BLUE_SHULKER_BOX.getDefaultState());
        world.spawnEntity(new SuperGlueEntity(world, SuperGlueEntity.span(floor, floor.add(6, 3, 1))));
    }

    private void checkStorage(WorldServer world, BlockPos floor, List<String> failures) {
        fill(world, floor.add(CHEST), 0, Items.DIAMOND, 64);
        fill(world, floor.add(CHEST), 30, Items.DIAMOND, 64);
        IItemHandlerModifiable vault =
            (IItemHandlerModifiable) handler(world, floor.add(VAULT));
        expect(failures, "slots in the vault", 160, vault.getSlots());
        for (int slot = 0; slot < vault.getSlots(); slot += 20) {
            vault.setStackInSlot(slot, new ItemStack(Items.IRON_INGOT, 10));
        }
        ((FluidTankBlockEntity) world.getTileEntity(floor.add(TANK))).getTank()
            .setFluid(new FluidStack(FluidRegistry.WATER, WATER));
        ((TileEntityFurnace) world.getTileEntity(floor.add(FURNACE)))
            .setInventorySlotContents(1, new ItemStack(Items.COAL, 10));
        fill(world, floor.add(TOOLBOX), 0, Items.EMERALD, 32);
        fill(world, floor.add(DEPOT), 0, Items.GOLD_INGOT, 5);
        fill(world, floor.add(DROPPER), 0, Items.REDSTONE, 9);
        fill(world, floor.add(SHULKER_BOX), 0, Items.QUARTZ, 7);

        Contraption contraption = assemble(world, floor);
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        this.checkCarried(contraption, "a lifted", failures);

        if (!contraption.writeNBT(new NBTTagCompound(), false).toString().contains("diamond")) {
            failures.add("the save lost what the chest holds");
        }
        if (contraption.writeNBT(new NBTTagCompound(), true).toString().contains("diamond")) {
            failures.add("the spawn payload carries what the chest holds");
        }

        contraption = copy(world, contraption, false);
        this.checkCarried(contraption, "a reloaded", failures);
        IItemHandler items = contraption.getStorage().getItems();
        take(items, Items.DIAMOND, 70);
        take(items, Items.IRON_INGOT, 25);
        take(items, Items.EMERALD, 32);
        take(items, Items.GOLD_INGOT, 5);
        contraption.getStorage().getFluids().drain(5000, true);

        BlockPos landed = floor.south(5);
        contraption.addBlocksToWorld(world, new StructureTransform(landed, 0, 0, 0));

        BlockPos chest = landed.add(CHEST);
        expect(failures, "diamonds landed", 58, count(handler(world, chest), Items.DIAMOND));
        int iron = 0;
        BlockPos corner = landed.add(VAULT);
        for (BlockPos pos : BlockPos.getAllInBox(corner, corner.add(1, 1, 1))) {
            iron += count(((ItemVaultBlockEntity) world.getTileEntity(pos)).getInventoryOfBlock(),
                Items.IRON_INGOT);
        }
        expect(failures, "iron landed", 55, iron);
        int water = 0;
        for (int y = 0; y < 3; y++) {
            water += ((FluidTankBlockEntity) world.getTileEntity(landed.add(TANK).up(y))).getTank()
                .getFluidAmount();
        }
        expect(failures, "water landed", WATER - 5000, water);
        expect(failures, "coal landed", 10,
            ((TileEntityFurnace) world.getTileEntity(landed.add(FURNACE))).getStackInSlot(1).getCount());
        expect(failures, "emeralds landed", 0, count(handler(world, landed.add(TOOLBOX)), Items.EMERALD));
        if (((ToolboxBlockEntity) world.getTileEntity(landed.add(TOOLBOX))).inventory.filters.get(0)
            .getItem() != Items.EMERALD) {
            failures.add("the emptied toolbox forgot what its compartment is for");
        }
        expect(failures, "gold landed", 0, count(handler(world, landed.add(DEPOT)), Items.GOLD_INGOT));
        expect(failures, "redstone landed", 9, count(handler(world, landed.add(DROPPER)), Items.REDSTONE));
        expect(failures, "quartz landed", 7, count(handler(world, landed.add(SHULKER_BOX)), Items.QUARTZ));
        expect(failures, "items dropped by the inventories", 0,
            drops(world, new AxisAlignedBB(floor, landed.add(7, 4, 2))));
    }

    private void checkCarried(Contraption contraption, String how, List<String> failures) {
        IItemHandler items = contraption.getStorage().getItems();
        expect(failures, "diamonds on " + how + " contraption", 128, count(items, Items.DIAMOND));
        expect(failures, "iron on " + how + " contraption", 80, count(items, Items.IRON_INGOT));
        expect(failures, "coal on " + how + " contraption", 0, count(items, Items.COAL));
        expect(failures, "emeralds on " + how + " contraption", 32, count(items, Items.EMERALD));
        expect(failures, "gold on " + how + " contraption", 5, count(items, Items.GOLD_INGOT));
        expect(failures, "redstone on " + how + " contraption", 9, count(items, Items.REDSTONE));
        expect(failures, "quartz on " + how + " contraption", 7, count(items, Items.QUARTZ));
        FluidStack water = contraption.getStorage().getFluids().drain(Integer.MAX_VALUE, false);
        expect(failures, "water on " + how + " contraption", WATER, water == null ? 0 : water.amount);
    }

    private void checkBelt(WorldServer world, BlockPos start, List<String> failures) {
        ((BeltBlockEntity) world.getTileEntity(start)).getInventory()
            .addItem(new TransportedItemStack(new ItemStack(Items.GOLD_INGOT, 3)));

        Contraption contraption = assemble(world, start);
        expect(failures, "belts on the contraption", BELT_LENGTH, contraption.getBlocks().size());
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        AxisAlignedBB around = new AxisAlignedBB(start, start.add(BELT_LENGTH, 1, 1)).grow(1);
        expect(failures, "items dropped by a lifted belt", 0, drops(world, around));
        for (int i = 0; i < BELT_LENGTH; i++) {
            if (!world.isAirBlock(start.east(i))) {
                failures.add("the lifted belt left " + world.getBlockState(start.east(i)) + " behind");
            }
        }

        contraption.addBlocksToWorld(world, new StructureTransform(contraption.anchor, 0, 0, 0));
        for (int i = 0; i < BELT_LENGTH; i++) {
            if (!BeltBlock.isBelt(world.getBlockState(start.east(i)))) {
                failures.add("the belt landed as " + world.getBlockState(start.east(i)));
                return;
            }
        }
        tick(world, start, BELT_LENGTH);
        expect(failures, "length of the landed belt", BELT_LENGTH,
            ((BeltBlockEntity) world.getTileEntity(start)).beltLength);

        world.setBlockToAir(start.east());
        expect(failures, "items from the broken belt", 3, drops(world, around));
        if (BeltBlock.isBelt(world.getBlockState(start))) {
            failures.add("breaking one belt left the rest of the run standing");
        }
    }

    /**
     * Neither structure is spawned, because the held items are more than the client accepts for the
     * depot they came from.
     */
    private void checkPayloadLimits(WorldServer world, BlockPos pos, List<String> failures) {
        // Empty strings are two bytes each to send and far more to a client counting what it reads.
        NBTTagList many = new NBTTagList();
        for (int i = 0; i < 100_000; i++) {
            many.appendTag(new NBTTagString(""));
        }
        OrientedContraptionEntity detailed = this.depotHolding(world, pos, many);
        ByteBuf buffer = Unpooled.buffer();
        detailed.writeSpawnData(buffer);
        OrientedContraptionEntity received = new OrientedContraptionEntity(world);
        received.readSpawnData(buffer);
        if (received.getContraption() == null) {
            failures.add("a detailed structure never reached the client");
        }

        List<ITextComponent> messages = new ArrayList<>();
        FakePlayer player = pickUp(world, pos, detailed, messages);
        if (detailed.isDead || !player.inventory.isEmpty()) {
            failures.add("a cart contraption too large for its item was picked up");
        }
        if (messages.size() != 1 || !(messages.get(0) instanceof TextComponentTranslation message)
            || !message.getKey().equals("create.contraption.minecart_contraption_too_big")) {
            failures.add("the refused pickup said " + messages);
        }

        NBTTagList large = new NBTTagList();
        for (int i = 0; i < 20; i++) {
            large.appendTag(new NBTTagString("x".repeat(60_000)));
        }
        buffer = Unpooled.buffer();
        this.depotHolding(world, pos, large).writeSpawnData(buffer);
        if (buffer.readableBytes() > 1_048_576) {
            failures.add("the spawn payload grew to " + buffer.readableBytes() + " bytes");
        }
        received = new OrientedContraptionEntity(world);
        received.readSpawnData(buffer);
        if (received.getContraption() != null) {
            failures.add("a structure over the limit was sent to the client");
        }

        messages.clear();
        OrientedContraptionEntity small = this.depotHolding(world, pos, new NBTTagList());
        player = pickUp(world, pos, small, messages);
        if (!small.isDead || !messages.isEmpty() || player.inventory.getStackInSlot(0).isEmpty()) {
            failures.add("a small cart contraption could not be picked up");
        }
    }

    private OrientedContraptionEntity depotHolding(WorldServer world, BlockPos pos, NBTTagList data) {
        world.setBlockState(pos, AllBlocks.DEPOT.getDefaultState());
        ItemStack stack = new ItemStack(Items.DIAMOND);
        stack.setTagInfo("Data", data);
        ((DepotBlockEntity) world.getTileEntity(pos)).setHeldItem(stack);
        Contraption contraption = assemble(world, pos);
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        return OrientedContraptionEntity.create(world, contraption, EnumFacing.NORTH);
    }

    private static FakePlayer pickUp(WorldServer world, BlockPos pos, OrientedContraptionEntity entity,
                                     List<ITextComponent> messages) {
        EntityMinecart cart = EntityMinecart.create(world, pos.getX() + 0.5, pos.getY(),
            pos.getZ() + 0.5, EntityMinecart.Type.RIDEABLE);
        entity.startRiding(cart);
        FakePlayer player =
            new FakePlayer(world, new GameProfile(UUID.randomUUID(), "[Prompt check]")) {
                @Override
                public void sendStatusMessage(ITextComponent message, boolean actionBar) {
                    messages.add(message);
                }
            };
        player.setSneaking(true);
        MinecartContraptionItem.onPickUpCartContraption(
            new PlayerInteractEvent.EntityInteract(player, EnumHand.MAIN_HAND, cart));
        return player;
    }

    private static BlockPos wheel(BlockPos plot) {
        return plot.add(4, 1, 4);
    }

    private static BlockPos storage(BlockPos plot) {
        return plot.add(1, 1, 10);
    }

    private static BlockPos belt(BlockPos plot) {
        return plot.add(14, 1, 10);
    }

    private static IBlockState bearing() {
        return AllBlocks.MECHANICAL_BEARING.getDefaultState()
            .withProperty(MechanicalBearingBlock.FACING, EnumFacing.UP);
    }

    private static void createBelt(WorldServer world, BlockPos start, int length) {
        IBlockState shaft = AllBlocks.SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Z);
        world.setBlockState(start, shaft);
        world.setBlockState(start.east(length - 1), shaft);
        BeltConnectorItem.createBelts(world, start, start.east(length - 1));
    }

    private static void tick(WorldServer world, BlockPos start, int length) {
        for (int i = 0; i < length; i++) {
            ((SmartBlockEntity) world.getTileEntity(start.east(i))).update();
        }
    }

    /** Assembles whatever holds onto {@code pos}, as a bearing underneath it would. */
    private static Contraption assemble(WorldServer world, BlockPos pos) {
        BearingContraption contraption = new BearingContraption(false, EnumFacing.UP);
        try {
            if (!contraption.assemble(world, pos.down())) {
                throw new IllegalStateException("nothing to assemble at " + pos);
            }
        } catch (AssemblyException e) {
            throw new IllegalStateException(e);
        }
        return contraption;
    }

    private static Contraption copy(WorldServer world, Contraption contraption, boolean spawnPacket) {
        return Contraption.fromNBT(world, contraption.writeNBT(new NBTTagCompound(), spawnPacket),
            spawnPacket);
    }

    private static IItemHandler handler(WorldServer world, BlockPos pos) {
        return world.getTileEntity(pos)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
    }

    private static void fill(WorldServer world, BlockPos pos, int slot, Item item, int count) {
        handler(world, pos).insertItem(slot, new ItemStack(item, count), false);
    }

    private static void take(IItemHandler inventory, Item item, int count) {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (inventory.getStackInSlot(slot).getItem() == item) {
                count -= inventory.extractItem(slot, count, false).getCount();
            }
        }
    }

    private static int count(IItemHandler inventory, Item item) {
        int count = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            count += stack.getItem() == item ? stack.getCount() : 0;
        }
        return count;
    }

    /** Counts the items lying in {@code area} and clears them. */
    private static int drops(WorldServer world, AxisAlignedBB area) {
        int count = 0;
        for (EntityItem drop : world.getEntitiesWithinAABB(EntityItem.class, area, drop -> !drop.isDead)) {
            count += drop.getItem().getCount();
            drop.setDead();
        }
        return count;
    }

    private static void expect(List<String> failures, String what, int expected, int found) {
        if (expected != found) {
            failures.add(what + ": expected " + expected + ", found " + found);
        }
    }
}
