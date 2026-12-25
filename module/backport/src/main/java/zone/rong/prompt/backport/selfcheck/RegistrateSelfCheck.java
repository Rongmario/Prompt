/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.selfcheck;

import java.util.function.Function;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.blockentity.BlockEntityType;
import zone.rong.prompt.backport.item.BaseItem;
import zone.rong.prompt.backport.registrate.BlockBuilder;
import zone.rong.prompt.backport.registrate.BlockEntityEntry;
import zone.rong.prompt.backport.registrate.BlockEntry;
import zone.rong.prompt.backport.registrate.ItemBuilder;
import zone.rong.prompt.backport.registrate.ItemEntry;
import zone.rong.prompt.backport.registrate.Registrate;

public final class RegistrateSelfCheck {

    private RegistrateSelfCheck() {}

    /** Stands in for one of Create's own block classes: takes properties, passes them up. */
    private static final class TestBlock extends BaseBlock {

        private TestBlock(BlockProperties properties) {
            super(properties);
        }
    }

    private static final class TestBlockEntity extends TileEntity {
    }

    private static final class OtherBlockEntity extends TileEntity {
    }

    static void run() {
        Bootstrap.register();
        properties();
        copiedProperties();
        blockDeclaration();
        transformComposition();
        parentReturningTransform();
        itemDeclaration();
        duplicatesAreRejected();
        latePropertiesAreRejected();
        blockEntities();
        englishNames();
    }

    private static void properties() {
        BlockProperties properties = BlockProperties.of(Material.IRON, MapColor.GOLD)
            .sound(SoundType.METAL)
            .strength(3.0F, 6.0F)
            .noOcclusion()
            .lightLevel(7);

        assert properties.material() == Material.IRON;
        assert properties.mapColorValue() == MapColor.GOLD;
        assert !properties.occludes();

        Block block = new TestBlock(properties);
        assert block.getSoundType() == SoundType.METAL : "sound comes back through the override";
        assert Math.abs(block.getBlockHardness(block.getDefaultState(), null, null) - 3.0F) < 1.0E-5F;
        // A modern resistance has to come back out unchanged despite 1.12.2's own scaling.
        assert Math.abs(block.getExplosionResistance(null) - 6.0F) < 1.0E-3F
            : "resistance was " + block.getExplosionResistance(null);
        assert Math.abs(Blocks.STONE.getExplosionResistance(null) - 6.0F) < 1.0E-3F
            : "vanilla stone is the reference for that scaling";
        assert !block.isOpaqueCube(block.getDefaultState()) : "noOcclusion has to reach the block";
        assert block.isTranslucent(block.getDefaultState());
        assert block.getLightValue(block.getDefaultState(), null, null) == 7;
    }

    private static void copiedProperties() {
        // What initialProperties(SharedProperties::stone) does.
        BlockProperties copied = BlockProperties.copyOf(Blocks.IRON_BLOCK);
        Block block = new TestBlock(copied);
        assert block.getSoundType() == Blocks.IRON_BLOCK.getSoundType() : "sound has to carry over";
        assert copied.material() == Blocks.IRON_BLOCK.getMaterial(Blocks.IRON_BLOCK.getDefaultState());

        float expected = Blocks.IRON_BLOCK.getBlockHardness(Blocks.IRON_BLOCK.getDefaultState(), null, null);
        assert Math.abs(block.getBlockHardness(block.getDefaultState(), null, null) - expected) < 1.0E-5F
            : "strength has to carry over";

        // Resistance survives a copy. 1.12.2 scales it on the way in and on the way out, so this
        // is the assertion that catches either constant drifting.
        assert Math.abs(block.getExplosionResistance(null) - Blocks.IRON_BLOCK.getExplosionResistance(null)) < 1.0E-3F
            : "copied resistance was " + block.getExplosionResistance(null)
                + ", source reports " + Blocks.IRON_BLOCK.getExplosionResistance(null);

        // A later properties call layers on top rather than replacing.
        BlockProperties overridden = BlockProperties.copyOf(Blocks.IRON_BLOCK).strength(1.0F);
        Block softer = new TestBlock(overridden);
        assert Math.abs(softer.getBlockHardness(softer.getDefaultState(), null, null) - 1.0F) < 1.0E-5F;
    }

    private static void blockDeclaration() {
        Registrate registrate = Registrate.create("selfcheck");
        BlockEntry<TestBlock> entry = registrate.block("test_block", TestBlock::new)
            .initialProperties(Material.IRON)
            .properties(p -> p.sound(SoundType.METAL))
            .addLayer(() -> BlockRenderLayer.CUTOUT_MIPPED)
            .blockstate("ignored")
            .loot("ignored")
            .register();

        assert "selfcheck:test_block".equals(entry.getId().toString()) : entry.getId().toString();
        assert "test_block".equals(entry.getName());
        assert entry.isPresent() && entry.get() != null;
        assert entry.get().getSoundType() == SoundType.METAL;
        assert entry.has(entry.getDefaultState());
        assert entry.get().getRenderLayer() == BlockRenderLayer.CUTOUT_MIPPED;
        // Registered under the namespace rather than the mod id, which is the project's decision.
        assert "selfcheck".equals(entry.get().getRegistryName().getNamespace());
    }

