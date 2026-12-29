/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt;

import zone.rong.prompt.client.BigOutlines;
import zone.rong.prompt.client.HatLayer;
import zone.rong.prompt.client.BacktankArmorLayer;
import zone.rong.prompt.compat.computercraft.ComputerCraftCompat;
import net.minecraftforge.fml.common.Loader;
import zone.rong.prompt.infrastructure.command.PromptCommand;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import zone.rong.prompt.content.equipment.clipboard.ClipboardValueSettingsHandler;
import zone.rong.prompt.content.logistics.packager.unpacking.AllUnpackingHandlers;
import zone.rong.prompt.api.contraption.ContraptionMovementSetting;
import zone.rong.prompt.content.contraptions.mounted.MinecartContraptionItem;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerAboutToStartEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipeLoader;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import zone.rong.prompt.asset.FetchedAssetPack;
import zone.rong.prompt.asset.PromptAssets;
import zone.rong.prompt.backport.registrate.Registrate;
import zone.rong.prompt.content.kinetics.TorquePropagator;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;
import zone.rong.prompt.content.contraptions.ContraptionHandler;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerServerHandler;
import zone.rong.prompt.content.contraptions.glue.SuperGlueHandler;
import zone.rong.prompt.content.contraptions.minecart.capability.CapabilityMinecartController;
import zone.rong.prompt.infrastructure.config.AllConfigs;
import zone.rong.prompt.infrastructure.config.RecipesConfig;
import zone.rong.prompt.infrastructure.worldgen.PromptWorldGenerator;
import zone.rong.prompt.infrastructure.gui.PromptGuiHandler;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

@Mod(modid = Prompt.ID, name = "@{MOD_NAME}", version = "@{MOD_VERSION}", dependencies = Prompt.DEPENDENCIES,
    guiFactory = "zone.rong.prompt.client.PromptGuiFactory")
public final class Prompt {

    public static final String ID = "@{MOD_ID}";

    @Mod.Instance(ID)
    public static Prompt INSTANCE;

    public static final String DEPENDENCIES = "required-after:assetmover;client-required-after:flywheel";

    public static final Logger LOGGER = LogManager.getLogger("@{MOD_NAME}");

    public static final Registrate REGISTRATE = Registrate.create(ID);

    public static final CreativeTabs TAB = new CreativeTabs(ID) {

        @Override
        public ItemStack createIcon() {
            return AllBlocks.SHAFT.asStack();
        }
    };

