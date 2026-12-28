/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.copper;

import java.util.Random;
import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;
import org.apache.commons.lang3.ArrayUtils;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.decoration.palettes.LayeredBlock;
import zone.rong.prompt.content.decoration.palettes.PaletteSlabBlock;
import zone.rong.prompt.content.decoration.palettes.PaletteStairsBlock;

/**
 * The copper roofing greens over time as vanilla's copper does from 1.17. Honeycomb waxes it, which
 * stops that, and an axe takes off the wax or the last stage of green.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class CopperWeathering {

    private static final String WAXED = "waxed_";

    private CopperWeathering() {}

    /** A weathering block's chance of greening on a random tick, held back by younger copper nearby. */
    private static void weather(World world, BlockPos pos, IBlockState state, Random random) {
        if (world.isRemote || random.nextFloat() >= 0.05688889F) {
            return;
        }
        int age = age(state.getBlock());
        int same = 0;
        int older = 0;
        for (BlockPos other : BlockPos.getAllInBoxMutable(pos.add(-4, -4, -4), pos.add(4, 4, 4))) {
            int distance = Math.abs(other.getX() - pos.getX()) + Math.abs(other.getY() - pos.getY())
                + Math.abs(other.getZ() - pos.getZ());
            if (distance == 0 || distance > 4 || !world.isBlockLoaded(other)) {
                continue;
            }
            int theirs = age(world.getBlockState(other).getBlock());
            if (theirs < 0) {
                continue;
            }
            if (theirs < age) {
                return;
            }
            if (theirs > age) {
                older++;
            } else {
                same++;
            }
        }
        float chance = (older + 1) / (float) (older + same + 1);
        if (random.nextFloat() < chance * chance * (age == 0 ? 0.75F : 1)) {
            world.setBlockState(pos, as(state, staged(name(state.getBlock()), age + 1)));
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        EntityPlayer player = event.getEntityPlayer();
        ItemStack held = event.getItemStack();
        IBlockState state = world.getBlockState(pos);
        String name = name(state.getBlock());
        if (held.isEmpty() || name == null || !world.isBlockModifiable(player, pos)) {
            return;
        }
        boolean waxed = name.startsWith(WAXED);
        boolean axe = held.getItem().getToolClasses(held).contains("axe");
        String next = null;
        if (!waxed && isHoneycomb(held)) {
            next = WAXED + name;
        } else if (axe && waxed) {
            next = name.substring(WAXED.length());
        } else if (axe && age(state.getBlock()) > 0) {
            next = staged(name, age(state.getBlock()) - 1);
        }
        if (next == null) {
            return;
        }

        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        if (world.isRemote) {
            return;
        }
        world.setBlockState(pos, as(state, next));
        world.playSound(null, pos, axe ? SoundEvents.ITEM_ARMOR_EQUIP_IRON : SoundEvents.BLOCK_SLIME_PLACE,
            SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (player.isCreative()) {
            return;
        }
        if (axe) {
            held.damageItem(1, player);
        } else {
            held.shrink(1);
        }
    }

    private static boolean isHoneycomb(ItemStack stack) {
        return ArrayUtils.contains(OreDictionary.getOreIDs(stack), OreDictionary.getOreID("honeycomb"));
    }

    /** The registry path of a block of copper roofing, or null for any other block. */
    private static @Nullable String name(Block block) {
        ResourceLocation id = block.getRegistryName();
        if (!Prompt.ID.equals(id.getNamespace())) {
            return null;
        }
        String path = id.getPath();
        String bare = path.startsWith(WAXED) ? path.substring(WAXED.length()) : path;
        for (String age : AllBlocks.COPPER_AGES) {
            if (bare.startsWith(age + "_shingle") || bare.startsWith(age + "_tile")) {
                return path;
            }
        }
        return null;
    }

    /** How green a block of unwaxed roofing is, or -1 for any other block. */
    private static int age(Block block) {
        String name = name(block);
        return name == null || name.startsWith(WAXED) ? -1 : age(name);
    }

    /** The name an unwaxed block has at another stage. */
    private static String staged(String name, int age) {
        return AllBlocks.COPPER_AGES[age] + name.substring(AllBlocks.COPPER_AGES[age(name)].length());
    }

    private static int age(String name) {
        for (int age = 0; age < AllBlocks.COPPER_AGES.length; age++) {
            if (name.startsWith(AllBlocks.COPPER_AGES[age] + "_")) {
                return age;
            }
        }
        throw new IllegalArgumentException(name);
    }

    /** The same shape and facing, as another block of roofing. */
    private static IBlockState as(IBlockState state, String name) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(Prompt.ID, name));
        return block.getStateFromMeta(state.getBlock().getMetaFromState(state));
    }

    public static class Full extends LayeredBlock {

        public Full(BlockProperties properties) {
            super(properties);
            this.setTickRandomly(true);
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            weather(world, pos, state, random);
        }
    }

    public static class Slab extends PaletteSlabBlock.Half {

        public Slab(BlockProperties properties) {
            super(properties);
            this.setTickRandomly(true);
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            weather(world, pos, state, random);
        }
    }

    public static class DoubleSlab extends PaletteSlabBlock.Double {

        public DoubleSlab(BlockProperties properties, Block half) {
            super(properties, half);
            this.setTickRandomly(true);
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            weather(world, pos, state, random);
        }
    }

    public static class Stairs extends PaletteStairsBlock {

        public Stairs(BlockProperties properties, IBlockState modelState) {
            super(properties, modelState);
            this.setTickRandomly(true);
        }

        @Override
        public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
            weather(world, pos, state, random);
        }
    }
}
