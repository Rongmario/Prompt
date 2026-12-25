/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.bogey;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.content.trains.bogey.BogeySizes.BogeySize;

/**
 * One look a bogey can have, and the block that carries it at each wheel size. A style's cycle
 * group is the set of styles a player can turn one bogey into.
 *
 * <p>Create holds the renderers here as well. Prompt keeps them in
 * {@code zone.rong.prompt.client.AllBogeyRenderers} instead, so nothing a dedicated server loads
 * reaches a rendering class.
 */
public final class BogeyStyle {

    public final ResourceLocation id;
    public final ResourceLocation cycleGroup;
    public final String displayName;
    public final NBTTagCompound defaultData;

    private final Map<BogeySize, Supplier<? extends AbstractBogeyBlock>> sizes;

    private BogeyStyle(Builder builder) {
        this.id = builder.id;
        this.cycleGroup = builder.cycleGroup;
        this.displayName = builder.displayName;
        this.defaultData = builder.defaultData;
        this.sizes = builder.sizes;
    }

    public Set<BogeySize> validSizes() {
        return Collections.unmodifiableSet(this.sizes.keySet());
    }

    public AbstractBogeyBlock getBlockForSize(BogeySize size) {
        return this.sizes.get(size).get();
    }

    /** The block for the next size this style supports, which is itself when it has only one. */
    public AbstractBogeyBlock getNextBlock(BogeySize currentSize) {
        BogeySize size = currentSize;
        for (int i = 0; i < BogeySizes.all().size(); i++) {
            size = size.nextBySize();
            if (this.sizes.containsKey(size)) {
                return this.getBlockForSize(size);
            }
        }
        return this.getBlockForSize(currentSize);
    }

    public static final class Builder {

        private final ResourceLocation id;
        private final ResourceLocation cycleGroup;
        private final Map<BogeySize, Supplier<? extends AbstractBogeyBlock>> sizes =
            new HashMap<>();

        private String displayName = "";
        private NBTTagCompound defaultData = new NBTTagCompound();

        public Builder(ResourceLocation id, ResourceLocation cycleGroup) {
            this.id = id;
            this.cycleGroup = cycleGroup;
        }

        public Builder displayName(String displayName) {
            this.displayName = displayName;
            return this;
        }

        public Builder defaultData(NBTTagCompound defaultData) {
            this.defaultData = defaultData;
            return this;
        }

        public Builder size(BogeySize size, Supplier<? extends AbstractBogeyBlock> block) {
            this.sizes.put(size, block);
            return this;
        }

        public BogeyStyle build() {
            return new BogeyStyle(this);
        }
    }
}
