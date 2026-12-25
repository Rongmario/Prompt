/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.piston;

import net.minecraft.util.EnumActionResult;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * The base of a mechanical piston. It pushes whatever its poles reach, as a contraption rather than
 * a block-by-block shove.
 *
 * <p>Facing times shaft alignment already fills the metadata byte, so {@link #STATE} lives in
 * {@link MechanicalPistonBlockEntity} and reaches the state through {@link #getActualState}. Create
 * keeps it in the block state, which is why its own blockstate file still resolves here.
 */
public class MechanicalPistonBlock extends DirectionalAxisKineticBlock {

    public static final PropertyEnum<PistonState> STATE =
        PropertyEnum.create("state", PistonState.class);

    private static final Map<EnumFacing, VoxelShape> RETRACTED_SHAPES =
        Shapes.forDirectional(Shapes.boxPixels(0, 0, 0, 16, 12, 16));

    private static final Map<EnumFacing, VoxelShape> EXTENDED_SHAPES =
        Shapes.forDirectional(Shapes.or(Shapes.boxPixels(0, 0, 0, 16, 12, 16),
            Shapes.boxPixels(6, 12, 6, 10, 16, 10)));

    private final boolean sticky;

    protected MechanicalPistonBlock(BlockProperties properties, boolean sticky) {
        super(properties);
        this.sticky = sticky;
        this.setDefaultState(this.getDefaultState().withProperty(STATE, PistonState.RETRACTED));
    }

    public static MechanicalPistonBlock normal(BlockProperties properties) {
        return new MechanicalPistonBlock(properties, false);
    }

    public static MechanicalPistonBlock sticky(BlockProperties properties) {
        return new MechanicalPistonBlock(properties, true);
    }

    public boolean isSticky() {
        return this.sticky;
    }

    public static boolean isPiston(IBlockState state) {
        return state.getBlock() instanceof MechanicalPistonBlock;
    }

    public static boolean isStickyPiston(IBlockState state) {
        return state.getBlock() instanceof MechanicalPistonBlock piston && piston.sticky;
    }

    public static boolean isExtensionPole(IBlockState state) {
        return state.getBlock() instanceof PistonExtensionPoleBlock;
    }

    public static boolean isPistonHead(IBlockState state) {
        return state.getBlock() instanceof MechanicalPistonHeadBlock;
    }

    /** What the base currently reports, which is the block entity's answer when there is one. */
    public static PistonState stateOf(IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof MechanicalPistonBlockEntity piston
            ? piston.getPistonState() : PistonState.RETRACTED;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.withProperty(STATE, stateOf(world, pos));
    }

    /**
     * An empty hand runs the piston. A slime ball upgrades a plain one into a sticky one, which is
     * the only way to get a sticky piston without breaking the plain one.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY,
                                    float hitZ) {
        if (!player.capabilities.allowEdit) {
            return false;
        }

        ItemStack held = player.getHeldItem(hand);

        if (held.isEmpty()) {
            if (world.isRemote) {
                return true;
            }
            if (!(world.getTileEntity(pos) instanceof MechanicalPistonBlockEntity piston)) {
                return false;
            }
            if (player.isSneaking()) {
                return false;
            }
            piston.assembleNextTick = true;
            return true;
        }

        if (player.isSneaking() || held.getItem() != Items.SLIME_BALL || this.sticky) {
            return false;
        }
        if (stateOf(world, pos) != PistonState.RETRACTED) {
            return false;
        }
        if (facing != state.getValue(FACING)) {
            return false;
        }

        if (world.isRemote) {
            world.spawnParticle(EnumParticleTypes.SLIME, pos.getX() + hitX, pos.getY() + hitY,
                pos.getZ() + hitZ, 0, 0, 0);
            return true;
        }

        AllSoundEvents.SLIME_ADDED.playOnServer(world, pos, 0.5F, 1.0F);
        if (!player.capabilities.isCreativeMode) {
            held.shrink(1);
        }
        world.setBlockState(pos, AllBlocks.STICKY_MECHANICAL_PISTON.getDefaultState()
            .withProperty(FACING, state.getValue(FACING))
            .withProperty(AXIS_ALONG_FIRST_COORDINATE,
                state.getValue(AXIS_ALONG_FIRST_COORDINATE)));
        return true;
    }

    /**
     * Breaking the base takes the whole extension with it, since a head and poles with nothing
     * driving them are not placeable on their own.
     */
    @Override
    public void onBlockHarvested(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        if (!world.isRemote) {
            destroyExtension(world, pos, state.getValue(FACING), !player.capabilities.isCreativeMode);
        }
        super.onBlockHarvested(world, pos, state, player);
    }

    static void destroyExtension(World world, BlockPos pos, EnumFacing direction, boolean drop) {
        BlockPos head = null;

        for (int offset = 1; offset < KineticsConfig.MAX_PISTON_POLES; offset++) {
            BlockPos current = pos.offset(direction, offset);
            IBlockState found = world.getBlockState(current);

            if (isExtensionPole(found)
                && found.getValue(PistonExtensionPoleBlock.FACING).getAxis() == direction.getAxis()) {
                continue;
            }
            if (isPistonHead(found)
                && found.getValue(MechanicalPistonHeadBlock.FACING) == direction) {
                head = current;
            }
            break;
        }

        if (head != null) {
            for (BlockPos between : BlockPos.getAllInBoxMutable(pos, head)) {
                if (!between.equals(pos)) {
                    world.destroyBlock(between.toImmutable(), drop);
                }
            }
        }

        for (int offset = 1; offset < KineticsConfig.MAX_PISTON_POLES; offset++) {
            BlockPos current = pos.offset(direction.getOpposite(), offset);
            IBlockState found = world.getBlockState(current);
            if (!isExtensionPole(found)
                || found.getValue(PistonExtensionPoleBlock.FACING).getAxis() != direction.getAxis()) {
                break;
            }
            world.destroyBlock(current, drop);
        }
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        shapeFor(state, world, pos).addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return shapeFor(state, world, pos).clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return shapeFor(state, world, pos).bounds();
    }

    private static VoxelShape shapeFor(IBlockState state, IBlockAccess world, BlockPos pos) {
        EnumFacing facing = state.getValue(FACING);
        return switch (stateOf(world, pos)) {
            case EXTENDED -> EXTENDED_SHAPES.get(facing);
            case MOVING -> RETRACTED_SHAPES.get(facing);
            case RETRACTED -> Shapes.block();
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
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new MechanicalPistonBlockEntity();
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, AXIS_ALONG_FIRST_COORDINATE, STATE);
    }

    public enum PistonState implements IStringSerializable {

        RETRACTED,
        MOVING,
        EXTENDED;

        private final String name = this.name().toLowerCase(Locale.ROOT);

        @Override
        public String getName() {
            return this.name;
        }
    }

    /** An extended piston stays as it is, so that it does not leave its poles behind. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       EntityPlayer player) {
        if (stateOf(world, pos) != PistonState.RETRACTED) {
            return EnumActionResult.PASS;
        }
        return super.onWrenched(state, world, pos, face, player);
    }
}
