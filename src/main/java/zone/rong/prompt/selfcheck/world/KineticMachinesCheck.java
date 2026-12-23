/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.selfcheck.world;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.belt.item.BeltConnectorItem;
import zone.rong.prompt.content.kinetics.belt.transport.BeltInventory;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlock;
import zone.rong.prompt.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import zone.rong.prompt.content.kinetics.crusher.CrushingWheelControllerBlockEntity;
import zone.rong.prompt.content.kinetics.fan.FanProcessingType;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.foundation.utility.Pointing;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * Crafters, the fan, the crusher, belts coming apart, the large wheel's item and the gearboxes.
 */
public final class KineticMachinesCheck implements WorldCheck {

    private static final int BELT_LENGTH = 6;

    private static final int BELT_STACKS = 8;

    private WorldServer world;

    private BlockPos plot;

    @Override
    public void build(WorldServer world, BlockPos plot) {
        this.world = world;
        this.plot = plot;

        Item planks = Item.getItemFromBlock(Blocks.PLANKS);
        this.crafters(0, new Item[][] {
            { planks, planks, planks }, { null, Items.STICK, null }, { null, Items.STICK, null } });
        this.crafters(5, new Item[][] {
            { null, Items.STICK, null }, { null, Items.STICK, null }, { planks, planks, planks } });
        this.crafters(10, new Item[][] {
            { Items.MILK_BUCKET, Items.MILK_BUCKET, Items.MILK_BUCKET },
            { Items.SUGAR, Items.EGG, Items.SUGAR },
            { Items.WHEAT, Items.WHEAT, Items.WHEAT } });

        this.motor(this.at(1, 1, 5), EnumFacing.SOUTH, -256);
        this.motor(this.at(3, 1, 5), EnumFacing.SOUTH, 256);
        for (int x : new int[] { 1, 3 }) {
            world.setBlockState(this.at(x, 1, 6), axis(AllBlocks.CRUSHING_WHEEL.getDefaultState(),
                EnumFacing.Axis.Z));
        }

        this.motor(this.at(8, 0, 6), EnumFacing.EAST, 256);
        world.setBlockState(this.at(9, 0, 6), AllBlocks.ENCASED_FAN.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.EAST));
        world.setBlockState(this.at(10, -1, 6), Blocks.NETHERRACK.getDefaultState());
        world.setBlockState(this.at(10, 0, 6), Blocks.FIRE.getDefaultState());
        world.setBlockState(this.at(14, 0, 6), Blocks.STONE.getDefaultState());
        BlockPos stream = this.at(12, 0, 6);
        EntityItem ore = new EntityItem(world, stream.getX() + 0.5, stream.getY(),
            stream.getZ() + 0.5, new ItemStack(Blocks.IRON_ORE, 64));
        ore.motionX = ore.motionY = ore.motionZ = 0;
        world.spawnEntity(ore);

        // A whole stack takes a minute to smelt, so this one has already served most of it.
        NBTTagCompound smelting = new NBTTagCompound();
        smelting.setInteger("Type", FanProcessingType.BLASTING.ordinal() + 1);
        smelting.setInteger("Time", 20);
        ore.getEntityData().setTag("PromptFanProcessing", smelting);

