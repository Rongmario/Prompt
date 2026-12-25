/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chainConveyor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * Stringing a chain between two wheels. The player picks one wheel, then the other, and the chain
 * is kept by both.
 *
 * <p>Create strings the chain with a vanilla chain item, which 1.12.2 has none of, so a lead
 * stands in for it. See {@code docs/divergences.md}.
 */
public final class ChainConveyorConnections {

    private static final Map<UUID, BlockPos> SELECTIONS = new HashMap<>();

    private ChainConveyorConnections() {}

    public static boolean isChain(ItemStack stack) {
        return stack.getItem() == Items.LEAD;
    }

    /**
     * Handles a click on a wheel with a chain in hand. The first click picks the wheel the chain
     * starts at, the second strings it, and a click on the same wheel drops the selection.
     */
    public static boolean onClickedWithChain(World world, BlockPos pos, EntityPlayer player,
                                            ItemStack chain) {
        if (world.isRemote) {
            return true;
        }

        BlockPos first = SELECTIONS.get(player.getUniqueID());
        if (first == null || first.equals(pos) || !isWheel(world, first)) {
            SELECTIONS.put(player.getUniqueID(), pos);
            PromptLang.translate("chain_conveyor.select_second").sendStatus(player);
            return true;
        }

        SELECTIONS.remove(player.getUniqueID());
        String problem = validate(first, pos);
        if (problem != null) {
            PromptLang.translate(problem).sendStatus(player);
            return true;
        }

        ChainConveyorBlockEntity from = wheelAt(world, first);
        ChainConveyorBlockEntity to = wheelAt(world, pos);
        if (from == null || to == null) {
            return true;
        }

        from.addConnection(pos.subtract(first));
        to.addConnection(first.subtract(pos));
        if (!player.capabilities.isCreativeMode) {
            chain.shrink(1);
        }
        world.playSound(null, pos, SoundEvents.BLOCK_METAL_PLACE, SoundCategory.BLOCKS, 0.5F, 0.8F);
        return true;
    }

    /** Both ends drop their chain when one is taken out. */
    public static void tearDown(World world, BlockPos pos, ChainConveyorBlockEntity wheel) {
        for (BlockPos offset : wheel.getConnections()) {
            ChainConveyorBlockEntity other = wheelAt(world, pos.add(offset));
            if (other != null) {
                other.removeConnection(new BlockPos(-offset.getX(), -offset.getY(),
                    -offset.getZ()));
            }
            if (!world.isRemote) {
                net.minecraft.block.Block.spawnAsEntity(world, pos, new ItemStack(Items.LEAD));
            }
        }
        if (!world.isRemote) {
            for (ChainConveyorBlockEntity.TravellingPackage riding : wheel.getPackages()) {
                net.minecraft.block.Block.spawnAsEntity(world, pos, riding.stack);
            }
        }
    }

    /**
     * Create's own rules: not too far, not too close, not straight up, and not too steep.
     *
     * @return the lang key of the rule that is broken
     */
    public static @Nullable String validate(BlockPos from, BlockPos to) {
        double length = ChainConveyorBlockEntity.length(to.subtract(from));
        if (length > KineticsConfig.MAX_CHAIN_CONVEYOR_LENGTH) {
            return "chain_conveyor.too_far";
        }
        if (length < ChainConveyorBlockEntity.MIN_LENGTH) {
            return "chain_conveyor.too_close";
        }

        double horizontal = Math.sqrt(Math.pow(to.getX() - from.getX(), 2)
            + Math.pow(to.getZ() - from.getZ(), 2)) - 1.5D;
        if (horizontal <= 0) {
            return "chain_conveyor.cannot_connect_vertically";
        }
        if (Math.abs(to.getY() - from.getY()) / horizontal > 1) {
            return "chain_conveyor.too_steep";
        }
        return null;
    }

    private static boolean isWheel(World world, BlockPos pos) {
        return wheelAt(world, pos) != null;
    }

    private static @Nullable ChainConveyorBlockEntity wheelAt(World world, BlockPos pos) {
        TileEntity entity = world.getTileEntity(pos);
        return entity instanceof ChainConveyorBlockEntity wheel ? wheel : null;
    }
}
