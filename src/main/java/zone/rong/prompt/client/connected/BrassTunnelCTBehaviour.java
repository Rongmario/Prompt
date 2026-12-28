/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;

import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.content.logistics.tunnel.BrassTunnelBlockEntity;

/** The tops of brass tunnels that share out their items join. */
@SideOnly(Side.CLIENT)
public class BrassTunnelCTBehaviour extends CTBehaviour {

    private final CTShift top;

    public BrassTunnelCTBehaviour(CTShift top) {
        this.top = top;
    }

    @Override
    public @Nullable CTShift getShift(IBlockState state, EnumFacing face) {
        return face == EnumFacing.UP ? this.top : null;
    }

    @Override
    protected boolean reverseUVs(IBlockState state, EnumFacing face) {
        return true;
    }

    @Override
    public boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                              BlockPos otherPos, EnumFacing face) {
        TileEntity tunnel = world.getTileEntity(pos);
        return otherPos.getY() == pos.getY()
            && tunnel instanceof BrassTunnelBlockEntity brass && brass.hasDistributionBehaviour()
            && brass.isConnected(otherPos.getZ() > pos.getZ());
    }
}
