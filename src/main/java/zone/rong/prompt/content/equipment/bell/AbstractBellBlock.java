/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.bell;

import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import javax.annotation.Nullable;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * 1.12.2 has no bell of its own, so the mounting and the swing live here rather than in vanilla.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public abstract class AbstractBellBlock extends BaseBlock implements IWrenchable {

    public static final PropertyEnum<Attachment> ATTACHMENT =
        PropertyEnum.create("attachment", Attachment.class);

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    private static final AxisAlignedBB BODY =
        new AxisAlignedBB(0.1875D, 0.0625D, 0.1875D, 0.8125D, 0.8125D, 0.8125D);

    /** How far the body stands off the sides and the top of its block. */
    private static final double GAP = 0.1875D;

    protected AbstractBellBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(ATTACHMENT, Attachment.FLOOR)
            .withProperty(FACING, EnumFacing.NORTH));
    }

    public abstract void playSound(World world, BlockPos pos);

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, ATTACHMENT, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(ATTACHMENT, Attachment.values()[(meta >> 2) & 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
            | state.getValue(ATTACHMENT).ordinal() << 2;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        Attachment attachment;
        if (facing.getAxis() == EnumFacing.Axis.Y) {
            attachment = facing == EnumFacing.UP ? Attachment.FLOOR : Attachment.CEILING;
        } else if (canHangFrom(world, pos, facing.getOpposite())) {
            attachment = canHangFrom(world, pos, facing)
                ? Attachment.DOUBLE_WALL : Attachment.SINGLE_WALL;
        } else {
            attachment = canHangFrom(world, pos, EnumFacing.DOWN)
                ? Attachment.FLOOR : Attachment.CEILING;
        }
        EnumFacing horizontal = facing.getAxis().isHorizontal()
            ? facing : placer.getHorizontalFacing();
        return this.getDefaultState()
            .withProperty(ATTACHMENT, attachment)
            .withProperty(FACING, horizontal);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        EnumFacing facing = state.getValue(FACING);
        double alongX = Math.abs(facing.getXOffset()) * GAP;
        double alongZ = Math.abs(facing.getZOffset()) * GAP;
        return switch (state.getValue(ATTACHMENT)) {
            case FLOOR -> BODY.grow(alongZ, 0.0D, alongX).expand(0.0D, -BODY.minY, 0.0D);
            case CEILING -> BODY.grow(alongZ, 0.0D, alongX).expand(0.0D, GAP, 0.0D);
            case SINGLE_WALL ->
                BODY.expand(-facing.getXOffset() * GAP, 0.0D, -facing.getZOffset() * GAP);
            case DOUBLE_WALL -> BODY.grow(alongX, 0.0D, alongZ);
        };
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
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!(world.getTileEntity(pos) instanceof AbstractBellBlockEntity bell)) {
            return false;
        }
        return isProperHit(state, facing, hitY)
            && (world.isRemote || bell.ring(world, pos, facing));
    }

    /** Anything thrown or shot at a bell rings it too. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        World world = event.getEntity().world;
        RayTraceResult hit = event.getRayTraceResult();
        if (world.isRemote || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return;
        }
        BlockPos pos = hit.getBlockPos();
        if (world.getTileEntity(pos) instanceof AbstractBellBlockEntity bell && isProperHit(
            world.getBlockState(pos), hit.sideHit, (float) hit.hitVec.y - pos.getY())) {
            bell.ring(world, pos, hit.sideHit);
        }
    }

    /** The clapper only swings one way, and the bar it hangs from does not ring. */
    private static boolean isProperHit(IBlockState state, EnumFacing side, float hitY) {
        if (side.getAxis() == EnumFacing.Axis.Y || hitY > 0.8124F) {
            return false;
        }
        boolean alongFacing = side.getAxis() == state.getValue(FACING).getAxis();
        return switch (state.getValue(ATTACHMENT)) {
            case FLOOR, CEILING -> alongFacing;
            case SINGLE_WALL, DOUBLE_WALL -> !alongFacing;
        };
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return super.canPlaceBlockOnSide(world, pos, side)
            && (canHangFrom(world, pos, side.getOpposite())
                || side.getAxis().isHorizontal() && (canHangFrom(world, pos, EnumFacing.DOWN)
                    || canHangFrom(world, pos, EnumFacing.UP)));
    }

    /** A ceiling only has to hold the middle of the bell, so a fence will do. */
    private static boolean canHangFrom(World world, BlockPos pos, EnumFacing direction) {
        BlockPos support = pos.offset(direction);
        BlockFaceShape shape = world.getBlockState(support)
            .getBlockFaceShape(world, support, direction.getOpposite());
        return direction == EnumFacing.UP
            ? shape != BlockFaceShape.UNDEFINED : shape == BlockFaceShape.SOLID;
    }

    /** The state left once a neighbour has changed, or null when nothing holds the bell up. */
    @Nullable
    private static IBlockState supported(World world, BlockPos pos, IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        return switch (state.getValue(ATTACHMENT)) {
            case FLOOR -> canHangFrom(world, pos, EnumFacing.DOWN) ? state : null;
            case CEILING -> canHangFrom(world, pos, EnumFacing.UP) ? state : null;
            case SINGLE_WALL, DOUBLE_WALL -> {
                boolean ahead = canHangFrom(world, pos, facing);
                if (canHangFrom(world, pos, facing.getOpposite())) {
                    yield state.withProperty(ATTACHMENT,
                        ahead ? Attachment.DOUBLE_WALL : Attachment.SINGLE_WALL);
                }
                yield ahead && state.getValue(ATTACHMENT) == Attachment.DOUBLE_WALL
                    ? state.withProperty(ATTACHMENT, Attachment.SINGLE_WALL)
                        .withProperty(FACING, facing.getOpposite()) : null;
            }
        };
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos,
                                net.minecraft.block.Block block, BlockPos from) {
        if (world.isRemote) {
            return;
        }
        IBlockState supported = supported(world, pos, state);
        if (supported == null) {
            world.destroyBlock(pos, true);
            return;
        }
        if (supported != state) {
            world.setBlockState(pos, supported, 3);
        }
        if (world.getTileEntity(pos) instanceof AbstractBellBlockEntity bell
            && bell.setPowered(world.isBlockPowered(pos))) {
            EnumFacing facing = supported.getValue(FACING);
            Attachment attachment = supported.getValue(ATTACHMENT);
            bell.ring(world, pos,
                attachment == Attachment.FLOOR || attachment == Attachment.CEILING
                    ? facing : facing.rotateYCCW());
        }
    }

    /** Where the bell hangs, which is what picks its model. */
    public enum Attachment implements IStringSerializable {

        FLOOR, CEILING, SINGLE_WALL, DOUBLE_WALL;

        @Override
        public String getName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
