/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */


package zone.rong.prompt.api.packager.unpacking;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;

/** How a packager empties a box into a block that needs more than plain insertion. */
@FunctionalInterface
public interface UnpackingHandler {

    Map<Block, UnpackingHandler> REGISTRY = new IdentityHashMap<>();

    /**
     * @param side  the face of the target towards the packager
     * @param items the contents of the box, which the handler may change
     * @return whether everything went in
     */
    boolean unpack(World world, BlockPos pos, IBlockState state, EnumFacing side,
                   List<ItemStack> items, @Nullable PackageOrderWithCrafts orderContext,
                   boolean simulate);
}
