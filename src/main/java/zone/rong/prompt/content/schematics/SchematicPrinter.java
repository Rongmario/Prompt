/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.item.ItemHelper;

/**
 * Builds a deployed schematic into the world, one block at a time. The order is fixed by the
 * schematic and its placement, so an index into it is all a builder has to remember.
 */
public final class SchematicPrinter {

    private final World world;
    private final SchematicWorld schematic;
    private final EntityPlayer builder;
    private final List<BlockPos> order;
    private final Set<BlockPos> targets;

    private SchematicPrinter(World world, SchematicWorld schematic) {
        this.world = world;
        this.schematic = schematic;
        this.builder = FakePlayerFactory.getMinecraft((WorldServer) world);
        // Whole blocks go first, bottom up, so that whatever hangs on them has something to hold.
        this.order = schematic.positions().stream()
            .filter(pos -> !ItemRequirement.isSecondHalf(schematic.world().getBlockState(pos)))
            .sorted(Comparator.<BlockPos>comparingInt(pos -> schematic.world().getBlockState(pos).isFullCube() ? 0 : 1)
                .thenComparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getZ)
                .thenComparingInt(BlockPos::getX))
            .toList();
        this.targets = new HashSet<>(this.order);
    }

    /** Null when the item is not a deployed schematic whose file can be read. */
    public static @Nullable SchematicPrinter load(World world, ItemStack stack) {
        if (world.getMinecraftServer() == null || !SchematicItem.isDeployed(stack)) {
            return null;
        }
        Schematic schematic = SchematicItem.load(world.getMinecraftServer(), stack);
        return schematic == null ? null
            : new SchematicPrinter(world, SchematicWorld.build(world, schematic, SchematicItem.placement(stack)));
    }

    /** Takes a block's cost out of an inventory, all of it or none. */
    public static boolean pay(IItemHandler source, List<ItemStack> cost) {
        for (boolean simulate : new boolean[] {true, false}) {
            for (ItemStack wanted : cost) {
                if (ItemHelper.extract(source, stack -> ItemStack.areItemsEqual(stack, wanted),
                    ExtractionCountMode.EXACTLY, wanted.getCount(), simulate).isEmpty()) {
                    return false;
                }
            }
        }
        return true;
    }

    public int size() {
        return this.order.size();
    }

    public BlockPos target(int index) {
        return this.order.get(index);
    }

    public boolean covers(BlockPos pos) {
        return this.targets.contains(pos);
    }

    /** What the schematic has at a position, without the age that growing took. */
    public IBlockState state(BlockPos pos) {
        IBlockState state = this.schematic.world().getBlockState(pos);
        return state.getBlock() instanceof BlockCrops crops ? crops.withAge(0) : state;
    }

    /** Whether the world differs here in a way a print may put right. */
    public boolean canPlace(BlockPos pos) {
        if (!this.world.isBlockLoaded(pos) || !this.world.getWorldBorder().contains(pos) || pos.getY() < 0
            || pos.getY() >= this.world.getHeight()) {
            return false;
        }
        IBlockState present = this.world.getBlockState(pos);
        return present != this.state(pos) && present.getBlockHardness(this.world, pos) >= 0;
    }

    public @Nullable List<ItemStack> requirements(BlockPos pos) {
        return ItemRequirement.of(this.state(pos), this.schematic.world(), pos, this.builder, this.safeData(pos));
    }

    private @Nullable NBTTagCompound safeData(BlockPos pos) {
        TileEntity blockEntity = this.schematic.world().getTileEntity(pos);
        NBTTagCompound data = new NBTTagCompound();
        if (blockEntity instanceof SmartBlockEntity smart) {
            smart.writeSafe(data);
        } else if (blockEntity instanceof TileEntitySign sign) {
            // Only the words are kept, since a sign's text can carry commands for whoever clicks it.
            for (int line = 0; line < sign.signText.length; line++) {
                data.setString("Text" + (line + 1), ITextComponent.Serializer.componentToJson(
                    new TextComponentString(sign.signText[line].getUnformattedText())));
            }
        }
        return data.isEmpty() ? null : data;
    }

    /** Places a block, and the other half of one that has two. */
    public void place(BlockPos pos) {
        IBlockState state = this.state(pos);
        this.set(pos, state);
        BlockPos other = state.getBlock() instanceof BlockDoor || state.getBlock() instanceof BlockDoublePlant
            ? pos.up() : state.getBlock() instanceof BlockBed
            ? pos.offset(state.getValue(BlockBed.FACING)) : null;
        boolean paired = other != null && ItemRequirement.isSecondHalf(this.state(other));
        if (paired) {
            this.set(other, this.state(other));
        }
        this.world.notifyNeighborsOfStateChange(pos, state.getBlock(), false);
        if (paired) {
            this.world.notifyNeighborsOfStateChange(other, state.getBlock(), false);
        }
    }

    private void set(BlockPos pos, IBlockState state) {
        this.world.setBlockState(pos, state, 2);
        NBTTagCompound data = this.safeData(pos);
        TileEntity placed = data == null ? null : this.world.getTileEntity(pos);
        if (placed != null) {
            NBTTagCompound tag = placed.writeToNBT(new NBTTagCompound());
            tag.merge(data);
            placed.readFromNBT(tag);
            placed.markDirty();
            this.world.notifyBlockUpdate(pos, state, state, 3);
        }
    }
}
