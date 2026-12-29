/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chainConveyor;

import zone.rong.prompt.foundation.block.IHaveBigOutline;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.backport.shape.Shapes;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.RayTraceResult;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.EnumActionResult;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;

/**
 * A chain conveyor wheel. Chains run between wheels and carry packages along them.
 *
 * <p>Create also rides players on its chains and routes packages by address. Prompt carries a
 * package to the next wheel and hands it to whatever is next to it.
 */
public class ChainConveyorBlock extends AbstractSimpleShaftBlock implements IHaveBigOutline {

    /** The rim overhangs the block by ten pixels on each side. */
    private static final AxisAlignedBB OUTLINE =
        new AxisAlignedBB(-10 / 16.0D, 0, -10 / 16.0D, 26 / 16.0D, 1, 26 / 16.0D);

    private static final VoxelShape INTERACTION = Shapes.or(Shapes.block(),
        Shapes.boxPixels(-10, 2, 0, 26, 14, 16), Shapes.boxPixels(0, 2, -10, 16, 14, 26),
        Shapes.boxPixels(-5, 2, -5, 21, 14, 21));

    public ChainConveyorBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ChainConveyorBlockEntity();
    }

    /** Two wheels cannot stand next to each other, because their rims would meet. */
    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (world.getBlockState(pos.add(x, 0, z)).getBlock() == this) {
                    return false;
                }
            }
        }
        return super.canPlaceBlockAt(world, pos);
    }

    /** A wheel always lies flat, whatever it is placed against. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        return this.getDefaultState();
    }

    @Override
    public IBlockState getRotatedBlockState(IBlockState state, EnumFacing face) {
        return this.getDefaultState();
    }

    /** A chain or a frogport is handled by the client, which only needs the click swallowed. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        return !player.isSneaking() && (ChainConveyorConnections.isChain(held)
            || held.getItem() == Item.getItemFromBlock(AllBlocks.PACKAGE_FROGPORT.get()));
    }

    @Override
    public void onBlockHarvested(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        if (player.capabilities.isCreativeMode
            && world.getTileEntity(pos) instanceof ChainConveyorBlockEntity wheel) {
            wheel.cancelDrops = true;
        }
        super.onBlockHarvested(world, pos, state, player);
    }

    /** The chains go with the wheel into the player's inventory. */
    @Override
    public EnumActionResult onSneakWrenched(IBlockState state, World world, BlockPos pos,
                                            EntityPlayer player) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof ChainConveyorBlockEntity wheel) {
            wheel.cancelDrops = true;
            if (!player.capabilities.isCreativeMode) {
                for (BlockPos offset : wheel.getConnections()) {
                    ItemHandlerHelper.giveItemToPlayer(player,
                        AllItems.CHAIN.asStack(ChainConveyorConnections.cost(offset)));
                }
            }
        }
        return super.onSneakWrenched(state, world, pos, player);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return FULL_BLOCK_AABB;
    }

    @Override
    public @Nullable RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos,
                                                      Vec3d start, Vec3d end) {
        return INTERACTION.clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getSelectedBoundingBox(IBlockState state, World world, BlockPos pos) {
        return OUTLINE.offset(pos);
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }
}
