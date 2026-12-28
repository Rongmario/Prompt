/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import net.minecraft.init.Blocks;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import zone.rong.prompt.api.contraption.BlockMovementChecks;
import zone.rong.prompt.api.contraption.BlockMovementChecks.CheckResult;
import zone.rong.prompt.backport.registrate.BlockEntry;

/**
 * Create's tags as ore dictionary names.
 *
 * <p>The constants stand for the block tags that change how a machine treats a block. They start
 * empty, since the blocks Create lists are known to the classes that ask. A pack or another mod
 * extends one by registering a block's item under its name.
 */
public enum AllOreDictionary {

    /** Comes along with whatever holds it up. */
    BRITTLE("promptBrittle"),

    COPYCAT_ALLOW("promptCopycatAllow"),

    COPYCAT_DENY("promptCopycatDeny"),

    /** Can be picked as the filter of contraption controls. */
    CONTRAPTION_CONTROLLED("promptContraptionControlled"),

    FAN_BLASTING("promptFanProcessingCatalystsBlasting"),

    FAN_SPLASHING("promptFanProcessingCatalystsSplashing"),

    FAN_SMOKING("promptFanProcessingCatalystsSmoking"),

    FAN_HAUNTING("promptFanProcessingCatalystsHaunting"),

    /** Worth moving even though nothing collides with it. */
    MOVABLE_EMPTY_COLLIDER("promptMovableEmptyCollider"),

    /** Stops any contraption that would take it. */
    NON_MOVABLE("promptNonMovable"),

    /** Counts as a sail on a windmill, as sails and wool do. */
    WINDMILL_SAILS("promptWindmillSails"),

    /** Picked up by a wrench while sneaking, as redstone parts and rails are. */
    WRENCH_PICKUP("promptWrenchPickup");

    private static final Random RANDOM = new Random();

    private final String oreName;

    AllOreDictionary(String oreName) {
        this.oreName = oreName;
    }

    public boolean matches(ItemStack stack) {
        for (ItemStack ore : OreDictionary.getOres(this.oreName, false)) {
            if (OreDictionary.itemMatches(ore, stack, false)) {
                return true;
            }
        }
        return false;
    }

    public boolean matches(IBlockState state) {
        if (OreDictionary.getOres(this.oreName, false).isEmpty()) {
            return false;
        }
        Block block = state.getBlock();
        Item item = Item.getItemFromBlock(block);
        if (item == Items.AIR) {
            // A repeater, dust and a lit lamp are not the block of any item, but drop theirs.
            item = block.getItemDropped(state, RANDOM, 0);
        }
        return this.matches(new ItemStack(item, 1, block.damageDropped(state)));
    }

