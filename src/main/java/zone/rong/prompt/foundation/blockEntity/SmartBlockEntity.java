/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.blockentity.BlockEntityHooks;
import zone.rong.prompt.backport.render.BlockEntityRenderer;
import zone.rong.prompt.backport.render.BlockEntityRenderers;
import zone.rong.prompt.compat.computercraft.ComputerLink;
import zone.rong.prompt.foundation.advancement.AdvancementBehaviour;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * The base of nearly every block entity here.
 *
 * <p>Three things it adds. Behaviours, which are composed in the constructor and get their own
 * tick and their own share of the NBT. A lazy tick, every ten ticks by default, for work that does
 * not need to happen every tick. And a {@code clientPacket} flag on read and write, so the network
 * form can be smaller than the saved form.
 *
 * <p>An array map rather than a hash map, because a block entity has two or three behaviours and
 * the keys are compared by identity.
 */
public abstract class SmartBlockEntity extends SyncedBlockEntity implements ITickable, BlockEntityHooks {

    private final Map<BehaviourType<?>, BlockEntityBehaviour> behaviours = new Reference2ObjectArrayMap<>();

    private boolean initialized;
    private boolean firstNbtRead = true;
    private boolean chunkUnloaded;

    public final ComputerLink computer = new ComputerLink();

    protected int lazyTickRate;
    protected int lazyTickCounter;

    protected SmartBlockEntity() {
        this.setLazyTickRate(10);

        List<BlockEntityBehaviour> list = new ArrayList<>();
        this.addBehaviours(list);
        list.forEach(behaviour -> this.behaviours.put(behaviour.getType(), behaviour));
    }

    public abstract void addBehaviours(List<BlockEntityBehaviour> behaviours);

    /**
     * Behaviours whose construction depends on this block entity's own NBT. Added just before that
     * NBT is read.
     */
    public void addBehavioursDeferred(List<BlockEntityBehaviour> behaviours) {}

    public void initialize() {
        this.forEachBehaviour(BlockEntityBehaviour::initialize);
        this.lazyTick();
    }

    public void tick() {
        if (!this.initialized && this.hasWorld()) {
            this.initialize();
            this.initialized = true;
        }

        if (this.lazyTickCounter-- <= 0) {
            this.lazyTickCounter = this.lazyTickRate;
            this.lazyTick();
        }

        this.forEachBehaviour(BlockEntityBehaviour::tick);
    }

    public void lazyTick() {}

    public IBlockState getBlockState() {
        return this.world.getBlockState(this.pos);
    }

    @Override
    public final void update() {
        this.tick();
    }

