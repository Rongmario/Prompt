/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.schematics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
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
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.api.contraption.BlockMovementChecks;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltPart;
import zone.rong.prompt.content.kinetics.belt.BeltSlope;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * Builds a deployed schematic into the world, one block at a time. The order is fixed by the
 * schematic and its placement, so an index into it is all a builder has to remember.
 */
public final class SchematicPrinter {

    /** Upstream prints in layers, running east, then south. */
    private static final Comparator<BlockPos> ORDER = Comparator.<BlockPos>comparingInt(BlockPos::getY)
        .thenComparingInt(BlockPos::getZ)
        .thenComparingInt(BlockPos::getX);

    private final World world;
    private final SchematicWorld schematic;
    private final EntityPlayer builder;
    private final List<BlockPos> order;
    private final Set<BlockPos> targets;
    private final List<PrintedEntity> entities;

    private SchematicPrinter(World world, SchematicWorld schematic, List<PrintedEntity> entities) {
        this.entities = entities;
        this.world = world;
        this.schematic = schematic;
        this.builder = FakePlayerFactory.getMinecraft((WorldServer) world);
        // Whatever hangs on other blocks goes last, so it has something to hold.
        this.order = schematic.positions().stream()
            .filter(pos -> !this.shot(pos).isEmpty())
            .sorted(Comparator.<BlockPos>comparingInt(pos -> this.isDeferred(pos) ? 1 : 0).thenComparing(ORDER))
            .toList();
        this.targets = new HashSet<>(this.order);
    }

    private boolean isDeferred(BlockPos pos) {
        IBlockState state = this.state(pos);
        return state.getBlock() == AllBlocks.GANTRY_CARRIAGE.get() || state.getBlock() == AllBlocks.MECHANICAL_ARM.get()
            || BlockMovementChecks.isBrittle(state);
    }

    /** Null when the item is not a deployed schematic whose file can be read. */
    public static @Nullable SchematicPrinter load(World world, ItemStack stack) {
        if (world.getMinecraftServer() == null || !SchematicItem.isDeployed(stack)) {
            return null;
        }
        Schematic schematic = SchematicItem.load(world.getMinecraftServer(), stack);
        if (schematic == null) {
            return null;
        }
        SchematicItem.Placement placement = SchematicItem.placement(stack);
        return new SchematicPrinter(world, SchematicWorld.build(world, schematic, placement), schematic.entities()
            .stream().map(saved -> PrintedEntity.of(saved, placement)).filter(Objects::nonNull).toList());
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

    /** What goes down once every block has. */
    public List<PrintedEntity> entities() {
        return this.entities;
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

    /**
     * What one shot at a position puts down. A door, a bed or a belt goes down whole, so the shot
     * is empty where another one brings the block along.
     */
    public List<StructureBlockInfo> shot(BlockPos pos) {
        IBlockState state = this.state(pos);
        if (ItemRequirement.isSecondHalf(state)) {
            return List.of();
        }
        if (state.getBlock() instanceof BeltBlock) {
            return this.beltShot(pos, state);
        }
        BlockPos other = state.getBlock() instanceof BlockDoor || state.getBlock() instanceof BlockDoublePlant
            ? pos.up() : state.getBlock() instanceof BlockBed
            ? pos.offset(state.getValue(BlockBed.FACING)) : null;
        return other != null && ItemRequirement.isSecondHalf(this.state(other))
            ? List.of(this.info(pos), this.info(other)) : List.of(this.info(pos));
    }

    /** The last segment of a run brings the belt. The segments before it only need their shafts. */
    private List<StructureBlockInfo> beltShot(BlockPos pos, IBlockState state) {
        BlockPos start = pos;
        IBlockState startState = state;
        // Bounded, so a broken belt in a file cannot loop.
        for (int i = 0; i < KineticsConfig.MAX_BELT_LENGTH && startState.getValue(BeltBlock.PART) != BeltPart.START; i++) {
            BlockPos previous = BeltBlock.nextSegmentPosition(startState, start, false);
            if (previous == null || !(this.state(previous).getBlock() instanceof BeltBlock)) {
                break;
            }
            start = previous;
            startState = this.state(previous);
        }
        List<BlockPos> chain = new ArrayList<>();
        for (BlockPos current = start; current != null && chain.size() <= KineticsConfig.MAX_BELT_LENGTH
            && this.state(current).getBlock() instanceof BeltBlock;
             current = BeltBlock.nextSegmentPosition(this.state(current), current, true)) {
            chain.add(current);
        }
        if (pos.equals(Collections.max(chain, ORDER))) {
            return chain.stream().map(this::info).toList();
        }
        if (state.getValue(BeltBlock.PART) == BeltPart.MIDDLE) {
            return List.of();
        }
        EnumFacing.Axis axis = BeltBlock.getSlope(state) == BeltSlope.SIDEWAYS ? EnumFacing.Axis.Y
            : state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING).rotateY().getAxis();
        return List.of(new StructureBlockInfo(pos,
            AllBlocks.SHAFT.getDefaultState().withProperty(AbstractSimpleShaftBlock.AXIS, axis), null));
    }

    private StructureBlockInfo info(BlockPos pos) {
        return new StructureBlockInfo(pos, this.state(pos), this.safeData(pos));
    }

    public void place(BlockPos pos) {
        place(this.world, this.shot(pos));
    }

    /** Puts a shot's blocks down, and only then lets them see each other. */
    public static void place(World world, List<StructureBlockInfo> blocks) {
        for (StructureBlockInfo info : blocks) {
            world.setBlockState(info.pos(), info.state(), 2);
            TileEntity placed = info.nbt() == null ? null : world.getTileEntity(info.pos());
            if (placed != null) {
                NBTTagCompound tag = placed.writeToNBT(new NBTTagCompound());
                tag.merge(info.nbt());
                placed.readFromNBT(tag);
                placed.markDirty();
                world.notifyBlockUpdate(info.pos(), info.state(), info.state(), 3);
            }
        }
        for (StructureBlockInfo info : blocks) {
            world.notifyNeighborsOfStateChange(info.pos(), info.state().getBlock(), false);
        }
    }
}
