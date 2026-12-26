/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import java.util.function.BooleanSupplier;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/** What lets a redstone link or display link be wired to gauge panels. */
public class FactoryPanelSupportBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<FactoryPanelSupportBehaviour> TYPE = new BehaviourType<>();

    private final List<FactoryPanelPosition> linkedPanels = new ArrayList<>();

    private final BooleanSupplier output;

    private final BooleanSupplier powered;

    private final Runnable onNotify;

    private boolean changed;

    /**
     * @param output  whether the link feeds the panel, rather than the panel feeding it
     * @param powered whether an output link is asking the panel to stop
     */
    public FactoryPanelSupportBehaviour(SmartBlockEntity blockEntity, BooleanSupplier output,
                                        BooleanSupplier powered, Runnable onNotify) {
        super(blockEntity);
        this.output = output;
        this.powered = powered;
        this.onNotify = onNotify;
    }

    public static @Nullable FactoryPanelSupportBehaviour at(World world, BlockPos pos) {
        return world.isBlockLoaded(pos) ? BlockEntityBehaviour.get(world, pos, TYPE) : null;
    }

    public boolean isOutput() {
        return this.output.getAsBoolean();
    }

    public boolean shouldPanelBePowered() {
        return this.isOutput() && this.powered.getAsBoolean();
    }

    public void notifyLink() {
        this.onNotify.run();
    }

    public List<FactoryPanelPosition> getLinkedPanels() {
        return this.linkedPanels;
    }

    public void connect(FactoryPanelPosition panel) {
        if (!this.linkedPanels.contains(panel)) {
            this.linkedPanels.add(panel);
            this.changed = true;
        }
    }

    public void disconnect(FactoryPanelPosition panel) {
        this.changed |= this.linkedPanels.remove(panel);
    }

    public void notifyPanels() {
        if (this.getWorld() == null || this.getWorld().isRemote) {
            return;
        }
        for (Iterator<FactoryPanelPosition> iterator = this.linkedPanels.iterator();
             iterator.hasNext();) {
            FactoryPanelPosition position = iterator.next();
            if (!this.getWorld().isBlockLoaded(position.pos())) {
                continue;
            }
            FactoryPanelBehaviour panel = FactoryPanelBehaviour.at(this.getWorld(), position);
            if (panel == null) {
                iterator.remove();
                this.changed = true;
                continue;
            }
            panel.checkForRedstoneInput();
        }
    }

    /** Whether any wired panel has its amount in stock, or null while one of them is unloaded. */
    public @Nullable Boolean anyPanelSatisfied() {
        for (FactoryPanelPosition position : this.linkedPanels) {
            if (!this.getWorld().isBlockLoaded(position.pos())) {
                return null;
            }
            FactoryPanelBehaviour panel = FactoryPanelBehaviour.at(this.getWorld(), position);
            if (panel != null && panel.satisfied && panel.getAmount() != 0) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void tick() {
        if (!this.changed || this.getWorld().isRemote) {
            return;
        }
        this.changed = false;
        if (!this.isOutput()) {
            this.notifyLink();
        }
        this.blockEntity.markDirty();
    }

    @Override
    public void destroy() {
        for (FactoryPanelPosition position : this.linkedPanels) {
            FactoryPanelBehaviour panel = FactoryPanelBehaviour.at(this.getWorld(), position);
            if (panel != null) {
                panel.forgetLink(this.getPos());
            }
        }
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        NBTTagList list = new NBTTagList();
        this.linkedPanels.forEach(position -> list.appendTag(position.write()));
        tag.setTag("LinkedGauges", list);
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        this.linkedPanels.clear();
        NBTTagList list = tag.getTagList("LinkedGauges", 10);
        for (int index = 0; index < list.tagCount(); index++) {
            this.linkedPanels.add(FactoryPanelPosition.read(list.getCompoundTagAt(index)));
        }
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }
}