    /** Runs once every item is registered, because the dictionary keeps them by id. */
    static void register() {
        ore(AllItems.BRASS_INGOT.asStack(), "ingotBrass");
        ore(AllItems.COPPER_INGOT.asStack(), "ingotCopper");
        ore(AllItems.ZINC_INGOT.asStack(), "ingotZinc");

        ore(AllItems.BRASS_NUGGET.asStack(), "nuggetBrass");
        ore(AllItems.COPPER_NUGGET.asStack(), "nuggetCopper");
        ore(AllItems.ZINC_NUGGET.asStack(), "nuggetZinc");

        ore(AllItems.BRASS_SHEET.asStack(), "plateBrass");
        ore(AllItems.CARDBOARD.asStack(), "plateCardboard");
        ore(AllItems.COPPER_SHEET.asStack(), "plateCopper");
        ore(AllItems.GOLDEN_SHEET.asStack(), "plateGold");
        ore(AllItems.IRON_SHEET.asStack(), "plateIron");
        ore(AllItems.STURDY_SHEET.asStack(), "plateObsidian");

        ore(AllItems.POWDERED_OBSIDIAN.asStack(), "dustObsidian");
        ore(AllItems.RAW_COPPER.asStack(), "rawCopper");
        ore(AllItems.RAW_ZINC.asStack(), "rawZinc");
        ore(AllBlocks.COPPER_ORE.asStack(), "oreCopper");
        ore(AllBlocks.ZINC_ORE.asStack(), "oreZinc");
        ore(AllBlocks.DEEPSLATE_ZINC_ORE.asStack(), "oreZinc");

        ore(AllBlocks.ANDESITE_ALLOY_BLOCK.asStack(), "blockAndesiteAlloy");
        ore(AllBlocks.BRASS_BLOCK.asStack(), "blockBrass");
        ore(AllBlocks.CARDBOARD_BLOCK.asStack(), "blockCardboard");
        ore(AllBlocks.COPPER_BLOCK.asStack(), "blockCopper");
        ore(AllBlocks.RAW_ZINC_BLOCK.asStack(), "blockRawZinc");
        ore(AllBlocks.ZINC_BLOCK.asStack(), "blockZinc");

        ore(AllItems.WHEAT_FLOUR.asStack(), "foodFlour", "dustWheat");
        ore(AllItems.DOUGH.asStack(), "foodDough");
        ore(AllItems.BAR_OF_CHOCOLATE.asStack(), "foodChocolatebar");
        ore(AllItems.HONEY_BUCKET.asStack(), "bucketHoney");
        ore(AllItems.CHOCOLATE_BUCKET.asStack(), "bucketChocolate");
        ore(AllItems.WRENCH.asStack(), "toolWrench");

        for (BlockEntry<?> glass : new BlockEntry<?>[] { AllBlocks.TILED_GLASS, AllBlocks.FRAMED_GLASS,
            AllBlocks.HORIZONTAL_FRAMED_GLASS, AllBlocks.VERTICAL_FRAMED_GLASS }) {
            ore(glass.asStack(), "blockGlass", "blockGlassColorless");
        }
        for (BlockEntry<?> window : AllBlocks.allWindowBlocks()) {
            if (window.getName().endsWith("glass_pane")) {
                ore(window.asStack(), "paneGlass", "paneGlassColorless");
            } else if (window.getName().endsWith("_pane")) {
                ore(window.asStack(), "paneGlass");
            }
        }

        for (BlockEntry<?> actor : new BlockEntry<?>[] { AllBlocks.ANDESITE_FUNNEL, AllBlocks.BRASS_FUNNEL,
            AllBlocks.DEPLOYER, AllBlocks.MECHANICAL_DRILL, AllBlocks.MECHANICAL_HARVESTER,
            AllBlocks.MECHANICAL_PLOUGH, AllBlocks.MECHANICAL_ROLLER, AllBlocks.MECHANICAL_SAW,
            AllBlocks.PORTABLE_FLUID_INTERFACE, AllBlocks.PORTABLE_STORAGE_INTERFACE,
            AllBlocks.REDSTONE_CONTACT }) {
            ore(actor.asStack(), CONTRAPTION_CONTROLLED.oreName);
        }
        ore(new ItemStack(Blocks.DISPENSER), CONTRAPTION_CONTROLLED.oreName);
        ore(new ItemStack(Blocks.DROPPER), CONTRAPTION_CONTROLLED.oreName);

        ore(AllItems.HONEYCOMB.asStack(), "honeycomb");

        BlockMovementChecks.registerBrittleCheck(
            state -> BRITTLE.matches(state) ? CheckResult.SUCCESS : CheckResult.PASS);
        BlockMovementChecks.registerMovementNecessaryCheck((state, world, pos) ->
            MOVABLE_EMPTY_COLLIDER.matches(state) ? CheckResult.SUCCESS : CheckResult.PASS);
        BlockMovementChecks.registerMovementAllowedCheck((state, world, pos) ->
            NON_MOVABLE.matches(state) ? CheckResult.FAIL : CheckResult.PASS);
    }

    private static void ore(ItemStack stack, String... names) {
        for (String name : names) {
            OreDictionary.registerOre(name, stack);
        }
    }
}
