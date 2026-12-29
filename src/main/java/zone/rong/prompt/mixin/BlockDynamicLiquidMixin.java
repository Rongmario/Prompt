/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockDynamicLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import zone.rong.prompt.content.kinetics.waterwheel.WaterWheelBlock;

/** Forge has no event or block method that sees where a liquid flows from. */
@Mixin(BlockDynamicLiquid.class)
public abstract class BlockDynamicLiquidMixin {

    // Not required, so that a mod which rewrites liquid flow still launches.
    @WrapOperation(method = { "getPossibleFlowDirections", "getSlopeDistance" }, require = 0,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/block/BlockDynamicLiquid;isBlocked"
            + "(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;"
            + "Lnet/minecraft/block/state/IBlockState;)Z"))
    private boolean prompt$keepOnWaterWheel(BlockDynamicLiquid liquid, World world, BlockPos to,
                                           IBlockState state, Operation<Boolean> original,
                                           @Local(argsOnly = true) BlockPos from) {
        return original.call(liquid, world, to, state)
            || WaterWheelBlock.blocksSpill(world, from, to);
    }
}