    /**
     * Hook this rather than {@code readFromNBT}, so the client and disk paths stay distinguishable.
     */
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        if (this.firstNbtRead) {
            this.firstNbtRead = false;
            List<BlockEntityBehaviour> list = new ArrayList<>();
            this.addBehavioursDeferred(list);
            list.forEach(behaviour -> this.behaviours.put(behaviour.getType(), behaviour));
        }
        super.readFromNBT(tag);
        this.forEachBehaviour(behaviour -> behaviour.read(tag, clientPacket));
        if (clientPacket) {
            this.computer.read(tag);
        }
    }

    /** Writes what a printed copy may take over. Nothing that holds items for free belongs here. */
    public void writeSafe(NBTTagCompound tag) {
        this.forEachBehaviour(behaviour -> behaviour.writeSafe(tag));
    }

    /**
     * Hook this rather than {@code writeToNBT}.
     */
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagCompound result = super.writeToNBT(tag);
        this.forEachBehaviour(behaviour -> behaviour.write(result, clientPacket));
        if (clientPacket) {
            this.computer.write(result);
        }
        return result;
    }

    @Override
    public final void readFromNBT(NBTTagCompound tag) {
        this.read(tag, false);
    }

    @Override
    public final NBTTagCompound writeToNBT(NBTTagCompound tag) {
        return this.write(tag, false);
    }

    @Override
    public final void readClient(NBTTagCompound tag) {
        this.read(tag, true);
    }

    @Override
    public final NBTTagCompound writeClient(NBTTagCompound tag) {
        return this.write(tag, true);
    }

    /** Lets whoever placed this block earn these through what it does. */
    /** 1.12.2 asks the block entity how far it is drawn, and its renderer knows. */
    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        BlockEntityRenderer<SmartBlockEntity> renderer = BlockEntityRenderers.rendererFor(this);
        if (renderer == null) {
            return super.getMaxRenderDistanceSquared();
        }
        double distance = renderer.getViewDistance();
        return distance * distance;
    }

    public void registerAwardables(List<BlockEntityBehaviour> behaviours, AllAdvancements... advancements) {
        for (BlockEntityBehaviour behaviour : behaviours) {
            if (behaviour instanceof AdvancementBehaviour awarding) {
                awarding.add(advancements);
                return;
            }
        }
        behaviours.add(new AdvancementBehaviour(this, advancements));
    }

    public void award(AllAdvancements advancement) {
        AdvancementBehaviour behaviour = this.getBehaviour(AdvancementBehaviour.TYPE);
        if (behaviour != null) {
            behaviour.awardPlayer(advancement);
        }
    }

    public void awardIfNear(AllAdvancements advancement, int range) {
        AdvancementBehaviour behaviour = this.getBehaviour(AdvancementBehaviour.TYPE);
        if (behaviour != null) {
            behaviour.awardPlayerIfNear(advancement, range);
        }
    }

    @Override
    public void onChunkUnload() {
        this.chunkUnloaded = true;
        super.onChunkUnload();
        this.unload();
    }

    /**
     * 1.12.2 calls this when the block goes and {@link #onChunkUnload()} when its chunk does.
     */
    @Override
    public final void invalidate() {
        super.invalidate();
        if (!this.chunkUnloaded) {
            this.remove();
            this.unload();
        }
    }

    /**
     * The block is gone or its chunk was unloaded. Where anything held outside the world lets go.
     */
    public void unload() {
        this.forEachBehaviour(BlockEntityBehaviour::unload);
    }

    /**
     * The block is gone or was picked up by a contraption. Where kinetics detach.
     */
    public void remove() {}

    /**
     * The block was broken. Where contents drop.
     */
    @Override
    public void destroy() {
        this.forEachBehaviour(BlockEntityBehaviour::destroy);
    }

    /**
     * Forge throws a modded block entity away on any state change unless it says otherwise, which
     * would lose a component's speed, source and network every time a clutch or a gearshift flips
     * its powered state. Only a different block warrants a new block entity.
     *
     * <p>Forge asks once the new state is in place, so a block that kept its entity is told here.
     */
    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        if (oldState.getBlock() != newState.getBlock()) {
            return true;
        }
        if (oldState != newState) {
            this.onBlockChanged(oldState);
        }
        return false;
    }

    public void onBlockChanged(IBlockState oldState) {
        this.forEachBehaviour(behaviour -> behaviour.onBlockChanged(oldState));
    }

    @Override
    public void onNeighborChanged(BlockPos neighborPos) {
        this.forEachBehaviour(behaviour -> behaviour.onNeighborChanged(neighborPos));
    }

    @SuppressWarnings("unchecked")
    public <T extends BlockEntityBehaviour> T getBehaviour(BehaviourType<T> type) {
        return (T) this.behaviours.get(type);
    }

    public void forEachBehaviour(Consumer<BlockEntityBehaviour> action) {
        this.getAllBehaviours().forEach(action);
    }

    public Collection<BlockEntityBehaviour> getAllBehaviours() {
        return this.behaviours.values();
    }

    public void attachBehaviourLate(BlockEntityBehaviour behaviour) {
        this.behaviours.put(behaviour.getType(), behaviour);
        behaviour.blockEntity = this;
        behaviour.initialize();
    }

    public void removeBehaviour(BehaviourType<?> type) {
        BlockEntityBehaviour removed = this.behaviours.remove(type);
        if (removed != null) {
            removed.unload();
        }
    }

    public void setLazyTickRate(int rate) {
        this.lazyTickRate = rate;
        this.lazyTickCounter = rate;
    }

    public boolean isChunkUnloaded() {
        return this.chunkUnloaded;
    }

    public void refreshBlockState() {
        // 1.12.2 block entities do not cache their state, so there is nothing to refresh. Present
        // so ported call sites read unchanged.
    }
}
