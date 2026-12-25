/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.api.behaviour;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * What a block does while it is riding a contraption: the drill that breaks what it reaches, the
 * harvester that cuts what it passes over, the deployer that clicks it.
 *
 * <p>A block with no behaviour registered is carried along and nothing more. The behaviour is one
 * shared instance per block, so all of its state lives in the {@link MovementContext} it is handed.
 *
 * <p>Create's registry is a datapack registry with tag providers. Nothing here has tags, so this is
 * a plain map and a vanilla block is registered by name.
 */
public interface MovementBehaviour {

    Map<Block, MovementBehaviour> REGISTRY = new HashMap<>();

    static void register(Block block, MovementBehaviour behaviour) {
        if (REGISTRY.putIfAbsent(block, behaviour) != null) {
            throw new IllegalStateException("Duplicate movement behaviour for " + block);
        }
    }

    static @Nullable MovementBehaviour get(IBlockState state) {
        return REGISTRY.get(state.getBlock());
    }

    /**
     * Whether the actor runs at all this tick. A drill pointing backwards along the structure's
     * travel is inactive, so a contraption can be reversed out of a hole it dug.
     */
    default boolean isActive(MovementContext context) {
        return !context.disabled;
    }

    default void tick(MovementContext context) {}

    default void startMoving(MovementContext context) {}

    /** The actor's active area has reached a new block. */
    default void visitNewPosition(MovementContext context, BlockPos pos) {}

    /**
     * Where the actor acts, relative to its own block's centre. A drill reaches past its own face.
     */
    default Vec3d getActiveAreaOffset(MovementContext context) {
        return Vec3d.ZERO;
    }

    /**
     * The item that names this actor when a player switches its kind off, or null for an actor that
     * always runs.
     */
    default @Nullable ItemStack canBeDisabledVia(MovementContext context) {
        return new ItemStack(context.state.getBlock());
    }

    default void onDisabledByControls(MovementContext context) {
        this.cancelStall(context);
    }

    /** Still ticked while disabled, for a behaviour that has to clean up after itself. */
    default boolean mustTickWhileDisabled() {
        return false;
    }

    /**
     * Into the contraption's own inventories first, and into the world only once those are full.
     */
    default void collectOrDropItem(MovementContext context, ItemStack stack) {
        if (stack.isEmpty() || context.position == null) {
            return;
        }

        ItemStack remainder = !KineticsConfig.MOVE_ITEMS_TO_STORAGE ? stack
            : ItemHandlerHelper.insertItemStacked(context.contraption.getStorage().getItems(), stack, false);
        if (remainder.isEmpty()) {
            return;
        }
        stack = remainder;

        Vec3d pos = context.position;
        EntityItem item = new EntityItem(context.world, pos.x, pos.y, pos.z, stack);
        Vec3d motion = context.motion.add(0, 0.5D, 0)
            .scale(context.world.rand.nextFloat() * 0.3F);
        item.motionX = motion.x;
        item.motionY = motion.y;
        item.motionZ = motion.z;
        context.world.spawnEntity(item);
    }

    /**
     * Collects a block's drops into the actor and plays its break effect, without touching the
     * block itself. What replaces it is the caller's choice: air for a drill, a stub for a
     * harvester.
     */
    default void collectDrops(MovementContext context, BlockPos pos, IBlockState state) {
        NonNullList<ItemStack> drops = NonNullList.create();
        state.getBlock().getDrops(drops, context.world, pos, state, 0);
        context.world.playEvent(2001, pos, Block.getStateId(state));
        for (ItemStack drop : drops) {
            this.collectOrDropItem(context, drop);
        }
    }

    default void onSpeedChanged(MovementContext context, Vec3d oldMotion, Vec3d motion) {}

    default void stopMoving(MovementContext context) {}

    /** Lets the structure move again, and undoes whatever the stall was for. */
    default void cancelStall(MovementContext context) {
        context.stall = false;
    }

    /** Called just before the context is written, for state only the behaviour can produce. */
    default void writeExtraData(MovementContext context) {}

    /** Whether {@link #renderInContraption} draws the actor instead of its block entity renderer. */
    default boolean disableBlockEntityRendering() {
        return false;
    }

    /** The pose already sits at the block's own corner inside the structure. */
    @SideOnly(Side.CLIENT)
    default void renderInContraption(MovementContext context, ContraptionWorld renderWorld,
                                     PoseStack pose, MultiBufferSource buffer, float partialTick,
                                     int packedLight) {}
}
