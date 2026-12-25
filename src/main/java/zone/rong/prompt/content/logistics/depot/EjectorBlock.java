/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.depot;

import net.minecraft.block.Block;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * The weighted ejector. It winds up under rotation and throws whatever sits on it along an arc to
 * the target it found in front of itself.
 */
public class EjectorBlock extends HorizontalKineticBlock implements IWrenchable {

    private static final AxisAlignedBB SHAPE = new AxisAlignedBB(0, 0, 0, 1, 13 / 16.0, 1);

    public EjectorBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(
            this.blockState.getBaseState().withProperty(HORIZONTAL_FACING, EnumFacing.NORTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HORIZONTAL_FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.byHorizontalIndex(meta & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).getHorizontalIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(HORIZONTAL_FACING,
            placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing());
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).rotateY().getAxis();
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state,
                                  EnumFacing face) {
        return face.getAxis() == this.getRotationAxis(state);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new EjectorBlockEntity();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        this.withEjector(world, pos, EjectorBlockEntity::scanForTarget);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        this.withEjector(world, pos, EjectorBlockEntity::updateSignal);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        return SharedDepotBlockMethods.onUse(world, pos, player, hand, facing);
    }

    /**
     * The wrench re-scans for a target, since Prompt has no placement screen to pick one in.
     */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing face, EntityPlayer player) {
        if (!world.isRemote) {
            TileEntity blockEntity = world.getTileEntity(pos);
            if (blockEntity instanceof EjectorBlockEntity ejector) {
                ejector.scanForTarget();
                ejector.reportTarget(player);
            }
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public float getSlipperiness(IBlockState state, IBlockAccess world, BlockPos pos,
                                 Entity entity) {
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity instanceof EjectorBlockEntity ejector
            && ejector.getState() == EjectorBlockEntity.State.LAUNCHING
            ? 1.0F : super.getSlipperiness(state, world, pos, entity);
    }

    @Override
    public void onLanded(World world, Entity entity) {
        super.onLanded(world, entity);
        if (entity instanceof EntityItem) {
            SharedDepotBlockMethods.onLanded(world, entity);
            return;
        }
        if (!entity.isEntityAlive() || entity.isSneaking()) {
            return;
        }

        // A player is moved by their own client, and everything else by the server.
        if (entity instanceof EntityPlayer != world.isRemote) {
            return;
        }
        BlockPos pos = new BlockPos(entity.posX, entity.posY - 0.2, entity.posZ);
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof EjectorBlockEntity ejector)
            || ejector.getState() == EjectorBlockEntity.State.RETRACTING
            || ejector.isPowered()
            || ejector.getLauncher().getHorizontalDistance() == 0) {
            return;
        }
        // An entity is centred before it is thrown, so the arc starts from the same place each time.
        if (entity.onGround) {
            entity.onGround = false;
            net.minecraft.util.math.Vec3d center =
                VecHelper.getCenterOf(pos).add(0, 7 / 16.0, 0);
            net.minecraft.util.math.Vec3d position =
                new net.minecraft.util.math.Vec3d(entity.posX, entity.posY, entity.posZ);
            double diff = center.distanceTo(position);
            entity.motionX = 0;
            entity.motionY = -0.125;
            entity.motionZ = 0;
            if (diff > 4 / 16.0) {
                net.minecraft.util.math.Vec3d midway = center.add(position).scale(0.5);
                entity.setPosition(midway.x, midway.y, midway.z);
                return;
            }
        }
        ejector.activate();
        if (world.isRemote) {
            PromptNetwork.sendToServer(new EjectorTriggerPacket(pos));
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof EjectorBlockEntity ejector) {
            ejector.dropFlyingItems();
        }
        super.breakBlock(world, pos, state);
    }

    private void withEjector(World world, BlockPos pos,
                             java.util.function.Consumer<EjectorBlockEntity> action) {
        if (world.isRemote) {
            return;
        }
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof EjectorBlockEntity ejector) {
            action.accept(ejector);
        }
    }

    @Override
    public IRotate.SpeedLevel getMinimumRequiredSpeedLevel() {
        return IRotate.SpeedLevel.SLOW;
    }
}
