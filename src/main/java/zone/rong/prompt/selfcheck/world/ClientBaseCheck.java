/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import zone.rong.prompt.content.kinetics.clock.CuckooClockBlockEntity;
import zone.rong.prompt.client.CuckooClockRenderer;
import zone.rong.prompt.content.kinetics.waterwheel.WaterWheelBlockEntity;
import zone.rong.prompt.client.WaterWheelRenderer;
import net.minecraft.block.BlockPlanks;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import javax.imageio.ImageIO;

import com.cleanroommc.lwjgly.spi.WindowBridge;
import com.mojang.authlib.GameProfile;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.SimpleBakedModel;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.LanguageManager;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.init.Blocks;
import zone.rong.prompt.backport.render.StructureBuffer;
import zone.rong.prompt.backport.render.BufferBuilderConsumer;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;
import net.minecraft.init.Biomes;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.init.Items;
import java.nio.IntBuffer;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.inventory.Container;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.RegistrySimple;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.WorldServer;
import net.minecraftforge.client.MinecraftForgeClient;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.ModelBakeEvent;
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
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import zone.rong.imaginebreaker.Index;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllFluids;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.animation.AnimationTickHolder;
import zone.rong.prompt.backport.render.BlockEntityRenderers;
import zone.rong.prompt.backport.render.BufferSource;
import zone.rong.prompt.backport.render.InstancedItems;
import zone.rong.prompt.backport.render.InstancedModels;
import zone.rong.prompt.backport.render.ModelBuffer;
import zone.rong.prompt.backport.render.OverlayTexture;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.backport.render.SuperByteBuffer;
import zone.rong.prompt.backport.render.SuperByteBufferCache;
import zone.rong.prompt.backport.render.VertexConsumer;
import zone.rong.prompt.backport.text.Component;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.backport.util.Fields;
import zone.rong.prompt.client.AllPartialModels;
import zone.rong.prompt.client.DrillRenderer;
import zone.rong.prompt.client.EncasedFanRenderer;
import zone.rong.prompt.client.KineticBlockEntityRenderer;
import zone.rong.prompt.client.KineticParts;
import zone.rong.prompt.client.PromptClient;
import zone.rong.prompt.client.PromptRenderTypes;
import zone.rong.prompt.client.lang.PromptLangLoader;
import zone.rong.prompt.content.contraptions.minecart.CouplingHandler;
import zone.rong.prompt.content.equipment.extendoGrip.ExtendoGripItem;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.IRotate.SpeedLevel;
import zone.rong.prompt.content.kinetics.drill.DrillBlockEntity;
import zone.rong.prompt.content.kinetics.fan.EncasedFanBlockEntity;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.content.processing.recipe.SequencedAssemblyItem;
import zone.rong.prompt.foundation.gui.AbstractSimiScreen;
import zone.rong.prompt.foundation.gui.AllGuiTextures;
import zone.rong.prompt.foundation.gui.AllIcons;
import zone.rong.prompt.foundation.gui.ScreenOpener;
import zone.rong.prompt.foundation.gui.menu.AbstractSimiContainerScreen;
import zone.rong.prompt.foundation.gui.widget.AbstractSimiWidget;
import zone.rong.prompt.foundation.gui.widget.IconButton;
import zone.rong.prompt.foundation.gui.widget.Indicator;
import zone.rong.prompt.foundation.gui.widget.Label;
import zone.rong.prompt.foundation.gui.widget.ScrollInput;
import zone.rong.prompt.foundation.gui.widget.SelectionScrollInput;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.foundation.utility.FontHelper;
import zone.rong.prompt.infrastructure.config.EquipmentConfig;
import zone.rong.prompt.infrastructure.config.KineticsConfig;
import zone.rong.prompt.infrastructure.config.TrainsConfig;
import zone.rong.prompt.selfcheck.WorldCheck;

/** What the client's renderers and names stand on. */
public final class ClientBaseCheck implements WorldCheck {

    private static final BlockPos WHEEL = new BlockPos(2, 0, 2);

    private static final BlockPos CHAIN = new BlockPos(20, 0, 0);

    private static final Set<String> BLANK =
        Set.of("I_NONE", "STOCK_KEEPER_REQUEST_SAYS", "VALUE_SETTINGS_OUTER_BG");

    private static final int SCREEN_WIDTH = 320;

    private static final int SCREEN_HEIGHT = 240;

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
        ((ChainConveyorBlockEntity) world.getTileEntity(wheel.add(CHAIN)))
            .addConnection(BlockPos.ORIGIN.subtract(CHAIN));

