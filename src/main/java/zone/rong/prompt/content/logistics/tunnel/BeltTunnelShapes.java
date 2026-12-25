/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tunnel;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;

import zone.rong.prompt.backport.shape.BooleanOp;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;

/** A tunnel is a block with a mouth cut out of each open side. */
final class BeltTunnelShapes {

    private static final VoxelShape BLOCK = Shapes.boxPixels(0, -5, 0, 16, 16, 16);

    private static final Map<EnumFacing, VoxelShape> OPENINGS =
        Shapes.forHorizontal(Shapes.boxPixels(2, -5, 14, 14, 10, 16));

    private static final Map<IBlockState, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    private BeltTunnelShapes() {}

    static VoxelShape get(IBlockState state) {
        return SHAPES.computeIfAbsent(state, BeltTunnelShapes::create);
    }

    private static VoxelShape create(IBlockState state) {
        EnumFacing forward = EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE,
            state.getValue(BeltTunnelBlock.HORIZONTAL_AXIS));
        BeltTunnelBlock.Shape shape = state.getValue(BeltTunnelBlock.SHAPE);
        VoxelShape openings = Shapes.or(OPENINGS.get(forward), OPENINGS.get(forward.getOpposite()));
        if (shape == BeltTunnelBlock.Shape.T_LEFT || shape == BeltTunnelBlock.Shape.CROSS) {
            openings = Shapes.or(openings, OPENINGS.get(forward.rotateY()));
        }
        if (shape == BeltTunnelBlock.Shape.T_RIGHT || shape == BeltTunnelBlock.Shape.CROSS) {
            openings = Shapes.or(openings, OPENINGS.get(forward.rotateYCCW()));
        }
        return Shapes.join(BLOCK, openings, BooleanOp.NOT_SAME);
    }
}
