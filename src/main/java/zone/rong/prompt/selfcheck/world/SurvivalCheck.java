/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionUtils;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.crafting.IShapedRecipe;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllFluids;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.belt.item.BeltConnectorItem;
import zone.rong.prompt.content.kinetics.crafter.GroupedItems;
import zone.rong.prompt.content.kinetics.crafter.RecipeGridHandler;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.kinetics.saw.SawBlockEntity;
import zone.rong.prompt.content.processing.recipe.ProcessingOutput;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.content.processing.recipe.SequencedAssemblyRecipe;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Everything a player without the creative tab needs, which is recipes, drops and machines. */
public final class SurvivalCheck implements WorldCheck {

    private static final GameProfile PROFILE =
        new GameProfile(UUID.fromString("7b0c1f7e-4c52-4d0a-9a3e-1f7ad0b1c9e2"), "survivor");

    private static final List<ProcessingRecipes> MACHINES = List.of(ProcessingRecipes.PRESSING,
        ProcessingRecipes.MILLING, ProcessingRecipes.CRUSHING, ProcessingRecipes.MIXING,
        ProcessingRecipes.COMPACTING, ProcessingRecipes.CUTTING, ProcessingRecipes.SPLASHING,
        ProcessingRecipes.HAUNTING, ProcessingRecipes.POLISHING, ProcessingRecipes.FILLING,
        ProcessingRecipes.EMPTYING, ProcessingRecipes.DEPLOYING, ProcessingRecipes.ITEM_APPLICATION,
        ProcessingRecipes.SEQUENCED_ASSEMBLY);

    /** What the ground holds. */
    private static final List<String> FOUND = List.of("raw_copper", "raw_zinc", "copper_ore",
        "zinc_ore", "asurine", "calcite", "crimsite", "deepslate", "dripstone_block", "limestone",
        "ochrum", "scorchia", "scoria", "tuff", "veridium");

    /** What comes out of the world, or of a machine that has no recipe for it. */
    private static final Set<String> NO_RECIPE = Set.of(
        "andesite_encased_cogwheel", "andesite_encased_large_cogwheel", "andesite_encased_shaft",
        "brass_encased_cogwheel", "brass_encased_large_cogwheel", "brass_encased_shaft",
        "encased_fluid_pipe", "glass_fluid_pipe", "metal_girder_encased_shaft",
        "blaze_burner", "lit_blaze_burner", "steam_whistle_extension", "copycat_bars", "copycat_base",
        "track_switch", "copper_backtank_placeable", "netherite_backtank_placeable",
        "cardboard_package_10x12", "cardboard_package_10x8", "cardboard_package_12x10",
        "cardboard_package_12x12", "minecart_contraption", "chest_minecart_contraption",
        "furnace_minecart_contraption", "schematic", "shopping_list", "deepslate_zinc_ore",
        "chromatic_compound", "refined_radiance", "refined_radiance_casing", "shadow_steel",
        "shadow_steel_casing", "handheld_worldshaper",
        "crushed_raw_aluminum", "crushed_raw_lead", "crushed_raw_nickel", "crushed_raw_osmium",
        "crushed_raw_platinum", "crushed_raw_quicksilver", "crushed_raw_silver", "crushed_raw_tin",
        "crushed_raw_uranium");

    private WorldServer world;

    private BlockPos plot;

    private FakePlayer player;

    private int ticks;