        MinecraftForge.EVENT_BUS.register(this.passOrder);
        Minecraft.getMinecraft().addScheduledTask(() -> {
            try {
                shading(this.clientFailures);
                buffers(this.clientFailures);
                structures(this.clientFailures);
                spinning(this.clientFailures);
                recording(this.clientFailures);
                clock(this.clientFailures);
                waterWheelWood(this.clientFailures);
                cuckooFigure(this.clientFailures);
                names(this.clientFailures);
                creativeTab(this.clientFailures);
                german(this.clientFailures);
                text(this.clientFailures);
                regions(this.clientFailures);
                screen(this.clientFailures);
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

    /** A cached buffer is baked once, and draws what {@link ModelBuffer} draws under the same pose. */
    private static void buffers(List<String> failures) {
        IBlockState stone = Blocks.STONE.getDefaultState();
        PartialModel partial = AllPartialModels.ENCASED_FAN_INNER;
        SuperByteBuffer block = SuperByteBufferCache.block(stone);
        SuperByteBuffer still = SuperByteBufferCache.partial(partial);
        SuperByteBuffer north = SuperByteBufferCache.partialFacing(partial, EnumFacing.NORTH);
        if (block != SuperByteBufferCache.block(stone) || still != SuperByteBufferCache.partial(partial)
            || north != SuperByteBufferCache.partialFacing(partial, EnumFacing.NORTH)) {
            failures.add("a model is baked again each time it is asked for");
        }
        if (north == SuperByteBufferCache.partialFacing(partial, EnumFacing.EAST)
            || north == SuperByteBufferCache.partialFacingVertical(partial, EnumFacing.NORTH)) {
            failures.add("a model facing two ways shares one buffer");
        }

        PoseStack outer = new PoseStack();
        outer.translate(3, 4, 5);
        outer.mulPose(new Quaternionf().rotateY(0.4F));
        ModelBuffer.UvShift shift = (u, v, out) -> {
            out[0] = u / 2;
            out[1] = v + 0.25F;
        };
        for (EnumFacing facing : EnumFacing.values()) {
            for (boolean vertical : new boolean[] { false, true }) {
                Vertices actual = new Vertices();
                (vertical ? SuperByteBufferCache.partialFacingVertical(partial, facing)
                    : SuperByteBufferCache.partialFacing(partial, facing))
                    .translate(0.25F, 0, -0.5F).rotateCentered(0.7F, EnumFacing.Axis.Y)
                    .rotate(0.3F, EnumFacing.Axis.X).scale(1, 2, 0.5F)
                    .light(0xA00050).overlay(OverlayTexture.pack(3, 4)).color(200, 150, 100, 50).shiftUV(shift)
                    .renderInto(outer, actual);

                outer.pushPose();
                outer.translate(0.25F, 0, -0.5F);
                outer.rotateAround(new Quaternionf().rotateY(0.7F), 0.5F, 0.5F, 0.5F);
                outer.mulPose(new Quaternionf().rotateX(0.3F));
                outer.scale(1, 2, 0.5F);
                outer.rotateAround(aim(facing).rotateX((float) Math.toRadians(vertical ? 90 : 0)),
                    0.5F, 0.5F, 0.5F);
                Vertices expected = new Vertices();
                ModelBuffer.emit(partial.get(), outer, expected, 0xA00050, OverlayTexture.pack(3, 4),
                    0x32C89664, shift);
                outer.popPose();
                actual.compare("a buffer facing " + facing + (vertical ? " from up" : ""), expected, failures);
            }
        }

        Vertices again = new Vertices();
        SuperByteBufferCache.partialFacingVertical(partial, EnumFacing.UP).renderInto(outer, again);
        Vertices plain = new Vertices();
        ModelBuffer.emit(partial.get(), outer, plain, 0, OverlayTexture.NO_OVERLAY);
        again.compare("a buffer used before", plain, failures);

        PoseStack inner = new PoseStack();
        inner.scale(2, 1, 1);
        inner.mulPose(new Quaternionf().rotateZ(0.6F));
        Vertices nested = new Vertices();
        block.transform(inner).renderInto(new PoseStack(), nested);
        Vertices cube = new Vertices();
        ModelBuffer.emit(Minecraft.getMinecraft().getBlockRendererDispatcher().getModelForState(stone), inner,
            cube, 0, OverlayTexture.NO_OVERLAY);
        nested.compare("a block under another pose", cube, failures);

        Vertices flat = new Vertices();
        block.disableDiffuse().color(0x80FF40).renderInto(new PoseStack(), flat);
        if (!flat.all.stream().allMatch(v -> v[3] == 0x80 && v[4] == 0xFF && v[5] == 0x40)) {
            failures.add("a buffer that turns shading off is still shaded");
        }

        IBlockState grass = Blocks.GRASS.getDefaultState();
        int tint = Minecraft.getMinecraft().getBlockColors().colorMultiplier(grass, null, null, 0);
        Vertices lawn = new Vertices();
        SuperByteBufferCache.block(grass).renderInto(new PoseStack(), lawn);
        if (lawn.all.stream().noneMatch(v -> v[3] == (tint >> 16 & 0xFF) && v[5] == (tint & 0xFF))) {
            failures.add("a cached grass block is not green");
        }

        levelLight(block, failures);

        PromptClient.onModelBake(new ModelBakeEvent(null, new RegistrySimple<>(), null));
        if (block == SuperByteBufferCache.block(stone) || still == SuperByteBufferCache.partial(partial)) {
            failures.add("a cached model outlives the atlas it was baked for");
        }
    }

    /** A buffer that takes the block format gets the same bytes in one write as vertex by vertex. */
    private static void structures(List<String> failures) {
        List<BlockPos> blocks = List.of(new BlockPos(0, 0, 0), new BlockPos(1, 0, 0), new BlockPos(1, 1, 0));
        IBlockState[] states = { Blocks.STONE.getDefaultState(), Blocks.GRASS.getDefaultState(),
            Blocks.OAK_STAIRS.getDefaultState() };
        IBlockAccess world = (IBlockAccess) Proxy.newProxyInstance(ClientBaseCheck.class.getClassLoader(),
            new Class<?>[] { IBlockAccess.class }, (proxy, method, args) -> {
                if (method.getReturnType() == IBlockState.class) {
                    int i = blocks.indexOf(args[0]);
                    return i < 0 ? Blocks.AIR.getDefaultState() : states[i];
                }
                if (method.getReturnType() == int.class) {
                    return 0x500070;
                }
                if (method.getReturnType() == boolean.class) {
                    return false;
                }
                if (method.getReturnType() == Biome.class) {
                    return Biomes.PLAINS;
                }
                return method.getReturnType() == WorldType.class ? WorldType.DEFAULT : null;
            });
        StructureBuffer structure = StructureBuffer.bake(world, blocks, BlockRenderLayer.SOLID,
            BlockRenderLayer.CUTOUT_MIPPED);
        PoseStack pose = new PoseStack();
        pose.translate(3.5F, -4, 5);
        pose.mulPose(new Quaternionf().rotateY(0.4F).rotateX(1.1F));
        StructureBuffer.LightProbe probe = (x, y, z, baked) -> baked + (int) x * 16 + ((int) y << 20);

        BufferBuilder bulk = new BufferBuilder(0x100);
        bulk.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
        BufferBuilderConsumer whole = new BufferBuilderConsumer(bulk);
        BufferBuilder single = new BufferBuilder(0x100);
        single.begin(GL11.GL_QUADS, DefaultVertexFormats.BLOCK);
        BufferBuilderConsumer each = new BufferBuilderConsumer(single);
        // Twice, because the second write starts past the buffer's beginning and reuses the scratch.
        for (int i = 0; i < 2; i++) {
            structure.emit(pose, whole, probe);
            structure.emit(pose, VertexConsumer.transformed(each, new PoseStack().last()), probe);
        }
        whole.flush();
        each.flush();

        int ints = single.getVertexCount() * DefaultVertexFormats.BLOCK.getIntegerSize();
        if (structure.isEmpty() || bulk.getVertexCount() != single.getVertexCount()) {
            failures.add("a structure written whole has " + bulk.getVertexCount() + " vertices, not "
                + single.getVertexCount());
            return;
        }
        IntBuffer actual = bulk.getByteBuffer().asIntBuffer();
        IntBuffer expected = single.getByteBuffer().asIntBuffer();
        for (int i = 0; i < ints; i++) {
            if (actual.get(i) != expected.get(i)) {
                failures.add("a structure written whole differs at int " + i);
                return;
            }
        }
    }

    /** One block has full sky light, everything around it has none, and the buffer brings a lamp along. */
    private static void levelLight(SuperByteBuffer block, List<String> failures) {
        BlockPos lit = new BlockPos(-10, 64, 10);
        IBlockAccess world = (IBlockAccess) Proxy.newProxyInstance(ClientBaseCheck.class.getClassLoader(),
            new Class<?>[] { IBlockAccess.class }, (proxy, method, args) ->
                method.getReturnType() == int.class ? lit.equals(args[0]) ? 0xF00000 : 0
                    : Blocks.AIR.getDefaultState());
        Matrix4f toWorld = new Matrix4f().translation(-10, 64, 10);
        Vertices inside = new Vertices();
        block.light(0x0000A0).useLevelLight(world, toWorld).renderInto(new PoseStack(), inside);
        Vertices above = new Vertices();
        block.translate(0, 1, 0).light(0x0000A0).useLevelLight(world, toWorld).renderInto(new PoseStack(), above);
        if (!inside.all.stream().allMatch(v -> v[10] == 0xF000A0)
            || !above.all.stream().allMatch(v -> v[10] == 0x0000A0)) {
            failures.add("a buffer is not lit by the brighter of its own light and the block it stands in");
        }
    }

    /** A visual hears about its parts again only when they change, wherever the viewer stands. */
    private static void recording(List<String> failures) {
        TileEntity tile = new TileEntityChest();
        InstancedModels models = InstancedModels.register(tile);
        Vertices drawn = new Vertices() {

            @Override
            public ResourceLocation instancingTexture() {
                return TextureMap.LOCATION_BLOCKS_TEXTURE;
            }
        };
        SuperByteBuffer shaft = SuperByteBufferCache.partial(AllPartialModels.SHAFT_HALF);
        Matrix4f near = new Matrix4f().translation(3, 4, 5);
        Matrix4f far = new Matrix4f().translation(57.3F, -12.9F, 41.7F);
        BiConsumer<Matrix4f, Consumer<PoseStack>> render = (view, renderer) -> {
            PoseStack pose = new PoseStack();
            pose.mulPose(view);
            InstancedModels.beginCarried(tile, view, BlockPos.ORIGIN);
            renderer.accept(pose);
            InstancedModels.end();
        };
        Consumer<PoseStack> still = pose -> {
            pose.translate(0.1F, 0.2F, 0.3F);
            shaft.light(0xF000F0).renderInto(pose, drawn);
        };

        render.accept(near, still);
        expectParts(models, 1, "a part drawn for the first time", failures);
        drawn.all.clear();
        render.accept(near, still);
        expectParts(models, -1, "a part that has not changed", failures);
        render.accept(far, still);
        expectParts(models, -1, "a part that stands still while the viewer moves", failures);
        if (!drawn.all.isEmpty()) {
            failures.add("a renderer still draws a part that the backend has taken");
        }
        render.accept(far, pose -> {
            pose.translate(0.11F, 0.2F, 0.3F);
            shaft.light(0xF000F0).renderInto(pose, drawn);
        });
        expectParts(models, 1, "a part that moved", failures);
        render.accept(far, pose -> {
            pose.translate(0.11F, 0.2F, 0.3F);
            shaft.light(0x500050).renderInto(pose, drawn);
        });
        expectParts(models, 1, "a part whose light changed", failures);
        render.accept(far, pose -> {});
        expectParts(models, 0, "a part that is no longer drawn", failures);

        // The second round takes each item's display transform from the cache.
        for (ItemStack stack : new ItemStack[] { new ItemStack(Items.IRON_INGOT), new ItemStack(Blocks.STONE) }) {
            IBakedModel model = Minecraft.getMinecraft().getRenderItem().getItemModelWithOverrides(stack, null, null);
            javax.vecmath.Matrix4f m = model.handlePerspective(ItemCameraTransforms.TransformType.FIXED).getRight();
            Matrix4f display = m == null ? new Matrix4f() : new Matrix4f(m.m00, m.m10, m.m20, m.m30, m.m01, m.m11,
                m.m21, m.m31, m.m02, m.m12, m.m22, m.m32, m.m03, m.m13, m.m23, m.m33);
            for (float x : new float[] { 0.25F, 0.5F }) {
                render.accept(near, pose -> {
                    pose.translate(x, 0, 0);
                    InstancedItems.record(stack, pose, 0xF000F0);
                });
                List<InstancedModels.Part> parts = models.take();
                Matrix4f expected = new Matrix4f().translation(x, 0, 0).mul(display).translate(-0.5F, -0.5F, -0.5F);
                if (parts == null || parts.size() != 1 || !parts.getFirst().transform().equals(expected, 1.0E-4F)) {
                    failures.add("a recorded " + stack.getItem().getRegistryName() + " sits at " + parts + ", not "
                        + expected);
                }
            }
        }
        InstancedModels.unregister(tile, models);
    }

    /** @param count how many parts the visual is handed, or -1 for none because nothing changed */
    private static void expectParts(InstancedModels models, int count, String what, List<String> failures) {
        List<InstancedModels.Part> parts = models.take();
        int handed = parts == null ? -1 : parts.size();
        if (handed != count) {
            failures.add(what + " hands the visual " + handed + " parts, not " + count);
        }
    }

    /** A drill and a fan turn the way their shaft does, whichever way they face. */
    private static void spinning(List<String> failures) {
        PoseStack pose = new PoseStack();
        pose.translate(3, 4, 5);
        for (EnumFacing facing : EnumFacing.values()) {
            DrillBlockEntity drill = new DrillBlockEntity() {

                @Override
                public IBlockState getBlockState() {
                    return AllBlocks.MECHANICAL_DRILL.getDefaultState()
                        .withProperty(DirectionalKineticBlock.FACING, facing);
                }

                @Override
                public float getSpeed() {
                    return 64;
                }
            };
            Vertices drawn = new Vertices();
            new DrillRenderer().render(drill, 0.5F, pose, type -> drawn, 0xF000F0, 0);
            Vertices expected = new Vertices();
            spun(AllPartialModels.DRILL_HEAD, facing.getAxis(),
                KineticBlockEntityRenderer.angle(drill, 0.5F, 64), facing, pose, expected);
            drawn.compare("a drill facing " + facing, expected, failures);
            Vertices listed = new Vertices();
            DrillRenderer.parts(drill, drill.getBlockState(), turned(pose, listed));
            listed.compare("the parts of a drill facing " + facing, drawn, failures);

            EncasedFanBlockEntity fan = new EncasedFanBlockEntity() {

                @Override
                public IBlockState getBlockState() {
                    return AllBlocks.ENCASED_FAN.getDefaultState()
                        .withProperty(DirectionalKineticBlock.FACING, facing);
                }

                @Override
                public float getSpeed() {
                    return 64;
                }
            };
            Vertices fanDrawn = new Vertices();
            new EncasedFanRenderer().render(fan, 0.5F, pose, type -> fanDrawn, 0xF000F0, 0);
            Vertices fanExpected = new Vertices();
            spun(AllPartialModels.SHAFT_HALF, facing.getAxis(),
                KineticBlockEntityRenderer.angle(fan, 0.5F, 64), facing.getOpposite(), pose, fanExpected);
            spun(AllPartialModels.ENCASED_FAN_INNER, facing.getAxis(),
                KineticBlockEntityRenderer.angle(0.5F, 320), facing.getOpposite(), pose, fanExpected);
            fanDrawn.compare("a fan facing " + facing, fanExpected, failures);
            Vertices fanListed = new Vertices();
            EncasedFanRenderer.parts(fan, fan.getBlockState(), turned(pose, fanListed));
            fanListed.compare("the parts of a fan facing " + facing, fanDrawn, failures);
        }
    }

    /** Draws the parts a visual is given at the angle its shader would hold them at. */
    private static KineticParts turned(PoseStack pose, VertexConsumer out) {
        return new KineticParts() {

            @Override
            public void turning(SuperByteBuffer model, EnumFacing.Axis axis, float speed, float offset) {
                float degrees = KineticBlockEntityRenderer.angle(0.5F, speed) + offset;
                model.rotateCentered((float) Math.toRadians(degrees), axis).light(0xF000F0).overlay(0)
                    .renderInto(pose, out);
            }

            @Override
            public void still(SuperByteBuffer model) {
                model.light(0xF000F0).overlay(0).renderInto(pose, out);
            }
        };
    }

    private static void spun(PartialModel model, EnumFacing.Axis axis, float degrees, EnumFacing facing,
                             PoseStack pose, VertexConsumer out) {
        pose.pushPose();
        pose.rotateAround(KineticBlockEntityRenderer.spin(axis, degrees).mul(aim(facing)), 0.5F, 0.5F, 0.5F);
        ModelBuffer.emit(model.get(), pose, out, 0xF000F0, 0);
        pose.popPose();
    }

    /** Turns south to the given way. */
    private static Quaternionf aim(EnumFacing facing) {
        return new Quaternionf().rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing)))
            .rotateX(AngleHelper.rad(AngleHelper.verticalAngle(facing)));
    }

