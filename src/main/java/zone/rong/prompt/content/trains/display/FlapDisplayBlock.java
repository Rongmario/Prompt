/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.display;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.oredict.DyeUtils;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEntry;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.IRotate.SpeedLevel;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.simpleRelays.ICogWheel;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * A display board. UP and DOWN say whether the board carries on that way, which is what hides the
 * frame between two of them.
 */
public class FlapDisplayBlock extends HorizontalKineticBlock implements ICogWheel, IWrenchable {

    public static final PropertyBool UP = PropertyBool.create("up");

    public static final PropertyBool DOWN = PropertyBool.create("down");

    public FlapDisplayBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.NORTH)
            .withProperty(UP, false)
            .withProperty(DOWN, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HORIZONTAL_FACING, UP, DOWN);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(UP, (meta & 4) != 0)
            .withProperty(DOWN, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).getHorizontalIndex()
            | (state.getValue(UP) ? 4 : 0)
            | (state.getValue(DOWN) ? 8 : 0);
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new FlapDisplayBlockEntity();
    }

    @Override
    public SpeedLevel getMinimumRequiredSpeedLevel() {
        return SpeedLevel.MEDIUM;
    }

    /** Faces whoever placed it, or the way of the board it was placed against. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        IBlockState against = world.getBlockState(pos.offset(facing.getOpposite()));
        EnumFacing front = against.getBlock() == this && !placer.isSneaking()
            ? against.getValue(HORIZONTAL_FACING)
            : placer.getHorizontalFacing().getOpposite();
        return this.withNeighbours(world, pos, this.getDefaultState().withProperty(HORIZONTAL_FACING, front));
    }

    /** A board joins those above and below only where the two rows are the same length. */
    public IBlockState withNeighbours(World world, BlockPos pos, IBlockState state) {
        return state
            .withProperty(UP, this.joinsRow(world, pos, state, EnumFacing.UP))
            .withProperty(DOWN, this.joinsRow(world, pos, state, EnumFacing.DOWN));
    }

    private boolean joinsRow(World world, BlockPos pos, IBlockState state, EnumFacing connection) {
        EnumFacing facing = state.getValue(HORIZONTAL_FACING);
        boolean joined = false;
        for (EnumFacing along : new EnumFacing[] { facing.rotateY(), facing.rotateYCCW() }) {
            for (BlockPos at = pos; world.isBlockLoaded(at); at = at.offset(along)) {
                boolean here = at.equals(pos) || this.isBoard(world, at, facing);
                boolean there = this.isBoard(world, at.offset(connection), facing);
                if (!here && !there) {
                    break;
                }
                if (!here || !there) {
                    return false;
                }
                joined = true;
            }
        }
        return joined;
    }

    private boolean isBoard(World world, BlockPos pos, EnumFacing facing) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() == this && state.getValue(HORIZONTAL_FACING) == facing;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos,
                                Block block, BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        IBlockState updated = this.withNeighbours(world, pos, state);
        if (updated != state) {
            // The rest of the row hears of this in turn.
            world.setBlockState(pos, updated, 3);
        }
    }

    /** A dye or glowstone dust styles a line, a name tag or clipboard writes it, an empty hand clears it. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (player.isSneaking() || !(blockEntity instanceof FlapDisplayBlockEntity board)
            || facing != state.getValue(HORIZONTAL_FACING)) {
            return false;
        }
        FlapDisplayBlockEntity controller = board.getController();
        int line = lineAt(controller, pos, hitY);
        ItemStack held = player.getHeldItem(hand);

        if (held.isEmpty()) {
            if (!controller.isSpeedRequirementFulfilled()) {
                return false;
            }
            if (!world.isRemote) {
                controller.applyTextManually(line, null);
                PromptLang.translate("flap_display.line_cleared", line + 1).sendStatus(player);
            }
            return true;
        }
        if (held.getItem() == Items.GLOWSTONE_DUST) {
            if (!world.isRemote) {
                controller.setGlowing(line);
            }
            return true;
        }
        List<String> written = new ArrayList<>();
        if (held.getItem() == Items.NAME_TAG && held.hasDisplayName()) {
            written.add(held.getDisplayName());
        } else if (held.getItem() == Item.getItemFromBlock(AllBlocks.CLIPBOARD.get())) {
            ClipboardEntry.readPages(held).stream()
                .flatMap(List::stream)
                .forEach(entry -> Collections.addAll(written, entry.text.split("\n")));
        }
        EnumDyeColor dye = DyeUtils.colorFromStack(held).orElse(null);
        if (written.isEmpty() ? dye == null : !controller.isSpeedRequirementFulfilled()) {
            return false;
        }
        if (!world.isRemote) {
            for (int i = 0; i < written.size(); i++) {
                controller.applyTextManually(line + i, written.get(i));
            }
            if (dye != null) {
                controller.setColour(line, dye);
            }
        }
        return true;
    }

    /** Which line of the whole board the click landed on. */
    private static int lineAt(FlapDisplayBlockEntity controller, BlockPos pos, float hitY) {
        int rowsDown = controller.getPos().getY() - pos.getY();
        int withinBlock = hitY > 0.5F ? 0 : 1;
        return rowsDown * FlapDisplayBlockEntity.LINES_PER_BLOCK + withinBlock;
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        if (!world.isRemote) {
            KineticBlockEntity.switchToBlockState(world, pos, this.withNeighbours(world, pos,
                state.withProperty(HORIZONTAL_FACING,
                    state.getValue(HORIZONTAL_FACING).rotateY())));
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public float getParticleInitialRadius(IBlockState state) {
        return 0.75F;
    }

    @Override
    public float getParticleTargetRadius(IBlockState state) {
        return 0.85F;
    }
}
