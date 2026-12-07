/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.registrate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.registries.IForgeRegistry;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.blockentity.BlockEntityType;
import zone.rong.prompt.backport.entity.EntityTypeInfo;
import zone.rong.prompt.backport.item.ItemProperties;

/**
 * The registry builder, shaped like Registrate's, which Create's thirty-six {@code All*} classes
 * are written in. {@code AllBlocks} alone is 2711 lines of it, so the shape matters more than the
 * implementation.
 *
 * <p>Objects are built as the declaration runs, during class initialisation, and handed to Forge
 * when the registry events fire. That ordering means a declaration can read an earlier entry,
 * which Create does constantly.
 *
 * <p>The registry events are not subscribed here. Call {@link #load} from the mod constructor to
 * force the holder classes to initialise, then call the {@code register} methods from your own
 * handlers. A library that subscribes to registry events behind your back is a library you cannot
 * order.
 */
public final class Registrate {

    private final String namespace;
    private final Map<String, Block> blocks = new LinkedHashMap<>();
    private final Map<String, Item> items = new LinkedHashMap<>();
    private final Map<String, BlockEntityType<?>> blockEntities = new LinkedHashMap<>();
    private final Map<String, EntityTypeInfo<?>> entities = new LinkedHashMap<>();
    private final Map<String, String> englishNames = new LinkedHashMap<>();
    private final Map<BlockBuilder<?>, Block> builtBlocks = new LinkedHashMap<>();
    private final List<Runnable> pendingCallbacks = new ArrayList<>();

    private Registrate(String namespace) {
        this.namespace = namespace;
    }

    /**
     * @param namespace the namespace every entry is registered under. For Prompt that is
     *                  {@code create}, not the mod id, see {@code docs/research/09-assets.md}
     */
    public static Registrate create(String namespace) {
        return new Registrate(namespace);
    }

    public String namespace() {
        return this.namespace;
    }

    public ResourceLocation id(String name) {
        return new ResourceLocation(this.namespace, name);
    }

    public <T extends Block> BlockBuilder<T> block(String name, Function<BlockProperties, T> factory) {
        return new BlockBuilder<>(this, name, factory);
    }

    public <T extends Item> ItemBuilder<T, Registrate> item(String name,
                                                            Function<ItemProperties, T> factory) {
        return new ItemBuilder<>(this, name, factory, this);
    }

    public <T extends TileEntity> BlockEntityBuilder<T> blockEntity(String name, Class<T> type,
                                                                     Supplier<T> factory) {
        return new BlockEntityBuilder<>(this, name, type, factory);
    }

    public <T extends Entity> EntityBuilder<T> entity(String name, Class<T> type,
                                                      Function<World, T> factory) {
        return new EntityBuilder<>(this, name, type, factory);
    }

    /**
     * Forces the given holder classes to initialise, which is what runs their declarations. Call
     * this before the registry events fire, so from the mod constructor.
     */
    public void load(Class<?>... holders) {
        for (Class<?> holder : holders) {
            try {
                Class.forName(holder.getName(), true, holder.getClassLoader());
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("Could not initialise " + holder.getName(), e);
            }
        }
    }

    public void registerBlocks(IForgeRegistry<Block> registry) {
        this.blocks.forEach((name, block) -> registry.register(block));
        this.runCallbacks();
    }

    public void registerItems(IForgeRegistry<Item> registry) {
        this.items.forEach((name, item) -> registry.register(item));
        this.runCallbacks();
    }

    /**
     * The network id is the declaration order, which is stable as long as the holder classes are.
     * 1.12.2 needs one per mod and uses it on the wire.
     */
    public void registerEntities(IForgeRegistry<net.minecraftforge.fml.common.registry.EntityEntry> registry) {
        int networkId = 0;
        for (EntityTypeInfo<?> type : this.entities.values()) {
            registry.register(entityEntry(type, networkId++));
        }
        this.runCallbacks();
    }

    private static <T extends Entity> net.minecraftforge.fml.common.registry.EntityEntry entityEntry(
        EntityTypeInfo<T> type, int networkId) {
        return EntityEntryBuilder.<T>create()
            .entity(type.type())
            .factory(type.factory())
            .id(type.id(), networkId)
            .name(type.id().getNamespace() + "." + type.id().getPath())
            .tracker(type.trackingRange(), type.updateFrequency(), type.velocityUpdates())
            .build();
    }

