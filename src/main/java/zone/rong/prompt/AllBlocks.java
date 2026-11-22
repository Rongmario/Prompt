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
import zone.rong.prompt.content.kinetics.gearbox.GearboxBlock;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.CogWheelBlock;
import zone.rong.prompt.content.kinetics.simpleRelays.ShaftBlock;
import zone.rong.prompt.content.kinetics.transmission.ClutchBlock;
import zone.rong.prompt.content.kinetics.transmission.GearshiftBlock;

/**
 * Every block Prompt registers. Mirrors Create's own {@code AllBlocks}, which is where the
 * declaration style comes from.
 */
public final class AllBlocks {

    public static final BlockEntry<ShaftBlock> SHAFT = Prompt.REGISTRATE
        .block("shaft", ShaftBlock::new)
        .transform(kinetic(SoundType.METAL, 0.8F))
        .transform(seeThrough())
        .transform(noStressImpact())
        .simpleItem()
        .register();

    public static final BlockEntry<CogWheelBlock> COGWHEEL = Prompt.REGISTRATE
        .block("cogwheel", CogWheelBlock::small)
        .transform(kinetic(SoundType.WOOD, 0.5F))
        .transform(seeThrough())
        .transform(noStressImpact())
        .simpleItem()
        .register();

    public static final BlockEntry<CogWheelBlock> LARGE_COGWHEEL = Prompt.REGISTRATE
        .block("large_cogwheel", CogWheelBlock::large)
        .transform(kinetic(SoundType.WOOD, 0.5F))
        .transform(seeThrough())
        .transform(noStressImpact())
        .simpleItem()
        .register();

    public static final BlockEntry<CreativeMotorBlock> CREATIVE_MOTOR = Prompt.REGISTRATE
        .block("creative_motor", CreativeMotorBlock::new)
        .transform(kinetic(SoundType.METAL, 0.8F))
        .simpleItem()
        .register();

    public static final BlockEntry<GearboxBlock> GEARBOX = Prompt.REGISTRATE
        .block("gearbox", GearboxBlock::new)
        .transform(kinetic(SoundType.METAL, 0.8F))
        .transform(noStressImpact())
        .simpleItem()
        .register();

    public static final BlockEntry<ClutchBlock> CLUTCH = Prompt.REGISTRATE
        .block("clutch", ClutchBlock::new)
        .transform(kinetic(SoundType.METAL, 0.8F))
        .transform(noStressImpact())
        .simpleItem()
        .register();

    public static final BlockEntry<GearshiftBlock> GEARSHIFT = Prompt.REGISTRATE
        .block("gearshift", GearshiftBlock::new)
        .transform(kinetic(SoundType.METAL, 0.8F))
        .transform(noStressImpact())
        .simpleItem()
        .register();

    private AllBlocks() {}

    /**
     * What every kinetic block shares. Named rather than repeated, which is the whole point of
     * {@code transform}. The item comes last in each declaration, because declaring one builds the
     * block and a property set afterwards would be ignored.
     */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> kinetic(
        SoundType sound, float strength) {
        return builder -> builder
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.sound(sound)
                .strength(strength)
                .harvestTool("pickaxe", 0))
            .onRegister(block -> block.setCreativeTab(Prompt.TAB));
    }

    /**
     * A component that does not fill its cube, so neighbouring faces stay visible through it.
     */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> seeThrough() {
        return builder -> builder
            .properties(BlockProperties::noOcclusion)
            .addLayer(() -> BlockRenderLayer.CUTOUT);
    }

    /**
     * A relay costs nothing to turn, so it provides no capacity and applies no stress.
     */
    private static <T extends net.minecraft.block.Block> Function<BlockBuilder<T>, BlockBuilder<T>> noStressImpact() {
        return builder -> builder.onRegister(block -> BlockStressValues.setImpact(block, 0.0D));
    }
}
