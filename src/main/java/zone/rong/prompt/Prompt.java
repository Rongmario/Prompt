/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.util.SoundEvent;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerAboutToStartEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipeLoader;
import zone.rong.prompt.content.processing.recipe.ProcessingRecipes;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import zone.rong.prompt.asset.PromptAssets;
import zone.rong.prompt.backport.registrate.Registrate;
import zone.rong.prompt.content.kinetics.TorquePropagator;
import net.minecraftforge.fml.common.registry.EntityEntry;
import zone.rong.prompt.content.contraptions.ContraptionHandler;
import zone.rong.prompt.content.kinetics.mechanicalArm.ArmInteractionHandler;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerServerHandler;
import zone.rong.prompt.content.contraptions.glue.SuperGlueHandler;
import zone.rong.prompt.content.contraptions.minecart.capability.CapabilityMinecartController;
import zone.rong.prompt.infrastructure.config.AllConfigs;
import zone.rong.prompt.infrastructure.config.RecipesConfig;
import zone.rong.prompt.infrastructure.gui.PromptGuiHandler;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Prompt registers its content under the {@code create} namespace while its mod id stays
 * {@code prompt}, so Create's own blockstate and model files are usable unchanged. Forge logs a
 * "Potentially Dangerous alternative prefix" warning for that and then honours it. See
 * {@code docs/research/09-assets.md}.
 */
@Mod(modid = Prompt.ID, name = "@{MOD_NAME}", version = "@{MOD_VERSION}", dependencies = Prompt.DEPENDENCIES)
public final class Prompt {

    public static final String ID = "@{MOD_ID}";

    @Mod.Instance(ID)
    public static Prompt INSTANCE;

    public static final String NAMESPACE = "create";

    public static final String DEPENDENCIES = "required-after:assetmover;after:crankshaft";

    public static final Logger LOGGER = LogManager.getLogger("@{MOD_NAME}");

    public static final Registrate REGISTRATE = Registrate.create(NAMESPACE);

    public static final CreativeTabs TAB = new CreativeTabs(NAMESPACE) {

        @Override
        public ItemStack createIcon() {
            return AllBlocks.SHAFT.asStack();
        }
    };

    public Prompt() {
        // AssetMover wants its listener no later than construction, and the registry events want
        // the content classes already initialised, so both happen here.
        MinecraftForge.EVENT_BUS.register(PromptAssets.class);
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(SuperGlueHandler.class);
        MinecraftForge.EVENT_BUS.register(ContraptionHandler.class);
        MinecraftForge.EVENT_BUS.register(LinkedControllerServerHandler.class);
        MinecraftForge.EVENT_BUS.register(ArmInteractionHandler.class);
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
        AllMovementBehaviours.register();
        AllInteractionBehaviours.register();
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
        ProcessingRecipeLoader.loadAll();
    }

    @Mod.EventHandler
    public void serverAboutToStart(FMLServerAboutToStartEvent event) {
        AllConfigs.load();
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

        /** The lit burner had an item once, and Forge stops a server to ask about one that is gone. */
        @SubscribeEvent
        public static void onMissingItems(RegistryEvent.MissingMappings<Item> event) {
            for (RegistryEvent.MissingMappings.Mapping<Item> mapping : event.getAllMappings()) {
                if (mapping.key.equals(AllBlocks.LIT_BLAZE_BURNER.get().getRegistryName())) {
                    mapping.remap(AllItems.EMPTY_BLAZE_BURNER.get());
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
