/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.display;

import java.util.Locale;
import java.util.Random;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * A run of flaps on one line of a display board. Widths are in the board's text units, 32 to a
 * block. A single flap section turns as one card, the others a character at a time.
 */
public class FlapDisplaySection {

    public static final float MONOSPACE = 7;

    public static final float WIDE_MONOSPACE = 9;

    public final float size;

    /** Names the characters a flap turns through, from the lang file. */
    public final String cycle;

    public final boolean singleFlap;

    public final boolean hasGap;

    public boolean rightAligned;

    public boolean wideFlaps;

    /** What was last written here, or null before anything was. */
    public String text;

    /** The text as the flaps show it, padded to their number. */
    public String shown;

    public final boolean[] spinning;

    public int spinningTicks;

    private String[] options;

    public FlapDisplaySection(float size, String cycle, boolean singleFlap, boolean hasGap) {
        this.size = size;
        this.cycle = cycle;
        this.singleFlap = singleFlap;
        this.hasGap = hasGap;
        this.spinning = new boolean[singleFlap ? 1 : Math.max(0, (int) (size / MONOSPACE))];
        this.shown = " ".repeat(this.spinning.length);
    }

    public FlapDisplaySection rightAligned() {
        this.rightAligned = true;
        return this;
    }

    public FlapDisplaySection wideFlaps() {
        this.wideFlaps = true;
        return this;
    }

    /** Only the client asks, so the words come from its own language. */
    public String[] options() {
        if (this.options == null) {
            this.options = PromptLang.translateDirect("flap_display.cycles." + this.cycle)
                .getString().split(";");
        }
        return this.options;
    }

    /** Counts the flaps still turning. */
    public int tick(boolean instant, Random random) {
        int max = Math.max(4, (int) (this.options().length * 1.75F));
        if (this.spinningTicks > max) {
            return 0;
        }
        if (++this.spinningTicks < 2) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < this.spinning.length; i++) {
            int chance = MathHelper.clamp(8 - this.spinningTicks, 1, 10);
            boolean spin = !instant && random.nextInt(chance * max / 4) != 0
                && (max > 5 || this.spinningTicks < 2);
            this.spinning[i] &= spin;
            // Neighbours tend to stop together.
            if (i > 0 && random.nextInt(3) > 0) {
                this.spinning[i - 1] &= spin;
            }
            if (i < this.spinning.length - 1 && random.nextInt(3) > 0) {
                this.spinning[i + 1] &= spin;
            }
            if (this.spinningTicks > max) {
                this.spinning[i] = false;
            }
            if (this.spinning[i]) {
                count++;
            }
        }
        return count;
    }

    /** Fits the text to the flaps, turning those whose character changes. */
    private void refresh(boolean transition) {
        if (this.text == null || this.spinning.length == 0) {
            return;
        }
        String value = TextFormatting.getTextWithoutFormattingCodes(this.text);
        if (this.singleFlap) {
            this.spinning[0] |= transition && !value.equals(this.shown);
        } else {
            if (this.rightAligned) {
                value = value.trim();
            }
            value = value.toUpperCase(Locale.ROOT);
            value = value.substring(0, Math.min(this.spinning.length, value.length()));
            String padding = " ".repeat(this.spinning.length - value.length());
            value = this.rightAligned ? padding + value : value + padding;
            for (int i = 0; i < this.spinning.length; i++) {
                this.spinning[i] |= transition && this.shown.charAt(i) != value.charAt(i);
            }
        }
        this.shown = value;
        this.spinningTicks = 0;
    }

    NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setFloat("Width", this.size);
        tag.setString("Cycle", this.cycle);
        tag.setBoolean("SingleFlap", this.singleFlap);
        tag.setBoolean("Gap", this.hasGap);
        tag.setBoolean("RightAligned", this.rightAligned);
        tag.setBoolean("Wide", this.wideFlaps);
        if (this.text != null) {
            tag.setString("Text", this.text);
        }
        return tag;
    }

    static FlapDisplaySection create(NBTTagCompound tag) {
        FlapDisplaySection section = new FlapDisplaySection(tag.getFloat("Width"),
            tag.getString("Cycle"), tag.getBoolean("SingleFlap"), tag.getBoolean("Gap"));
        section.rightAligned = tag.getBoolean("RightAligned");
        section.wideFlaps = tag.getBoolean("Wide");
        return section;
    }

    void read(NBTTagCompound tag, boolean transition) {
        this.text = tag.hasKey("Text") ? tag.getString("Text") : null;
        this.refresh(transition);
    }
}
