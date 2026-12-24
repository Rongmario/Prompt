/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.selfcheck.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.SimpleBakedModel;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.LanguageManager;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.model.pipeline.LightUtil;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.joml.Quaternionf;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllFluids;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.BlockEntityRenderers;
import zone.rong.prompt.backport.render.BufferSource;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.client.KineticBlockEntityRenderer;
import zone.rong.prompt.client.PromptClient;
import zone.rong.prompt.client.PromptRenderTypes;
import zone.rong.prompt.client.lang.CreateLangLoader;
import zone.rong.prompt.content.contraptions.minecart.CouplingHandler;
import zone.rong.prompt.content.equipment.extendoGrip.ExtendoGripItem;
import zone.rong.prompt.content.kinetics.base.IRotate.SpeedLevel;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.infrastructure.config.EquipmentConfig;
import zone.rong.prompt.infrastructure.config.KineticsConfig;
import zone.rong.prompt.infrastructure.config.TrainsConfig;
import zone.rong.prompt.selfcheck.WorldCheck;

/** What the client's renderers and names stand on. */
public final class ClientBaseCheck implements WorldCheck {

    private static final BlockPos WHEEL = new BlockPos(2, 0, 2);

    private static final BlockPos CHAIN = new BlockPos(20, 0, 0);

    private final List<String> clientFailures = Collections.synchronizedList(new ArrayList<>());

    private final PassOrder passOrder = new PassOrder();

    private volatile boolean clientDone;

    @Override
    public void build(WorldServer world, BlockPos plot) {
        BlockPos wheel = plot.add(WHEEL);
        for (BlockPos pos : List.of(wheel, wheel.add(CHAIN))) {
            world.setBlockState(pos, AllBlocks.CHAIN_CONVEYOR.getDefaultState());
        }
        ((ChainConveyorBlockEntity) world.getTileEntity(wheel)).addConnection(CHAIN);

        MinecraftForge.EVENT_BUS.register(this.passOrder);
        Minecraft.getMinecraft().addScheduledTask(() -> {
            try {
                shading(this.clientFailures);
                clock(this.clientFailures);
                names(this.clientFailures);
                german(this.clientFailures);
            } catch (RuntimeException | LinkageError error) {
                Prompt.LOGGER.error("client base check threw", error);
                this.clientFailures.add("client base check threw " + error);
            }
            this.clientDone = true;
        });
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        MinecraftForge.EVENT_BUS.unregister(this.passOrder);
        if (!this.passOrder.solidBeforeWater) {
            failures.add("no solid block entity geometry was drawn before the translucent terrain");
        }
        if (!this.clientDone) {
            failures.add("the client half of the client base check never finished");
        }
        failures.addAll(this.clientFailures);

        chainBounds(world, plot, failures);
        couplingMessage(world, failures);
        constants(failures);
    }

    private static void chainBounds(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos wheel = plot.add(WHEEL);
        ChainConveyorBlockEntity conveyor = (ChainConveyorBlockEntity) world.getTileEntity(wheel);
        AxisAlignedBB farEnd = new AxisAlignedBB(wheel.add(CHAIN));
        if (!conveyor.getRenderBoundingBox().intersects(farEnd)) {
            failures.add("a chain conveyor's render box stops short of the end of its chain");
        }
        if (!TileEntityRendererDispatcher.instance.getRenderer(conveyor).isGlobalRenderer(conveyor)) {
            failures.add("a chain conveyor is skipped when its own chunk section is out of sight");
        }
    }

