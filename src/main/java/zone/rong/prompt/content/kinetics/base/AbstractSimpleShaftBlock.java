/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.base;

import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraft.util.EnumActionResult;
import net.minecraft.item.ItemStack;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A component whose only job is to carry rotation along its axis.
 */
public abstract class AbstractSimpleShaftBlock extends RotatedPillarKineticBlock {

    protected AbstractSimpleShaftBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face.getAxis() == state.getValue(AXIS);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SimpleKineticBlockEntity();
    }

    /** The wrench takes a bracket off before it turns anything. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       EntityPlayer player) {
        if (!(world.getTileEntity(pos) instanceof SimpleKineticBlockEntity relay) || relay.getBracket() == null) {
            return super.onWrenched(state, world, pos, face, player);
        }
        if (!world.isRemote) {
            if (!player.isCreative()) {
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(relay.getBracket().getBlock()));
            }
            relay.setBracket(null);
            IWrenchable.playRemoveSound(world, pos);
        }
        return EnumActionResult.SUCCESS;
    }

    /** Casing closes a shaft or cogwheel in without being used up. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                    float hitZ) {
        Block held = Block.getBlockFromItem(player.getHeldItem(hand).getItem());
        boolean andesite = held == AllBlocks.ANDESITE_CASING.get();
        if (!andesite && held != AllBlocks.BRASS_CASING.get()) {
            return false;
        }
        Block encased;
        if (this == AllBlocks.SHAFT.get()) {
            encased = (andesite ? AllBlocks.ANDESITE_ENCASED_SHAFT
                : AllBlocks.BRASS_ENCASED_SHAFT).get();
        } else if (this == AllBlocks.COGWHEEL.get()) {
            encased = (andesite ? AllBlocks.ANDESITE_ENCASED_COGWHEEL
                : AllBlocks.BRASS_ENCASED_COGWHEEL).get();
        } else if (this == AllBlocks.LARGE_COGWHEEL.get()) {
            encased = (andesite ? AllBlocks.ANDESITE_ENCASED_LARGE_COGWHEEL
                : AllBlocks.BRASS_ENCASED_LARGE_COGWHEEL).get();
        } else {
            return false;
        }
        if (world.isRemote) {
            return true;
        }

        IBlockState result = encased.getDefaultState().withProperty(AXIS, state.getValue(AXIS));
        if (encased instanceof EncasedCogwheelBlock) {
            // A cogwheel keeps the shaft ends that something is already using.
            for (EnumFacing end : EnumFacing.VALUES) {
                IBlockState neighbour = world.getBlockState(pos.offset(end));
                if (end.getAxis() == state.getValue(AXIS)
                    && neighbour.getBlock() instanceof IRotate rotating
                    && rotating.hasShaftTowards(world, pos.offset(end), neighbour, end.getOpposite())) {
                    result = result.withProperty(EncasedCogwheelBlock.shaftFor(end), true);
                }
            }
        }
        KineticBlockEntity.switchToBlockState(world, pos, result);
        SoundType sound = encased.getSoundType(result, world, pos, player);
        world.playSound(null, pos, sound.getPlaceSound(), SoundCategory.BLOCKS,
            (sound.getVolume() + 1) / 2, sound.getPitch() * 0.8F);
        return true;
    }
}