    /** Position, colour, texture coordinates, overlay, light and normal of every vertex written. */
    static class Vertices implements VertexConsumer {

        final List<float[]> all = new ArrayList<>();

        private void compare(String what, Vertices expected, List<String> failures) {
            if (this.all.isEmpty() || this.all.size() != expected.all.size()) {
                failures.add(what + " has " + this.all.size() + " vertices, not " + expected.all.size());
                return;
            }
            for (int i = 0; i < this.all.size(); i++) {
                float[] vertex = this.all.get(i);
                float[] wanted = expected.all.get(i);
                for (int j = 0; j < vertex.length; j++) {
                    // A shade that lands on a whole number may be cut to either side of it.
                    if (Math.abs(vertex[j] - wanted[j]) > (j >= 3 && j < 7 ? 1 : 1.0E-4F)) {
                        failures.add(what + " writes vertex " + i + " as " + Arrays.toString(vertex) + ", not "
                            + Arrays.toString(wanted));
                        return;
                    }
                }
            }
        }

        private VertexConsumer put(int at, float... values) {
            System.arraycopy(values, 0, this.all.get(this.all.size() - 1), at, values.length);
            return this;
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.all.add(new float[14]);
            return this.put(0, x, y, z);
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this.put(3, red, green, blue, alpha);
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this.put(7, u, v);
        }

