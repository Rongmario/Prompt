/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import dev.engine_room.flywheel.api.visual.EntityVisual;
import dev.engine_room.flywheel.api.visualization.EntityVisualizer;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelChicken;
import net.minecraft.client.model.ModelCreeper;
import net.minecraft.client.model.ModelIronGolem;
import net.minecraft.client.model.ModelQuadruped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.ModelSnowMan;
import net.minecraft.client.model.ModelSpider;
import net.minecraft.client.model.ModelVillager;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntityPolarBear;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityWitch;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.PartialModel;
import zone.rong.prompt.content.contraptions.actors.seat.SeatEntity;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlock;
import zone.rong.prompt.content.trains.entity.CarriageContraption;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;

/** A conductor's hat for whoever can drive a train, and a shopkeeper's hat for whoever minds a stock ticker. */
@SideOnly(Side.CLIENT)
public final class HatLayer implements LayerRenderer<EntityLivingBase> {

    private final ModelRenderer head;
    private final ModelBase model;

    private HatLayer(ModelBase model, ModelRenderer head) {
        this.model = model;
        this.head = head;
    }

    /** Those who were in a hat at the last tick. */
    private static final Set<Entity> HATTED = Collections.newSetFromMap(new WeakHashMap<>());

    /** Gives the layer to players and to every other renderer whose model's head is known. */
    public static void registerOnAll() {
        RenderManager manager = Minecraft.getMinecraft().getRenderManager();
        manager.getSkinMap().values().forEach(HatLayer::register);
        manager.entityRenderMap.forEach((type, renderer) -> {
            if (renderer instanceof RenderLivingBase<?> living && register(living)) {
                leaveHattedToVanilla(type);
            }
        });
    }

    /** Instancing draws no layers, so a mob is built anew as it puts a hat on or takes it off. */
    public static void tick() {
        World world = Minecraft.getMinecraft().world;
        VisualizationManager visuals = world == null ? null : VisualizationManager.get(world);
        if (visuals == null) {
            return;
        }
        for (Entity entity : world.loadedEntityList) {
            if (entity instanceof EntityLivingBase living
                && (hatFor(living) != null ? HATTED.add(entity) : HATTED.remove(entity))) {
                visuals.entities().queueRemove(entity);
                visuals.entities().queueAdd(entity);
            }
        }
    }

    private static <T extends Entity> void leaveHattedToVanilla(Class<T> type) {
        EntityVisualizer<? super T> instanced = VisualizerRegistry.getEntityVisualizer(type);
        if (instanced == null) {
            return;
        }
        VisualizerRegistry.setEntityVisualizer(type, new EntityVisualizer<T>() {
            @Override
            public EntityVisual<? super T> createVisual(VisualizationContext context, T entity, float partialTick) {
                return isHatted(entity) ? null : instanced.createVisual(context, entity, partialTick);
            }

            @Override
            public boolean skipVanillaRender(T entity) {
                return !isHatted(entity) && instanced.skipVanillaRender(entity);
            }
        });
    }

    private static boolean isHatted(Entity entity) {
        return entity instanceof EntityLivingBase living && hatFor(living) != null;
    }

    private static boolean register(RenderLivingBase<?> renderer) {
        ModelBase model = renderer.getMainModel();
        ModelRenderer head = switch (model) {
            case ModelBiped biped -> biped.bipedHead;
            case ModelQuadruped quadruped -> quadruped.head;
            case ModelVillager villager -> villager.villagerHead;
            case ModelCreeper creeper -> creeper.head;
            case ModelChicken chicken -> chicken.head;
            case ModelSpider spider -> spider.spiderHead;
            case ModelIronGolem golem -> golem.ironGolemHead;
            case ModelSnowMan snowman -> snowman.head;
            default -> null;
        };
        if (head == null) {
            return false;
        }
        renderer.addLayer(new HatLayer(model, head));
        return true;
    }

    @Override
    public void doRenderLayer(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks,
                              float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        // Only a humanoid or villager is sure to be placed right while young.
        boolean young = entity.isChild() && !(this.model instanceof ModelVillager);
        if (young && !(this.model instanceof ModelBiped) || entity.isInvisible() || this.head.cubeList.isEmpty()) {
            return;
        }
        PartialModel hat = hatFor(entity);
        if (hat == null) {
            return;
        }

        // How far Create moves each mob's hat from the top of its head, in pixels, and how it sizes it.
        float x = 0;
        float y = 0;
        float z = 0;
        float size = 1;
        switch (entity) {
            case EntityPig pig -> {
                y = 3;
                z = -4;
            }
            case EntityCow cow -> {
                y = 3;
                z = -3;
                size = 0.87F;
            }
            case EntitySheep sheep -> {
                y = 0.4F;
                z = -1;
                size = 0.87F;
            }
            case EntityChicken chicken -> z = -0.25F;
            case EntitySpider spider -> {
                y = 2;
                z = -3.5F;
            }
            case EntityIronGolem golem -> {
                y = -2;
                z = -1.5F;
            }
            case EntitySnowman snowman -> {
                y = -0.2F;
                size = 0.82F;
            }
            case EntityWitch witch -> y = -1.8F;
            case EntityPolarBear bear -> y = 3;
            default -> {}
        }
        ModelBox box = this.head.cubeList.getFirst();

        GlStateManager.pushMatrix();
        if (entity.isSneaking()) {
            GlStateManager.translate(0.0F, 0.2F, 0.0F);
        }
        if (young) {
            GlStateManager.scale(0.75F, 0.75F, 0.75F);
            GlStateManager.translate(0.0F, 16 * scale, 0.0F);
        }
        this.head.postRender(scale);
        GlStateManager.translate(x / 16, (box.posY1 - box.posY2 + y) / 16, z / 16);
        float width = Math.max(box.posX2 - box.posX1, box.posZ2 - box.posZ1) / 8 * size;
        GlStateManager.scale(width, -width, -width);
        GlStateManager.translate(0.0F, -2.25F / 16, 0.0F);
        GlStateManager.rotate(-8.5F, 1.0F, 0.0F, 0.0F);
        CustomItemRenderer.quads(hat.get());
        GlStateManager.popMatrix();
    }

    private static PartialModel hatFor(EntityLivingBase entity) {
        if (!entity.getItemStackFromSlot(EntityEquipmentSlot.HEAD).isEmpty()) {
            return null;
        }
        Entity mount = entity.getRidingEntity();
        if (mount instanceof CarriageContraptionEntity carriage) {
            if ((entity instanceof EntityPlayer || carriage.hasSchedule())
                && carriage.getContraption() instanceof CarriageContraption contraption) {
                BlockPos seat = contraption.getSeatOf(entity.getUniqueID());
                if (seat != null && contraption.getConductorSides(seat) != 0) {
                    return AllPartialModels.TRAIN_HAT;
                }
            }
        } else if (mount instanceof SeatEntity) {
            // A keeper between two tickers belongs to neither.
            int tickers = 0;
            for (EnumFacing side : EnumFacing.HORIZONTALS) {
                for (int up = 0; up < 2; up++) {
                    BlockPos pos = mount.getPosition().offset(side).up(up);
                    if (entity.world.getBlockState(pos).getBlock() instanceof StockTickerBlock) {
                        tickers++;
                    }
                }
            }
            if (tickers == 1) {
                return AllPartialModels.LOGISTICS_HAT;
            }
        }
        return null;
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
