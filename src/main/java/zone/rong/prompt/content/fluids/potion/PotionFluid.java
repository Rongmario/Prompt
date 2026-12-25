/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.potion;

import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import zone.rong.prompt.Prompt;

/**
 * Every potion as one fluid. The stack carries the potion item's own tag, plus the kind of bottle.
 */
public class PotionFluid extends Fluid {

    private static final String BOTTLE = "Bottle";

    public enum Bottle {
        REGULAR(Items.POTIONITEM, "potion"),
        SPLASH(Items.SPLASH_POTION, "splash_potion"),
        LINGERING(Items.LINGERING_POTION, "lingering_potion");

        public final Item item;
        private final String key;

        Bottle(Item item, String key) {
            this.item = item;
            this.key = key;
        }
    }

    public PotionFluid() {
        super("potion", new ResourceLocation(Prompt.ID, "fluid/potion_still"),
            new ResourceLocation(Prompt.ID, "fluid/potion_flow"));
    }

    public static boolean isPotion(ItemStack stack) {
        return bottleOf(stack.getItem()) != null;
    }

    private static Bottle bottleOf(Item item) {
        for (Bottle bottle : Bottle.values()) {
            if (bottle.item == item) {
                return bottle;
            }
        }
        return null;
    }

    /** What a potion item holds. A drinkable water bottle holds plain water. */
    public static FluidStack of(ItemStack potion, int amount) {
        Bottle bottle = bottleOf(potion.getItem());
        if (bottle == Bottle.REGULAR && PotionUtils.getPotionFromItem(potion) == PotionTypes.WATER
            && PotionUtils.getFullEffectsFromItem(potion).isEmpty()) {
            return new FluidStack(FluidRegistry.WATER, amount);
        }
        NBTTagCompound tag = potion.hasTagCompound() ? potion.getTagCompound().copy() : new NBTTagCompound();
        tag.setString(BOTTLE, bottle.name());
        return new FluidStack(zone.rong.prompt.AllFluids.POTION, amount, tag);
    }

    private static Bottle bottleOf(FluidStack stack) {
        return stack.tag != null && stack.tag.hasKey(BOTTLE)
            ? Bottle.valueOf(stack.tag.getString(BOTTLE)) : Bottle.REGULAR;
    }

    /** The potion item one bottle of this fluid makes. */
    public static ItemStack bottled(FluidStack stack) {
        ItemStack potion = new ItemStack(bottleOf(stack).item);
        if (stack.tag != null) {
            NBTTagCompound tag = stack.tag.copy();
            tag.removeTag(BOTTLE);
            // An empty tag would not stack with the untagged potion it came from.
            if (!tag.isEmpty()) {
                potion.setTagCompound(tag);
            }
        }
        return potion;
    }

    @Override
    public int getColor(FluidStack stack) {
        if (stack.tag != null && stack.tag.hasKey("CustomPotionColor")) {
            return 0xFF000000 | stack.tag.getInteger("CustomPotionColor");
        }
        return 0xFF000000 | PotionUtils.getPotionColorFromEffectList(PotionUtils.getEffectsFromTag(stack.tag));
    }

    @Override
    public String getUnlocalizedName(FluidStack stack) {
        return PotionUtils.getPotionTypeFromNBT(stack.tag)
            .getNamePrefixed(bottleOf(stack).key + ".effect.");
    }
}