    public Prompt() {
        // AssetMover wants its listener no later than construction, and the registry events want
        // the content classes already initialised, so both happen here.
        MinecraftForge.EVENT_BUS.register(PromptAssets.class);
        if (FMLCommonHandler.instance().getSide().isClient()) {
            FetchedAssetPack.install();
        }
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(SuperGlueHandler.class);
        MinecraftForge.EVENT_BUS.register(ContraptionHandler.class);
        MinecraftForge.EVENT_BUS.register(LinkedControllerServerHandler.class);
        MinecraftForge.EVENT_BUS.register(ClipboardValueSettingsHandler.class);
        MinecraftForge.EVENT_BUS.register(AllConfigs.class);
        AllDataComponents.init();
        AllFluids.HONEY.getName();
        REGISTRATE.load(AllBlocks.class, AllItems.class, AllBlockEntityTypes.class,
            AllEntityTypes.class, AllContraptionTypes.class);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        REGISTRATE.registerBlockEntities();
        PromptNetwork.register();
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new PromptGuiHandler());
        CapabilityMinecartController.register();
        GameRegistry.registerWorldGenerator(new PromptWorldGenerator(), 0);
        AllMovementBehaviours.register();
        AllInteractionBehaviours.register();
        AllUnpackingHandlers.register();
        MinecartContraptionItem.registerDispenserBehaviour();
        ContraptionMovementSetting.registerDefaults();
        AllMountedStorageTypes.associateBlocks();
        if (Loader.isModLoaded("computercraft")) {
            ComputerCraftCompat.register();
        }
    }

    /**
     * The mixer's recipes are derived from the vanilla shapeless ones, so they can only be read
     * once every mod has registered its own. The files come after, so a pack can take one out.
     */
    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        if (RecipesConfig.ALLOW_SHAPELESS_IN_MIXER) {
            ProcessingRecipes.loadShapelessMixing();
        }
        ProcessingRecipes.loadSquareCompacting();
        if (RecipesConfig.ALLOW_BREWING_IN_MIXER) {
            ProcessingRecipes.loadBrewing();
        }
        AllRecipes.registerSmelting();
        AllInteractionBehaviours.registerDoors();
        ProcessingRecipeLoader.loadAll();
        if (event.getSide().isClient()) {
            BigOutlines.install();
            BacktankArmorLayer.registerOnAll();
            HatLayer.registerOnAll();
        }
    }

    @Mod.EventHandler
    public void serverAboutToStart(FMLServerAboutToStartEvent event) {
        AllConfigs.load();
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new PromptCommand());
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        TorquePropagator.onLoadWorld(event.getWorld());
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        TorquePropagator.onUnloadWorld(event.getWorld());
    }

    @Mod.EventBusSubscriber(modid = ID)
    public static final class Registration {

        private Registration() {}

        @SubscribeEvent
        public static void onRegisterBlocks(RegistryEvent.Register<Block> event) {
            REGISTRATE.registerBlocks(event.getRegistry());
            AllConfigs.load();
        }

        @SubscribeEvent
        public static void onRegisterItems(RegistryEvent.Register<Item> event) {
            REGISTRATE.registerItems(event.getRegistry());
            AllOreDictionary.register();
        }

        @SubscribeEvent
        public static void onMissingBlocks(RegistryEvent.MissingMappings<Block> event) {
            remapCreate(event, ForgeRegistries.BLOCKS);
        }

        @SubscribeEvent
        public static void onMissingSounds(RegistryEvent.MissingMappings<SoundEvent> event) {
            remapCreate(event, ForgeRegistries.SOUND_EVENTS);
        }

        @SubscribeEvent
        public static void onMissingEntities(RegistryEvent.MissingMappings<EntityEntry> event) {
            remapCreate(event, ForgeRegistries.ENTITIES);
        }

        /** The lit burner had an item once, and Forge stops a server to ask about one that is gone. */
        @SubscribeEvent
        public static void onMissingItems(RegistryEvent.MissingMappings<Item> event) {
            remapCreate(event, ForgeRegistries.ITEMS);
            for (RegistryEvent.MissingMappings.Mapping<Item> mapping : event.getAllMappings()) {
                if (mapping.key.getPath().equals(AllBlocks.LIT_BLAZE_BURNER.getId().getPath())) {
                    mapping.remap(AllItems.EMPTY_BLAZE_BURNER.get());
                }
            }
        }

        /** Opens a world saved while Prompt still registered under {@code create}. */
        private static <T extends IForgeRegistryEntry<T>> void remapCreate(
            RegistryEvent.MissingMappings<T> event, IForgeRegistry<T> registry) {
            for (RegistryEvent.MissingMappings.Mapping<T> mapping : event.getAllMappings()) {
                ResourceLocation renamed = new ResourceLocation(ID, mapping.key.getPath());
                if (mapping.key.getNamespace().equals("create") && registry.containsKey(renamed)) {
                    mapping.remap(registry.getValue(renamed));
                }
            }
        }

        @SubscribeEvent
        public static void onRegisterEntities(RegistryEvent.Register<EntityEntry> event) {
            REGISTRATE.registerEntities(event.getRegistry());
        }

        @SubscribeEvent
        public static void onRegisterSounds(RegistryEvent.Register<SoundEvent> event) {
            AllSoundEvents.register(event.getRegistry());
        }
    }
}
