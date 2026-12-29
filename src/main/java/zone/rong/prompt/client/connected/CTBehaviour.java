/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.content.decoration.copycat.CopycatBlock;

/** Which of a block's textures join up, and with which neighbours. */
@SideOnly(Side.CLIENT)
public abstract class CTBehaviour {

    /** Null leaves the face as the model has it. */
    public abstract @Nullable CTShift getShift(IBlockState state, EnumFacing face);

    /** For a behaviour that picks by the sprite of the quad, or at random for the position. */
    public @Nullable CTShift getShift(IBlockState state, EnumFacing face, TextureAtlasSprite sprite,
                                      long rand) {
        return this.getShift(state, face);
    }

    /**
     * @param sideways the step the neighbour is taken across the sheet, or null for none
     * @param vertical the step it is taken up or down the sheet, or null for none
     */
    protected boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                                 BlockPos otherPos, EnumFacing face, @Nullable EnumFacing sideways,
                                 @Nullable EnumFacing vertical) {
        return this.connectsTo(state, other, world, pos, otherPos, face);
    }

    public boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                              BlockPos otherPos, EnumFacing face) {
        return state.getBlock() == other.getBlock()
            && !this.isBeingBlocked(state, world, pos, otherPos, face);
    }

    /** A block in front of the neighbour that joins this one covers the seam between them. */
    protected boolean isBeingBlocked(IBlockState state, IBlockAccess world, BlockPos pos,
                                     BlockPos otherPos, EnumFacing face) {
        BlockPos blockingPos = otherPos.offset(face);
        IBlockState blocking = world.getBlockState(blockingPos);
        EnumFacing.Axis axis = face.getAxis();
        if (!blocking.isSideSolid(world, blockingPos, face.getOpposite())
            || along(axis, pos) != along(axis, otherPos)) {
            return false;
        }
        return this.connectsTo(state, CopycatBlock.appearance(world, blockingPos, pos, face), world, pos,
            blockingPos, face);
    }

    private static int along(EnumFacing.Axis axis, BlockPos pos) {
        return axis == EnumFacing.Axis.X ? pos.getX() : axis == EnumFacing.Axis.Y ? pos.getY() : pos.getZ();
    }

    protected boolean reverseUVs(IBlockState state, EnumFacing face) {
        return false;
    }

    protected boolean reverseUVsHorizontally(IBlockState state, EnumFacing face) {
        return this.reverseUVs(state, face);
    }

    protected boolean reverseUVsVertically(IBlockState state, EnumFacing face) {
        return this.reverseUVs(state, face);
    }

    /** The way the sheet's right runs, before the face turns it. */
    protected EnumFacing right(IBlockState state, EnumFacing face) {
        return face.getAxis() == EnumFacing.Axis.X ? EnumFacing.SOUTH : EnumFacing.WEST;
    }

    /** The way the sheet's top points, before the face turns it. */
    protected EnumFacing up(IBlockState state, EnumFacing face) {
        return face.getAxis().isHorizontal() ? EnumFacing.UP : EnumFacing.NORTH;
    }

    /** The {@link CTType} bits of the neighbours a face joins. */
    public int joined(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        EnumFacing right = this.right(state, face);
        EnumFacing up = this.up(state, face);
        if (face.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE) {
            right = right.getOpposite();
        }
        if (face == EnumFacing.DOWN) {
            right = right.getOpposite();
            up = up.getOpposite();
        }
        if (this.reverseUVsHorizontally(state, face)) {
            right = right.getOpposite();
        }
        if (this.reverseUVsVertically(state, face)) {
            up = up.getOpposite();
        }

        int joined = 0;
        EnumFacing left = right.getOpposite();
        EnumFacing down = up.getOpposite();
        if (this.test(world, pos, state, face, null, up)) {
            joined |= CTType.UP;
        }
        if (this.test(world, pos, state, face, null, down)) {
            joined |= CTType.DOWN;
        }
        if (this.test(world, pos, state, face, left, null)) {
            joined |= CTType.LEFT;
        }
        if (this.test(world, pos, state, face, right, null)) {
            joined |= CTType.RIGHT;
        }
        joined |= this.corner(world, pos, state, face, left, up, joined,
            CTType.UP | CTType.LEFT, CTType.TOP_LEFT);
        joined |= this.corner(world, pos, state, face, right, up, joined,
            CTType.UP | CTType.RIGHT, CTType.TOP_RIGHT);
        joined |= this.corner(world, pos, state, face, left, down, joined,
            CTType.DOWN | CTType.LEFT, CTType.BOTTOM_LEFT);
        joined |= this.corner(world, pos, state, face, right, down, joined,
            CTType.DOWN | CTType.RIGHT, CTType.BOTTOM_RIGHT);
        return joined;
    }

    private int corner(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face,
                       EnumFacing sideways, EnumFacing vertical, int joined, int sides, int corner) {
        return (joined & sides) == sides && this.test(world, pos, state, face, sideways, vertical)
            ? corner : 0;
    }

    private boolean test(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face,
                         @Nullable EnumFacing sideways, @Nullable EnumFacing vertical) {
        BlockPos target = sideways == null ? pos : pos.offset(sideways);
        if (vertical != null) {
            target = target.offset(vertical);
        }
        IBlockState other = CopycatBlock.appearance(world, target, pos, face);
        return this.connectsTo(state, other, world, pos, target, face, sideways, vertical);
    }
}