    public void registerBlockEntities() {
        this.blockEntities.forEach((name, type) -> GameRegistry.registerTileEntity(type.type(), type.id()));
    }

    /**
     * Every {@code lang} name declared, keyed by translation key. 1.12.2 reads a lang file rather
     * than generating one, so this is the source for emitting one.
     */
    public Map<String, String> englishNames() {
        return Collections.unmodifiableMap(this.englishNames);
    }

    public Map<String, BlockEntityType<?>> blockEntityTypes() {
        return Collections.unmodifiableMap(this.blockEntities);
    }

    <T extends Block> BlockEntry<T> acceptBlock(BlockBuilder<T> builder, T block) {
        ResourceLocation id = builder.id();
        block.setRegistryName(id);
        block.setTranslationKey(this.namespace + "." + builder.id().getPath());
        if (this.blocks.putIfAbsent(id.getPath(), block) != null) {
            throw new IllegalStateException("Duplicate block " + id);
        }
        this.recordLang(builder, "tile." + this.namespace + "." + id.getPath() + ".name");
        BlockEntry<T> entry = new BlockEntry<>(id, block);
        this.pendingCallbacks.add(() -> builder.fireOnRegister(block));
        return entry;
    }

    <T extends Item, P> ItemEntry<T> acceptItem(ItemBuilder<T, P> builder, T item) {
        ResourceLocation id = builder.id();
        item.setRegistryName(id);
        item.setTranslationKey(this.namespace + "." + id.getPath());
        // A block's item shares its name, and registering the block first is what makes that legal.
        if (this.items.putIfAbsent(id.getPath(), item) != null) {
            throw new IllegalStateException("Duplicate item " + id);
        }
        if (!(item instanceof ItemBlock)) {
            this.recordLang(builder, "item." + this.namespace + "." + id.getPath() + ".name");
        }
        ItemEntry<T> entry = new ItemEntry<>(id, item);
        this.pendingCallbacks.add(() -> builder.fireOnRegister(item));
        return entry;
    }

    <T extends TileEntity> BlockEntityEntry<T> acceptBlockEntity(BlockEntityBuilder<T> builder,
                                                                 BlockEntityType<T> type) {
        ResourceLocation id = builder.id();
        if (this.blockEntities.putIfAbsent(id.getPath(), type) != null) {
            throw new IllegalStateException("Duplicate block entity " + id);
        }
        BlockEntityEntry<T> entry = new BlockEntityEntry<>(id, type);
        this.pendingCallbacks.add(() -> builder.fireOnRegister(type));
        return entry;
    }

    <T extends Entity> EntityEntry<T> acceptEntity(EntityBuilder<T> builder,
                                                   EntityTypeInfo<T> type) {
        ResourceLocation id = builder.id();
        if (this.entities.putIfAbsent(id.getPath(), type) != null) {
            throw new IllegalStateException("Duplicate entity " + id);
        }
        this.recordLang(builder, "entity." + this.namespace + "." + id.getPath() + ".name");
        EntityEntry<T> entry = new EntityEntry<>(id, type);
        this.pendingCallbacks.add(() -> builder.fireOnRegister(type));
        return entry;
    }

    @SuppressWarnings("unchecked")
    <T extends Block> T builtBlock(BlockBuilder<T> builder) {
        return (T) this.builtBlocks.get(builder);
    }

    <T extends Block> void cacheBlock(BlockBuilder<T> builder, T block) {
        this.builtBlocks.put(builder, block);
    }

    private void recordLang(Builder<?, ?> builder, String key) {
        String english = builder.englishName;
        this.englishNames.put(key, english != null ? english : titleCase(builder.name));
    }

    private void runCallbacks() {
        List<Runnable> callbacks = new ArrayList<>(this.pendingCallbacks);
        this.pendingCallbacks.clear();
        callbacks.forEach(Runnable::run);
    }

    /**
     * {@code mechanical_press} becomes {@code Mechanical Press}, which is what Registrate's own
     * default name does.
     */
    private static String titleCase(String name) {
        StringBuilder result = new StringBuilder(name.length());
        boolean capitalise = true;
        for (int i = 0; i < name.length(); i++) {
            char character = name.charAt(i);
            if (character == '_') {
                result.append(' ');
                capitalise = true;
            } else if (capitalise) {
                result.append(Character.toUpperCase(character));
                capitalise = false;
            } else {
                result.append(character);
            }
        }
        return result.toString();
    }
}
