/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.pulley;

import zone.rong.prompt.content.contraptions.elevator.ElevatorPulleyBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.backport.text.MutableComponent;
import zone.rong.prompt.content.redstone.thresholdSwitch.ThresholdSwitchObservable;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLong;
import net.minecraftforge.common.util.Constants;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.MoverValueBox;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.api.contraption.BlockMovementChecks;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.ContraptionCollider;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.piston.LinearActuatorBlockEntity;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * The rope pulley's half of the actuator.
 *
 * <p>Its travel is the rope it has paid out. The rope is real blocks while the platform is parked,
 * so assembling swaps them for air and disassembling writes them back, which is why the offset is
 * read out of the world rather than trusted from NBT.
 *
 * <p>Create shares one contraption between pulleys standing side by side, so a wide platform hangs
 * from several ropes. That is not ported; each pulley carries its own structure.
 */
public class PulleyBlockEntity extends LinearActuatorBlockEntity
    implements ThresholdSwitchObservable {

    /** Only the rope's own column is swapped out, and nothing else is told about it. */
    private static final int ROPE_FLAGS = 2;

    private int initialOffset;

    /** The pulley that holds the platform this one hangs rope over, or null if it holds its own. */
    private @Nullable BlockPos mirrorParent;

    private final List<BlockPos> mirrorChildren = new ArrayList<>();

    @Override
    public void tick() {
        float previousOffset = this.offset;
        super.tick();
        // Upstream leaves elevators out of this one.
        if (previousOffset < 200 && this.offset >= 200 && !(this instanceof ElevatorPulleyBlockEntity)) {
            this.award(AllAdvancements.PULLEY_MAXED);
        }
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours,
            AllAdvancements.PULLEY_MAXED, AllAdvancements.CONTRAPTION_ACTORS);
    }

    @Override
    protected boolean isPassive() {
        return this.mirrorParent != null;
    }

    public @Nullable BlockPos getMirrorParent() {
        return this.mirrorParent;
    }

    /** Every other pulley straight above the platform's top lets its own rope follow this one. */
    protected void mirrorOtherPulleys(Contraption contraption, BlockPos anchor) {
        for (BlockPos local : contraption.getBlocks().keySet()) {
            if (local.getY() != 0) {
                continue;
            }
            BlockPos other = new BlockPos(anchor.getX() + local.getX(), this.pos.getY(),
                anchor.getZ() + local.getZ());
            if (!other.equals(this.pos) && this.world.getTileEntity(other) instanceof PulleyBlockEntity pulley
                && pulley.getClass() == this.getClass() && !pulley.running) {
                pulley.mirror(this.pos);
                this.mirrorChildren.add(other);
            }
        }
    }

    private void mirror(BlockPos parent) {
        if (this.shouldCreateRopes()) {
            this.offset = this.measureRope();
            this.removeRopes();
        }
        this.offset = 0;
        this.mirrorParent = parent;
        this.running = true;
        this.sendData();
    }

    /** Lets the followers go, each leaving rope as long as this pulley's. */
    private void releaseMirrors() {
        for (BlockPos childPos : this.mirrorChildren) {
            if (this.world.getTileEntity(childPos) instanceof PulleyBlockEntity child
                && this.pos.equals(child.mirrorParent)) {
                child.offset = this.offset;
                child.disassemble();
                child.mirrorParent = null;
                child.sendData();
            }
        }
        this.mirrorChildren.clear();
    }

    public void resetInitialOffset() {
        this.initialOffset = 0;
    }

    @Override
    protected void assemble() throws AssemblyException {
        if (!(this.getBlockState().getBlock() instanceof PulleyBlock) || this.getSpeed() == 0) {
            return;
        }

        this.offset = this.measureRope();
        if (this.offset >= this.getExtensionRange() && this.getSpeed() > 0) {
            return;
        }
        if (this.offset <= 0 && this.getSpeed() < 0) {
            return;
        }

        if (!this.world.isRemote) {
            this.needsContraption = false;
            BlockPos anchor = this.pos.down(MathHelper.floor(this.offset + 1));
            this.initialOffset = MathHelper.floor(this.offset);
            PulleyContraption contraption = new PulleyContraption(this.initialOffset);
            EnumFacing travel = this.getSpeed() > 0 ? EnumFacing.DOWN : EnumFacing.UP;
            boolean assembled = contraption.assemble(this.world, anchor)
                && !ContraptionCollider.isCollidingWithWorld(this.world, contraption,
                    anchor.offset(travel), travel);

            // Rope can always be taken in, whatever hangs on it.
            if (!assembled && this.getSpeed() > 0) {
                return;
            }

            this.removeRopes();

            if (!contraption.getBlocks().isEmpty()) {
                contraption.removeBlocksFromWorld(this.world, BlockPos.ORIGIN);
                this.movedContraption =
                    ControlledContraptionEntity.create(this.world, this, contraption);
                this.movedContraption.setPosition(anchor.getX(), anchor.getY(), anchor.getZ());
                this.world.spawnEntity(this.movedContraption);
                this.mirrorOtherPulleys(contraption, anchor);
                this.forceMove = true;
                this.needsContraption = true;
                AllSoundEvents.CONTRAPTION_ASSEMBLE.playOnServer(this.world, this.pos);
                if (contraption.containsBlockBreakers()) {
                    this.award(AllAdvancements.CONTRAPTION_ACTORS);
                }
            }
        }

        this.clientOffsetDiff = 0;
        this.running = true;
        this.sendData();
    }

    /** The elevator hangs on a cable rather than rope blocks, so it writes none back. */
    protected boolean shouldCreateRopes() {
        return true;
    }

    /** How much rope is already hanging, which is where the platform starts from. */
    private int measureRope() {
        int length = 1;
        while (length <= KineticsConfig.MAX_ROPE_LENGTH) {
            if (!PulleyBlock.isRope(this.world.getBlockState(this.pos.down(length)).getBlock())) {
                break;
            }
            length++;
        }
        return length - 1;
    }

    private void removeRopes() {
        PulleyBlock.reeling = true;
        try {
            for (int i = (int) this.offset; i > 0; i--) {
                this.world.setBlockState(this.pos.down(i), Blocks.AIR.getDefaultState(), ROPE_FLAGS);
            }
        } finally {
            PulleyBlock.reeling = false;
        }
    }

    @Override
    public void disassemble() {
        if (!this.running && this.movedContraption == null && this.mirrorParent == null) {
            return;
        }
        this.offset = this.getGridOffset(this.offset);
        if (this.movedContraption != null) {
            this.resetContraptionToOffset();
        }

        if (!this.world.isRemote) {
            if (!this.removed && this.shouldCreateRopes()) {
                this.createRopes();
            }
            if (this.movedContraption != null) {
                this.movedContraption.disassemble();
            }
            this.releaseMirrors();
        }

        if (this.movedContraption != null) {
            this.movedContraption.setDead();
        }
        this.movedContraption = null;
        this.initialOffset = 0;
        this.running = false;
        this.sendData();
    }

    /**
     * Writes the rope back under the pulley, with the magnet at the bottom. Anything unbreakable in
     * the way keeps its position, so the rope simply has a gap rather than destroying it.
     */
    private void createRopes() {
        int length = (int) this.offset;
        if (length <= 0) {
            return;
        }

        BlockPos magnetPos = this.pos.down(length);
        if (this.world.getBlockState(magnetPos).getBlockHardness(this.world, magnetPos) != -1.0F) {
            this.world.destroyBlock(magnetPos,
                this.world.getBlockState(magnetPos).getCollisionBoundingBox(this.world, magnetPos)
                    == null);
            this.world.setBlockState(magnetPos, AllBlocks.PULLEY_MAGNET.getDefaultState(),
                ROPE_FLAGS);
        }

        // Everything in the column is cleared before any rope is written, so a block falling into
        // a position already filled cannot break the piece below it.
        for (boolean destroying : new boolean[] { true, false }) {
            for (int i = 1; i <= length - 1; i++) {
                BlockPos ropePos = this.pos.down(i);
                if (this.world.getBlockState(ropePos).getBlockHardness(this.world, ropePos) == -1.0F) {
                    continue;
                }
                if (destroying) {
                    this.world.destroyBlock(ropePos,
                        this.world.getBlockState(ropePos)
                            .getCollisionBoundingBox(this.world, ropePos) == null);
                    continue;
                }
                this.world.setBlockState(ropePos, AllBlocks.ROPE.getDefaultState(), ROPE_FLAGS);
            }
        }
    }

    /**
     * Each whole block of descent looks for something new to pick up, so lowering the magnet onto a
     * platform grabs it rather than passing through.
     */
    @Override
    protected void visitNewPosition() {
        if (this.world.isRemote || this.movedContraption != null || this.getSpeed() <= 0) {
            return;
        }

        BlockPos below = this.pos.down((int) (this.offset + this.getMovementSpeed()) + 1);
        IBlockState state = this.world.getBlockState(below);
        if (!BlockMovementChecks.isMovementNecessary(state, this.world, below)
            || BlockMovementChecks.isBrittle(state)) {
            return;
        }

        this.disassemble();
        this.assembleNextTick = true;
    }

    @Override
    public int getExtensionRange() {
        return Math.max(0, Math.min(KineticsConfig.MAX_ROPE_LENGTH, this.pos.getY() - 1));
    }

    @Override
    protected int getInitialOffset() {
        return this.initialOffset;
    }

    @Override
    protected Vec3d toMotionVector(float speed) {
        return new Vec3d(0, -speed, 0);
    }

    @Override
    protected Vec3d toPosition(float offset) {
        if (!(this.movedContraption.getContraption() instanceof PulleyContraption contraption)) {
            return Vec3d.ZERO;
        }
        BlockPos anchor = contraption.anchor;
        return new Vec3d(anchor.getX(), anchor.getY() + contraption.getInitialOffset() - offset,
            anchor.getZ());
    }

    /** Parked, the rope is drawn at its resting length rather than interpolated towards nowhere. */
    @Override
    public float getInterpolatedOffset(float partialTicks) {
        if (this.mirrorParent != null) {
            return this.world.getTileEntity(this.mirrorParent) instanceof PulleyBlockEntity parent
                && !parent.isPassive() ? parent.getInterpolatedOffset(partialTicks) : 0;
        }
        boolean moving = this.running
            && (this.movedContraption == null || !this.movedContraption.isStalled());
        return super.getInterpolatedOffset(moving ? partialTicks : 0.5F);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("InitialOffset", this.initialOffset);
        tag.setBoolean("NeedsContraption", this.needsContraption);
        if (this.mirrorParent != null) {
            tag.setLong("MirrorParent", this.mirrorParent.toLong());
        }
        NBTTagList children = new NBTTagList();
        for (BlockPos child : this.mirrorChildren) {
            children.appendTag(new NBTTagLong(child.toLong()));
        }
        tag.setTag("MirrorChildren", children);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        this.initialOffset = tag.getInteger("InitialOffset");
        this.needsContraption = tag.getBoolean("NeedsContraption");
        this.mirrorParent = tag.hasKey("MirrorParent")
            ? BlockPos.fromLong(tag.getLong("MirrorParent")) : null;
        this.mirrorChildren.clear();
        for (NBTBase child : tag.getTagList("MirrorChildren", Constants.NBT.TAG_LONG)) {
            this.mirrorChildren.add(BlockPos.fromLong(((NBTTagLong) child).getLong()));
        }
        super.read(tag, clientPacket);
    }

    @Override
    protected ValueBoxTransform getMovementModeSlot() {
        return new MoverValueBox((state, side) -> side == EnumFacing.UP);
    }

    /** The threshold switch reads the height the rope's end has reached. */
    @Override
    public int getCurrentValue() {
        return this.pos.getY() - (int) this.getInterpolatedOffset(0.5F);
    }

    @Override
    public int getMinValue() {
        return 0;
    }

    @Override
    public int getMaxValue() {
        return this.pos.getY();
    }

    @Override
    public MutableComponent format(int value) {
        return PromptLang.translateDirect("gui.threshold_switch.pulley_y_level", value);
    }
}
