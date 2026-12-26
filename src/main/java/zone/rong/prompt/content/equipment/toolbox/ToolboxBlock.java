/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.toolbox;

import zone.rong.prompt.AllBlocks;
import net.minecraftforge.oredict.DyeUtils;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.AllItems;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.infrastructure.gui.PromptGuiHandler;

/**
 * A box of eight compartments, in sixteen colours. A player can borrow a compartment into a
 * hotbar slot and keep working from a distance.
 */
public class ToolboxBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    private static final AxisAlignedBB SHAPE_X =
        new AxisAlignedBB(0.125D, 0.0D, 0.0D, 0.875D, 0.75D, 1.0D);

    private static final AxisAlignedBB SHAPE_Z =
        new AxisAlignedBB(0.0D, 0.0D, 0.125D, 1.0D, 0.75D, 0.875D);

    private final EnumDyeColor color;

    public ToolboxBlock(BlockProperties properties, EnumDyeColor color) {
        super(properties);
        this.color = color;
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    public EnumDyeColor getColor() {
        return this.color;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState()
            .withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(FACING).getAxis() == EnumFacing.Axis.X ? SHAPE_X : SHAPE_Z;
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

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ToolboxBlockEntity();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!(world.getTileEntity(pos) instanceof ToolboxBlockEntity)
            || player.getHeldItem(hand).getItem() == AllItems.WRENCH.get()) {
            return false;
        }
        ItemStack held = player.getHeldItem(hand);
        if (DyeUtils.isDye(held)) {
            EnumDyeColor dye = DyeUtils.colorFromStack(held).orElseThrow();
            if (dye != this.color) {
                if (!world.isRemote) {
                    world.setBlockState(pos, AllBlocks.toolbox(dye).getDefaultState()
                        .withProperty(FACING, state.getValue(FACING)), 3);
                }
                return true;
            }
        }
        if (!world.isRemote) {
            player.openGui(Prompt.INSTANCE, PromptGuiHandler.TOOLBOX, world, pos.getX(), pos.getY(),
                pos.getZ());
        }
        return true;
    }

    /** One punch puts the toolbox, contents and all, straight into the inventory. */
    @Override
    public void onBlockClicked(World world, BlockPos pos, EntityPlayer player) {
        if (world.isRemote || player instanceof FakePlayer
            || !(world.getTileEntity(pos) instanceof ToolboxBlockEntity toolbox)) {
            return;
        }
        toolbox.unequipTracked();
        ItemStack stack = this.toStack(toolbox);
        // Gone first, so breaking the block finds nothing to drop.
        world.removeTileEntity(pos);
        world.setBlockToAir(pos);
        ItemHandlerHelper.giveItemToPlayer(player, stack);
    }

    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos,
                                   EntityPlayer player, boolean willHarvest) {
        if (player.isCreative() && world.getTileEntity(pos) instanceof ToolboxBlockEntity toolbox
            && toolbox.isBlank()) {
            world.removeTileEntity(pos);
        }
        return super.removedByPlayer(state, world, pos, player, willHarvest);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        // Dyeing swaps one toolbox for another around the same contents.
        if (world.getBlockState(pos).getBlock() instanceof ToolboxBlock) {
            return;
        }
        if (!world.isRemote && world.getTileEntity(pos) instanceof ToolboxBlockEntity toolbox) {
            toolbox.unequipTracked();
            Block.spawnAsEntity(world, pos, this.toStack(toolbox));
        }
        super.breakBlock(world, pos, state);
    }

    /** Nothing, because {@link #breakBlock} drops the toolbox while its contents can be read. */
    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos,
                         IBlockState state, int fortune) {}

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        if (stack.hasDisplayName()
            && world.getTileEntity(pos) instanceof ToolboxBlockEntity toolbox) {
            toolbox.setCustomName(stack.getDisplayName());
        }
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof ToolboxBlockEntity toolbox
            ? ItemHandlerHelper.calcRedstoneFromInventory(toolbox.inventory) : 0;
    }

    private ItemStack toStack(ToolboxBlockEntity toolbox) {
        ItemStack stack = new ItemStack(this);
        if (!toolbox.isBlank()) {
            NBTTagCompound data = new NBTTagCompound();
            data.setTag("Inventory", toolbox.inventory.serializeNBT());
            data.setUniqueId("UniqueId", toolbox.getUniqueId());
            stack.setTagInfo("BlockEntityTag", data);
        }
        if (toolbox.getCustomName() != null) {
            stack.setStackDisplayName(toolbox.getCustomName());
        }
        return stack;
    }
}