    private static void couplingMessage(WorldServer world, List<String> failures) {
        List<ITextComponent> sent = new ArrayList<>();
        FakePlayer player = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "client_base")) {

            @Override
            public void sendStatusMessage(ITextComponent message, boolean actionBar) {
                sent.add(message);
            }
        };
        CouplingHandler.status(player, "too_far");
        String text = sent.get(0).getUnformattedText();
        if (text.contains("minecart_coupling")) {
            failures.add("a coupling message shows its raw key " + text);
        }
    }

    /** The right column is copied from Create's config classes. */
    private static void constants(List<String> failures) {
        Map<String, double[]> values = new LinkedHashMap<>();
        values.put("medium speed", new double[] { KineticsConfig.MEDIUM_SPEED, 30 });
        values.put("fast speed", new double[] { KineticsConfig.FAST_SPEED, 100 });
        values.put("max rotation speed", new double[] { KineticsConfig.MAX_ROTATION_SPEED, 256 });
        values.put("piston poles", new double[] { KineticsConfig.MAX_PISTON_POLES, 64 });
        values.put("rope length", new double[] { KineticsConfig.MAX_ROPE_LENGTH, 384 });
        values.put("coupling length", new double[] { KineticsConfig.MAX_CART_COUPLING_LENGTH, 32 });
        values.put("windmill sails", new double[] { KineticsConfig.MINIMUM_WINDMILL_SAILS, 8 });
        values.put("sails per rpm", new double[] { KineticsConfig.WINDMILL_SAILS_PER_RPM, 8 });
        values.put("train top speed", new double[] { TrainsConfig.TOP_SPEED, 28 });
        values.put("train acceleration", new double[] { TrainsConfig.ACCELERATION, 3 });
        values.put("assembly length", new double[] { TrainsConfig.MAX_ASSEMBLY_LENGTH, 128 });
        values.put("bogey count", new double[] { TrainsConfig.MAX_BOGEY_COUNT, 20 });
        values.put("toolbox range", new double[] { EquipmentConfig.TOOLBOX_RANGE, 10 });
        values.put("chain length", new double[] { KineticsConfig.MAX_CHAIN_CONVEYOR_LENGTH, 32 });
        values.put("extendo grip durability", new double[] { ExtendoGripItem.MAX_DAMAGE, 1000 });
        values.forEach((name, pair) -> {
            if (pair[0] != pair[1]) {
                failures.add(name + " is " + pair[0] + ", Create's default is " + pair[1]);
            }
        });
        if (SpeedLevel.of(30.0F) != SpeedLevel.MEDIUM || SpeedLevel.of(100.0F) != SpeedLevel.FAST) {
            failures.add("30 rpm is not medium speed, or 100 rpm is not fast");
        }
    }

    /** A cube has four different shades, and they belong to the world's directions, not the model's. */
    private static void shading(List<String> failures) {
        IBakedModel cube = Minecraft.getMinecraft().getBlockRendererDispatcher()
            .getModelForState(Blocks.STONE.getDefaultState());
        PoseStack pose = new PoseStack();
        shades(cube, pose, "upright", failures);
        pose.mulPose(new Quaternionf().rotateX((float) Math.toRadians(90.0D)));
        shades(cube, pose, "turned", failures);

        BakedQuad lit = cube.getQuads(null, EnumFacing.DOWN, 0L).get(0);
        BakedQuad unlit = new BakedQuad(lit.getVertexData(), lit.getTintIndex(), lit.getFace(),
            lit.getSprite(), false, lit.getFormat());
        Map<EnumFacing, List<BakedQuad>> sides = new EnumMap<>(EnumFacing.class);
        for (EnumFacing side : EnumFacing.values()) {
            sides.put(side, List.of());
        }
        Recorder recorder = new Recorder();
        ModelBuffer.emit(new SimpleBakedModel(List.of(unlit), sides, false, false, lit.getSprite(),
            cube.getItemCameraTransforms(), cube.getOverrides()), new PoseStack(), recorder, 0, 0);
        if (!recorder.shades.equals(new TreeSet<>(List.of(0xFF)))) {
            failures.add("a model that turns shading off was shaded to " + recorder.shades);
        }
    }

    private static void shades(IBakedModel cube, PoseStack pose, String how, List<String> failures) {
        Recorder recorder = new Recorder();
        ModelBuffer.emit(cube, pose, recorder, 0, 0);
        if (recorder.shades.size() != 4) {
            failures.add("the " + how + " cube is drawn in the shades " + recorder.shades);
        }
        if (recorder.worstError > 1) {
            failures.add("the " + how + " cube's shade is off its normal by " + recorder.worstError);
        }
    }

    private static final class Recorder implements VertexConsumer {

        private final TreeSet<Integer> shades = new TreeSet<>();

        private int red;

        private int worstError;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            this.red = red;
            this.shades.add(red);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setOverlay(int packedOverlay) {
            return this;
        }

        @Override
        public VertexConsumer setLight(int packedLight) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            int expected = (int) (0xFF * LightUtil.diffuseLight(x, y, z));
            this.worstError = Math.max(this.worstError, Math.abs(this.red - expected));
            return this;
        }
    }

    /** Winds the clock to its last tick, which is where a float has the least left for a fraction. */
    private static void clock(List<String> failures) {
        int last = 1_728_000 - 1;
        AnimationTickHolder.reset();
        for (int i = 0; i < last; i++) {
            AnimationTickHolder.tick();
        }

        CreativeMotorBlockEntity motor = new CreativeMotorBlockEntity();
        motor.setWorld(Minecraft.getMinecraft().world);
        float previous = -1;
        for (int step = 0; step < 64; step++) {
            float angle = KineticBlockEntityRenderer.angle(motor, step / 64.0F, 1.0F);
            float expected = (float) ((last + step / 64.0D) * 0.3D % 360.0D);
            if (angle <= previous || Math.abs(angle - expected) > 1.0E-3F) {
                failures.add("a shaft stands at " + angle + " degrees " + step
                    + "/64 into the clock's last tick, not " + expected);
                break;
            }
            previous = angle;
        }

        AnimationTickHolder.tick();
        if (AnimationTickHolder.getTicks() != 0) {
            failures.add("the animation clock does not wrap");
        }
    }

    private static void names(List<String> failures) {
        for (Block block : ForgeRegistries.BLOCKS) {
            if (isOurs(block.getRegistryName().getNamespace())) {
                named(block.getTranslationKey() + ".name", block.getLocalizedName(), failures);
            }
        }
        for (Item item : ForgeRegistries.ITEMS) {
            if (isOurs(item.getRegistryName().getNamespace())) {
                ItemStack stack = new ItemStack(item);
                named(item.getTranslationKey(stack) + ".name", stack.getDisplayName(), failures);
            }
        }
        for (EntityEntry entity : ForgeRegistries.ENTITIES) {
            if (isOurs(entity.getRegistryName().getNamespace())) {
                String key = "entity." + entity.getName() + ".name";
                named(key, I18n.format(key), failures);
            }
        }
        for (Fluid fluid : List.of(AllFluids.HONEY, AllFluids.CHOCOLATE)) {
            named(fluid.getUnlocalizedName(),
                fluid.getLocalizedName(new FluidStack(fluid, 1000)), failures);
        }
        for (String key : List.of(Prompt.TAB.getTranslationKey(),
            PromptClient.TOOLBOX_MENU.getKeyDescription())) {
            named(key, I18n.format(key), failures);
        }

        String chance = I18n.format("create.recipe.processing.chance", 50);
        if (!chance.equals("50% Chance")) {
            failures.add("a formatted entry reads " + chance);
        }
    }

    private static boolean isOurs(String namespace) {
        return Prompt.NAMESPACE.equals(namespace);
    }

    private static void named(String key, String name, List<String> failures) {
        if (name.isEmpty() || name.equals(key)) {
            failures.add("nothing is named under " + key);
        }
    }

    private static void german(List<String> failures) {
        LanguageManager languages = Minecraft.getMinecraft().getLanguageManager();
        String shaft = AllBlocks.SHAFT.get().getTranslationKey() + ".name";
        String english = I18n.format(shaft);
        language(languages, "de_de");
        String german = I18n.format(shaft);
        language(languages, "en_us");
        if (german.equals(english) || german.equals(shaft)) {
            failures.add("a shaft is called " + german + " in German");
        }
        if (!I18n.format(shaft).equals(english)) {
            failures.add("a shaft lost its English name when the language went back");
        }
    }

    /** Reloads the two language listeners alone, since a full reload bakes every model again. */
    private static void language(LanguageManager languages, String code) {
        IResourceManager resources = Minecraft.getMinecraft().getResourceManager();
        languages.setCurrentLanguage(languages.getLanguage(code));
        languages.onResourceManagerReload(resources);
        new CreateLangLoader().onResourceManagerReload(resources);
    }

    /**
     * Watches whether vertices go out while the render pass still reads 0, which it stops doing once
     * the translucent terrain is down. Each frame leaves one quad without any area for the next, so
     * it does not matter what the camera looks at.
     */
    public static final class PassOrder {

        private long drawnLastFrame = BufferSource.verticesDrawn;

        private volatile boolean solidBeforeWater;

        @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
        public void onSetupFog(EntityViewRenderEvent.FogDensity event) {
            if (MinecraftForgeClient.getRenderPass() == 0
                && BufferSource.verticesDrawn > this.drawnLastFrame) {
                this.solidBeforeWater = true;
            }
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onRenderWorldLast(RenderWorldLastEvent event) {
            this.drawnLastFrame = BufferSource.verticesDrawn;
            VertexConsumer solid = BlockEntityRenderers.buffers().getBuffer(PromptRenderTypes.CUTOUT_LIT);
            for (int i = 0; i < 4; i++) {
                solid.addVertex(0.0F, 0.0F, 0.0F);
            }
        }
    }
}
