/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.factoryBoard;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packager.repackager.RepackagerBlockEntity;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/** A factory gauge, which holds up to four independent panels. */
public class FactoryPanelBlockEntity extends SmartBlockEntity {

    private Map<PanelSlot, FactoryPanelBehaviour> panels;

    /** Whether the gauge sits on a packager, which makes its panels restock that packager. */
    public boolean restocker;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.FACTORY_GAUGE);
        this.panels = new EnumMap<>(PanelSlot.class);
        for (PanelSlot slot : PanelSlot.values()) {
            FactoryPanelBehaviour panel = new FactoryPanelBehaviour(this, slot);
            this.panels.put(slot, panel);
            behaviours.add(panel);
        }
    }

    public FactoryPanelBehaviour getPanel(PanelSlot slot) {
        return this.panels.get(slot);
    }

    public int activePanels() {
        int count = 0;
        for (FactoryPanelBehaviour panel : this.panels.values()) {
            count += panel.active ? 1 : 0;
        }
        return count;
    }

    public boolean addPanel(PanelSlot slot, UUID network) {
        FactoryPanelBehaviour panel = this.panels.get(slot);
        if (panel.active) {
            return false;
        }
        panel.active = true;
        panel.network = network == null ? UUID.randomUUID() : network;
        this.notifyUpdate();
        return true;
    }

    public boolean removePanel(PanelSlot slot) {
        FactoryPanelBehaviour panel = this.panels.get(slot);
        if (!panel.active) {
            return false;
        }
        panel.disable();
        this.notifyUpdate();
        return true;
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.world.isRemote) {
            return;
        }
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof FactoryPanelBlock)) {
            return;
        }
        if (this.activePanels() == 0) {
            this.world.setBlockState(this.pos, Blocks.AIR.getDefaultState());
            return;
        }
        boolean onPackager = this.packagerBehind() != null;
        if (this.restocker != onPackager) {
            this.restocker = onPackager;
            this.notifyUpdate();
        }
    }

    private PackagerBlockEntity packagerBehind() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof FactoryPanelBlock)) {
            return null;
        }
        BlockPos behind = this.pos.offset(state.getValue(FactoryPanelBlock.FACING));
        TileEntity blockEntity =
            this.world.isBlockLoaded(behind) ? this.world.getTileEntity(behind) : null;
        return blockEntity instanceof PackagerBlockEntity packager
            && !(packager instanceof RepackagerBlockEntity) ? packager : null;
    }

    public PackagerBlockEntity getRestockedPackager() {
        return this.restocker ? this.packagerBehind() : null;
    }

    /** Breaking the block drops one gauge, so the panels past the first are dropped here. */
    @Override
    public void destroy() {
        int extra = this.activePanels() - 1;
        super.destroy();
        if (extra > 0) {
            Block.spawnAsEntity(this.world, this.pos,
                new ItemStack(AllBlocks.FACTORY_GAUGE.asItem(), extra));
        }
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        // Arrows run up to a connection's length away
        return new AxisAlignedBB(this.pos).grow(16);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean("Restocker", this.restocker);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.restocker = tag.getBoolean("Restocker");
        // A gauge from before the four panels kept its one item at the root
        if (!clientPacket && tag.hasKey("Filter")) {
            FactoryPanelBehaviour panel = this.panels.get(PanelSlot.BOTTOM_LEFT);
            panel.active = true;
            panel.network = tag.getUniqueId("Freq");
            panel.setFilterSilently(new ItemStack(tag.getCompoundTag("Filter")),
                Math.max(1, tag.getInteger("FilterAmount")));
        }
    }
}