        @Override
        public VertexConsumer setOverlay(int packedOverlay) {
            return this.put(9, packedOverlay);
        }

        @Override
        public VertexConsumer setLight(int packedLight) {
            return this.put(10, packedLight);
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this.put(11, x, y, z);
        }
    }

    /** Winds the clock to its last tick, which is where a float has the least left for a fraction. */
    private static void clock(List<String> failures) {
        int last = 1_728_000 - 1;
        AnimationTickHolder.reset();
        for (int i = 0; i < last; i++) {
            AnimationTickHolder.tick();
        }

        float previous = -1;
        for (int step = 0; step < 64; step++) {
            float angle = KineticBlockEntityRenderer.angle(step / 64.0F, 1.0F);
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

    private static void waterWheelWood(List<String> failures) {
        WaterWheelBlockEntity wheel = new WaterWheelBlockEntity() {

            @Override
            public IBlockState getBlockState() {
                return AllBlocks.WATER_WHEEL.getDefaultState();
            }
        };
        List<float[][]> drawn = new ArrayList<>();
        for (BlockPlanks.EnumType wood : new BlockPlanks.EnumType[] { BlockPlanks.EnumType.SPRUCE,
            BlockPlanks.EnumType.JUNGLE }) {
            wheel.material = Blocks.PLANKS.getDefaultState().withProperty(BlockPlanks.VARIANT, wood);
            Vertices vertices = new Vertices();
            new WaterWheelRenderer().render(wheel, 0, new PoseStack(), type -> vertices, 0xF000F0, 0);
            drawn.add(vertices.all.toArray(new float[0][]));
        }
        if (drawn.getFirst().length == 0 || Arrays.deepEquals(drawn.getFirst(), drawn.getLast())) {
            failures.add("a jungle water wheel is drawn like a spruce one");
        }
    }

    private static void cuckooFigure(List<String> failures) {
        CuckooClockBlockEntity clock = new CuckooClockBlockEntity() {

            @Override
            public IBlockState getBlockState() {
                return AllBlocks.CUCKOO_CLOCK.getDefaultState();
            }
        };
        Vertices shut = new Vertices();
        new CuckooClockRenderer().render(clock, 0, new PoseStack(), type -> shut, 0xF000F0, 0);
        clock.animationType = CuckooClockBlockEntity.Animation.PIG;
        clock.animationProgress.startWithValue(32);
        Vertices open = new Vertices();
        new CuckooClockRenderer().render(clock, 0, new PoseStack(), type -> open, 0xF000F0, 0);
        if (shut.all.isEmpty() || open.all.size() <= shut.all.size()) {
            failures.add("an open cuckoo clock shows no figure");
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
            PromptClient.TOOLBOX_MENU.getKeyDescription(),
            PromptClient.TOOL_MENU.getKeyDescription(), PromptClient.ROTATE_MENU.getKeyDescription())) {
            named(key, I18n.format(key), failures);
        }

        String chance = I18n.format("prompt.recipe.processing.chance", 50);
        if (!chance.equals("50% Chance")) {
            failures.add("a formatted entry reads " + chance);
        }
    }

    private static void creativeTab(List<String> failures) {
        // Create gives these no item. Prompt keeps one for worlds that hold it, outside the tab.
        Set<Item> hidden = Stream.of(AllBlocks.ANDESITE_ENCASED_SHAFT, AllBlocks.BRASS_ENCASED_SHAFT,
                AllBlocks.ANDESITE_ENCASED_COGWHEEL, AllBlocks.BRASS_ENCASED_COGWHEEL,
                AllBlocks.ANDESITE_ENCASED_LARGE_COGWHEEL, AllBlocks.BRASS_ENCASED_LARGE_COGWHEEL,
                AllBlocks.GLASS_FLUID_PIPE, AllBlocks.ENCASED_FLUID_PIPE, AllBlocks.METAL_GIRDER_ENCASED_SHAFT,
                AllBlocks.STEAM_WHISTLE_EXTENSION, AllBlocks.COPYCAT_BASE)
            .map(entry -> Item.getItemFromBlock(entry.get()))
            .collect(Collectors.toSet());
        for (Item item : ForgeRegistries.ITEMS) {
            if (isOurs(item.getRegistryName().getNamespace()) && item.getCreativeTab() != Prompt.TAB
                && !(item instanceof SequencedAssemblyItem) && !hidden.contains(item)) {
                failures.add(item.getRegistryName() + " is not in Prompt's creative tab");
            }
        }
    }

    private static boolean isOurs(String namespace) {
        return Prompt.ID.equals(namespace);
    }

    private static void named(String key, String name, List<String> failures) {
        if (name.isEmpty() || name.equals(key) || name.endsWith(".name")) {
            failures.add("nothing is named under " + key);
        }
    }

    private static void german(List<String> failures) {
        LanguageManager languages = Minecraft.getMinecraft().getLanguageManager();
        String shaft = AllBlocks.SHAFT.get().getTranslationKey() + ".name";
        String english = I18n.format(shaft);
        language(languages, "de_de");
        String german = I18n.format(shaft);
        String number = PromptLang.number(1234.567D).string();
        language(languages, "en_us");
        if (!number.equals("1.234,57")) {
            failures.add("1234.567 is written " + number + " in German");
        }
        if (german.equals(english) || german.equals(shaft)) {
            failures.add("a shaft is called " + german + " in German");
        }
        if (!I18n.format(shaft).equals(english)) {
            failures.add("a shaft lost its English name when the language went back");
        }
    }

    /** What the text builder, the number format and the word wrap make of Create's own entries. */
    private static void text(List<String> failures) {
        MutableComponent stress = PromptLang.number(1024.0D).translate("generic.unit.stress")
            .style(TextFormatting.AQUA).space()
            .add(PromptLang.translate("gui.goggles.at_current_speed").color(0x5391E1)).component();
        same("a stress line", stress.getString(), "1,024su at current speed", failures);
        same("a stress line's colours", stress.getFormattedText().replace('\u00a7', '&'),
            "&b1,024&r&bsu&r&b &r&9at current speed&r", failures);
        same("a vanishing number", PromptLang.number(-1.0E-9D).string(), "0", failures);
        same("a nested builder",
            PromptLang.translate("generic.pitch", PromptLang.text("F").text("#")).string(),
            "Pitch: F#", failures);
        same("an entry with a lone percent sign",
            PromptLang.translate("gui.terrainzapper.pattern.chance25").string(), "25% Roll", failures);

        List<MutableComponent> goggles = new ArrayList<>();
        PromptLang.text("x").forGoggles(goggles, 1);
        same("a goggle line", goggles.get(0).getString(), "     x", failures);

        List<MutableComponent> wrapped = FontHelper.cutStringTextComponent(
            "Shows the _stress_ on a network, and _keeps lighting up what it said to light up even "
                + "past the end_ of a line", FontHelper.Palette.STANDARD_CREATE);
        StringBuilder lit = new StringBuilder();
        for (MutableComponent line : wrapped) {
            int width = Minecraft.getMinecraft().fontRenderer.getStringWidth(line.getString());
            if (width > FontHelper.MAX_WIDTH_PER_LINE) {
                failures.add("a wrapped line is " + width + " pixels wide");
            }
            for (ITextComponent part : line.getSiblings()) {
                if (((MutableComponent) part).style().rgb() == 0xF1DD79) {
                    lit.append(part.getUnformattedText());
                }
            }
        }
        if (wrapped.size() < 2) {
            failures.add("a long text was not wrapped");
        }
        same("what stands between underscores", lit.toString(),
            "stresskeeps lighting up what it said to light up even past the end", failures);
    }

    private static void same(String what, String actual, String expected, List<String> failures) {
        if (!actual.equals(expected)) {
            failures.add(what + " reads '" + actual + "', not '" + expected + "'");
        }
    }

    /** Every picture lies inside its sheet, and has something on it unless Create left it empty. */
    private static void regions(List<String> failures) {
        Map<ResourceLocation, BufferedImage> sheets = new HashMap<>();
        for (AllGuiTextures texture : AllGuiTextures.values()) {
            region(texture.name(), sheets.computeIfAbsent(texture.location, ClientBaseCheck::sheet),
                texture.getStartX(), texture.getStartY(), texture.getWidth(), texture.getHeight(), failures);
        }
        BufferedImage atlas = sheet(AllIcons.ICON_ATLAS);
        for (Field field : AllIcons.class.getFields()) {
            if (field.getType() == AllIcons.class) {
                AllIcons icon = (AllIcons) Fields.get(null, field);
                region(field.getName(), atlas, icon.iconX, icon.iconY, AllIcons.ICON_SIZE,
                    AllIcons.ICON_SIZE, failures);
            }
        }
    }

    private static void region(String name, BufferedImage sheet, int x, int y, int width, int height,
                               List<String> failures) {
        if (sheet == null) {
            failures.add(name + " has no texture");
            return;
        }
        if (x < 0 || y < 0 || x + width > sheet.getWidth() || y + height > sheet.getHeight()) {
            failures.add(name + " reaches outside its texture");
            return;
        }
        for (int i = 0; i < width * height; i++) {
            if (sheet.getRGB(x + i % width, y + i / width) >>> 24 != 0) {
                return;
            }
        }
        if (!BLANK.contains(name)) {
            failures.add(name + " is blank");
        }
    }

    @Nullable
    private static BufferedImage sheet(ResourceLocation location) {
        try (IResource resource = Minecraft.getMinecraft().getResourceManager().getResource(location)) {
            return ImageIO.read(resource.getInputStream());
        } catch (IOException e) {
            return null;
        }
    }

    /** Draws a screen into a buffer of its own, one pixel to a unit, and turns the wheel over it. */
    private static void screen(List<String> failures) {
        Minecraft mc = Minecraft.getMinecraft();
        GuiScreen opened = mc.currentScreen;
        TestScreen screen = new TestScreen();
        screen.setWorldAndResolution(mc, SCREEN_WIDTH, SCREEN_HEIGHT);
        if (screen.input.x != 100 || screen.input.y != 80) {
            failures.add("a window is not in the middle of its screen");
        }

        BufferedImage idle = draw(screen, 0, 0);
        BufferedImage hovering = draw(screen, 105, 85);
        BufferedImage onButton = draw(screen, 145, 85);
        BufferedImage widgets = sheet(AllGuiTextures.BUTTON.location);
        pictured("a button", idle, 140, 80, widgets, AllGuiTextures.BUTTON, 18, 1, failures);
        pictured("a button under the mouse", onButton, 140, 80, widgets, AllGuiTextures.BUTTON_HOVER, 10,
            1, failures);
        pictured("a green lamp", idle, 140, 72, widgets, AllGuiTextures.INDICATOR_GREEN, 18, 6, failures);
        int header = 0xFF000000 | AbstractSimiWidget.HEADER_RGB;
        if (count(idle, header) != 0 || count(hovering, header) == 0) {
            failures.add("a scroll input's tooltip does not follow the mouse, or its title is another colour");
        }
        if (count(onButton, 0xFFF1DD79) == 0) {
            failures.add("a button shows no tooltip");
        }

        wheel(screen, 105, 85, 1.0F);
        value(screen, "one notch", 1, failures);
        wheel(screen, 145, 85, 1.0F);
        value(screen, "a notch beside it", 1, failures);
        wheel(screen, 105, 85, -1.0F);
        wheel(screen, 105, 85, -1.0F);
        value(screen, "two notches back", 0, failures);
        for (int expected : new int[] { 10, 20, 24 }) {
            screen.input.scroll(new ScrollInput.StepContext(screen.input.getState(), true, true, false));
            value(screen, "a shifted notch", expected, failures);
        }

        screen.click(145, 85);
        if (screen.clicks != 1) {
            failures.add("a click on a button ran its callback " + screen.clicks + " times");
        }

        TestContainerScreen window = new TestContainerScreen(mc.player.inventoryContainer);
        window.setWorldAndResolution(mc, SCREEN_WIDTH, SCREEN_HEIGHT);
        wheel(window, 10, 10, 1.0F);
        if (window.input.getState() != 1 || count(draw(window, 10, 10), header) == 0) {
            failures.add("a scroll input on a window with slots does not scroll, or has no tooltip");
        }

        selection(failures);
        history(mc, screen, failures);
        mc.displayGuiScreen(opened);
    }

    /** Twenty options with the eleventh chosen leaves some out at both ends. */
    private static void selection(List<String> failures) {
        SelectionScrollInput input = new SelectionScrollInput(0, 0, 20, 20);
        input.forOptions(PromptLang.translatedOptions(null, IntStream.range(0, 20)
            .mapToObj(i -> "option" + i).toArray(String[]::new))).setState(11);
        input.mouseScrolled(1);
        List<String> lines = input.getToolTip().stream().map(Component::getString).toList();
        if (lines.size() != 19 || !lines.get(1).equals("> ...") || !lines.get(17).equals("> ...")
            || !lines.get(2).equals("> prompt.option3") || !lines.get(9).equals("-> prompt.option10")
            || !lines.get(18).equals("Scroll to Select")) {
            failures.add("a selection lists its options as " + lines);
        }
    }

    private static void history(Minecraft mc, TestScreen first, List<String> failures) {
        ScreenOpener.open(null, first);
        TestScreen second = new TestScreen();
        ScreenOpener.open(second);
        if (mc.currentScreen != second || !ScreenOpener.getScreenHistory().equals(List.of(first))) {
            failures.add("the screen before last is not remembered");
        }
        ScreenOpener.openPreviousScreen();
        if (mc.currentScreen != first || !ScreenOpener.getScreenHistory().isEmpty()) {
            failures.add("going back does not open the screen before");
        }
    }

    private static void value(TestScreen screen, String after, int expected, List<String> failures) {
        if (screen.input.getState() != expected || screen.called != expected
            || !screen.label.text.getString().equals("#" + expected)) {
            failures.add("after " + after + " the input is at " + screen.input.getState() + ", told "
                + screen.called + " and shows " + screen.label.text.getString() + ", not " + expected);
        }
    }

    /** Hands the screen a wheel event the way the game does, through LWJGL's current event. */
    private static void wheel(GuiScreen screen, int x, int y, float notches) {
        Minecraft mc = Minecraft.getMinecraft();
        Field current = Index.get().declaredField(Mouse.class, "current");
        Object before = Index.get().get(null, current);
        Index.get().set(null, current, new WindowBridge.MouseEvent(0, false,
            (x + 0.5F) * mc.displayWidth / SCREEN_WIDTH, (y + 0.5F) * mc.displayHeight / SCREEN_HEIGHT,
            0.0F, 0.0F, notches, 0L));
        try {
            screen.handleMouseInput();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            Index.get().set(null, current, before);
        }
    }

    private static BufferedImage draw(GuiScreen screen, int mouseX, int mouseY) {
        Framebuffer target = new Framebuffer(SCREEN_WIDTH, SCREEN_HEIGHT, true);
        target.bindFramebuffer(true);
        GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0D, SCREEN_WIDTH, SCREEN_HEIGHT, 0.0D, 1000.0D, 3000.0D);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.translate(0.0F, 0.0F, -2000.0F);
        GlStateManager.disableLighting();
        GlStateManager.disableFog();
        GlStateManager.enableTexture2D();
        GlStateManager.enableAlpha();
        try {
            screen.drawScreen(mouseX, mouseY, 0.0F);
            return ScreenShotHelper.createScreenshot(SCREEN_WIDTH, SCREEN_HEIGHT, target);
        } finally {
            GlStateManager.matrixMode(GL11.GL_PROJECTION);
            GlStateManager.popMatrix();
            GlStateManager.matrixMode(GL11.GL_MODELVIEW);
            GlStateManager.popMatrix();
            GlStateManager.disableLighting();
            target.deleteFramebuffer();
            Minecraft.getMinecraft().getFramebuffer().bindFramebuffer(true);
        }
    }

