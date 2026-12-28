/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.display;

import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraft.util.math.AxisAlignedBB;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * A display board. Boards of the same facing join into one, and the top left block of that shape
 * is the one that holds the text.
 *
 * <p>Create's board is a grid of flaps that spin into place, with sections per line, train
 * timetables and dyed and glowing lines. Prompt keeps the text itself, two lines per block tall,
 * with a colour per line and no animation.
 */
public class FlapDisplayBlockEntity extends KineticBlockEntity {

    /** Lines of text per block of height. */
    public static final int LINES_PER_BLOCK = 2;

    public boolean isController;

    public int xSize = 1;

    public int ySize = 1;

    public List<String> lines = new ArrayList<>();

    public EnumDyeColor[] colours = new EnumDyeColor[LINES_PER_BLOCK];

    public FlapDisplayBlockEntity() {
        this.setLazyTickRate(10);
        this.lines.add("");
        this.lines.add("");
    }

    private EnumFacing getDirection() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof FlapDisplayBlock
            ? state.getValue(FlapDisplayBlock.HORIZONTAL_FACING) : EnumFacing.NORTH;
    }

    public int getMaxCharCount() {
        return (int) ((this.xSize * 16.0F - 2.0F) / 3.5F);
    }

    public int getLineCount() {
        return this.ySize * LINES_PER_BLOCK;
    }

    /** How many characters fit, and how many lines there are, once the shape is known. */
    @Override
    public void lazyTick() {
        super.lazyTick();
        if (!this.world.isRemote) {
            this.updateControllerStatus();
        }
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!this.world.isRemote) {
            this.updateControllerStatus();
        }
    }

    private void updateControllerStatus() {
        EnumFacing facing = this.getDirection();
        EnumFacing left = facing.rotateYCCW();

        boolean controller = !this.isBoard(this.pos.offset(left))
            && !this.isBoard(this.pos.up());
        int width = 1;
        int height = 1;
        if (controller) {
            while (this.isBoard(this.pos.offset(facing.rotateY(), width))) {
                width++;
            }
            while (this.isBoard(this.pos.down(height))) {
                height++;
            }
        }
        if (this.isController == controller && this.xSize == width && this.ySize == height) {
            return;
        }
        this.isController = controller;
        this.xSize = width;
        this.ySize = height;
        this.resizeLines();
        this.markDirty();
        this.sendData();
    }

    private void resizeLines() {
        int count = this.getLineCount();
        while (this.lines.size() < count) {
            this.lines.add("");
        }
        while (this.lines.size() > count) {
            this.lines.remove(this.lines.size() - 1);
        }
        this.colours = Arrays.copyOf(this.colours, count);
    }

    private boolean isBoard(BlockPos pos) {
        TileEntity blockEntity = this.world.getTileEntity(pos);
        if (!(blockEntity instanceof FlapDisplayBlockEntity board)) {
            return false;
        }
        return board.getDirection() == this.getDirection();
    }

    /** The board that holds the text for the shape this block belongs to. */
    public FlapDisplayBlockEntity getController() {
        if (this.isController) {
            return this;
        }
        EnumFacing facing = this.getDirection();
        EnumFacing left = facing.rotateYCCW();
        BlockPos search = this.pos;
        for (int steps = 0; steps < 16 && this.isBoard(search.offset(left)); steps++) {
            search = search.offset(left);
        }
        for (int steps = 0; steps < 16 && this.isBoard(search.up()); steps++) {
            search = search.up();
        }
        TileEntity blockEntity = this.world.getTileEntity(search);
        return blockEntity instanceof FlapDisplayBlockEntity board ? board : this;
    }

    public void setLine(int index, String text) {
        if (index < 0 || index >= this.lines.size()) {
            return;
        }
        this.lines.set(index, text);
        this.markDirty();
        this.sendData();
    }

    public void setColour(int index, EnumDyeColor colour) {
        if (index < 0 || index >= this.colours.length) {
            return;
        }
        this.colours[index] = colour;
        this.markDirty();
        this.sendData();
    }

    public boolean isRunning() {
        return this.getSpeed() != 0;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean("Controller", this.isController);
        tag.setInteger("XSize", this.xSize);
        tag.setInteger("YSize", this.ySize);
        NBTTagList list = new NBTTagList();
        for (String line : this.lines) {
            list.appendTag(new NBTTagString(line));
        }
        tag.setTag("Lines", list);
        int[] colours = new int[this.colours.length];
        for (int index = 0; index < colours.length; index++) {
            colours[index] = this.colours[index] == null ? -1
                : this.colours[index].getMetadata();
        }
        tag.setIntArray("Colours", colours);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.isController = tag.getBoolean("Controller");
        this.xSize = Math.max(1, tag.getInteger("XSize"));
        this.ySize = Math.max(1, tag.getInteger("YSize"));
        this.lines = new ArrayList<>();
        NBTTagList list = tag.getTagList("Lines", 8);
        for (int index = 0; index < list.tagCount(); index++) {
            this.lines.add(list.getStringTagAt(index));
        }
        int[] colours = tag.getIntArray("Colours");
        this.colours = new EnumDyeColor[Math.max(LINES_PER_BLOCK, colours.length)];
        for (int index = 0; index < colours.length; index++) {
            this.colours[index] = colours[index] < 0 ? null
                : EnumDyeColor.byMetadata(colours[index]);
        }
        this.resizeLines();
    }

    /** The controller draws the letters of the whole board, which runs right and down from it. */
    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        AxisAlignedBB box = new AxisAlignedBB(this.pos);
        if (!this.isController) {
            return box;
        }
        EnumFacing right = this.getDirection().rotateY();
        return box.expand(right.getXOffset() * this.xSize, -this.ySize, right.getZOffset() * this.xSize);
    }

    @Override
    protected boolean isNoisy() {
        return false;
    }
}
