/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.filter.attribute;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.block.BlockShulkerBox;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBanner;
import net.minecraft.item.ItemBed;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemBlockSpecial;
import net.minecraft.item.ItemDye;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemWrittenBook;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import net.minecraftforge.oredict.OreDictionary;
import zone.rong.prompt.backport.util.Fields;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;

/**
 * One question to ask of an item. {@link #values} gives the answers a stack has, so a type without a
 * parameter answers with one empty string or nothing.
 */
public enum ItemAttributeType {

    PLACEABLE(stack -> flag(stack.getItem() instanceof ItemBlock
        || stack.getItem() instanceof ItemBlockSpecial)),
    CONSUMABLE(stack -> flag(stack.getItem() instanceof ItemFood)),
    FLUID_CONTAINER(stack -> flag(fluidHandler(stack) != null)),
    ENCHANTED(stack -> flag(stack.isItemEnchanted())),
    MAX_ENCHANTED(stack -> flag(stack.isItemEnchanted()
        && EnchantmentHelper.getEnchantments(stack).entrySet().stream()
        .anyMatch(entry -> entry.getValue() >= entry.getKey().getMaxLevel()))),
    RENAMED(stack -> flag(stack.hasDisplayName())),
    DAMAGED(stack -> flag(stack.isItemDamaged())),
    BADLY_DAMAGED(stack -> flag(stack.isItemDamaged()
        && stack.getItemDamage() * 4 > stack.getMaxDamage() * 3)),
    NOT_STACKABLE(stack -> flag(!stack.isStackable())),
    EQUIPABLE(stack -> flag(EntityLiving.getSlotForItemStack(stack).getSlotType()
        != EntityEquipmentSlot.Type.HAND)),
    FURNACE_FUEL(stack -> flag(TileEntityFurnace.isItemFuel(stack))),
    WASHABLE(stack -> flag(ProcessingRecipes.SPLASHING.find(stack) != null)),
    HAUNTABLE(stack -> flag(ProcessingRecipes.HAUNTING.find(stack) != null)),
    CRUSHABLE(stack -> flag(ProcessingRecipes.CRUSHING.find(stack) != null
        || ProcessingRecipes.MILLING.find(stack) != null)),
    SMELTABLE(stack -> flag(!FurnaceRecipes.instance().getSmeltingResult(stack).isEmpty())),

    IN_TAG(stack -> Arrays.stream(OreDictionary.getOreIDs(stack))
        .mapToObj(OreDictionary::getOreName).toList()),
    IN_ITEM_GROUP(ItemAttributeType::tabs),
    ADDED_BY(stack -> {
        String mod = stack.getItem().getCreatorModId(stack);
        return mod == null ? List.of() : List.of(mod);
    }),
    HAS_ENCHANT(stack -> EnchantmentHelper.getEnchantments(stack).keySet().stream()
        .map(Enchantment::getRegistryName).map(String::valueOf).toList()),
    SHULKER_LEVEL(ItemAttributeType::shulkerLevel),
    COLOR(ItemAttributeType::colors),
    HAS_FLUID(ItemAttributeType::fluids),
    HAS_NAME(stack -> stack.hasDisplayName() ? List.of(stack.getDisplayName()) : List.of()),
    BOOK_AUTHOR(stack -> {
        String author = bookTag(stack).getString("author");
        return author.isEmpty() ? List.of() : List.of(author);
    }),
    BOOK_COPY(stack -> stack.getItem() instanceof ItemWrittenBook
        ? List.of(String.valueOf(bookTag(stack).getInteger("generation"))) : List.of());

    private final Values values;

    ItemAttributeType(Values values) {
        this.values = values;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public List<String> values(ItemStack stack) {
        return this.values.of(stack);
    }

    private static List<String> flag(boolean applies) {
        return applies ? List.of("") : List.of();
    }

    private static NBTTagCompound bookTag(ItemStack stack) {
        return stack.getItem() instanceof ItemWrittenBook && stack.hasTagCompound()
            ? stack.getTagCompound() : new NBTTagCompound();
    }

    private static IFluidHandlerItem fluidHandler(ItemStack stack) {
        ItemStack single = stack.copy();
        single.setCount(1);
        return single.getCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY, null);
    }

