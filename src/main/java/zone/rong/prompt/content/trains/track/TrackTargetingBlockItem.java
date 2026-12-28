/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.List;
import net.minecraft.util.EnumFacing.AxisDirection;
import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraphHelper;
import zone.rong.prompt.content.trains.graph.TrackGraphLocation;
import zone.rong.prompt.content.trains.signal.TrackEdgePoint;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.infrastructure.config.TrainsConfig;

/**
 * A station, signal or observer. A click on track picks the spot and the side it faces, and the
 * next places the block somewhere nearby, bound to that spot.
 */
public class TrackTargetingBlockItem extends ItemBlock {

    private static final String SELECTED = "Selected";
    private static final int REACH = 16;

    private final EdgePointType<?> type;

    public TrackTargetingBlockItem(Block block, EdgePointType<?> type) {
        super(block);
        this.type = type;
    }

    public record Selection(BlockPos track, boolean front,
                            @Nullable BezierTrackPointLocation curve) {

        public static @Nullable Selection of(ItemStack stack) {
            NBTTagCompound tag = stack.getSubCompound(SELECTED);
            if (tag == null) {
                return null;
            }
            return new Selection(NBTUtil.getPosFromTag(tag.getCompoundTag("Pos")),
                tag.getBoolean("Front"), tag.hasKey("Curve") ? new BezierTrackPointLocation(
                    NBTUtil.getPosFromTag(tag.getCompoundTag("Curve")), tag.getInteger("Segment"))
                    : null);
        }

        private void write(ItemStack stack) {
            NBTTagCompound tag = stack.getOrCreateSubCompound(SELECTED);
            tag.setTag("Pos", NBTUtil.createPosTag(this.track));
            tag.setBoolean("Front", this.front);
            tag.removeTag("Curve");
            if (this.curve != null) {
                tag.setTag("Curve", NBTUtil.createPosTag(this.curve.curveTarget()));
                tag.setInteger("Segment", this.curve.segment());
            }
        }
    }

    public EdgePointType<?> getType() {
        return this.type;
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return Selection.of(stack) != null;
    }

    /** The client asks this before it sends the click, and a click on track is always ours. */
    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side,
                                       EntityPlayer player, ItemStack stack) {
        return world.getBlockState(pos).getBlock() instanceof ITrackBlock
            || super.canPlaceBlockOnSide(world, pos, side, player, stack);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        IBlockState state = world.getBlockState(pos);
        Selection selection = Selection.of(stack);

        if (player.isSneaking() && selection != null) {
            stack.removeSubCompound(SELECTED);
            this.tell(world, player, "prompt.track_target.clear");
            this.click(world, player, pos);
            return EnumActionResult.SUCCESS;
        }
        if (state.getBlock() instanceof ITrackBlock track) {
            Vec3d axis = track.getTrackAxes(world, pos, state).get(0);
            boolean front = axis.dotProduct(player.getLookVec()) > 0;
            return this.select(world, player, stack, pos, front, null)
                ? EnumActionResult.SUCCESS : EnumActionResult.FAIL;
        }
        if (selection == null) {
            this.tell(world, player, "prompt.track_target.missing");
            return EnumActionResult.FAIL;
        }

        BlockPos placed = state.getBlock().isReplaceable(world, pos) ? pos : pos.offset(facing);
        int reach = selection.curve == null
            ? REACH : TrainsConfig.MAX_TRACK_PLACEMENT_LENGTH + REACH;
        if (selection.track.distanceSq(placed) >= reach * reach) {
            this.tell(world, player, "prompt.track_target.too_far");
            return EnumActionResult.FAIL;
        }
        return super.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, BlockPos pos,
                                EnumFacing side, float hitX, float hitY, float hitZ,
                                IBlockState state) {
        Selection selection = Selection.of(stack);
        if (!super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ, state)) {
            return false;
        }
        TrackTargetingBehaviour<?> behaviour =
            BlockEntityBehaviour.get(world, pos, TrackTargetingBehaviour.TYPE);
        if (behaviour != null && selection != null) {
            behaviour.setTarget(selection.track, selection.front, selection.curve);
            stack.removeSubCompound(SELECTED);
            this.tell(world, player, "prompt.track_target.success");
            if (this.type == EdgePointType.SIGNAL) {
                AllAdvancements.SIGNAL.awardTo(player);
            }
        }
        return true;
    }

    /** Keeps the spot on the stack, unless something already there leaves no room for this. */
    public boolean select(World world, EntityPlayer player, ItemStack stack, BlockPos pos,
                          boolean front, @Nullable BezierTrackPointLocation curve) {
        if (world.isRemote) {
            return true;
        }
        String refused = this.refusal(world, pos, front, curve);
        if (refused != null) {
            this.tell(world, player, refused);
            return false;
        }
        new Selection(pos, front, curve).write(stack);
        this.tell(world, player, "prompt.track_target.set");
        this.click(world, player, pos);
        return true;
    }

    private @Nullable String refusal(World world, BlockPos pos, boolean front,
                                     @Nullable BezierTrackPointLocation curve) {
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof ITrackBlock track)) {
            return "prompt.track_target.invalid";
        }
        List<Vec3d> axes = track.getTrackAxes(world, pos, state);
        if (curve == null && (axes.size() > 1 || !track.supportsEdgePoints())) {
            return "prompt.track_target.no_junctions";
        }
        AxisDirection direction = front ? AxisDirection.POSITIVE : AxisDirection.NEGATIVE;
        TrackGraphLocation location = curve == null
            ? TrackGraphHelper.getGraphLocationAt(world, pos, direction, axes.get(0))
            : TrackGraphHelper.getCurveGraphLocationAt(world, pos, direction, curve);
        if (location == null) {
            return "prompt.track_target.invalid";
        }
        TrackEdge edge = location.graph.getConnection(location.graph.locateNode(location.node1),
            location.graph.locateNode(location.node2));
        if (edge == null) {
            return "prompt.track_target.invalid";
        }
        for (TrackEdgePoint point : edge.getEdgeData().getPoints()) {
            double distance = Math.abs(location.position - point.getLocationOn(edge));
            if (distance <= 0.75D
                && !(distance < 0.25D && point.canCoexistWith(this.type, front))) {
                return "prompt.track_target.occupied";
            }
        }
        return null;
    }

    private void click(World world, EntityPlayer player, BlockPos pos) {
        world.playSound(player, pos, SoundEvents.UI_BUTTON_CLICK, SoundCategory.BLOCKS, 0.25F, 1.0F);
    }

    private void tell(World world, EntityPlayer player, String key) {
        if (!world.isRemote) {
            player.sendStatusMessage(new TextComponentTranslation(key), true);
        }
    }
}
