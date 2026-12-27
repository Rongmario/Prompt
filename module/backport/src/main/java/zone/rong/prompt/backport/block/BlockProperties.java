/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.block;

import java.lang.reflect.Field;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import zone.rong.prompt.backport.util.Fields;

/**
 * What a block is made of and how it behaves, as modern Minecraft's {@code BlockBehaviour.Properties}
 * is. 1.12.2 splits this between constructor arguments and setters on the block, so this collects it
 * and applies it in one place.
 *
 * <p>Mutable and chainable, which is what {@code properties(p -> p.sound(...).strength(2))} needs.
 * The modern class is mutable too.
 *
 * <p>{@link Material} and {@link MapColor} have to reach {@link Block}'s constructor, so a block
 * built from these properties has to accept them, which {@link BaseBlock} does.
 */
public final class BlockProperties {

    private Material material;
    private MapColor mapColor;
    private SoundType sound = SoundType.STONE;
    private float destroyTime = 1.0F;
    private float explosionResistance = 1.0F;
    private ToIntFunction<IBlockState> lightEmission = state -> 0;
    private int lightOpacity = 255;
    private boolean beaconBase;
    private boolean occludes = true;
    private boolean randomTicks;
    private boolean requiresCorrectToolForDrops;
    private float friction = 0.6F;
    private String harvestTool;
    private int harvestLevel = -1;
    private BlockRenderLayer renderLayer = BlockRenderLayer.SOLID;
    private IntFunction<List<ItemStack>> drops;

    private static final Field HARDNESS = Fields.find(Block.class, "blockHardness", "field_149782_v");
    private static final Field RESISTANCE = Fields.find(Block.class, "blockResistance", "field_149781_w");
    private static final Field MAP_COLOR = Fields.find(Block.class, "blockMapColor", "field_181083_K");

    private BlockProperties(Material material, MapColor mapColor) {
        this.material = material;
        this.mapColor = mapColor;
    }

    public static BlockProperties of(Material material) {
        return new BlockProperties(material, material.getMaterialMapColor());
    }

    public static BlockProperties of(Material material, MapColor mapColor) {
        return new BlockProperties(material, mapColor);
    }

    /**
     * Starts from another block's material, map colour, sound, strength and opacity, which is what
     * {@code initialProperties} does.
     *
     * <p>Strength and map colour are read straight off the fields. The getters for both take a
     * world and a position, and calling them with nulls would break on any block that reads either.
     */
    public static BlockProperties copyOf(Block block) {
        IBlockState state = block.getDefaultState();
        BlockProperties properties = new BlockProperties(block.getMaterial(state),
            (MapColor) Fields.get(block, MAP_COLOR));
        properties.sound = block.getSoundType();
        properties.destroyTime = Fields.getFloat(block, HARDNESS);
        // The stored value is five times what getExplosionResistance reports, which is the scale
        // modern Minecraft uses. Vanilla stone stores 30 and reports 6, and modern stone is 6.
        properties.explosionResistance = Fields.getFloat(block, RESISTANCE) / 5.0F;
        properties.lightOpacity = block.getLightOpacity(state);
        properties.occludes = block.isOpaqueCube(state);
        return properties;
    }

    public Material material() {
        return this.material;
    }

    public MapColor mapColorValue() {
        return this.mapColor;
    }

    public BlockProperties material(Material material) {
        this.material = material;
        return this;
    }

    public BlockProperties mapColor(MapColor mapColor) {
        this.mapColor = mapColor;
        return this;
    }

    public BlockProperties sound(SoundType sound) {
        this.sound = sound;
        return this;
    }

    public BlockProperties strength(float destroyTime, float explosionResistance) {
        this.destroyTime = destroyTime;
        this.explosionResistance = explosionResistance;
        return this;
    }

    public BlockProperties strength(float strength) {
        return this.strength(strength, strength);
    }

    public BlockProperties instabreak() {
        return this.strength(0.0F, 0.0F);
    }