    private static List<String> fluids(ItemStack stack) {
        IFluidHandlerItem handler = fluidHandler(stack);
        if (handler == null) {
            return List.of();
        }
        return Arrays.stream(handler.getTankProperties()).map(IFluidTankProperties::getContents)
            .filter(fluid -> fluid != null && fluid.amount > 0)
            .map(fluid -> fluid.getFluid().getName()).distinct().toList();
    }

    /** The label's getter is client only, and a server matches by it too. */
    private static List<String> tabs(ItemStack stack) {
        List<String> labels = new ArrayList<>();
        for (CreativeTabs tab : stack.getItem().getCreativeTabs()) {
            if (tab != null) {
                labels.add((String) Fields.get(tab,
                    Fields.find(CreativeTabs.class, "tabLabel", "field_78034_o")));
            }
        }
        return labels;
    }

    private static List<String> shulkerLevel(ItemStack stack) {
        if (!(Block.getBlockFromItem(stack.getItem()) instanceof BlockShulkerBox)) {
            return List.of();
        }
        NBTTagCompound tag = stack.getSubCompound("BlockEntityTag");
        if (tag != null && tag.hasKey("LootTable")) {
            return List.of();
        }
        NBTTagList items = tag == null ? new NBTTagList() : tag.getTagList("Items", 10);
        if (items.isEmpty()) {
            return List.of("empty");
        }
        boolean full = items.tagCount() >= 27;
        for (int index = 0; full && index < items.tagCount(); index++) {
            ItemStack item = new ItemStack(items.getCompoundTagAt(index));
            full = item.getCount() >= item.getMaxStackSize();
        }
        return List.of(full ? "full" : "partial");
    }

    private static List<String> colors(ItemStack stack) {
        Item item = stack.getItem();
        Block block = Block.getBlockFromItem(item);
        int meta = stack.getMetadata();
        Set<EnumDyeColor> colors = new LinkedHashSet<>();
        if (item instanceof ItemDye || item instanceof ItemBanner) {
            colors.add(EnumDyeColor.byDyeDamage(meta));
        } else if (item instanceof ItemBed || block == Blocks.WOOL || block == Blocks.CARPET
            || block == Blocks.STAINED_GLASS || block == Blocks.STAINED_GLASS_PANE
            || block == Blocks.STAINED_HARDENED_CLAY || block == Blocks.CONCRETE
            || block == Blocks.CONCRETE_POWDER) {
            colors.add(EnumDyeColor.byMetadata(meta));
        }
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null) {
            fireworkColors(tag.getCompoundTag("Explosion"), colors);
            NBTTagList explosions = tag.getCompoundTag("Fireworks").getTagList("Explosions", 10);
            for (int index = 0; index < explosions.tagCount(); index++) {
                fireworkColors(explosions.getCompoundTagAt(index), colors);
            }
        }
        String path = item.getRegistryName().getPath();
        for (EnumDyeColor color : EnumDyeColor.values()) {
            if (path.startsWith(color.getName() + "_")) {
                colors.add(color);
            }
        }
        return colors.stream().map(EnumDyeColor::getName).toList();
    }

    private static void fireworkColors(NBTTagCompound explosion,
                                       Set<EnumDyeColor> colors) {
        for (String key : new String[] {"Colors", "FadeColors"}) {
            for (int rgb : explosion.getIntArray(key)) {
                for (int damage = 0; damage < ItemDye.DYE_COLORS.length; damage++) {
                    if (ItemDye.DYE_COLORS[damage] == rgb) {
                        colors.add(EnumDyeColor.byDyeDamage(damage));
                    }
                }
            }
        }
    }

    private interface Values {
        List<String> of(ItemStack stack);
    }
}