        for (int run = 0; run < 3; run++) {
            BlockPos start = this.belt(run);
            BlockPos end = start.east(BELT_LENGTH - 1);
            world.setBlockState(start, shaft(EnumFacing.Axis.Z));
            world.setBlockState(end, shaft(EnumFacing.Axis.Z));
            BeltConnectorItem.createBelts(world, start, end);
        }
    }

    /**
     * One crafter per ingredient, top row first. Every row feeds the middle column, which feeds a
     * chest under it.
     */
    private void crafters(int x, Item[][] rows) {
        List<BlockPos> placed = new ArrayList<>();
        this.world.setBlockState(this.at(x + 1, 0, 1), Blocks.CHEST.getDefaultState());
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length; column++) {
                if (rows[row][column] == null) {
                    continue;
                }
                BlockPos pos = this.at(x + column, rows.length - row, 1);
                EnumFacing target = column == 0 ? EnumFacing.EAST
                    : column == 2 ? EnumFacing.WEST : EnumFacing.DOWN;
                this.world.setBlockState(pos, crafter(target));
                placed.add(pos);
                this.items(pos).insertItem(0, new ItemStack(rows[row][column]), false);
            }
        }

        // Power comes last, or the first crafter would start on its own. The cogwheel on top
        // drives them all where crafters mesh, the motors behind where they take a shaft.
        BlockPos cog = this.at(x + 1, rows.length + 1, 1);
        this.world.setBlockState(cog, axis(AllBlocks.COGWHEEL.getDefaultState(), EnumFacing.Axis.Z));
        placed.add(cog);
        placed.forEach(pos -> this.motor(pos.south(), EnumFacing.NORTH, 256));
    }

    private static IBlockState crafter(EnumFacing target) {
        IBlockState state = AllBlocks.MECHANICAL_CRAFTER.getDefaultState()
            .withProperty(HorizontalKineticBlock.HORIZONTAL_FACING, EnumFacing.NORTH);
        for (Pointing pointing : Pointing.values()) {
            IBlockState pointed = state.withProperty(MechanicalCrafterBlock.POINTING, pointing);
            if (MechanicalCrafterBlock.getTargetDirection(pointed) == target) {
                return pointed;
            }
        }
        throw new AssertionError("no crafter points " + target);
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.readCrafters(failures);

        CrushingWheelControllerBlockEntity crusher =
            (CrushingWheelControllerBlockEntity) world.getTileEntity(this.at(2, 1, 6));
        crusher.inventory.insertItem(0, new ItemStack(Blocks.GRAVEL, 64), false);
        for (int tick = 0; tick < 200; tick++) {
            crusher.update();
        }
        List<ItemStack> crushed = this.take(this.at(1, 0, 5), this.at(3, 2, 7));
        expect(failures, "sand out of 64 crushed gravel", 64,
            count(crushed, Item.getItemFromBlock(Blocks.SAND)));

        List<ItemStack> blown = this.take(this.at(9, 0, 5), this.at(15, 2, 7));
        expect(failures, "ingots out of 64 iron ore in front of a fan", 64,
            count(blown, Items.IRON_INGOT));
        expect(failures, "packed ice out of 64 washed ice", 64, count(
            FanProcessingType.SPLASHING.process(new ItemStack(Blocks.ICE, 64), world),
            Item.getItemFromBlock(Blocks.PACKED_ICE)));

        this.readGearboxes(failures);
        this.readLargeWheels(failures);
        readItemHelper(failures);

        this.breakBelt(0, BELT_LENGTH - 1, failures);
        this.breakBelt(1, 2, failures);
        this.breakBelt(2, 0, failures);
    }

    private void readCrafters(List<String> failures) {
        IItemHandler upright = this.items(this.at(1, 0, 1));
        expect(failures, "pickaxes from planks above sticks", 1,
            count(contents(upright), Items.WOODEN_PICKAXE));
        IItemHandler flipped = this.items(this.at(6, 0, 1));
        expect(failures, "pickaxes from planks below sticks", 0,
            count(contents(flipped), Items.WOODEN_PICKAXE));
        IItemHandler cake = this.items(this.at(11, 0, 1));
        expect(failures, "cakes", 1, count(contents(cake), Items.CAKE));
        expect(failures, "buckets left over from a cake", 3, count(contents(cake), Items.BUCKET));

        BlockPos pos = this.at(15, 0, 1);
        this.world.setBlockState(pos, crafter(EnumFacing.DOWN));
        MechanicalCrafterBlockEntity crafter =
            (MechanicalCrafterBlockEntity) this.world.getTileEntity(pos);
        ItemStack stack = new ItemStack(Items.STICK, 2);
        for (MechanicalCrafterBlockEntity.Phase phase : MechanicalCrafterBlockEntity.Phase.values()) {
            crafter.phase = phase;
            expect(failures, "sticks a crafter refused while " + phase,
                phase == MechanicalCrafterBlockEntity.Phase.IDLE ? 1 : 2,
                this.items(pos).insertItem(0, stack, true).getCount());
        }
        crafter.phase = MechanicalCrafterBlockEntity.Phase.IDLE;
    }

    private void breakBelt(int run, int segment, List<String> failures) {
        BlockPos start = this.belt(run);
        BeltInventory inventory = ((BeltBlockEntity) this.world.getTileEntity(start)).getInventory();
        for (int i = 0; i < BELT_STACKS; i++) {
            TransportedItemStack carried =
                new TransportedItemStack(new ItemStack(Blocks.COBBLESTONE, 64));
            carried.beltPosition = 0.5F + i * 0.7F;
            inventory.addItem(carried);
        }
        inventory.tick();
        this.world.destroyBlock(start.east(segment), true);

        String what = " after breaking segment " + segment + " of a belt";
        boolean end = segment == 0 || segment == BELT_LENGTH - 1;
        List<ItemStack> dropped = this.take(start.add(-1, 0, -1), start.add(BELT_LENGTH, 2, 1));
        expect(failures, "cobblestone" + what, BELT_STACKS * 64,
            count(dropped, Item.getItemFromBlock(Blocks.COBBLESTONE)));
        expect(failures, "belt connectors" + what, 1,
            count(dropped, AllItems.BELT_CONNECTOR.get()));
        expect(failures, "shafts dropped" + what, end ? 1 : 0,
            count(dropped, AllBlocks.SHAFT.asItem()));

        int standing = 0;
        for (int i = 0; i < BELT_LENGTH; i++) {
            Block block = this.world.getBlockState(start.east(i)).getBlock();
            standing += block == AllBlocks.SHAFT.get() ? 1 : block == Blocks.AIR ? 0 : 100;
        }
        expect(failures, "shafts standing" + what, end ? 1 : 2, standing);
    }

    private void readGearboxes(List<String> failures) {
        BlockPos pos = this.at(1, 0, 21);
        Item upright = Item.getByNameOrId("create:gearbox");
        Item sideways = AllItems.VERTICAL_GEARBOX.get();
        for (EnumFacing.Axis axis : EnumFacing.Axis.values()) {
            IBlockState state = axis(AllBlocks.GEARBOX.getDefaultState(), axis);
            this.world.setBlockState(pos, state);
            Item expected = axis == EnumFacing.Axis.Y ? upright : sideways;

            ItemStack picked = state.getBlock().getPickBlock(state,
                new RayTraceResult(new Vec3d(pos), EnumFacing.UP, pos), this.world, pos,
                this.player());
            if (picked.getItem() != expected) {
                failures.add("picking a gearbox on axis " + axis + " gave " + picked);
            }
            this.world.destroyBlock(pos, true);
            List<ItemStack> dropped = this.take(pos.add(-1, 0, -1), pos.add(1, 1, 1));
            if (dropped.size() != 1 || dropped.get(0).getItem() != expected) {
                failures.add("a gearbox on axis " + axis + " dropped " + dropped);
            }
        }

        FakePlayer player = this.player();
        player.setSneaking(true);
        this.world.setBlockState(pos.west(), Blocks.STONE.getDefaultState());
        use(player, new ItemStack(upright), this.world, pos.west(), EnumFacing.EAST);
        IBlockState placed = this.world.getBlockState(pos);
        if (placed != axis(AllBlocks.GEARBOX.getDefaultState(), EnumFacing.Axis.Y)) {
            failures.add("a sneaking player placed " + placed);
        }

        for (EnumFacing side : new EnumFacing[] { EnumFacing.EAST, EnumFacing.SOUTH }) {
            BlockPos beside = pos.east(side == EnumFacing.EAST ? 4 : 8);
            this.world.setBlockState(beside.offset(side), shaft(side.getAxis()));
            ItemStack held = new ItemStack(sideways);
            use(this.player(), held, this.world, beside.down(), EnumFacing.UP);
            IBlockState vertical = this.world.getBlockState(beside);
            if (vertical.getBlock() != AllBlocks.GEARBOX.get()
                || vertical.getValue(RotatedPillarKineticBlock.AXIS) != side.rotateY().getAxis()) {
                failures.add("a vertical gearbox beside a shaft along " + side.getAxis()
                    + " was placed as " + vertical);
            }
            expect(failures, "vertical gearboxes left in hand", 0, held.getCount());
        }
    }

    private void readLargeWheels(List<String> failures) {
        BlockPos hole = this.at(18, 0, 14);
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            this.world.setBlockState(hole.offset(side), Blocks.STONE.getDefaultState());
        }
        ItemStack held = AllBlocks.LARGE_WATER_WHEEL.asStack();
        use(this.player(), held, this.world, hole.down(), EnumFacing.UP);
        expect(failures, "large wheels left after placing one in a hole", 1, held.getCount());
        if (!this.world.isAirBlock(hole)) {
            failures.add("a large wheel in a hole left " + this.world.getBlockState(hole));
        }

        // The ground is in the way of the ring at the first height, and clear of it at the second.
        BlockPos beside = this.at(18, 0, 19);
        this.world.setBlockState(beside.east(), shaft(EnumFacing.Axis.X));
        this.world.setBlockState(beside.up().east(), shaft(EnumFacing.Axis.X));
        use(this.player(), held, this.world, beside.down(), EnumFacing.UP);
        IBlockState raised = this.world.getBlockState(beside.up());
        if (raised != axis(AllBlocks.LARGE_WATER_WHEEL.getDefaultState(), EnumFacing.Axis.X)) {
            failures.add("a large wheel on the ground beside a shaft was not raised, found "
                + raised + " above " + this.world.getBlockState(beside));
        }
        expect(failures, "large wheels left after placing one", 0, held.getCount());
    }

    private static void readItemHelper(List<String> failures) {
        ItemStackHandler pearls = new ItemStackHandler(4);
        for (int slot = 0; slot < 4; slot++) {
            pearls.setStackInSlot(slot, new ItemStack(Items.ENDER_PEARL, 16));
        }
        for (boolean simulate : new boolean[] { true, false }) {
            expect(failures, "pearls in one stack", 16, ItemHelper.extract(pearls, stack -> true,
                ExtractionCountMode.UPTO, 64, simulate).getCount());
            expect(failures, "pearls left behind", simulate ? 64 : 48,
                count(contents(pearls), Items.ENDER_PEARL));
        }

        ItemStackHandler mixed = new ItemStackHandler(3);
        mixed.setStackInSlot(0, new ItemStack(Items.STICK, 3));
        mixed.setStackInSlot(1, new ItemStack(Items.COAL, 4));
        mixed.setStackInSlot(2, new ItemStack(Items.COAL, 4));
        List<ItemStack> tested = new ArrayList<>();
        ItemStack exact = ItemHelper.extract(mixed, stack -> tested.add(stack.copy()),
            ExtractionCountMode.EXACTLY, 5, false);
        if (exact.getItem() != Items.COAL || exact.getCount() != 5) {
            failures.add("asking for exactly 5 out of 3 sticks and 8 coal gave " + exact);
        }
        expect(failures, "coal left behind", 3, count(contents(mixed), Items.COAL));
        expect(failures, "sticks left behind", 3, count(contents(mixed), Items.STICK));

        tested.clear();
        ItemHelper.extract(mixed, stack -> tested.add(stack.copy()), ExtractionCountMode.UPTO, 1,
            true);
        if (tested.isEmpty() || tested.get(0).getCount() != 1) {
            failures.add("taking one item tested " + tested);
        }

        List<ItemStack> list = new ArrayList<>();
        ItemHelper.addToList(new ItemStack(Items.STICK, 60), list);
        ItemHelper.addToList(new ItemStack(Items.STICK, 10), list);
        if (list.size() != 2 || list.get(0).getCount() != 64 || list.get(1).getCount() != 6) {
            failures.add("60 and 10 sticks merged into " + list);
        }
    }

    private static void use(FakePlayer player, ItemStack stack, WorldServer world, BlockPos pos,
                            EnumFacing side) {
        player.setHeldItem(EnumHand.MAIN_HAND, stack);
        stack.getItem().onItemUse(player, world, pos, EnumHand.MAIN_HAND, side, 0.5F, 1, 0.5F);
    }

    private FakePlayer player() {
        FakePlayer player =
            new FakePlayer(this.world, new GameProfile(UUID.randomUUID(), "[Prompt check]"));
        player.setPosition(this.plot.getX(), this.plot.getY() + 10, this.plot.getZ());
        return player;
    }

    private BlockPos belt(int run) {
        return this.at(2, 0, 10 + run * 3);
    }

    private BlockPos at(int x, int y, int z) {
        return this.plot.add(x, y, z);
    }

    private void motor(BlockPos pos, EnumFacing facing, int speed) {
        this.world.setBlockState(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, facing));
        ((CreativeMotorBlockEntity) this.world.getTileEntity(pos)).setGeneratedSpeed(speed);
    }

    private static IBlockState shaft(EnumFacing.Axis axis) {
        return axis(AllBlocks.SHAFT.getDefaultState(), axis);
    }

    private static IBlockState axis(IBlockState state, EnumFacing.Axis axis) {
        return state.withProperty(RotatedPillarKineticBlock.AXIS, axis);
    }

    /** Takes away the items lying between two corners, both included. */
    private List<ItemStack> take(BlockPos from, BlockPos to) {
        List<ItemStack> stacks = new ArrayList<>();
        for (EntityItem item : this.world.getEntitiesWithinAABB(EntityItem.class,
            new AxisAlignedBB(from, to.add(1, 1, 1)), EntityItem::isEntityAlive)) {
            stacks.add(item.getItem());
            item.setDead();
        }
        return stacks;
    }

    private IItemHandler items(BlockPos pos) {
        return this.world.getTileEntity(pos)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
    }

    private static List<ItemStack> contents(IItemHandler inventory) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            stacks.add(inventory.getStackInSlot(slot));
        }
        return stacks;
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(stack -> stack.getItem() == item)
            .mapToInt(ItemStack::getCount).sum();
    }

    private static void expect(List<String> failures, String what, int expected, int actual) {
        if (actual != expected) {
            failures.add(what + ": " + actual + ", expected " + expected);
        }
    }
}
