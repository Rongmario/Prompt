/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.content.decoration.palettes.MetalTrapDoorBlock;

/** Trapdoors that hide the faces between them draw as one pane. */
@SideOnly(Side.CLIENT)
public class TrapdoorCTBehaviour extends SimpleCTBehaviour {

    public TrapdoorCTBehaviour(CTShift sheet) {
        super(sheet);
    }

    @Override
    protected boolean connectsTo(IBlockState state, IBlockState other, IBlockAccess world, BlockPos pos,
                                 BlockPos otherPos, EnumFacing face, @Nullable EnumFacing sideways,
                                 @Nullable EnumFacing vertical) {
        return state.getBlock() == other.getBlock()
            && MetalTrapDoorBlock.isConnected(state, other, sideways != null ? sideways : vertical);
    }
}
