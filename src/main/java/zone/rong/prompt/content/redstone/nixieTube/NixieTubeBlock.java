/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.nixieTube;

import zone.rong.prompt.content.equipment.clipboard.ClipboardEntry;
import zone.rong.prompt.AllBlocks;
import net.minecraftforge.oredict.DyeUtils;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.item.Item;
import net.minecraft.item.EnumDyeColor;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BiConsumer;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;

/**
 * A pair of nixie tubes showing the redstone strength feeding them, or text from a name tag or a
 * clipboard spread across the whole row of tubes. Dye recolours the row.
 */
public class NixieTubeBlock extends BaseBlock implements IWrenchable {

    public static final PropertyEnum<Face> FACE = PropertyEnum.create("face", Face.class);

    public static final PropertyDirection FACING =
        PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);

    private static final Map<EnumFacing, VoxelShape> FLOOR_SHAPES =
        Shapes.forHorizontal(Shapes.boxPixels(5, 0, 1, 11, 12, 15));

    private static final Map<EnumFacing, VoxelShape> CEILING_SHAPES =
        Shapes.forHorizontal(Shapes.boxPixels(5, 4, 1, 11, 16, 15));

    private static final Map<EnumFacing, VoxelShape> WALL_SHAPES =
        Shapes.forHorizontal(Shapes.boxPixels(5, 1, 0, 11, 15, 12));

    private final EnumDyeColor color;

    public NixieTubeBlock(BlockProperties properties, EnumDyeColor color) {
        super(properties);
        this.color = color;
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACE, Face.FLOOR)
            .withProperty(FACING, EnumFacing.SOUTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACE, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(FACE, Face.values()[meta >> 2 & 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
            | state.getValue(FACE).ordinal() << 2;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new NixieTubeBlockEntity();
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
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        Map<EnumFacing, VoxelShape> shapes = switch (state.getValue(FACE)) {
            case FLOOR -> FLOOR_SHAPES;
            case CEILING -> CEILING_SHAPES;
            case WALL, WALL_REVERSED -> WALL_SHAPES;
        };
        return shapes.get(state.getValue(FACING)).bounds();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        Face face = facing == EnumFacing.UP ? Face.FLOOR
            : facing == EnumFacing.DOWN ? Face.CEILING : Face.WALL;
        // A wall row reads upwards or downwards by which way the placer looked along the wall.
        if (face == Face.WALL && placer != null) {
            EnumFacing along = facing.getOpposite().rotateY();
            Vec3d look = placer.getLookVec();
            if (look.x * along.getXOffset() + look.z * along.getZOffset() < 0) {
                face = Face.WALL_REVERSED;
            }
        }
        // A row on the floor or the ceiling runs to the placer's right, so it reads from there.
        EnumFacing horizontal = facing.getAxis().isHorizontal() ? facing
            : placer == null ? EnumFacing.SOUTH : placer.getHorizontalFacing().rotateY();
        return this.getDefaultState().withProperty(FACE, face)
            .withProperty(FACING, horizontal);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (!world.isRemote && !world.isBlockTickPending(pos, this)) {
            world.scheduleUpdate(pos, this, 1);
        }
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        updateDisplayedStrength(world, pos);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        updateDisplayedStrength(world, pos);
    }

    private static void updateDisplayedStrength(World world, BlockPos pos) {
        if (world.isRemote || !(world.getTileEntity(pos) instanceof NixieTubeBlockEntity nixie)
            || !nixie.reactsToRedstone()) {
            return;
        }
        int power = getPower(world, pos);
        if (power != nixie.getRedstoneStrength()) {
            nixie.updateRedstoneStrength(power);
        }
    }

    /** Asking for the upward signal as well picks up dust that runs past without pointing here. */
    private static int getPower(World world, BlockPos pos) {
        int power = world.getRedstonePowerFromNeighbors(pos);
        for (EnumFacing side : EnumFacing.VALUES) {
            power = Math.max(world.getRedstonePower(pos.offset(side), EnumFacing.UP), power);
        }
        return power;
    }

    @Override
    public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos,
                                      EnumFacing side) {
        return side != null;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (player.isSneaking() || !(blockEntity instanceof NixieTubeBlockEntity nixie)
            || isControlled(world, pos)) {
            return false;
        }
        ItemStack stack = player.getHeldItem(hand);

        if (stack.isEmpty()) {
            if (nixie.reactsToRedstone()) {
                return false;
            }
            if (!world.isRemote) {
                walkNixies(world, pos, (currentPos, rowPosition) -> {
                    TileEntity other = world.getTileEntity(currentPos);
                    if (other instanceof NixieTubeBlockEntity otherNixie) {
                        otherNixie.clearCustomText();
                        otherNixie.updateRedstoneStrength(getPower(world, currentPos));
                    }
                });
            }
            return true;
        }

        String text = null;
        if (stack.getItem() == Items.NAME_TAG && stack.hasDisplayName()) {
            text = stack.getDisplayName();
        } else if (stack.getItem() == Item.getItemFromBlock(AllBlocks.CLIPBOARD.get())) {
            text = ClipboardEntry.readPages(stack).stream()
                .flatMap(List::stream)
                .map(entry -> entry.text)
                .filter(line -> !line.isEmpty())
                .findFirst()
                .orElse(null);
        }
        EnumDyeColor dye = DyeUtils.colorFromStack(stack).orElse(null);
        if (text == null && dye == null) {
            return false;
        }
        if (!world.isRemote) {
            String written = text;
            walkNixies(world, pos, (currentPos, rowPosition) -> {
                if (written != null
                    && world.getTileEntity(currentPos) instanceof NixieTubeBlockEntity other) {
                    other.displayCustomText(written, rowPosition);
                }
                if (dye != null) {
                    IBlockState current = world.getBlockState(currentPos);
                    world.setBlockState(currentPos, AllBlocks.nixieTube(dye).getDefaultState()
                        .withProperty(FACE, current.getValue(FACE))
                        .withProperty(FACING, current.getValue(FACING)));
                }
            });
        }
        return true;
    }

    /** Whether a computer is attached to any tube of the row. */
    private static boolean isControlled(World world, BlockPos pos) {
        boolean[] controlled = new boolean[1];
        walkNixies(world, pos, (current, index) -> controlled[0] |=
            world.getTileEntity(current) instanceof NixieTubeBlockEntity nixie && nixie.computer.isAttached());
        return controlled[0];
    }

    /** Gives the row back to redstone once no computer holds any of it. */
    public static void release(World world, BlockPos pos) {
        if (isControlled(world, pos)) {
            return;
        }
        walkNixies(world, pos, (current, index) -> {
            if (world.getTileEntity(current) instanceof NixieTubeBlockEntity nixie) {
                nixie.clearCustomText();
                nixie.updateRedstoneStrength(getPower(world, current));
            }
        });
    }

    public EnumDyeColor getColor() {
        return this.color;
    }

    /** A recoloured tube keeps its block entity. */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!(world.getBlockState(pos).getBlock() instanceof NixieTubeBlock)) {
            super.breakBlock(world, pos, state);
        }
    }

    @Override
    public String getTranslationKey() {
        return "tile.prompt.nixie_tube";
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return Item.getItemFromBlock(AllBlocks.ORANGE_NIXIE_TUBE.get());
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        return new ItemStack(AllBlocks.ORANGE_NIXIE_TUBE.get());
    }

    /** The wrench steps the pair's horizontal facing round. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        if (!world.isRemote) {
            world.setBlockState(pos,
                state.withProperty(FACING, state.getValue(FACING).rotateY()));
        }
        return EnumActionResult.SUCCESS;
    }

    /** The way out of whatever the pair is mounted on. */
    public static EnumFacing getConnectedDirection(IBlockState state) {
        return switch (state.getValue(FACE)) {
            case FLOOR -> EnumFacing.UP;
            case CEILING -> EnumFacing.DOWN;
            case WALL, WALL_REVERSED -> state.getValue(FACING);
        };
    }

    public static EnumFacing getLeftNixieDirection(IBlockState state) {
        return switch (state.getValue(FACE)) {
            case WALL -> EnumFacing.UP;
            case WALL_REVERSED -> EnumFacing.DOWN;
            default -> state.getValue(FACING).getOpposite();
        };
    }

    /**
     * Walks from the leftmost tube of the row this one sits in, handing each tube its index.
     */
    public static void walkNixies(World world, BlockPos start,
                                  BiConsumer<BlockPos, Integer> callback) {
        IBlockState state = world.getBlockState(start);
        if (!(state.getBlock() instanceof NixieTubeBlock)) {
            return;
        }
        EnumFacing left = getLeftNixieDirection(state);
        EnumFacing right = left.getOpposite();

        BlockPos current = start;
        while (areNixieBlocksEqual(world.getBlockState(current.offset(left)), state)) {
            current = current.offset(left);
        }
        int index = 0;
        while (true) {
            callback.accept(current, index);
            BlockPos next = current.offset(right);
            if (!areNixieBlocksEqual(world.getBlockState(next), state)) {
                break;
            }
            current = next;
            index++;
        }
    }

    private static boolean areNixieBlocksEqual(IBlockState state, IBlockState other) {
        return state.getBlock() instanceof NixieTubeBlock
            && other.getBlock() instanceof NixieTubeBlock
            && state.getValue(FACE) == other.getValue(FACE)
            && state.getValue(FACING) == other.getValue(FACING);
    }

    public enum Face implements IStringSerializable {

        // In metadata order, which saved worlds hold.
        FLOOR, WALL, CEILING, WALL_REVERSED;

        @Override
        public String getName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
