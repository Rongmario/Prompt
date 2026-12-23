/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;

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
            say(player, "Chain start selected");
            return true;
        }

        SELECTIONS.remove(player.getUniqueID());
        String problem = validate(first, pos);
        if (problem != null) {
            say(player, problem);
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

                // The broken wheel is already air, so nothing else tells this one it lost its drive.
                if (pos.equals(other.source)) {
                    other.removeSource();
                }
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

    /** Create's own rules: not too far, not too close, not straight up, and not too steep. */
    public static @Nullable String validate(BlockPos from, BlockPos to) {
        double length = ChainConveyorBlockEntity.length(to.subtract(from));
        if (length > ChainConveyorBlockEntity.MAX_LENGTH) {
            return "That chain would be too long";
        }
        if (length < ChainConveyorBlockEntity.MIN_LENGTH) {
            return "Those wheels are too close together";
        }

        double horizontal = Math.sqrt(Math.pow(to.getX() - from.getX(), 2)
            + Math.pow(to.getZ() - from.getZ(), 2)) - 1.5D;
        if (horizontal <= 0) {
            return "A chain cannot hang straight up";
        }
        if (Math.abs(to.getY() - from.getY()) / horizontal > 1) {
            return "That chain would be too steep";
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

    private static void say(EntityPlayer player, String message) {
        player.sendStatusMessage(new TextComponentString(message), true);
    }
}