    /** Compares the picture's first rows, which nothing is drawn over. */
    private static void pictured(String what, BufferedImage drawn, int x, int y, BufferedImage sheet,
                                 AllGuiTextures texture, int width, int height, List<String> failures) {
        for (int i = 0; i < width * height; i++) {
            int expected = sheet.getRGB(texture.getStartX() + i % width, texture.getStartY() + i / width);
            int actual = drawn.getRGB(x + i % width, y + i / width) | 0xFF000000;
            if (expected >>> 24 == 0xFF && actual != expected) {
                failures.add(what + " is drawn " + Integer.toHexString(actual) + " at " + i % width + ", "
                    + i / width + ", not " + Integer.toHexString(expected));
                return;
            }
        }
    }

    private static int count(BufferedImage image, int color) {
        int found = 0;
        for (int i = 0; i < image.getWidth() * image.getHeight(); i++) {
            int pixel = image.getRGB(i % image.getWidth(), i / image.getWidth()) | 0xFF000000;
            found += pixel == color ? 1 : 0;
        }
        return found;
    }

    /** One of every widget. The input counts to 24 and jumps by ten. */
    private static final class TestScreen extends AbstractSimiScreen {

        private ScrollInput input;

        private Label label;

        private int called;

        private int clicks;

        @Override
        public void initGui() {
            this.setWindowSize(120, 80);
            super.initGui();
            this.label = this.addButton(new Label(this.guiLeft + 4, this.guiTop + 4, Component.empty()));
            this.input = this.addButton(new ScrollInput(this.guiLeft, this.guiTop, 30, 18)
                .withRange(0, 25).withShiftStep(10).calling(value -> this.called = value)
                .format(value -> Component.literal("#" + value)).writingTo(this.label).setState(0));

            IconButton button = this.addButton(
                new IconButton(this.guiLeft + 40, this.guiTop, AllIcons.I_CONFIRM));
            button.withCallback(() -> this.clicks++);
            button.setToolTip(Component.literal("Confirm").withStyle(style -> style.withColor(0xF1DD79)));
            this.addButton(new Indicator(this.guiLeft + 40, this.guiTop - 8)).state =
                Indicator.State.GREEN;
        }