    @Override
    public void build(WorldServer world, BlockPos plot) {
        this.world = world;
        this.plot = plot;
        this.player = FakePlayerFactory.get(world, PROFILE);

        this.put(2, 1, 2, AllBlocks.DEPOT.getDefaultState());
        this.press(2, 3, 2);
        this.insert(2, 1, 2, new ItemStack(Items.IRON_INGOT));

        this.put(5, 1, 2, AllBlocks.DEPOT.getDefaultState());
        this.player.setHeldItem(EnumHand.MAIN_HAND, AllBlocks.SPOUT.asStack());
        this.player.getHeldItemMainhand().onItemUse(this.player, world, this.at(5, 1, 2),
            EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1.0F, 0.5F);
        this.fluids(5, 3, 2).fill(new FluidStack(FluidRegistry.WATER, 1000), true);
        this.insert(5, 1, 2, new ItemStack(Items.GLASS_BOTTLE));

        this.put(8, 1, 2, AllBlocks.DEPOT.getDefaultState());
        this.put(8, 3, 2, AllBlocks.DEPLOYER.getDefaultState()
            .withProperty(DirectionalAxisKineticBlock.FACING, EnumFacing.DOWN)
            .withProperty(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, false));
        this.motor(8, 3, 1, 128);

        this.put(11, 1, 2, AllBlocks.ITEM_DRAIN.getDefaultState());
        this.insert(11, 1, 2, waterBottle());

        this.put(14, 1, 2, AllBlocks.MECHANICAL_SAW.getDefaultState()
            .withProperty(DirectionalAxisKineticBlock.FACING, EnumFacing.UP)
            .withProperty(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, false));
        this.motor(14, 1, 1, 128);
        ((SawBlockEntity) world.getTileEntity(this.at(14, 1, 2))).getFiltering()
            .setFilter(new ItemStack(item("andesite_ladder")));
        this.insert(14, 1, 2, AllItems.ANDESITE_ALLOY.asStack());

        IBlockState shaft = AllBlocks.SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Z);
        this.put(2, 1, 7, shaft);
        this.put(8, 1, 7, shaft);
        BeltConnectorItem.createBelts(world, this.at(2, 1, 7), this.at(8, 1, 7));
        this.put(9, 1, 7, Blocks.STONE.getDefaultState());
        this.motor(2, 1, 6, -64);
        this.press(5, 3, 7);

