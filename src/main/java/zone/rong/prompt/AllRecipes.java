/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import java.util.List;

import com.google.common.base.CaseFormat;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.oredict.DyeUtils;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.OreIngredient;
import net.minecraftforge.registries.IForgeRegistryEntry;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlockItem;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlock;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipe;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import zone.rong.prompt.content.trains.schedule.ScheduleItem;
import zone.rong.prompt.foundation.utility.DyeNames;

/** The recipes that cannot be written as JSON, which are the furnace's and two crafting ones. */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class AllRecipes {

    /** The metals Create crushes for other mods. */
    private static final List<String> COMPAT_METALS = List.of("aluminum", "lead", "nickel", "osmium",
        "platinum", "quicksilver", "silver", "tin", "uranium");

    /** The gems whose ores Create crushes for other mods. */
    private static final List<String> COMPAT_GEMS = List.of("alexandrite", "ammolite", "aquamarine",
        "black_diamond", "carnelian", "citrine", "garnet", "heliodor", "iolite", "kyanite", "moldavite",
        "opal", "pearl", "peridot", "rose_quartz", "ruby", "sapphire", "tanzanite", "topaz", "turquoise",
        "white_diamond");

    private static final List<String> PLATE_METALS = List.of("Aluminum", "Constantan", "Electrum",
        "Lead", "Nickel", "Silver", "Steel", "Uranium");

    private static final List<String> WIRE_METALS =
        List.of("Aluminum", "Copper", "Electrum", "Lead", "Steel");

    private AllRecipes() {}

    public static void registerSmelting() {
        ItemStack copper = AllItems.COPPER_INGOT.asStack();
        ItemStack zinc = AllItems.ZINC_INGOT.asStack();
        GameRegistry.addSmelting(AllBlocks.COPPER_ORE.asStack(), copper, 0.7F);
        GameRegistry.addSmelting(AllItems.RAW_COPPER.asStack(), copper, 0.7F);
        GameRegistry.addSmelting(crushed("copper"), copper, 0.1F);
        GameRegistry.addSmelting(AllBlocks.ZINC_ORE.asStack(), zinc, 1.0F);
        GameRegistry.addSmelting(AllBlocks.DEEPSLATE_ZINC_ORE.asStack(), zinc, 1.0F);
        GameRegistry.addSmelting(AllItems.RAW_ZINC.asStack(), zinc, 0.7F);
        GameRegistry.addSmelting(crushed("zinc"), zinc, 0.1F);
        GameRegistry.addSmelting(crushed("iron"), new ItemStack(Items.IRON_INGOT), 0.1F);
        GameRegistry.addSmelting(crushed("gold"), new ItemStack(Items.GOLD_INGOT), 0.1F);
        GameRegistry.addSmelting(AllItems.DOUGH.asStack(), new ItemStack(Items.BREAD), 0.0F);
        GameRegistry.addSmelting(Blocks.SOUL_SAND, new ItemStack(AllBlocks.rawStone("scoria").get()), 0.0F);
        for (String glass : new String[] {
            "framed_glass", "horizontal_framed_glass", "vertical_framed_glass", "tiled_glass" }) {
            GameRegistry.addSmelting(item(glass), new ItemStack(Blocks.GLASS), 0.0F);
            GameRegistry.addSmelting(item(glass + "_pane"), new ItemStack(Blocks.GLASS_PANE), 0.0F);
        }

        for (String metal : COMPAT_METALS) {
            String name = CaseFormat.LOWER_UNDERSCORE.to(CaseFormat.UPPER_CAMEL, metal);
            ItemStack ingot = firstOre("ingot" + name);
            if (!ingot.isEmpty()) {
                GameRegistry.addSmelting(crushed(metal), ingot, 0.1F);
            }
            ItemStack nugget = firstOre("nugget" + name);
            if (!nugget.isEmpty()) {
                ProcessingRecipes.SPLASHING.add(ProcessingRecipe.builder().require(crushed(metal))
                    .output(ItemHandlerHelper.copyStackWithSize(nugget, 9)).build());
            }
        }
        registerCompat();
    }

    /** Create's recipes for other mods that go by ore name, so any mod that uses the name gets them. */
    private static void registerCompat() {
        for (String gem : COMPAT_GEMS) {
            String name = CaseFormat.LOWER_UNDERSCORE.to(CaseFormat.UPPER_CAMEL, gem);
            crushGemOre("ore" + name, "gem" + name);
        }
        crushGemOre("oreApatite", "gemApatite");
        crushGemOre("oreCinnabar", "crystalCinnabar");
        crushGemOre("oreSaltpeter", "dustSaltpeter");
        crushGemOre("oreSulfur", "dustSulfur");

        convert(ProcessingRecipes.MILLING, "crystalCertusQuartz", "dustCertusQuartz", 1, 200);
        convert(ProcessingRecipes.MILLING, "crystalFluix", "dustFluix", 1, 200);
        convert(ProcessingRecipes.MILLING, "enderpearl", "dustEnderPearl", 1, 100);
        convert(ProcessingRecipes.CRUSHING, "fuelCoke", "dustCoke", 1, 200);
        convert(ProcessingRecipes.CRUSHING, "blockFuelCoke", "dustCoke", 9, 200);
        for (String metal : PLATE_METALS) {
            convert(ProcessingRecipes.PRESSING, "ingot" + metal, "plate" + metal, 1, 0);
        }
        for (String metal : WIRE_METALS) {
            convert(ProcessingRecipes.CUTTING, "plate" + metal, "wire" + metal, 2, 50);
        }

        for (EnumDyeColor colour : EnumDyeColor.values()) {
            String petal = "petal" + CaseFormat.LOWER_UNDERSCORE.to(CaseFormat.UPPER_CAMEL,
                DyeNames.of(colour));
            if (!firstOre(petal).isEmpty()) {
                ProcessingRecipes.MILLING.add(ProcessingRecipe.builder().require(new OreIngredient(petal))
                    .output(new ItemStack(Items.DYE, 1, colour.getDyeDamage())).duration(50).build());
            }
        }
        if (!firstOre("boneWithered").isEmpty()) {
            ItemStack meal = new ItemStack(Items.DYE, 3, EnumDyeColor.WHITE.getDyeDamage());
            ProcessingRecipes.MILLING.add(ProcessingRecipe.builder()
                .require(new OreIngredient("boneWithered"))
                .output(meal)
                .output(new ItemStack(Items.DYE, 1, EnumDyeColor.BLACK.getDyeDamage()), 0.25F)
                .output(meal.copy(), 0.25F)
                .duration(100).build());
        }
    }

    private static void convert(ProcessingRecipes machine, String input, String output, int count,
                                int duration) {
        ItemStack result = firstOre(output);
        if (!result.isEmpty() && !firstOre(input).isEmpty()) {
            machine.add(ProcessingRecipe.builder().require(new OreIngredient(input))
                .output(ItemHandlerHelper.copyStackWithSize(result, count)).duration(duration).build());
        }
    }

    private static void crushGemOre(String ore, String gem) {
        ItemStack result = firstOre(gem);
        if (!result.isEmpty() && !firstOre(ore).isEmpty()) {
            ProcessingRecipes.CRUSHING.add(ProcessingRecipe.builder().require(new OreIngredient(ore))
                .output(ItemHandlerHelper.copyStackWithSize(result, 2))
                .output(ItemHandlerHelper.copyStackWithSize(result, 1), 0.25F)
                .output(AllItems.EXPERIENCE_NUGGET.asStack(), 0.75F)
                .output(new ItemStack(Blocks.COBBLESTONE), 0.12F)
                .duration(350).build());
        }
    }

    private static ItemStack firstOre(String name) {
        for (ItemStack ore : OreDictionary.getOres(name, false)) {
            return ore.getMetadata() == OreDictionary.WILDCARD_VALUE
                ? new ItemStack(ore.getItem()) : ore;
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack crushed(String metal) {
        return item("crushed_raw_" + metal);
    }

    private static ItemStack item(String name) {
        return new ItemStack(Item.REGISTRY.getObject(new ResourceLocation(Prompt.ID, name)));
    }

    @SubscribeEvent
    public static void onRegister(RegistryEvent.Register<IRecipe> event) {
        event.getRegistry().registerAll(
            new ToolboxDyeing().setRegistryName(Prompt.ID, "toolbox_dyeing"),
            new ItemCopying().setRegistryName(Prompt.ID, "item_copying"));
    }

    /** Any toolbox and a dye. The contents stay in it. */
    private static final class ToolboxDyeing extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {

        @Override
        public boolean matches(InventoryCrafting grid, World world) {
            return !this.getCraftingResult(grid).isEmpty();
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting grid) {
            ItemStack toolbox = ItemStack.EMPTY;
            EnumDyeColor color = null;
            for (int slot = 0; slot < grid.getSizeInventory(); slot++) {
                ItemStack stack = grid.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (toolbox.isEmpty()
                    && net.minecraft.block.Block.getBlockFromItem(stack.getItem()) instanceof ToolboxBlock) {
                    toolbox = stack;
                } else if (color == null && DyeUtils.isDye(stack)) {
                    color = DyeUtils.colorFromStack(stack).orElseThrow();
                } else {
                    return ItemStack.EMPTY;
                }
            }
            if (toolbox.isEmpty() || color == null) {
                return ItemStack.EMPTY;
            }
            ItemStack dyed = AllBlocks.toolbox(color).asStack();
            dyed.setTagCompound(toolbox.hasTagCompound() ? toolbox.getTagCompound().copy() : null);
            return dyed;
        }

        @Override
        public boolean canFit(int width, int height) {
            return width * height >= 2;
        }

        @Override
        public ItemStack getRecipeOutput() {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean isDynamic() {
            return true;
        }
    }

    /** One written clipboard, filter or schedule and any number of blank ones. */
    private static final class ItemCopying extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {

        @Override
        public boolean matches(InventoryCrafting grid, World world) {
            return !this.getCraftingResult(grid).isEmpty();
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting grid) {
            ItemStack original = ItemStack.EMPTY;
            Item item = null;
            int count = 0;
            for (int slot = 0; slot < grid.getSizeInventory(); slot++) {
                ItemStack stack = grid.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (item != null && item != stack.getItem() || !canCopy(stack.getItem())) {
                    return ItemStack.EMPTY;
                }
                item = stack.getItem();
                count++;
                if (stack.hasTagCompound()) {
                    if (!original.isEmpty()) {
                        return ItemStack.EMPTY;
                    }
                    original = stack;
                }
            }
            return count < 2 || original.isEmpty() ? ItemStack.EMPTY
                : ItemHandlerHelper.copyStackWithSize(original, count);
        }

        private static boolean canCopy(Item item) {
            return item instanceof ClipboardBlockItem || item instanceof FilterItem
                || item instanceof ScheduleItem;
        }

        @Override
        public boolean canFit(int width, int height) {
            return width * height >= 2;
        }

        @Override
        public ItemStack getRecipeOutput() {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean isDynamic() {
            return true;
        }
    }
}