        @Override
        protected void renderWindow(int mouseX, int mouseY, float partialTicks) {
            AllGuiTextures.BRASS_FRAME_TL.render(this.guiLeft, this.guiTop);
        }

        private void click(int mouseX, int mouseY) {
            try {
                this.mouseClicked(mouseX, mouseY, 0);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    private static final class TestContainerScreen extends AbstractSimiContainerScreen<Container> {

        private ScrollInput input;

        private TestContainerScreen(Container menu) {
            super(menu);
        }

        @Override
        public void initGui() {
            super.initGui();
            this.input = this.addButton(new ScrollInput(0, 0, 20, 20));
            this.input.withRange(0, 5).setState(0);
        }

        @Override
        protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
            this.renderPlayerInventory(this.guiLeft, this.guiTop);
        }
    }

    /** Reloads the two language listeners alone, since a full reload bakes every model again. */
    private static void language(LanguageManager languages, String code) {
        IResourceManager resources = Minecraft.getMinecraft().getResourceManager();
        languages.setCurrentLanguage(languages.getLanguage(code));
        languages.onResourceManagerReload(resources);
        new PromptLangLoader().onResourceManagerReload(resources);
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
            VertexConsumer solid = BlockEntityRenderers.buffers().getBuffer(PromptRenderTypes.BLOCK_CUTOUT_LIT);
            for (int i = 0; i < 4; i++) {
                solid.addVertex(0.0F, 0.0F, 0.0F);
            }
        }
    }
}
