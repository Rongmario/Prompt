/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.displayLink;

import zone.rong.prompt.content.logistics.factoryBoard.FactoryPanelSupportBehaviour;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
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
import zone.rong.prompt.foundation.blockEntity.behaviour.display.DisplayTargetStats;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;

/**
 * The link's own end: which source it reads, which target it writes to, and the bulb that pulses
 * on every transfer.
 *
 * <p>Create picks the source and the target in a screen, with the target chosen by clicking it
 * while holding the link. Here the source is the block behind the link, the target is the first
 * one it finds in front, and clicking cycles through the sources that fit.
 */
public class DisplayLinkBlockEntity extends SmartBlockEntity implements LinkBulb {

    private final LerpedFloat glow = LerpedFloat.linear().startWithValue(0);

    private DisplaySource activeSource;

    private DisplayTarget activeTarget;

    private BlockPos targetOffset = BlockPos.ORIGIN;

    private int targetLine;

    private int refreshTicks;

    private boolean sendPulse;

    public DisplayLinkBlockEntity() {
        this.glow.chase(0, 0.5F, Chaser.EXP);
    }

    public FactoryPanelSupportBehaviour panelSupport;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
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
    public void initialize() {
        super.initialize();
        if (!this.world.isRemote) {
            this.scanForTarget();
        }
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
        if (this.activeSource == null) {
            return;
        }
        this.refreshTicks++;
        if (this.refreshTicks < this.activeSource.getPassiveRefreshTicks()) {
            return;
        }
        this.tickSource();
    }

    public DisplaySource getActiveSource() {
        return this.activeSource;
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

    private EnumFacing getDirection() {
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

    public BlockPos getTargetPosition() {
        return this.pos.add(this.targetOffset);
    }

    private DisplayLinkContext context() {
        return new DisplayLinkContext(this.world, this.getSourcePosition(),
            this.getTargetPosition(), this.panelSupport.getLinkedPanels());
    }

    /** Looks along the link's facing for the first block a target accepts. */
    public void scanForTarget() {
        EnumFacing facing = this.getDirection();
        for (int distance = 1; distance <= LogisticsConfig.DISPLAY_LINK_RANGE; distance++) {
            BlockPos candidate = this.pos.offset(facing, distance);
            if (!this.world.isBlockLoaded(candidate)) {
                break;
            }
            DisplayLinkContext context =
                new DisplayLinkContext(this.world, this.getSourcePosition(), candidate);
            DisplayTarget target = AllDisplayBehaviours.targetFor(context);
            if (target != null) {
                this.targetOffset = candidate.subtract(this.pos);
                this.activeTarget = target;
                this.markDirty();
                this.sendData();
                return;
            }
        }
        this.targetOffset = BlockPos.ORIGIN;
        this.activeTarget = null;
    }

    /** Steps to the next source the attached block offers, and reports it. */
    public void cycleSource(EntityPlayer player) {
        List<DisplaySource> sources = AllDisplayBehaviours.sourcesFor(this.context());
        if (sources.isEmpty()) {
            this.activeSource = null;
            PromptLang.translate("display_link.no_source").sendStatus(player);
            return;
        }
        int next = 0;
        for (int index = 0; index < sources.size(); index++) {
            if (sources.get(index) == this.activeSource) {
                next = (index + 1) % sources.size();
                break;
            }
        }
        this.activeSource = sources.get(next);
        this.refreshTicks = 0;
        this.markDirty();
        this.sendData();
        this.updateGatheredData();
        PromptLang.labelled("display_link.information_type",
            PromptLang.translate("display_source." + this.activeSource.getName())).sendStatus(player);
    }

    /** Steps the line of the target the text lands on. */
    public void cycleTargetLine(EntityPlayer player) {
        DisplayLinkContext context = this.context();
        if (this.activeTarget == null) {
            this.scanForTarget();
        }
        int rows = this.activeTarget == null ? 1
            : this.activeTarget.provideStats(context).maxRows();
        this.targetLine = (this.targetLine + 1) % Math.max(1, rows);
        this.markDirty();
        this.sendData();
        PromptLang.translate("display_link.line", this.targetLine + 1).sendStatus(player);
    }

    public void onNoLongerPowered() {
        this.refreshTicks = 0;
        this.updateGatheredData();
    }

    public void updateGatheredData() {
        BlockPos targetPosition = this.getTargetPosition();
        if (!this.world.isBlockLoaded(targetPosition)
            || !this.world.isBlockLoaded(this.getSourcePosition())) {
            return;
        }
        DisplayLinkContext context = this.context();
        DisplayTarget target = AllDisplayBehaviours.targetFor(context);
        if (target == null) {
            this.scanForTarget();
            context = this.context();
            target = this.activeTarget;
        }
        this.activeTarget = target;
        if (this.activeSource == null || this.activeTarget == null
            || !this.activeSource.isValidFor(context)) {
            return;
        }
        DisplayTargetStats stats = this.activeTarget.provideStats(context);
        this.activeTarget.acceptText(this.targetLine,
            this.activeSource.provideText(context, stats), context);
        this.sendPulse = true;
        this.sendData();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setLong("TargetOffset", this.targetOffset.toLong());
        tag.setInteger("TargetLine", this.targetLine);
        if (this.activeSource != null) {
            tag.setString("Source", this.activeSource.getName());
        }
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
        if (clientPacket && tag.getBoolean("Pulse")) {
            this.glow.setValue(2);
        }
    }
}
