/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.mounted;

import java.util.function.Supplier;
import zone.rong.prompt.AllBlocks;
import java.util.Locale;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.IStringSerializable;

/**
 * Which rail a cart assembler is standing in for. The assembler replaces the rail rather than
 * sitting next to it, so it has to behave like whichever one was there.
 *
 * <p>Create's controller rail is absent, which keeps this to four values and the whole state inside
 * 1.12.2's four metadata bits.
 */
public enum CartAssembleRailType implements IStringSerializable {

    REGULAR(() -> Blocks.RAIL),
    POWERED_RAIL(() -> Blocks.GOLDEN_RAIL),
    DETECTOR_RAIL(() -> Blocks.DETECTOR_RAIL),
    ACTIVATOR_RAIL(() -> Blocks.ACTIVATOR_RAIL),
    /** Held by its own block, because the first four fill the metadata. */
    CONTROLLER_RAIL(() -> AllBlocks.CONTROLLER_RAIL.get());

    private final Supplier<Block> rail;
    private final String name;

    CartAssembleRailType(Supplier<Block> rail) {
        this.rail = rail;
        this.name = this.name().toLowerCase(Locale.ROOT);
    }

    public static @Nullable CartAssembleRailType forItem(Item item) {
        for (CartAssembleRailType type : values()) {
            if (Item.getItemFromBlock(type.rail.get()) == item) {
                return type;
            }
        }
        return null;
    }

    public Block getBlock() {
        return this.rail.get();
    }

    public Item getItem() {
        return Item.getItemFromBlock(this.rail.get());
    }

    /** The rail this assembler stands in for, shaped the same way, which is what it drops. */
    public IBlockState getRailState(BlockRailBase.EnumRailDirection shape) {
        BlockRailBase rail = (BlockRailBase) this.rail.get();
        return rail.getDefaultState().withProperty(rail.getShapeProperty(), shape);
    }

    @Override
    public String getName() {
        return this.name;
    }
}
