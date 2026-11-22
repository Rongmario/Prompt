/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt;

import java.util.function.Function;

import net.minecraft.block.SoundType;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockRenderLayer;
import zone.rong.prompt.api.stress.BlockStressValues;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.registrate.BlockBuilder;
import zone.rong.prompt.backport.registrate.BlockEntry;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.CogWheelBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.ShaftBlock;

/**
 * Every block Prompt registers. Mirrors Create's own {@code AllBlocks}, which is where the
 * declaration style comes from.
 */
public final class AllBlocks {

    public static final BlockEntry<ShaftBlock> SHAFT = Prompt.REGISTRATE
        .block("shaft", ShaftBlock::new)
        .transform(kinetic(SoundType.METAL, 0.8F))
        .transform(noStressImpact())
        .register();

    public static final BlockEntry<CogWheelBlock> COGWHEEL = Prompt.REGISTRATE
        .block("cogwheel", CogWheelBlock::small)
        .transform(kinetic(SoundType.WOOD, 0.5F))
        .transform(noStressImpact())
        .register();

    public static final BlockEntry<CogWheelBlock> LARGE_COGWHEEL = Prompt.REGISTRATE
        .block("large_cogwheel", CogWheelBlock::large)
        .transform(kinetic(SoundType.WOOD, 0.5F))
        .transform(noStressImpact())
        .register();

    public static final BlockEntry<CreativeMotorBlock> CREATIVE_MOTOR = Prompt.REGISTRATE
        .block("creative_motor", CreativeMotorBlock::new)
        .transform(kinetic(SoundType.METAL, 0.8F))
        .register();

    private AllBlocks() {}

    /**
     * What every kinetic block shares. Named rather than repeated, which is the whole point of
     * {@code transform}.
     */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> kinetic(
        SoundType sound, float strength) {
        return builder -> builder
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.sound(sound)
                .strength(strength)
                .noOcclusion()
                .harvestTool("pickaxe", 0))
            .addLayer(() -> BlockRenderLayer.CUTOUT)
            .onRegister(block -> block.setCreativeTab(Prompt.TAB))
            .simpleItem();
    }

    /**
     * A relay costs nothing to turn, so it provides no capacity and applies no stress.
     */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> noStressImpact() {
        return builder -> builder.onRegister(block -> BlockStressValues.setImpact(block, 0.0D));
    }
}