    /**
     * The method Create uses 357 times in AllBlocks alone, so composing has to work.
     */
    private static void transformComposition() {
        Registrate registrate = Registrate.create("selfcheck");
        Function<BlockBuilder<TestBlock>, BlockBuilder<TestBlock>> metal =
            builder -> builder.properties(p -> p.sound(SoundType.METAL));
        Function<BlockBuilder<TestBlock>, BlockBuilder<TestBlock>> tough =
            builder -> builder.properties(p -> p.strength(10.0F));

        BlockEntry<TestBlock> entry = registrate.block("transformed", TestBlock::new)
            .initialProperties(Material.ROCK)
            .transform(metal)
            .transform(tough)
            .register();

        assert entry.get().getSoundType() == SoundType.METAL : "the first transformer was lost";
        assert Math.abs(entry.get().getBlockHardness(entry.getDefaultState(), null, null) - 10.0F) < 1.0E-5F
            : "the second transformer was lost";
    }

    /**
     * Create's {@code customItemModel()} is a function from an item builder back to the block
     * builder that declared it, so transform cannot be a plain unary operator.
     */
    private static void parentReturningTransform() {
        Registrate registrate = Registrate.create("selfcheck");
        Function<ItemBuilder<ItemBlock, BlockBuilder<TestBlock>>, BlockBuilder<TestBlock>> customModel =
            builder -> builder.model("ignored").build();

        BlockEntry<TestBlock> entry = registrate.block("with_item", TestBlock::new)
            .initialProperties(Material.ROCK)
            .item()
            .transform(customModel)
            .register();

        assert entry.get() != null : "the chain has to come back to the block builder";
    }

    private static void itemDeclaration() {
        Registrate registrate = Registrate.create("selfcheck");
        ItemEntry<BaseItem> entry = registrate.item("test_item", BaseItem::new)
            .stacksTo(16)
            .burnTime(800)
            .lang("Test Item")
            .register();

        Item item = entry.get();
        assert item.getItemStackLimit() == 16;
        assert item.getItemBurnTime(entry.asStack()) == 800;
        assert entry.asStack(3).getCount() == 3;
        assert entry.isIn(entry.asStack());

        // durability forces a stack size of one, as modern Minecraft also does.
        ItemEntry<BaseItem> tool = registrate.item("test_tool", BaseItem::new)
            .durability(100)
            .register();
        assert tool.get().getMaxDamage() == 100;
        assert tool.get().getItemStackLimit() == 1;
    }

    private static void duplicatesAreRejected() {
        Registrate registrate = Registrate.create("selfcheck");
        registrate.block("same", TestBlock::new).initialProperties(Material.ROCK).register();

        boolean threw = false;
        try {
            registrate.block("same", TestBlock::new).initialProperties(Material.ROCK).register();
        } catch (IllegalStateException expected) {
            threw = true;
        }
        assert threw : "two blocks cannot share a name";
    }

    private static void latePropertiesAreRejected() {
        Registrate registrate = Registrate.create("selfcheck");
        BlockBuilder<TestBlock> builder = registrate.block("late", TestBlock::new)
            .initialProperties(Material.ROCK);
        builder.item();

        boolean threw = false;
        try {
            // The block is already built for the item, so this would be silently ignored.
            builder.properties(p -> p.strength(9.0F));
        } catch (IllegalStateException expected) {
            threw = true;
        }
        assert threw : "a property set after item() has to fail rather than vanish";
    }

    private static void blockEntities() {
        Registrate registrate = Registrate.create("selfcheck");
        BlockEntry<TestBlock> block = registrate.block("be_block", TestBlock::new)
            .initialProperties(Material.ROCK)
            .register();

        BlockEntityEntry<TestBlockEntity> entry = registrate.blockEntity("test_be", TestBlockEntity.class, TestBlockEntity::new)
            .validBlocks(block)
            .register();

        BlockEntityType<TestBlockEntity> type = entry.get();
        assert type.type() == TestBlockEntity.class : type.type().getName();
        assert type.create() instanceof TestBlockEntity;
        assert type.isValid(block.get());
        assert !type.isValid(Blocks.STONE) : "validBlocks has to actually restrict";
        assert entry.is(new TestBlockEntity());
        assert !entry.is(new OtherBlockEntity());
        assert registrate.blockEntityTypes().containsKey("test_be");

        // No valid blocks declared means no restriction, which is how Create's shared types read.
        BlockEntityEntry<OtherBlockEntity> unrestricted =
            registrate.blockEntity("other_be", OtherBlockEntity.class, OtherBlockEntity::new).register();
        assert unrestricted.get().isValid(Blocks.STONE);
    }

    private static void englishNames() {
        Registrate registrate = Registrate.create("selfcheck");
        registrate.block("mechanical_press", TestBlock::new).initialProperties(Material.ROCK).register();
        registrate.item("named_item", BaseItem::new).lang("A Better Name").register();

        // A name nobody gave is derived from the id, as Registrate's own default does.
        assert "Mechanical Press".equals(registrate.englishNames().get("tile.selfcheck.mechanical_press.name"))
            : registrate.englishNames().toString();
        assert "A Better Name".equals(registrate.englishNames().get("item.selfcheck.named_item.name"));
    }
}
