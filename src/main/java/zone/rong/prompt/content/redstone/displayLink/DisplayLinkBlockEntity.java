/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.content.contraptions.TransformableBlockEntity;
import zone.rong.prompt.content.contraptions.StructureTransform;
import net.minecraft.tileentity.TileEntity;
import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelSupportBehaviour;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.backport.animation.LerpedFloat.Chaser;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayLinkContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplaySource;
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTarget;

/**
 * The link's own end: which source it reads, which target it writes to, and the bulb that pulses
 * on every transfer.
 *
 * <p>Create picks the source and the target in a screen, with the target chosen by clicking it
 * while holding the link. Here the source is the block behind the link, the target is the first
 * one it finds in front, and clicking cycles through the sources that fit.
 */
public class DisplayLinkBlockEntity extends SmartBlockEntity
    implements LinkBulb, TransformableBlockEntity {

    private final LerpedFloat glow = LerpedFloat.linear().startWithValue(0);

    private DisplaySource activeSource;

    private NBTTagCompound sourceConfig = new NBTTagCompound();

    private BlockPos targetOffset = BlockPos.ORIGIN;

    private int targetLine;

    private int refreshTicks;

    private boolean sendPulse;

    public FactoryPanelSupportBehaviour panelSupport;

    public DisplayLinkBlockEntity() {
        this.glow.chase(0, 0.5F, Chaser.EXP);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours, AllAdvancements.DISPLAY_LINK, AllAdvancements.DISPLAY_BOARD);
        this.panelSupport = new FactoryPanelSupportBehaviour(this, () -> false, () -> false,
            () -> {
                if (this.activeSource == null) {
                    this.activeSource =
                        AllDisplayBehaviours.sourceByName("gauge_status");
                }
                this.updateGatheredData();
            });
        behaviours.add(this.panelSupport);
    }

    @Override
    public float getGlow(float partialTicks) {
        return this.glow.getValue(partialTicks);
    }

    @Override
    public EnumFacing bulbFacing() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof DisplayLinkBlock
            ? state.getValue(DisplayLinkBlock.FACING) : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            this.glow.tickChaser();
            return;
        }
        if (this.activeSource != null
            && ++this.refreshTicks >= this.activeSource.getPassiveRefreshTicks()) {
            this.tickSource();
        }
    }

    public DisplaySource getActiveSource() {
        return this.activeSource;
    }

    public NBTTagCompound getSourceConfig() {
        return this.sourceConfig;
    }

    public int getTargetLine() {
        return this.targetLine;
    }

    public void tickSource() {
        this.refreshTicks = 0;
        IBlockState state = this.getBlockState();
        if (state.getBlock() instanceof DisplayLinkBlock
            && state.getValue(DisplayLinkBlock.POWERED)) {
            return;
        }
        this.updateGatheredData();
    }

    public EnumFacing getDirection() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof DisplayLinkBlock
            ? state.getValue(DisplayLinkBlock.FACING) : EnumFacing.UP;
    }

    public BlockPos getSourcePosition() {
        if (!this.panelSupport.getLinkedPanels().isEmpty()) {
            return this.panelSupport.getLinkedPanels().get(0).pos();
        }
        return this.pos.offset(this.getDirection().getOpposite());
    }

    /** The link's own position while it has not been pointed anywhere. */
    public BlockPos getTargetPosition() {
        return this.pos.add(this.targetOffset);
    }

    public void setTarget(BlockPos target) {
        this.targetOffset = target.subtract(this.pos);
        this.markDirty();
        this.sendData();
    }

    /** Takes what the screen chose. Settings the source keeps for itself survive. */
    public void configure(String sourceName, NBTTagCompound settings, int line) {
        DisplaySource source = AllDisplayBehaviours.sourceByName(sourceName);
        if (source != null && !source.isValidFor(new DisplayLinkContext(this))) {
            return;
        }
        this.targetLine = Math.max(0, line);
        if (source != this.activeSource) {
            this.activeSource = source;
            this.sourceConfig = new NBTTagCompound();
        }
        this.sourceConfig.merge(settings);
        this.refreshTicks = 0;
        this.markDirty();
        this.updateGatheredData();
    }

    public void onNoLongerPowered() {
        if (this.activeSource == null) {
            return;
        }
        this.refreshTicks = 0;
        this.activeSource.onSignalReset(new DisplayLinkContext(this));
        this.markDirty();
        this.updateGatheredData();
    }

    public void updateGatheredData() {
        BlockPos targetPosition = this.getTargetPosition();
        if (this.activeSource == null || !this.world.isBlockLoaded(targetPosition)
            || !this.world.isBlockLoaded(this.getSourcePosition())) {
            return;
        }
        DisplayLinkContext context = new DisplayLinkContext(this);
        DisplayTarget target =
            AllDisplayBehaviours.targetFor(this.world.getTileEntity(targetPosition));
        if (target == null || !this.activeSource.isValidFor(context)) {
            return;
        }
        target.acceptText(this.targetLine,
            this.activeSource.provideText(context, target.provideStats(context)), context);
        this.sendPulse = true;
        this.sendData();
        this.award(AllAdvancements.DISPLAY_LINK);
    }

    @Override
    public void transform(TileEntity blockEntity, StructureTransform transform) {
        this.targetOffset = transform.applyWithoutOffset(this.targetOffset);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setLong("TargetOffset", this.targetOffset.toLong());
        tag.setInteger("TargetLine", this.targetLine);
        if (this.activeSource != null) {
            tag.setString("Source", this.activeSource.getName());
        }
        tag.setTag("SourceConfig", this.sourceConfig.copy());
        if (clientPacket && this.sendPulse) {
            this.sendPulse = false;
            tag.setBoolean("Pulse", true);
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.targetOffset = BlockPos.fromLong(tag.getLong("TargetOffset"));
        this.targetLine = tag.getInteger("TargetLine");
        this.activeSource = AllDisplayBehaviours.sourceByName(tag.getString("Source"));
        this.sourceConfig = tag.getCompoundTag("SourceConfig");
        if (clientPacket && tag.getBoolean("Pulse")) {
            this.glow.setValue(2);
        }
    }
}
