/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.bearing;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * A bearing holds a structure by one face and turns it. The shaft enters from the opposite face, so
 * the facing alone says both which way the structure sits and which axis it spins about.
 */
public abstract class BearingBlock extends DirectionalKineticBlock {

    protected BearingBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state,
                                   EnumFacing face) {
        return face == state.getValue(FACING).getOpposite();
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(FACING).getAxis();
    }

    /**
     * An empty hand runs or stops the bearing. Create picks the rotation mode out of a value box,
     * which Prompt has no equivalent of, so sneaking steps it instead.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                    float hitZ) {
        if (!player.capabilities.allowEdit || !player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        if (!(world.getTileEntity(pos) instanceof MechanicalBearingBlockEntity bearing)) {
            return false;
        }

        if (player.isSneaking()) {
            // A windmill has no rotation mode to pick, so sneaking flips which way it turns.
            String key = bearing instanceof WindmillBearingBlockEntity windmill
                ? (windmill.flipDirection() ? "generic.clockwise" : "generic.counter_clockwise")
                : bearing.cycleRotationMode().translationKey();
            PromptLang.translate(key).sendStatus(player);
            return true;
        }
        if (bearing.isRunning()) {
            bearing.disassemble();
            return true;
        }
        bearing.assembleNextTick = true;
        return true;
    }
}