        MinecraftForge.EVENT_BUS.register(this);
    }

    /** The deployer and the belt take nothing until they have ticked. */
    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && ++this.ticks == 5) {
            this.insert(8, 3, 2, new ItemStack(Blocks.PLANKS));
            this.insert(8, 1, 2, AllBlocks.SHAFT.asStack());
            this.insert(3, 1, 7, new ItemStack(Items.GOLD_INGOT, 2));
            MinecraftForge.EVENT_BUS.unregister(this);
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.expectOn(failures, "under a press", 2, 1, 2, AllItems.IRON_SHEET.asStack());
        this.expectOn(failures, "under a deployer", 8, 1, 2, AllBlocks.COGWHEEL.asStack());
        expect(failures, "bottles rolled off a drain",
            this.dropped(this.at(11, 1, 3), new ItemStack(Items.GLASS_BOTTLE)), 1);
        FluidStack drained = this.fluids(11, 1, 2).drain(1000, false);
        expect(failures, "water from a bottle", drained == null ? 0 : drained.amount, 250);
        ItemStack bottle = this.items(5, 1, 2).getStackInSlot(0);
        expect(failures, "bottle under a spout",
            bottle.getItem() == Items.POTIONITEM && PotionUtils.getPotionFromItem(bottle) == PotionTypes.WATER,
            true);
        expect(failures, "ladders from a saw",
            this.dropped(this.at(14, 1, 2), new ItemStack(item("andesite_ladder"))), 2);
        List<ItemStack> carried = ((BeltBlockEntity) world.getTileEntity(this.at(2, 1, 7))).getInventory()
            .getTransportedItems().stream().map(item -> item.stack).toList();
        expect(failures, "what a belt carried under a press", carried.toString(),
            List.of(AllItems.GOLDEN_SHEET.asStack(), AllItems.GOLDEN_SHEET.asStack()).toString());

        this.readAssembly(failures);
        this.readCasing(failures);
        this.readCrafter(failures);
        this.readToolbox(failures);
        this.readDrops(failures);
        this.readCollisions(failures);
        readReachable(failures);
    }

    private void readAssembly(List<String> failures) {
        ItemStack track = new ItemStack(Blocks.STONE_SLAB);
        for (int step = 1; step <= 3; step++) {
            ProcessingRecipe recipe = step == 3 ? ProcessingRecipes.PRESSING.find(track)
                : ProcessingRecipes.DEPLOYING.find(track, new ItemStack(Items.IRON_NUGGET));
            if (recipe == null) {
                failures.add("no machine takes a track at step " + step);
                return;
            }
            track = recipe.rollResults(this.world.rand).get(0);
        }
        expect(failures, "assembled track", track.getItem(), item("track"));
        expect(failures, "tag left on a track", track.hasTagCompound(), false);
    }

    private void readCasing(List<String> failures) {
        BlockPos log = this.at(2, 1, 11);
        this.world.setBlockState(log, Blocks.LOG.getDefaultState());
        ItemStack alloy = AllItems.ANDESITE_ALLOY.asStack(3);
        this.player.capabilities.isCreativeMode = false;
        this.player.setHeldItem(EnumHand.MAIN_HAND, alloy);
        ForgeHooks.onRightClickBlock(this.player, EnumHand.MAIN_HAND, log, EnumFacing.UP,
            new Vec3d(0.5, 1, 0.5));
        expect(failures, "log with andesite alloy on it", this.world.getBlockState(log).getBlock(),
            AllBlocks.ANDESITE_CASING.get());
        expect(failures, "alloy left in the hand", alloy.getCount(), 2);
    }

    private void readCrafter(List<String> failures) {
        GroupedItems grid = new GroupedItems();
        String[] rows = { " AAA ", "AAPAA", "APSPA", "AAPAA", " AAA " };
        for (int y = 0; y < 5; y++) {
            for (int x = 0; x < 5; x++) {
                grid.grid.put(GroupedItems.key(x, 4 - y), switch (rows[y].charAt(x)) {
                    case 'A' -> AllItems.ANDESITE_ALLOY.asStack();
                    case 'P' -> new ItemStack(Blocks.PLANKS);
                    case 'S' -> new ItemStack(Blocks.STONE);
                    default -> ItemStack.EMPTY;
                });
            }
        }
        ItemStack wheels = RecipeGridHandler.tryToApplyRecipe(this.world, grid);
        expect(failures, "crushing wheels from crafters", wheels == null ? null : wheels.getItem(),
            item("crushing_wheel"));
        expect(failures, "crafter recipes", RecipeGridHandler.RECIPES.size(), 4);
    }

    private void readToolbox(List<String> failures) {
        ItemStack toolbox = AllBlocks.toolbox(EnumDyeColor.BROWN).asStack();
        toolbox.setTagCompound(new NBTTagCompound());
        toolbox.getTagCompound().setInteger("Kept", 7);
        ItemStack dyed = this.craft(toolbox, new ItemStack(Items.DYE, 1, EnumDyeColor.RED.getDyeDamage()));
        expect(failures, "dyed toolbox", dyed.getItem(), AllBlocks.toolbox(EnumDyeColor.RED).asItem());
        expect(failures, "contents of a dyed toolbox", dyed.getTagCompound(), toolbox.getTagCompound());

        ItemStack filter = AllItems.FILTER.asStack();
        filter.setTagCompound(toolbox.getTagCompound().copy());
        ItemStack copies = this.craft(filter, AllItems.FILTER.asStack(), AllItems.FILTER.asStack());
        expect(failures, "copies of a filter", copies.getCount(), 3);
        expect(failures, "a copied filter's list", copies.getTagCompound(), filter.getTagCompound());
    }

    private void readDrops(List<String> failures) {
        this.expectDrops(failures, "andesite_encased_shaft", AllBlocks.SHAFT.asStack());
        this.expectDrops(failures, "brass_encased_large_cogwheel", AllBlocks.LARGE_COGWHEEL.asStack());
        this.expectDrops(failures, "encased_fluid_pipe", AllBlocks.FLUID_PIPE.asStack());
        this.expectDrops(failures, "metal_girder_encased_shaft", AllBlocks.METAL_GIRDER.asStack(),
            AllBlocks.SHAFT.asStack());
        this.expectDrops(failures, "copycat_base");
        this.expectDrops(failures, "zinc_ore", AllItems.RAW_ZINC.asStack());
        this.expectDrops(failures, "copper_ore", AllItems.RAW_COPPER.asStack(3));
        this.expectDrops(failures, "zinc_block", new ItemStack(item("zinc_block")));
    }

    private void expectDrops(List<String> failures, String name, ItemStack... wanted) {
        Block block = Block.REGISTRY.getObject(new ResourceLocation(Prompt.ID, name));
        NonNullList<ItemStack> drops = NonNullList.create();
        block.getDrops(drops, this.world, this.at(2, 1, 13), block.getDefaultState(), 0);
        expect(failures, "drops of " + name, drops.toString(), List.of(wanted).toString());
    }

    /** Lays each crafting recipe out and asks what it makes, so two of the same shape show up. */
    private void readCollisions(List<String> failures) {
        int read = 0;
        for (IRecipe recipe : ForgeRegistries.RECIPES) {
            if (!recipe.getRegistryName().getNamespace().equals(Prompt.ID) || recipe.isDynamic()) {
                continue;
            }
            read++;
            InventoryCrafting grid = grid();
            int width = recipe instanceof IShapedRecipe shaped ? shaped.getRecipeWidth() : 3;
            List<Ingredient> parts = recipe.getIngredients();
            for (int index = 0; index < parts.size(); index++) {
                ItemStack[] stacks = parts.get(index).getMatchingStacks();
                if (stacks.length > 0) {
                    grid.setInventorySlotContents(index / width * 3 + index % width, stacks[0].copy());
                } else if (parts.get(index) != Ingredient.EMPTY) {
                    failures.add(recipe.getRegistryName() + " asks for an item that does not exist");
                }
            }
            IRecipe found = CraftingManager.findMatchingRecipe(grid, this.world);
            // Another mod may want the same grid, as two that add copper do.
            boolean foreign = found != null && !found.getRegistryName().getNamespace().equals(Prompt.ID)
                && !found.getRegistryName().getNamespace().equals("minecraft");
            if (found != recipe && !foreign && (found == null || !ItemStack.areItemStacksEqual(
                found.getRecipeOutput(), recipe.getRecipeOutput()))) {
                failures.add("the grid of " + recipe.getRegistryName() + " makes "
                    + (found == null ? "nothing" : found.getRegistryName()));
            }
        }
        expect(failures, "whether the crafting recipes loaded", read > 400, true);
    }

    /** Starts from vanilla's items and the ground, and applies every recipe until nothing is new. */
    private static void readReachable(List<String> failures) {
        Map<Item, List<ItemStack>> have = new HashMap<>();
        for (Item item : ForgeRegistries.ITEMS) {
            if (item.getRegistryName().getNamespace().equals("minecraft")) {
                for (int meta = 0; meta < (item.getHasSubtypes() ? 16 : 1); meta++) {
                    gain(have, new ItemStack(item, 1, meta));
                }
            }
        }
        FOUND.forEach(name -> gain(have, new ItemStack(item(name))));
        gain(have, waterBottle());
        Set<String> fluids = new HashSet<>(List.of("water", "lava", "milk"));

        List<ProcessingRecipe> processing = new ArrayList<>();
        MACHINES.forEach(machine -> processing.addAll(machine.all()));
        List<IRecipe> crafting = new ArrayList<>(ForgeRegistries.RECIPES.getValuesCollection());
        crafting.addAll(RecipeGridHandler.RECIPES.values());
        boolean grew = true;
        while (grew) {
            grew = false;
            for (IRecipe recipe : crafting) {
                if (!recipe.getRecipeOutput().isEmpty() && has(have, recipe.getIngredients())) {
                    grew |= gain(have, recipe.getRecipeOutput());
                }
            }
            for (Map.Entry<ItemStack, ItemStack> smelting
                : FurnaceRecipes.instance().getSmeltingList().entrySet()) {
                if (has(have, List.of(Ingredient.fromStacks(smelting.getKey())))) {
                    grew |= gain(have, smelting.getValue());
                }
            }
            for (ProcessingRecipe recipe : processing) {
                if (!has(have, recipe.getItemIngredients()) || recipe.getFluidIngredients().stream()
                    .anyMatch(wanted -> wanted.fluids().stream().noneMatch(fluids::contains))) {
                    continue;
                }
                if (recipe instanceof SequencedAssemblyRecipe assembly) {
                    grew |= gain(have, assembly.getTransitionalItem());
                    if (assembly.getSequence().stream()
                        .anyMatch(step -> !has(have, step.recipe().getItemIngredients()))) {
                        continue;
                    }
                }
                for (ProcessingOutput result : recipe.getResults()) {
                    grew |= gain(have, result.stack());
                }
                for (FluidStack fluid : recipe.getFluidResults()) {
                    grew |= fluids.add(fluid.getFluid().getName());
                }
            }
            for (EnumDyeColor color : EnumDyeColor.values()) {
                if (have.containsKey(AllBlocks.toolbox(EnumDyeColor.BROWN).asItem())) {
                    grew |= gain(have, AllBlocks.toolbox(color).asStack());
                }
            }
            grew |= fluids.contains(AllFluids.HONEY.getName()) && gain(have, AllItems.HONEY_BUCKET.asStack());
            grew |= fluids.contains(AllFluids.CHOCOLATE.getName())
                && gain(have, AllItems.CHOCOLATE_BUCKET.asStack());
        }

        Set<String> missing = new TreeSet<>();
        Set<String> needless = new TreeSet<>();
        for (Item item : ForgeRegistries.ITEMS) {
            String name = item.getRegistryName().getPath();
            if (!item.getRegistryName().getNamespace().equals(Prompt.ID) || name.contains("creative")
                || name.startsWith("rare_")) {
                continue;
            }
            if (have.containsKey(item)) {
                if (NO_RECIPE.contains(name)) {
                    needless.add(name);
                }
            } else if (!NO_RECIPE.contains(name)) {
                missing.add(name);
            }
        }
        expect(failures, "items out of a survival player's reach", missing, Set.of());
        expect(failures, "items wrongly listed as having no recipe", needless, Set.of());
    }

    private static boolean has(Map<Item, List<ItemStack>> have, List<Ingredient> wanted) {
        for (Ingredient ingredient : wanted) {
            if (ingredient == Ingredient.EMPTY) {
                continue;
            }
            boolean found = false;
            for (ItemStack stack : ingredient.getMatchingStacks()) {
                found |= have.getOrDefault(stack.getItem(), List.of()).stream().anyMatch(ingredient::apply);
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    private static boolean gain(Map<Item, List<ItemStack>> have, ItemStack stack) {
        List<ItemStack> known = have.computeIfAbsent(stack.getItem(), item -> new ArrayList<>());
        if (known.stream().anyMatch(stack::isItemEqual)) {
            return false;
        }
        return known.add(stack);
    }

    private ItemStack craft(ItemStack... stacks) {
        InventoryCrafting grid = grid();
        for (int slot = 0; slot < stacks.length; slot++) {
            grid.setInventorySlotContents(slot, stacks[slot].copy());
        }
        return CraftingManager.findMatchingResult(grid, this.world);
    }

    private static InventoryCrafting grid() {
        return new InventoryCrafting(new Container() {
            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return false;
            }
        }, 3, 3);
    }

    private static ItemStack waterBottle() {
        return PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM), PotionTypes.WATER);
    }

    private void press(int x, int y, int z) {
        this.put(x, y, z, AllBlocks.MECHANICAL_PRESS.getDefaultState()
            .withProperty(HorizontalKineticBlock.HORIZONTAL_FACING, EnumFacing.NORTH));
        this.motor(x, y, z - 1, 128);
    }

    private void motor(int x, int y, int z, int speed) {
        this.put(x, y, z, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.SOUTH));
        ((CreativeMotorBlockEntity) this.world.getTileEntity(this.at(x, y, z))).setGeneratedSpeed(speed);
    }

    private void put(int x, int y, int z, IBlockState state) {
        this.world.setBlockState(this.at(x, y, z), state);
    }

    private BlockPos at(int x, int y, int z) {
        return this.plot.add(x, y, z);
    }

    private IItemHandler items(int x, int y, int z) {
        TileEntity blockEntity = this.world.getTileEntity(this.at(x, y, z));
        return blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.NORTH);
    }

    private IFluidHandler fluids(int x, int y, int z) {
        return this.world.getTileEntity(this.at(x, y, z))
            .getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.NORTH);
    }

    private void insert(int x, int y, int z, ItemStack stack) {
        this.items(x, y, z).insertItem(0, stack, false);
    }

    private void expectOn(List<String> failures, String where, int x, int y, int z, ItemStack wanted) {
        IItemHandler items = this.items(x, y, z);
        List<String> found = new ArrayList<>();
        for (int slot = 0; slot < items.getSlots(); slot++) {
            if (!items.getStackInSlot(slot).isEmpty()) {
                found.add(items.getStackInSlot(slot).toString());
            }
        }
        expect(failures, "what lies " + where, found, List.of(wanted.toString()));
    }

    private int dropped(BlockPos pos, ItemStack wanted) {
        return this.world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(pos).grow(4))
            .stream().map(EntityItem::getItem).filter(wanted::isItemEqual)
            .mapToInt(ItemStack::getCount).sum();
    }

    private static Item item(String name) {
        return Item.REGISTRY.getObject(new ResourceLocation(Prompt.ID, name));
    }

    private static void expect(List<String> failures, String what, Object found, Object wanted) {
        if (!Objects.equals(found, wanted)) {
            failures.add(what + " is " + found + ", expected " + wanted);
        }
    }
}
