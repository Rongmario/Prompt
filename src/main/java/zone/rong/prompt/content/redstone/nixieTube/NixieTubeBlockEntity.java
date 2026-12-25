/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.nixieTube;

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

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    public void initialize() {
        super.initialize();
        this.updateDisplayedStrings();
    }

    public boolean reactsToRedstone() {
        return this.customText.isEmpty();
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
    }

    private void updateDisplayedStrings() {
        if (this.customText.isEmpty()) {
            this.firstCharacter = this.redstoneStrength < 10 ? "0" : "1";
            this.secondCharacter = String.valueOf(this.redstoneStrength % 10);
            return;
        }
        this.firstCharacter = charOrEmpty(this.customText, this.nixieIndex * 2);
        this.secondCharacter = charOrEmpty(this.customText, this.nixieIndex * 2 + 1);
    }

    private static String charOrEmpty(String text, int index) {
        return index >= text.length() ? "" : String.valueOf(text.charAt(index));
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("Redstone", this.redstoneStrength);
        tag.setString("CustomText", this.customText);
        tag.setInteger("CustomTextIndex", this.nixieIndex);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.redstoneStrength = tag.getInteger("Redstone");
        this.customText = tag.getString("CustomText");
        this.nixieIndex = tag.getInteger("CustomTextIndex");
        this.updateDisplayedStrings();
    }
}
