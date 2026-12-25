/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.filter.attribute;

import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.foundation.utility.PromptLang;

/** A type and its parameter, as an attribute filter lists them. */
public record ItemAttribute(ItemAttributeType type, String value) {

    public static List<ItemAttribute> allOf(ItemStack stack) {
        return Arrays.stream(ItemAttributeType.values())
            .flatMap(type -> type.values(stack).stream().map(value -> new ItemAttribute(type, value)))
            .toList();
    }

    public boolean appliesTo(ItemStack stack) {
        return this.type.values(stack).contains(this.value);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Type", this.type.id());
        tag.setString("Value", this.value);
        return tag;
    }

    /** Null when nothing here knows the type. */
    public static @Nullable ItemAttribute read(NBTTagCompound tag) {
        for (ItemAttributeType type : ItemAttributeType.values()) {
            if (type.id().equals(tag.getString("Type"))) {
                return new ItemAttribute(type, tag.getString("Value"));
            }
        }
        return null;
    }

    public MutableComponent format(boolean inverted) {
        String key = this.type.id();
        if (this.type == ItemAttributeType.BOOK_COPY) {
            key += switch (this.value) {
                case "0" -> "_original";
                case "1" -> "_first";
                case "2" -> "_second";
                default -> "_tattered";
            };
        }
        return PromptLang.translateDirect("item_attributes." + key + (inverted ? ".inverted" : ""),
            this.parameter());
    }

    private Object parameter() {
        switch (this.type) {
            case IN_ITEM_GROUP:
                return Component.translatable("itemGroup." + this.value);
            case ADDED_BY:
                ModContainer mod = Loader.instance().getIndexedModList().get(this.value);
                return mod == null ? this.value : mod.getName();
            case HAS_ENCHANT:
                Enchantment enchantment =
                    Enchantment.REGISTRY.getObject(new ResourceLocation(this.value));
                return enchantment == null ? this.value
                    : Component.translatable(enchantment.getName());
            case SHULKER_LEVEL:
                return PromptLang.translateDirect("item_attributes.shulker_level." + this.value);
            case COLOR:
                for (EnumDyeColor color : EnumDyeColor.values()) {
                    if (color.getName().equals(this.value)) {
                        return Component.translatable(
                            "item.fireworksCharge." + color.getTranslationKey());
                    }
                }
                return this.value;
            case HAS_FLUID:
                Fluid fluid = FluidRegistry.getFluid(this.value);
                return fluid == null ? this.value
                    : Component.translatable(fluid.getUnlocalizedName());
            default:
                return this.value;
        }
    }

    /** An attribute on a filter, which may ask for items that lack it. */
    public record Entry(ItemAttribute attribute, boolean inverted) {

        public MutableComponent format() {
            return this.attribute.format(this.inverted);
        }
    }
}
