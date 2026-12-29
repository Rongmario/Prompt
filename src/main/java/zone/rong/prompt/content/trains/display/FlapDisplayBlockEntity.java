/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.display;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * A display board. Boards of the same facing join into a rectangle, and its top left block as seen
 * from the front holds the text for all of it.
 */
public class FlapDisplayBlockEntity extends KineticBlockEntity {

    /** Lines of text per block of height. */
    public static final int LINES_PER_BLOCK = 2;

    private static final int MAX_SPAN = 32;

    public boolean isController;

    public int xSize = 1;

    public int ySize = 1;

    private List<FlapDisplayLayout> lines;

    public EnumDyeColor[] colours = new EnumDyeColor[LINES_PER_BLOCK];

    public boolean[] glowingLines = new boolean[LINES_PER_BLOCK];

    /** Lines written by hand, which a display link leaves alone. */
    public boolean[] manualLines = new boolean[LINES_PER_BLOCK];

    public FlapDisplayBlockEntity() {
        this.setLazyTickRate(10);
    }

    public EnumFacing getDirection() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof FlapDisplayBlock
            ? state.getValue(FlapDisplayBlock.HORIZONTAL_FACING) : EnumFacing.NORTH;
    }

    public List<FlapDisplayLayout> getLines() {
        if (this.lines == null) {
            this.lines = new ArrayList<>();
            for (int i = 0; i < this.getLineCount(); i++) {
                this.lines.add(new FlapDisplayLayout(this.getMaxCharCount()));
            }
        }
        return this.lines;
    }

    public int getMaxCharCount() {
        return this.getMaxCharCount(0);
    }

    /** How many characters fit a line that is broken by this many gaps. */
    public int getMaxCharCount(int gaps) {
        return (int) ((this.xSize * 16.0F - 2.0F - 4.0F * gaps) / 3.5F);
    }

    public int getLineCount() {
        return this.ySize * LINES_PER_BLOCK;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.world.isRemote || !this.isController || !this.isSpeedRequirementFulfilled()) {
            return;
        }
        boolean instant = Math.abs(this.getSpeed()) > 128;
        int flaps = 0;
        for (FlapDisplayLayout line : this.getLines()) {
            for (FlapDisplaySection section : line.getSections()) {
                flaps += section.tick(instant, this.world.rand);
            }
        }
        if (flaps == 0) {
            return;
        }
        BlockPos middle = this.pos
            .offset(this.getDirection().rotateYCCW(), this.xSize / 2)
            .down(this.ySize / 2);
        AllSoundEvents.SCROLL_VALUE.playAt(this.world, middle,
            MathHelper.clamp(flaps / 20.0F, 0.25F, 1.5F), 0.56F, false);
        this.world.playSound(middle.getX(), middle.getY(), middle.getZ(), SoundEvents.BLOCK_STONE_HIT,
            SoundCategory.BLOCKS, 0.35F * MathHelper.clamp(flaps / 40.0F, 0.25F, 1.0F), 1.95F, false);
    }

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
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof FlapDisplayBlock)) {
            return;
        }
        EnumFacing left = this.getDirection().rotateY();
        boolean controller = !state.getValue(FlapDisplayBlock.UP)
            && this.world.getBlockState(this.pos.offset(left)) != state;
        int width = 1;
        int height = 1;
        if (controller) {
            while (width < MAX_SPAN
                && this.world.getBlockState(this.pos.offset(left.getOpposite(), width)) == state) {
                width++;
            }
            while (height < MAX_SPAN && this.continuesDown(this.pos.down(height - 1))) {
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

    private boolean continuesDown(BlockPos at) {
        IBlockState state = this.world.getBlockState(at);
        return state.getBlock() instanceof FlapDisplayBlock && state.getValue(FlapDisplayBlock.DOWN);
    }

    private void resizeLines() {
        int count = this.getLineCount();
        this.lines = null;
        this.colours = Arrays.copyOf(this.colours, count);
        this.glowingLines = Arrays.copyOf(this.glowingLines, count);
        this.manualLines = new boolean[count];
    }

    /** The board that holds the text for the shape this block belongs to. */
    public FlapDisplayBlockEntity getController() {
        if (this.isController) {
            return this;
        }
        EnumFacing facing = this.getDirection();
        EnumFacing left = facing.rotateY();
        BlockPos search = this.pos;
        for (int steps = 0; steps < 2 * MAX_SPAN; steps++) {
            IBlockState state = this.world.getBlockState(search);
            if (state.getBlock() instanceof FlapDisplayBlock && state.getValue(FlapDisplayBlock.UP)) {
                search = search.up();
                continue;
            }
            IBlockState beside = this.world.getBlockState(search.offset(left));
            if (beside.getBlock() instanceof FlapDisplayBlock
                && beside.getValue(FlapDisplayBlock.HORIZONTAL_FACING) == facing
                && !beside.getValue(FlapDisplayBlock.UP)) {
                search = search.offset(left);
                continue;
            }
            break;
        }
        TileEntity blockEntity = this.world.getTileEntity(search);
        return blockEntity instanceof FlapDisplayBlockEntity board && board.isController
            ? board : this;
    }

    /** Writes a line by hand. Null clears it and hands it back to display links. */
    public void applyTextManually(int index, String text) {
        if (index < 0 || index >= this.getLines().size()) {
            return;
        }
        FlapDisplayLayout line = this.lines.get(index);
        if (!line.isDefault()) {
            line.loadDefault(this.getMaxCharCount());
        }
        line.getSections().getFirst().text = text == null ? "" : text;
        this.manualLines[index] = text != null;
        this.markDirty();
        this.sendData();
    }

    public void setColour(int index, EnumDyeColor colour) {
        if (index < 0 || index >= this.colours.length) {
            return;
        }
        this.colours[index] = colour == EnumDyeColor.WHITE ? null : colour;
        this.markDirty();
        this.sendData();
    }

    public void setGlowing(int index) {
        if (index < 0 || index >= this.glowingLines.length) {
            return;
        }
        this.glowingLines[index] = true;
        this.markDirty();
        this.sendData();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean("Controller", this.isController);
        tag.setInteger("XSize", this.xSize);
        tag.setInteger("YSize", this.ySize);
        int[] colours = new int[this.colours.length];
        byte[] glowing = new byte[this.glowingLines.length];
        byte[] manual = new byte[this.manualLines.length];
        for (int i = 0; i < colours.length; i++) {
            colours[i] = this.colours[i] == null ? -1 : this.colours[i].getMetadata();
            glowing[i] = (byte) (this.glowingLines[i] ? 1 : 0);
            manual[i] = (byte) (this.manualLines[i] ? 1 : 0);
        }
        tag.setIntArray("Colours", colours);
        tag.setByteArray("Glowing", glowing);
        tag.setByteArray("Manual", manual);
        NBTTagList list = new NBTTagList();
        for (FlapDisplayLayout line : this.getLines()) {
            list.appendTag(line.write());
        }
        tag.setTag("Display", list);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        boolean controller = tag.getBoolean("Controller");
        int width = Math.max(1, tag.getInteger("XSize"));
        int height = Math.max(1, tag.getInteger("YSize"));
        if (this.isController != controller || this.xSize != width || this.ySize != height) {
            this.isController = controller;
            this.xSize = width;
            this.ySize = height;
            this.lines = null;
        }
        // A board the client is only now learning of shows its text without turning to it.
        boolean transition = clientPacket && this.lines != null;

        int count = this.getLineCount();
        int[] colours = tag.getIntArray("Colours");
        byte[] glowing = tag.getByteArray("Glowing");
        byte[] manual = tag.getByteArray("Manual");
        this.colours = new EnumDyeColor[count];
        this.glowingLines = new boolean[count];
        this.manualLines = new boolean[count];
        for (int i = 0; i < count; i++) {
            this.colours[i] = i < colours.length && colours[i] >= 0
                ? EnumDyeColor.byMetadata(colours[i]) : null;
            this.glowingLines[i] = i < glowing.length && glowing[i] != 0;
            this.manualLines[i] = i < manual.length && manual[i] != 0;
        }
        NBTTagList list = tag.getTagList("Display", 10);
        for (int i = 0; i < list.tagCount() && i < count; i++) {
            this.getLines().get(i).read(list.getCompoundTagAt(i), transition);
        }
    }

    /** The controller draws the letters of the whole board, which runs right and down from it. */
    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        AxisAlignedBB box = new AxisAlignedBB(this.pos);
        if (!this.isController) {
            return box;
        }
        EnumFacing right = this.getDirection().rotateYCCW();
        return box.expand(right.getXOffset() * this.xSize, -this.ySize, right.getZOffset() * this.xSize);
    }

    @Override
    protected boolean isNoisy() {
        return false;
    }
}
