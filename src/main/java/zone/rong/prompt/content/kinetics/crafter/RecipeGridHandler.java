/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crafter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.oredict.ShapedOreRecipe;
import zone.rong.prompt.infrastructure.config.RecipesConfig;

/**
 * How a chain of crafters is walked, and how the grid it has gathered becomes a result.
 */
public final class RecipeGridHandler {

    /** The recipes only crafters can do, by name. */
    public static final Map<ResourceLocation, ShapedOreRecipe> RECIPES = new LinkedHashMap<>();

    private RecipeGridHandler() {}

    @Nullable
    public static List<MechanicalCrafterBlockEntity> getAllCraftersOfChain(
        MechanicalCrafterBlockEntity root) {
        return getAllCraftersOfChainIf(root, crafter -> true, false);
    }

    /**
     * Every crafter wired to this one. Null when the chain loops, or when a crafter in it is
     * empty and the chain was not started by redstone.
     */
    @Nullable
    public static List<MechanicalCrafterBlockEntity> getAllCraftersOfChainIf(
        MechanicalCrafterBlockEntity root, Predicate<MechanicalCrafterBlockEntity> test,
        boolean poweredStart) {
        List<MechanicalCrafterBlockEntity> crafters = new ArrayList<>();
        List<MechanicalCrafterBlockEntity> frontier = new ArrayList<>();
        List<MechanicalCrafterBlockEntity> cameFrom = new ArrayList<>();
        Set<MechanicalCrafterBlockEntity> visited = new HashSet<>();
        frontier.add(root);
        cameFrom.add(null);

        boolean empty = false;
        boolean allEmpty = true;

        while (!frontier.isEmpty()) {
            MechanicalCrafterBlockEntity current = frontier.remove(0);
            MechanicalCrafterBlockEntity last = cameFrom.remove(0);

            if (visited.contains(current)) {
                return null;
            }
            if (test.test(current)) {
                allEmpty = false;
            } else {
                empty = true;
            }

            crafters.add(current);
            visited.add(current);

            MechanicalCrafterBlockEntity target = getTargetingCrafter(current);
            if (target != null && target != last) {
                frontier.add(target);
                cameFrom.add(current);
            }
            for (MechanicalCrafterBlockEntity preceding : getPrecedingCrafters(current)) {
                if (preceding != last) {
                    frontier.add(preceding);
                    cameFrom.add(current);
                }
            }
        }

        return empty && !poweredStart || allEmpty ? null : crafters;
    }

    /** The crafter this one hands its grid to. */
    @Nullable
    public static MechanicalCrafterBlockEntity getTargetingCrafter(
        MechanicalCrafterBlockEntity crafter) {
        IBlockState state = crafter.getBlockState();
        if (!(state.getBlock() instanceof MechanicalCrafterBlock)) {
            return null;
        }
        BlockPos targetPos = crafter.getPos()
            .offset(MechanicalCrafterBlock.getTargetDirection(state));
        MechanicalCrafterBlockEntity target = getCrafter(crafter.getWorld(), targetPos);
        if (target == null) {
            return null;
        }
        IBlockState targetState = target.getBlockState();
        if (!(targetState.getBlock() instanceof MechanicalCrafterBlock)) {
            return null;
        }
        return state.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING)
            == targetState.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING) ? target : null;
    }

    /** The crafters that hand their grids to this one. */
    public static List<MechanicalCrafterBlockEntity> getPrecedingCrafters(
        MechanicalCrafterBlockEntity crafter) {
        List<MechanicalCrafterBlockEntity> crafters = new ArrayList<>();
        IBlockState state = crafter.getBlockState();
        if (!(state.getBlock() instanceof MechanicalCrafterBlock)) {
            return crafters;
        }
        World world = crafter.getWorld();
        BlockPos pos = crafter.getPos();
        EnumFacing blockFacing = state.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING);
        EnumFacing blockPointing = MechanicalCrafterBlock.getTargetDirection(state);

        for (EnumFacing side : EnumFacing.VALUES) {
            if (blockFacing.getAxis() == side.getAxis() || blockPointing == side) {
                continue;
            }
            BlockPos neighbourPos = pos.offset(side);
            IBlockState neighbourState = world.getBlockState(neighbourPos);
            if (!(neighbourState.getBlock() instanceof MechanicalCrafterBlock)) {
                continue;
            }
            if (MechanicalCrafterBlock.getTargetDirection(neighbourState) != side.getOpposite()) {
                continue;
            }
            if (blockFacing != neighbourState.getValue(MechanicalCrafterBlock.HORIZONTAL_FACING)) {
                continue;
            }
            MechanicalCrafterBlockEntity neighbour = getCrafter(world, neighbourPos);
            if (neighbour != null) {
                crafters.add(neighbour);
            }
        }
        return crafters;
    }

    @Nullable
    public static MechanicalCrafterBlockEntity getCrafter(World world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity instanceof MechanicalCrafterBlockEntity crafter ? crafter : null;
    }

    /**
     * Runs the gathered grid through the crafters' own recipes and then the crafting table's. Null
     * when nothing matches.
     */
    @Nullable
    public static ItemStack tryToApplyRecipe(World world, GroupedItems items) {
        items.calcStats();
        int width = Math.max(3, items.width);
        InventoryCrafting crafting =
            new InventoryCrafting(DUMMY_CONTAINER, width, Math.max(3, items.height));
        items.grid.forEach((key, stack) -> {
            if (stack.isEmpty()) {
                return;
            }
            int x = GroupedItems.x(key) - items.minX;
            // The grid counts upwards, a recipe counts downwards.
            int y = items.maxY - GroupedItems.y(key);
            crafting.setInventorySlotContents(y * width + x, stack.copy());
        });
        for (ShapedOreRecipe recipe : RECIPES.values()) {
            if (recipe.matches(crafting, world)) {
                return recipe.getCraftingResult(crafting);
            }
        }
        if (!RecipesConfig.ALLOW_REGULAR_CRAFTING_IN_CRAFTER || items.width > 3 || items.height > 3) {
            return null;
        }
        ItemStack result = CraftingManager.findMatchingResult(crafting, world);
        return result.isEmpty() ? null : result;
    }

    /** {@link InventoryCrafting} insists on a container, and nothing here listens to it. */
    private static final Container DUMMY_CONTAINER = new Container() {
        @Override
        public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer player) {
            return false;
        }
    };
}
