/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.chassis;

import net.minecraft.init.Blocks;
import net.minecraft.world.WorldServer;
import net.minecraft.util.EnumParticleTypes;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.TransformableBlock;

/**
 * A one-block piston of glue. Powered, it sticks the block in front of it to itself, so a
 * contraption can be made to pick a block up and put it down again while it moves.
 *
 * <p>Facing times powered times extended is 24 states, which overruns a metadata byte, so
 * {@code extended} lives in the block entity and reaches the state through {@link #getActualState}.
 * Powered stays in the state because it picks the model.
 */
public class StickerBlock extends BaseBlock implements TransformableBlock, IWrenchable {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");
    public static final PropertyBool POWERED = PropertyBool.create("powered");
    public static final PropertyBool EXTENDED = PropertyBool.create("extended");

    private static final int POWERED_BIT = 1 << 3;

    public StickerBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.UP)
            .withProperty(POWERED, false)
            .withProperty(EXTENDED, false));
    }

    public static boolean isExtended(World world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof StickerBlockEntity sticker && sticker.isExtended();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        EnumFacing looking = placer == null ? facing.getOpposite()
            : EnumFacing.getDirectionFromEntityLiving(pos, placer);
        return this.getDefaultState()
            .withProperty(FACING, placer != null && placer.isSneaking() ? looking
                : looking.getOpposite())
            .withProperty(POWERED, world.isBlockPowered(pos));
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (world.getTileEntity(pos) instanceof StickerBlockEntity sticker) {
            return state.withProperty(EXTENDED, sticker.isExtended());
        }
        return state;
    }

    /**
     * A rising edge toggles the head, so one pulse sticks and the next lets go.
     */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }

        boolean powered = world.isBlockPowered(pos);
        if (state.getValue(POWERED) == powered) {
            return;
        }

        world.setBlockState(pos, state.withProperty(POWERED, powered), 2);
        if (powered && world.getTileEntity(pos) instanceof StickerBlockEntity sticker) {
            sticker.setExtended(!sticker.isExtended());
        }
    }

    @Override
    public boolean shouldCheckWeakPower(IBlockState state, IBlockAccess world, BlockPos pos,
                                        EnumFacing side) {
        return false;
    }

    @Override
    public IBlockState transform(IBlockState state, StructureTransform transform) {
        if (transform.rotationAxis == null || transform.rotationAxis == EnumFacing.Axis.Y) {
            return state.withRotation(transform.rotation);
        }
        return state.withProperty(FACING,
            transform.rotateFacing(transform.mirrorFacing(state.getValue(FACING))));
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withProperty(FACING, mirror.mirror(state.getValue(FACING)));
    }

    // A sticker pointing up behaves like a slime block, which is what makes it usable as a floor.

    @Override
    public void onFallenUpon(World world, BlockPos pos, Entity entity, float fallDistance) {
        if (isUpright(world, pos) && !entity.isSneaking()) {
            entity.fall(fallDistance, 0.0F);
            return;
        }
        super.onFallenUpon(world, pos, entity, fallDistance);
    }

    @Override
    public void onLanded(World world, Entity entity) {
        if (entity.isSneaking() || !isUpright(world, new BlockPos(entity).down())) {
            super.onLanded(world, entity);
            return;
        }
        Vec3d motion = entity.motionY < 0.0D
            ? new Vec3d(entity.motionX, -entity.motionY * (entity instanceof EntityLivingBase ? 1.0D
                : 0.8D), entity.motionZ)
            : null;
        if (motion != null) {
            entity.motionX = motion.x;
            entity.motionY = motion.y;
            entity.motionZ = motion.z;
        }
    }

    @Override
    public void onEntityWalk(World world, BlockPos pos, Entity entity) {
        double fall = Math.abs(entity.motionY);
        if (fall < 0.1D && !entity.isSneaking() && isUpright(world, pos)) {
            double drag = 0.4D + fall * 0.2D;
            entity.motionX *= drag;
            entity.motionZ *= drag;
        }
        super.onEntityWalk(world, pos, entity);
    }

    @Override
    public boolean addLandingEffects(IBlockState state, WorldServer world, BlockPos pos, IBlockState landed,
                                     EntityLivingBase entity, int count) {
        if (!isUpright(world, pos)) {
            return false;
        }
        world.spawnParticle(EnumParticleTypes.BLOCK_CRACK, entity.posX, entity.posY, entity.posZ, count,
            0, 0, 0, 0.15D, Block.getStateId(Blocks.SLIME_BLOCK.getDefaultState()));
        return true;
    }

    @Override
    public boolean addRunningEffects(IBlockState state, World world, BlockPos pos, Entity entity) {
        if (state.getValue(FACING) != EnumFacing.UP) {
            return false;
        }
        world.spawnParticle(EnumParticleTypes.BLOCK_CRACK,
            entity.posX + (world.rand.nextFloat() - 0.5D) * entity.width, entity.posY + 0.1D,
            entity.posZ + (world.rand.nextFloat() - 0.5D) * entity.width,
            entity.motionX * -4, 1.5D, entity.motionZ * -4,
            Block.getStateId(Blocks.SLIME_BLOCK.getDefaultState()));
        return true;
    }

    private static boolean isUpright(IBlockAccess world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof StickerBlock
            && state.getValue(FACING) == EnumFacing.UP;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new StickerBlockEntity();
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
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERED, EXTENDED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byIndex(meta & 7))
            .withProperty(POWERED, (meta & POWERED_BIT) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex() | (state.getValue(POWERED) ? POWERED_BIT : 0);
    }
}
