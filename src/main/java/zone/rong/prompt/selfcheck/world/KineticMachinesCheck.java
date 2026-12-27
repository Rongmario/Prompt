/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.Entity;
import com.mojang.authlib.GameProfile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.oredict.OreDictionary;
import org.apache.commons.io.FileUtils;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.api.contraption.BlockMovementChecks;
import zone.rong.prompt.content.decoration.copycat.CopycatBlock;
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
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlockEntity;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.content.kinetics.mixer.MechanicalMixerBlockEntity;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.processing.basin.BasinBlockEntity;
import zone.rong.prompt.content.processing.basin.BasinRecipe;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.content.processing.recipe.FluidIngredient;
import zone.rong.prompt.content.processing.recipe.HeatCondition;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipeLoader;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.content.processing.recipe.SequencedAssemblyRecipe;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.foundation.utility.Pointing;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * Crafters, the fan, the crusher, belts coming apart, the large wheel's item, the gearboxes, the
 * processing recipes and the ore dictionary.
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
        world.setBlockState(this.at(10, 0, 6), AllBlocks.BLAZE_BURNER.getDefaultState()
            .withProperty(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING));
        ((BlazeBurnerBlockEntity) world.getTileEntity(this.at(10, 0, 6)))
            .tryFeed(new ItemStack(Items.COAL), false);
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
        this.readRecipeFiles(failures);
        this.readBrass(failures);
        readOreNames(failures);
        this.readBlockNames(failures);
        this.readCompound(failures);
        this.readNuggets(failures);

        this.breakBelt(0, BELT_LENGTH - 1, failures);
        this.breakBelt(1, 2, failures);
        this.breakBelt(2, 0, failures);
    }

    private void readCompound(List<String> failures) {
        BlockPos at = this.at(8, 12, 8);
        EntityItem lying = new EntityItem(this.world, at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D,
            new ItemStack(AllItems.CHROMATIC_COMPOUND.get(), 16));
        for (int tick = 0; tick < 500; tick++) {
            lying.getItem().getItem().onEntityItemUpdate(lying);
        }
        expect(failures, "compounds left after lying in daylight", 16, lying.getItem().getCount());

        List<BlockPos> lights = new ArrayList<>();
        for (int x = -2; x <= 2; x += 2) {
            for (int z = -2; z <= 2; z += 2) {
                if (x != 0 || z != 0) {
                    lights.add(at.add(x, 0, z));
                }
            }
        }
        lights.add(at.up(2));
        lights.add(at.down(2));
        lights.forEach(light -> this.world.setBlockState(light, Blocks.GLOWSTONE.getDefaultState()));
        AxisAlignedBB around = new AxisAlignedBB(at).grow(1);
        lying.setDead();
        this.world.spawnEntity(new EntityItem(this.world, at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D,
            new ItemStack(AllItems.CHROMATIC_COMPOUND.get())));
        List<EntityItem> made = this.world.getEntitiesWithinAABB(EntityItem.class, around);
        for (int tick = 0; tick < 20000 && made.stream()
            .noneMatch(entity -> entity.getItem().getItem() == AllItems.REFINED_RADIANCE.get()); tick++) {
            for (EntityItem entity : made) {
                if (entity.getItem().getItem() == AllItems.CHROMATIC_COMPOUND.get() && entity.isEntityAlive()) {
                    entity.getItem().getItem().onEntityItemUpdate(entity);
                }
            }
            made = this.world.getEntitiesWithinAABB(EntityItem.class, around);
        }
        if (made.stream().noneMatch(entity -> entity.getItem().getItem() == AllItems.REFINED_RADIANCE.get())
            || lights.stream().anyMatch(light -> !this.world.isAirBlock(light))) {
            failures.add("ten lights did not turn a compound into refined radiance");
        }
        made.forEach(Entity::setDead);
    }

    private void readNuggets(List<String> failures) {
        FakePlayer player = this.player();
        ItemStack nuggets = new ItemStack(AllItems.EXPERIENCE_NUGGET.get(), 4);
        player.setHeldItem(EnumHand.MAIN_HAND, nuggets);
        nuggets.getItem().onItemRightClick(this.world, player, EnumHand.MAIN_HAND);
        AxisAlignedBB around = new AxisAlignedBB(player.getPosition()).grow(4);
        List<EntityXPOrb> orbs = this.world.getEntitiesWithinAABB(EntityXPOrb.class, around);
        expect(failures, "experience out of four nuggets", 12,
            orbs.stream().mapToInt(EntityXPOrb::getXpValue).sum());
        orbs.forEach(Entity::setDead);
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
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
        Item upright = Item.getByNameOrId("prompt:gearbox");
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

    /** Loads a recipe of every type from a folder laid out the way a pack lays out its own. */
    private void readRecipeFiles(List<String> failures) {
        String reed = "{'item': 'minecraft:reeds'}";
        String paper = "{'item': 'minecraft:paper'}";
        String water = "{'fluid': ['no_such_fluid', 'water'], 'amount': 250, 'nbt': {'Kind': 'spring'}}";
        String lava = "{'fluid': 'lava', 'amount': 100}";
        Map<String, String> files = new LinkedHashMap<>();
        files.put("pressing", "'ingredients': [{'type': 'forge:ore_dict', 'ore': 'oreGold'}],"
            + "'results': [" + paper + "]");
        files.put("milling", "'ingredients': [" + reed + "], 'processing_time': 70,"
            + "'results': [{'item': 'minecraft:paper', 'count': 2, 'chance': 0.25}]");
        files.put("crushing", "'ingredients': [[" + reed + ", {'item': 'minecraft:bread'}]],"
            + "'results': [" + paper + "]");
        files.put("mixing", "'heat_requirement': 'superheated', 'ingredients': [" + reed + "," + water
            + "], 'results': [" + lava + "]");
        files.put("compacting", "'ingredients': [" + reed + "," + reed + "], 'results': [" + paper + "]");
        files.put("cutting", "'ingredients': [{'type': 'minecraft:item_nbt', 'item': 'minecraft:reeds',"
            + "'nbt': {'Sweet': 1}}], 'results': [" + paper + "]");
        files.put("splashing", "'ingredients': [" + reed + "], 'results': [" + paper + "]");
        files.put("haunting", "'ingredients': [" + reed + "], 'results': [" + paper + "]");
        files.put("sandpaper_polishing", "'ingredients': [" + reed + "], 'results': [" + paper + "]");
        files.put("filling", "'ingredients': [" + reed + "," + water + "], 'results': [" + paper + "]");
        files.put("emptying", "'ingredients': [" + reed + "], 'results': [" + paper + "," + lava + "]");
        files.put("deploying", "'keep_held_item': true, 'ingredients': [" + reed + "," + paper
            + "], 'results': [" + paper + "]");
        files.put("item_application", "'ingredients': [" + reed + "," + paper + "], 'results': ["
            + paper + "]");
        files.put("sequenced_assembly", "'ingredient': " + reed + ", 'transitional_item': " + paper
            + ", 'loops': 3, 'sequence': [{'type': 'prompt:pressing', 'ingredients': [" + paper
            + "], 'results': [" + paper + "]}, {'type': 'prompt:deploying', 'ingredients': [" + paper
            + "," + reed + "], 'results': [" + paper + "]}], 'results': [{'item': 'minecraft:book',"
            + "'chance': 3}, {'item': 'minecraft:bread'}]");

        for (String type : files.keySet()) {
            loadRecipe("{'type': 'prompt:" + type + "'," + files.get(type) + "}", type, failures);
            ProcessingRecipe loaded = ProcessingRecipes.get(new ResourceLocation("promptcheck", type));
            if (loaded == null || !ProcessingRecipes.byName(new ResourceLocation("prompt", type)).all()
                .contains(loaded)) {
                failures.add("no " + type + " recipe came out of its file");
                return;
            }
        }

        ItemStack sweet = new ItemStack(Items.REEDS);
        expectMatch(failures, "cutting", sweet, false);
        sweet.setTagInfo("Sweet", new NBTTagInt(1));
        expectMatch(failures, "cutting", sweet, true);
        expectMatch(failures, "pressing", new ItemStack(Blocks.GOLD_ORE), true);
        expectMatch(failures, "pressing", new ItemStack(Blocks.IRON_ORE), false);
        expectMatch(failures, "crushing", new ItemStack(Items.BREAD), true);

        FluidIngredient spring = checked("filling").getFluidIngredients().get(0);
        FluidStack water250 = new FluidStack(FluidRegistry.WATER, 250);
        expect(failures, "plain water where spring water is wanted", 0, spring.test(water250) ? 1 : 0);
        water250.tag = new NBTTagCompound();
        water250.tag.setString("Kind", "spring");
        water250.tag.setInteger("Year", 7);
        expect(failures, "spring water where it is wanted", 1, spring.test(water250) ? 1 : 0);
        expect(failures, "millibuckets of water wanted", 250, spring.amount());
        if (!checked("deploying").shouldKeepHeldItem()
            || checked("item_application").shouldKeepHeldItem()) {
            failures.add("only the deploying recipe should keep the held item");
        }
        expect(failures, "milling time", 70, checked("milling").getProcessingDuration());

        int[] counts = new int[3];
        for (int roll = 0; roll < 10_000; roll++) {
            counts[checked("milling").rollResults(this.world.rand).stream()
                .mapToInt(ItemStack::getCount).sum()]++;
        }
        expectNear(failures, "rolls of 2 paper at a quarter each that gave one", 3750, counts[1]);
        expectNear(failures, "rolls of 2 paper at a quarter each that gave both", 625, counts[2]);

        SequencedAssemblyRecipe assembly = (SequencedAssemblyRecipe) checked("sequenced_assembly");
        expect(failures, "loops of the assembly", 3, assembly.getLoops());
        expect(failures, "steps of the assembly", 2, assembly.getSequence().size());
        int books = 0;
        for (int roll = 0; roll < 10_000; roll++) {
            List<ItemStack> result = assembly.rollResults(this.world.rand);
            books += count(result, Items.BOOK);
            expect(failures, "results of one assembly", 1, result.size());
        }
        expectNear(failures, "assemblies that gave the result weighted 3 to 1", 7500, books);

        try {
            ProcessingRecipes.PRESSING.add(ProcessingRecipe.builder().require(new ItemStack(Items.REEDS, 2))
                .output(new ItemStack(Items.PAPER)).build());
            failures.add("a press took a recipe of two items");
        } catch (IllegalArgumentException expected) {
            // The press works on one item, so this is refused.
        }

        for (String type : files.keySet()) {
            loadRecipe("{'conditions': [{'type': 'forge:false'}]}", type, failures);
            if (ProcessingRecipes.get(new ResourceLocation("promptcheck", type)) != null) {
                failures.add("a file could not take the " + type + " recipe out");
            }
        }
        if (ProcessingRecipes.PRESSING.find(new ItemStack(Items.REEDS))
            != ProcessingRecipes.get(new ResourceLocation("prompt", "pressing/sugar_cane"))) {
            failures.add("the press's own recipe for reeds is not called prompt:pressing/sugar_cane");
        }
        ProcessingRecipe charge = ProcessingRecipes.get(new ResourceLocation("shapeless/fire_charge"));
        ItemStack charcoal = new ItemStack(Items.COAL, 1, 1);
        if (charge == null
            || charge.getItemIngredients().stream().noneMatch(part -> part.apply(charcoal))) {
            failures.add("a mixer does not make fire charges from charcoal");
        }
    }

    private static void loadRecipe(String json, String name, List<String> failures) {
        try {
            Path folder = Files.createTempDirectory("prompt-recipes");
            Path file = folder.resolve("promptcheck").resolve(name + ".json");
            Files.createDirectory(file.getParent());
            Files.writeString(file, json.replace('\'', '"'));
            ProcessingRecipeLoader.loadFolder(folder);
            FileUtils.deleteDirectory(folder.toFile());
        } catch (IOException e) {
            failures.add("could not write a recipe file: " + e);
        }
    }

    private static ProcessingRecipe checked(String name) {
        return ProcessingRecipes.get(new ResourceLocation("promptcheck", name));
    }

    private static void expectMatch(List<String> failures, String recipe, ItemStack stack,
                                    boolean expected) {
        if (checked(recipe).matches(stack) != expected) {
            failures.add("the " + recipe + " recipe " + (expected ? "refused " : "took ") + stack
                + " " + stack.getTagCompound());
        }
    }

    /** Another mod's copper and zinc make brass over a lit burner, and nine snow blocks make ice. */
    private void readBrass(List<String> failures) {
        OreDictionary.registerOre("ingotCopper", Items.RECORD_11);
        OreDictionary.registerOre("ingotZinc", Items.RECORD_13);
        ProcessingRecipe brass = ProcessingRecipes.get(new ResourceLocation("prompt", "mixing/brass_ingot"));
        if (brass == null) {
            failures.add("the brass recipe did not load from the mod's own files");
            return;
        }
        ProcessingRecipe hotter = ProcessingRecipe.builder().require(new ItemStack(Items.RECORD_11))
            .output(new ItemStack(Items.PAPER)).requiresHeat(HeatCondition.SUPERHEATED).build();

        BlockPos pos = this.at(20, 1, 4);
        this.world.setBlockState(pos, AllBlocks.BASIN.getDefaultState());
        BasinBlockEntity basin = (BasinBlockEntity) this.world.getTileEntity(pos);
        basin.getInputInventory().setStackInSlot(0, new ItemStack(Items.RECORD_11));
        basin.getInputInventory().setStackInSlot(1, new ItemStack(Items.RECORD_13));
        for (HeatLevel heat : HeatLevel.values()) {
            this.world.setBlockState(pos.down(), AllBlocks.BLAZE_BURNER.getDefaultState()
                .withProperty(BlazeBurnerBlock.HEAT_LEVEL, heat));
            expect(failures, "a superheated recipe over a burner that is " + heat,
                heat == HeatLevel.SEETHING ? 1 : 0, BasinRecipe.match(basin, hotter) ? 1 : 0);
            expect(failures, "brass over a burner that is " + heat,
                heat.isAtLeast(HeatLevel.FADING) ? 1 : 0, BasinRecipe.match(basin, brass) ? 1 : 0);
        }
        BasinRecipe.apply(basin, brass);
        expect(failures, "brass from another mod's ingots", 2,
            count(contents(basin.getOutputInventory()), AllItems.BRASS_INGOT.get()));
        expect(failures, "copper left in the basin", 0,
            count(contents(basin.getInputInventory()), Items.RECORD_11));

        ProcessingRecipe ice = ProcessingRecipes.get(new ResourceLocation("prompt", "compacting/ice"));
        Item snow = Item.getItemFromBlock(Blocks.SNOW);
        basin.getInputInventory().setStackInSlot(0, new ItemStack(snow, 8));
        expect(failures, "ice from 8 snow blocks", 0, BasinRecipe.match(basin, ice) ? 1 : 0);
        basin.getInputInventory().setStackInSlot(0, new ItemStack(snow, 10));
        BasinRecipe.apply(basin, ice);
        expect(failures, "snow left out of 10", 1, count(contents(basin.getInputInventory()), snow));

        basin.getInputInventory().setStackInSlot(0, new ItemStack(Items.WATER_BUCKET));
        BasinRecipe.apply(basin, ProcessingRecipe.builder().require(new ItemStack(Items.WATER_BUCKET))
            .output(new ItemStack(Items.PAPER)).build());
        expect(failures, "empty buckets out of a basin", 1,
            count(contents(basin.getOutputInventory()), Items.BUCKET));
        this.readRecipeChoice(basin, failures);
        this.world.setBlockToAir(pos);
        this.world.setBlockToAir(pos.down());
    }

    /** Pearls and powder alone make an eye of ender, so redstone on top has to make a difference. */
    private void readRecipeChoice(BasinBlockEntity basin, List<String> failures) {
        ResourceLocation id = new ResourceLocation("promptcheck", "charged_pearl");
        ProcessingRecipe charged = ProcessingRecipe.builder()
            .require(new ItemStack(Items.ENDER_PEARL)).require(new ItemStack(Items.BLAZE_POWDER))
            .require(new ItemStack(Items.REDSTONE)).output(new ItemStack(Items.PAPER)).build();
        ProcessingRecipes.MIXING.add(id, charged);

        Mixer mixer = new Mixer();
        mixer.setWorld(this.world);
        mixer.setPos(basin.getPos().up(2));
        basin.getInputInventory().setStackInSlot(0, new ItemStack(Items.ENDER_PEARL));
        basin.getInputInventory().setStackInSlot(1, new ItemStack(Items.BLAZE_POWDER));
        basin.getInputInventory().setStackInSlot(2, new ItemStack(Items.REDSTONE));
        if (mixer.choose() != charged) {
            failures.add("a mixer with three ingredients went for " + mixer.choose());
        }
        ProcessingRecipes.remove(id);
        for (int slot = 0; slot < 3; slot++) {
            basin.getInputInventory().setStackInSlot(slot, ItemStack.EMPTY);
        }

        ResourceLocation eye = new ResourceLocation("ender_eye");
        ProcessingRecipes.MIXING.add(eye, charged);
        ProcessingRecipes.remove(eye);
        if (ProcessingRecipes.get(new ResourceLocation("shapeless/ender_eye")) == null) {
            failures.add("a recipe named after a crafting recipe took the converted one's place");
        }
    }

    /** A mixer that is always powered and only picks its recipe. */
    private static final class Mixer extends MechanicalMixerBlockEntity {

        @Override
        public float getSpeed() {
            return 64;
        }

        @Override
        public boolean isRunning() {
            return false;
        }

        @Override
        protected void startProcessingBasin() {}

        @Override
        public void sendData() {}

        private ProcessingRecipe choose() {
            this.updateBasin();
            return this.currentRecipe;
        }
    }

    private static void readOreNames(List<String> failures) {
        Map<String, ItemStack> names = new LinkedHashMap<>();
        names.put("ingotBrass", AllItems.BRASS_INGOT.asStack());
        names.put("ingotZinc", AllItems.ZINC_INGOT.asStack());
        names.put("nuggetBrass", AllItems.BRASS_NUGGET.asStack());
        names.put("nuggetCopper", AllItems.COPPER_NUGGET.asStack());
        names.put("nuggetZinc", AllItems.ZINC_NUGGET.asStack());
        names.put("plateBrass", AllItems.BRASS_SHEET.asStack());
        names.put("plateCardboard", AllItems.CARDBOARD.asStack());
        names.put("plateCopper", AllItems.COPPER_SHEET.asStack());
        names.put("plateGold", AllItems.GOLDEN_SHEET.asStack());
        names.put("plateIron", AllItems.IRON_SHEET.asStack());
        names.put("plateObsidian", AllItems.STURDY_SHEET.asStack());
        names.put("dustObsidian", AllItems.POWDERED_OBSIDIAN.asStack());
        names.put("rawZinc", AllItems.RAW_ZINC.asStack());
        names.put("oreZinc", AllBlocks.DEEPSLATE_ZINC_ORE.asStack());
        names.put("blockBrass", AllBlocks.BRASS_BLOCK.asStack());
        names.put("blockZinc", AllBlocks.ZINC_BLOCK.asStack());
        names.put("blockRawZinc", AllBlocks.RAW_ZINC_BLOCK.asStack());
        names.put("blockAndesiteAlloy", AllBlocks.ANDESITE_ALLOY_BLOCK.asStack());
        names.put("blockCardboard", AllBlocks.CARDBOARD_BLOCK.asStack());
        names.put("blockGlass", AllBlocks.FRAMED_GLASS.asStack());
        names.put("paneGlass", new ItemStack(Item.getByNameOrId("prompt:oak_window_pane")));
        names.put("paneGlassColorless", new ItemStack(Item.getByNameOrId("prompt:tiled_glass_pane")));
        names.put("foodFlour", AllItems.WHEAT_FLOUR.asStack());
        names.forEach((name, stack) -> {
            if (!OreDictionary.containsMatch(false, OreDictionary.getOres(name, false), stack)) {
                failures.add(name + " does not hold " + stack);
            }
        });
    }

    /** Names a block no class knows, and asks the machines about it. */
    private void readBlockNames(List<String> failures) {
        BlockPos pos = this.at(20, 0, 4);
        CopycatBlock copycat = AllBlocks.COPYCAT_STEP.get();
        ItemStack stairs = new ItemStack(Blocks.PURPUR_STAIRS);
        ItemStack bricks = new ItemStack(Blocks.END_BRICKS);
        for (int named = 0; named < 2; named++) {
            String when = named == 0 ? " before it is named" : " once it is named";
            expect(failures, "a brittle bone block" + when, named,
                BlockMovementChecks.isBrittle(Blocks.BONE_BLOCK.getDefaultState()) ? 1 : 0);
            expect(failures, "a stuck purpur pillar" + when, named, BlockMovementChecks
                .isMovementAllowed(Blocks.PURPUR_PILLAR.getDefaultState(), this.world, pos) ? 0 : 1);
            expect(failures, "a dandelion taken along" + when, named, BlockMovementChecks
                .isMovementNecessary(Blocks.YELLOW_FLOWER.getDefaultState(), this.world, pos) ? 1 : 0);
            expect(failures, "a copycat of stairs" + when, named,
                copycat.getAcceptedBlockState(this.world, pos, stairs, EnumFacing.UP) == null ? 0 : 1);
            expect(failures, "a copycat refusing end bricks" + when, named,
                copycat.getAcceptedBlockState(this.world, pos, bricks, EnumFacing.UP) == null ? 1 : 0);
            this.world.setBlockState(pos, Blocks.NETHER_BRICK.getDefaultState());
            expect(failures, "a fan blasting through nether brick" + when, named,
                FanProcessingType.BLASTING.isValidAt(this.world, pos) ? 1 : 0);
            // No item is a repeater's block, so it is known by what it drops.
            this.world.setBlockState(pos, Blocks.UNPOWERED_REPEATER.getDefaultState());
            expect(failures, "a fan washing through a repeater" + when, named,
                FanProcessingType.SPLASHING.isValidAt(this.world, pos) ? 1 : 0);
            this.world.setBlockToAir(pos);

            OreDictionary.registerOre("promptBrittle", Blocks.BONE_BLOCK);
            OreDictionary.registerOre("promptNonMovable", Blocks.PURPUR_PILLAR);
            OreDictionary.registerOre("promptMovableEmptyCollider", Blocks.YELLOW_FLOWER);
            OreDictionary.registerOre("promptCopycatAllow", stairs);
            OreDictionary.registerOre("promptCopycatDeny", bricks);
            OreDictionary.registerOre("promptFanProcessingCatalystsBlasting", Blocks.NETHER_BRICK);
            OreDictionary.registerOre("promptFanProcessingCatalystsSplashing", Items.REPEATER);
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

    /** Ten thousand rolls stay within 250 of their mean, unless the odds are wrong. */
    private static void expectNear(List<String> failures, String what, int expected, int actual) {
        if (Math.abs(actual - expected) > 250) {
            failures.add(what + ": " + actual + ", expected about " + expected);
        }
    }

    private static void expect(List<String> failures, String what, int expected, int actual) {
        if (actual != expected) {
            failures.add(what + ": " + actual + ", expected " + expected);
        }
    }
}
