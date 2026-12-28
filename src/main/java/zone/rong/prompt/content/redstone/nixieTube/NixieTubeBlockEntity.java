/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.nixieTube;

import zone.rong.prompt.content.trains.signal.SignalBlockEntity;
import net.minecraft.world.World;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.state.IBlockState;
import javax.annotation.Nullable;
import zone.rong.prompt.content.trains.signal.SignalBlockEntity.SignalState;
import java.util.List;
import net.minecraft.nbt.NBTTagCompound;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlock;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * What a pair of tubes is showing: the redstone strength feeding it, or two characters out of the
 * row's custom text.
 */
public class NixieTubeBlockEntity extends SmartBlockEntity {

    private int redstoneStrength;

    private String customText = "";

    private int nixieIndex;

    private String firstCharacter = "0";

    private String secondCharacter = "0";

    /** The state of the train signal this tube is mounted on, which only the client looks for. */
    private @Nullable SignalState signalState;

    /** Set while a computer writes the tube, which keeps it from showing redstone. */
    private boolean controlled;

    /** The two lamps a computer asked for, seven bytes each. */
    private @Nullable byte[] computerSignal;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public @Nullable SignalState getSignalState() {
        return this.signalState;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.world.isRemote) {
            return;
        }
        IBlockState state = this.world.getBlockState(this.pos);
        this.signalState = state.getBlock() instanceof NixieTubeBlock
            && this.world.getTileEntity(this.pos.offset(
                NixieTubeBlock.getConnectedDirection(state).getOpposite()))
                instanceof SignalBlockEntity signal ? signal.getState() : null;
    }

    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState,
                                 IBlockState newState) {
        return !(oldState.getBlock() instanceof NixieTubeBlock
            && newState.getBlock() instanceof NixieTubeBlock);
    }

    @Override
    public void initialize() {
        super.initialize();
        this.updateDisplayedStrings();
    }

    public @Nullable byte[] getComputerSignal() {
        return this.computerSignal;
    }

    public void setComputerSignal(byte[] lamps) {
        this.computerSignal = lamps;
        this.notifyUpdate();
    }

    public void control() {
        if (this.controlled) {
            return;
        }
        this.controlled = true;
        this.customText = "";
        this.updateDisplayedStrings();
        this.notifyUpdate();
    }

    public boolean reactsToRedstone() {
        return !this.controlled && !this.computer.isAttached() && this.customText.isEmpty();
    }

    public int getRedstoneStrength() {
        return this.redstoneStrength;
    }

    public String getFullText() {
        return this.customText.isEmpty() ? String.valueOf(this.redstoneStrength) : this.customText;
    }

    public String getFirstCharacter() {
        return this.firstCharacter;
    }

    public String getSecondCharacter() {
        return this.secondCharacter;
    }

    public void updateRedstoneStrength(int signalStrength) {
        this.clearCustomText();
        this.redstoneStrength = signalStrength;
        this.updateDisplayedStrings();
        DisplayLinkBlock.notifyGatherers(this.world, this.pos);
        this.markDirty();
        this.sendData();
    }

    public void displayCustomText(String text, int nixiePositionInRow) {
        if (text == null || (text.equals(this.customText) && nixiePositionInRow == this.nixieIndex)) {
            return;
        }
        this.customText = text;
        this.nixieIndex = nixiePositionInRow;
        this.updateDisplayedStrings();
        DisplayLinkBlock.notifyGatherers(this.world, this.pos);
        this.markDirty();
        this.sendData();
    }

    public void clearCustomText() {
        this.customText = "";
        this.nixieIndex = 0;
        this.controlled = false;
        this.computerSignal = null;
    }

    private void updateDisplayedStrings() {
        if (this.customText.isEmpty() && !this.controlled) {
            this.firstCharacter = this.redstoneStrength < 10 ? "0" : "1";
            this.secondCharacter = String.valueOf(this.redstoneStrength % 10);
            return;
        }
        String plain = TextFormatting.getTextWithoutFormattingCodes(this.customText);
        this.firstCharacter = charOrEmpty(plain, this.nixieIndex * 2);
        this.secondCharacter = charOrEmpty(plain, this.nixieIndex * 2 + 1);
    }

    private static String charOrEmpty(String text, int index) {
        return index >= text.length() ? "" : String.valueOf(text.charAt(index));
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("Redstone", this.redstoneStrength);
        tag.setString("CustomText", this.customText);
        tag.setInteger("CustomTextIndex", this.nixieIndex);
        tag.setBoolean("Controlled", this.controlled);
        if (clientPacket && this.computerSignal != null) {
            tag.setByteArray("ComputerSignal", this.computerSignal);
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.redstoneStrength = tag.getInteger("Redstone");
        this.customText = tag.getString("CustomText");
        this.nixieIndex = tag.getInteger("CustomTextIndex");
        this.controlled = tag.getBoolean("Controlled");
        if (clientPacket) {
            this.computerSignal = tag.hasKey("ComputerSignal") ? tag.getByteArray("ComputerSignal") : null;
        }
        this.updateDisplayedStrings();
    }
}
