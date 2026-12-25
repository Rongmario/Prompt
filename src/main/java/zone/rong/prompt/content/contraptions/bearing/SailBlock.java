/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.bearing;

import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import java.util.Comparator;
import net.minecraft.block.SoundType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.foundation.utility.AxisHelper;

/**
 * A windmill sail, or the bare frame it is built on.
 *
 * <p>Dye applied to one sail spreads across the whole connected face, which is what makes a
 * pattern practical to paint on a windmill. Shears take the canvas back off and leave the frame.
 */
public class SailBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    /** How far dye walks across a face before giving up, as in Create. */
    private static final int DYE_SPREAD_LIMIT = 100;

    private static final Map<EnumFacing, VoxelShape> SAIL_SHAPES =
        Shapes.forDirectional(Shapes.boxPixels(0, 5, 0, 16, 10, 16));
    private static final Map<EnumFacing, VoxelShape> FRAME_SHAPES =
        Shapes.forDirectional(Shapes.boxPixels(0, 5, 0, 16, 9, 16));
    private static final Map<EnumFacing, VoxelShape> FRAME_COLLISION_SHAPES = Shapes.forDirectional(
        Shapes.or(Shapes.boxPixels(0, 5, 0, 2, 9, 16), Shapes.boxPixels(14, 5, 0, 16, 9, 16),
            Shapes.boxPixels(2, 5, 0, 14, 9, 2), Shapes.boxPixels(2, 5, 14, 14, 9, 16)));

    private final boolean frame;
    private final EnumDyeColor color;

    protected SailBlock(BlockProperties properties, boolean frame, EnumDyeColor color) {
        super(properties);
        this.frame = frame;
        this.color = color;
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.UP));
    }

    public static SailBlock frame(BlockProperties properties) {
        return new SailBlock(properties, true, null);
    }

    public static SailBlock withCanvas(BlockProperties properties, EnumDyeColor color) {
        return new SailBlock(properties, false, color);
    }

    public boolean isFrame() {
        return this.frame;
    }

    public EnumDyeColor getColor() {
        return this.color;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        Vec3d hit = new Vec3d(pos).add(hitX, hitY, hitZ);

        if (!player.isSneaking() && this.extend(state, world, pos, player, held, hit)) {
            return true;
        }

        if (held.getItem() instanceof ItemShears) {
            if (!world.isRemote) {
                world.playSound(null, pos, SoundEvents.ENTITY_SHEEP_SHEAR, SoundCategory.BLOCKS, 1.0F, 1.0F);
                this.applyDye(state, world, pos, hit, null);
            }
            return true;
        }

        if (this.frame) {
            return false;
        }

        EnumDyeColor dye = dyeOf(held);
        if (dye == null) {
            return false;
        }
        if (!world.isRemote) {
            world.playSound(null, pos, SoundEvents.ENTITY_SHEEP_SHEAR, SoundCategory.BLOCKS, 1.0F,
                1.1F - world.rand.nextFloat() * 0.2F);
            this.applyDye(state, world, pos, hit, dye);
        }
        return true;
    }

    /** A held sail goes beside this one, on the side nearest the click that has room. */
    private boolean extend(IBlockState state, World world, BlockPos pos, EntityPlayer player, ItemStack held,
                           Vec3d hit) {
        Block placing = Block.getBlockFromItem(held.getItem());
        if (placing != AllBlocks.SAIL.get() && placing != AllBlocks.SAIL_FRAME.get()) {
            return false;
        }
        EnumFacing facing = state.getValue(FACING);
        for (EnumFacing side : nearestSides(pos, hit, facing.getAxis())) {
            BlockPos beside = pos.offset(side);
            if (!world.getBlockState(beside).getBlock().isReplaceable(world, beside)
                || !player.canPlayerEdit(beside, side, held)) {
                continue;
            }
            if (!world.isRemote) {
                world.setBlockState(beside, placing.getDefaultState().withProperty(FACING, facing));
                SoundType sound = placing.getSoundType();
                world.playSound(null, beside, sound.getPlaceSound(), SoundCategory.BLOCKS,
                    (sound.getVolume() + 1) / 2, sound.getPitch() * 0.8F);
                if (!player.isCreative()) {
                    held.shrink(1);
                }
            }
            return true;
        }
        return false;
    }

    /** The four sides across the sail's face, the one the click was nearest to first. */
    private static List<EnumFacing> nearestSides(BlockPos pos, Vec3d hit, EnumFacing.Axis normal) {
        Vec3d fromCentre = hit.subtract(new Vec3d(pos).add(0.5, 0.5, 0.5));
        List<EnumFacing> sides = new ArrayList<>();
        for (EnumFacing side : EnumFacing.VALUES) {
            if (side.getAxis() != normal) {
                sides.add(side);
            }
        }
        sides.sort(Comparator.comparingDouble(
            side -> -fromCentre.dotProduct(new Vec3d(side.getDirectionVec()))));
        return sides;
    }

    /**
     * Dyes this sail, or, if it already has that colour, walks outwards and dyes the rest of the
     * face it belongs to.
     *
     * @param color null to strip the canvas back to a frame
     */
    public void applyDye(IBlockState state, World world, BlockPos pos, Vec3d hit,
                         @Nullable EnumDyeColor color) {
        EnumFacing facing = state.getValue(FACING);
        IBlockState target = (color == null ? AllBlocks.SAIL_FRAME.getDefaultState()
            : AllBlocks.dyedSail(color).getDefaultState()).withProperty(FACING, facing);

        if (state != target) {
            world.setBlockState(pos, target, 3);
            return;
        }

        // Already that colour, so the whole connected face is painted instead. A single adjacent
        // sail of another colour takes it first, which is what lets a pattern be drawn by hand.
        for (EnumFacing side : nearestSides(pos, hit, facing.getAxis())) {
            BlockPos offset = pos.offset(side);
            IBlockState adjacent = world.getBlockState(offset);
            if (!(adjacent.getBlock() instanceof SailBlock sail) || sail.frame) {
                continue;
            }
            if (adjacent.getValue(FACING) != facing || adjacent == target) {
                continue;
            }
            world.setBlockState(offset, target, 3);
            return;
        }

        List<BlockPos> frontier = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        frontier.add(pos);
        int budget = DYE_SPREAD_LIMIT;

        while (!frontier.isEmpty() && budget-- > 0) {
            BlockPos current = frontier.remove(0);
            visited.add(current);

            for (EnumFacing side : AxisHelper.DIRECTIONS) {
                if (side.getAxis() == facing.getAxis()) {
                    continue;
                }
                BlockPos offset = current.offset(side);
                if (!visited.add(offset)) {
                    continue;
                }
                IBlockState adjacent = world.getBlockState(offset);
                if (!(adjacent.getBlock() instanceof SailBlock sail)) {
                    continue;
                }
                // Shears strip a frame too, so only dyeing skips one.
                if (sail.frame && color != null) {
                    continue;
                }
                if (adjacent.getValue(FACING) != facing) {
                    continue;
                }
                if (adjacent != target) {
                    world.setBlockState(offset, target, 3);
                }
                frontier.add(offset);
            }
        }
    }

    /**
     * A dyed sail has no item of its own, so it is picked and dropped as a plain one.
     */
    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos,
                                  EntityPlayer player) {
        return new ItemStack(Item.getItemFromBlock(
            this.frame ? AllBlocks.SAIL_FRAME.get() : AllBlocks.SAIL.get()));
    }

    @Override
    public Item getItemDropped(IBlockState state, java.util.Random random, int fortune) {
        return Item.getItemFromBlock(this.frame ? AllBlocks.SAIL_FRAME.get() : AllBlocks.SAIL.get());
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        return this.getDefaultState().withProperty(FACING, facing.getOpposite());
    }

    /**
     * Canvas bounces what lands on it; a bare frame does not.
     */
    @Override
    public void onFallenUpon(World world, BlockPos pos, Entity entity, float fallDistance) {
        if (this.frame) {
            super.onFallenUpon(world, pos, entity, fallDistance);
            return;
        }
        super.onFallenUpon(world, pos, entity, 0.0F);
    }

    @Override
    public void onLanded(World world, Entity entity) {
        if (this.frame || entity.isSneaking()) {
            super.onLanded(world, entity);
            return;
        }
        Vec3d motion = entity.motionX == 0 && entity.motionY == 0 && entity.motionZ == 0
            ? Vec3d.ZERO : new Vec3d(entity.motionX, entity.motionY, entity.motionZ);
        if (motion.y < 0.0D) {
            double damping = entity instanceof EntityLivingBase ? 1.0D : 0.8D;
            entity.motionY = -motion.y * 0.26F * damping;
        }
    }

    private VoxelShape shapeOf(IBlockState state) {
        return (this.frame ? FRAME_SHAPES : SAIL_SHAPES).get(state.getValue(FACING));
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        VoxelShape shape = this.frame ? FRAME_COLLISION_SHAPES.get(state.getValue(FACING)) : this.shapeOf(state);
        shape.addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return this.shapeOf(state).clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.shapeOf(state).bounds();
    }

    /**
     * 1.12.2 keeps every dye on one item, told apart by its damage value.
     */
    private static @Nullable EnumDyeColor dyeOf(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != Items.DYE) {
            return null;
        }
        return EnumDyeColor.byDyeDamage(stack.getMetadata());
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex();
    }
}