    /**
     * Unbreakable by hand and immune to explosions, which is bedrock's behaviour. The number is
     * modern Minecraft's, and is what 1.12.2 bedrock also reports.
     */
    public BlockProperties indestructible() {
        this.destroyTime = -1.0F;
        this.explosionResistance = 3600000.0F;
        return this;
    }

    public BlockProperties lightLevel(ToIntFunction<IBlockState> lightEmission) {
        this.lightEmission = lightEmission;
        return this;
    }

    public BlockProperties lightLevel(int lightEmission) {
        return this.lightLevel(state -> lightEmission);
    }

    /**
     * How much light the block blocks, 0 to 255. Modern Minecraft derives this from the shape; on
     * 1.12.2 it is a number, so a non-cube block has to say.
     */
    public BlockProperties lightOpacity(int lightOpacity) {
        this.lightOpacity = lightOpacity;
        return this;
    }

    public BlockProperties beaconBase() {
        this.beaconBase = true;
        return this;
    }

    public boolean beaconBaseValue() {
        return this.beaconBase;
    }

    /**
     * Stops neighbouring faces being culled, for a block that does not fill its cube.
     */
    public BlockProperties noOcclusion() {
        this.occludes = false;
        this.lightOpacity = 0;
        return this;
    }

    public BlockProperties randomTicks() {
        this.randomTicks = true;
        return this;
    }

    public BlockProperties requiresCorrectToolForDrops() {
        this.requiresCorrectToolForDrops = true;
        return this;
    }

    /**
     * What the block leaves instead of itself, by the level of fortune. Silk touch goes by
     * {@link Block#canSilkHarvest} as ever.
     */
    public BlockProperties drops(IntFunction<List<ItemStack>> drops) {
        this.drops = drops;
        return this;
    }

    @Nullable IntFunction<List<ItemStack>> dropsValue() {
        return this.drops;
    }

    public BlockProperties friction(float friction) {
        this.friction = friction;
        return this;
    }

    /**
     * 1.12.2 expresses tool requirements per block rather than through tags, so a ported
     * {@code pickaxeOnly()} transformer lands here.
     */
    public BlockProperties harvestTool(String toolClass, int level) {
        this.harvestTool = toolClass;
        this.harvestLevel = level;
        return this;
    }

    public boolean occludes() {
        return this.occludes;
    }

    public boolean requiresCorrectToolForDropsValue() {
        return this.requiresCorrectToolForDrops;
    }

    public int lightEmissionFor(IBlockState state) {
        return this.lightEmission.applyAsInt(state);
    }

    public SoundType soundValue() {
        return this.sound;
    }

    /**
     * Which layer the block renders on. 1.12.2 asks the block rather than taking a registration,
     * so {@link BaseBlock} answers with this.
     */
    public BlockProperties renderLayer(BlockRenderLayer renderLayer) {
        this.renderLayer = renderLayer;
        return this;
    }

    public BlockRenderLayer renderLayerValue() {
        return this.renderLayer;
    }

    /**
     * Applies everything that is neither a constructor argument nor read back through an override.
     * Called by {@link BaseBlock}, and usable on a block that extends a vanilla class instead.
     *
     * <p>The sound type and the occlusion flags are not applied here: 1.12.2 keeps their setters
     * and fields protected, so {@link BaseBlock} overrides the getters instead.
     */
    public void applyTo(Block block) {
        if (this.destroyTime < 0.0F) {
            block.setBlockUnbreakable();
        } else {
            block.setHardness(this.destroyTime);
        }
        // 1.12.2 stores resistance times three and reports it divided by five, so a modern value
        // has to be scaled by five thirds to come back out unchanged. Vanilla's own numbers agree:
        // stone's setResistance(10) reports 6, which is exactly modern stone's resistance.
        block.setResistance(this.explosionResistance * 5.0F / 3.0F);
        block.setLightOpacity(this.lightOpacity);
        block.setLightLevel(this.lightEmission.applyAsInt(block.getDefaultState()) / 15.0F);
        block.setTickRandomly(this.randomTicks);
        block.setDefaultSlipperiness(this.friction);
        if (this.harvestTool != null) {
            block.setHarvestLevel(this.harvestTool, this.harvestLevel);
        }
    }
}
