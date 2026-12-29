package zone.rong.prompt.content.trains.track;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation.DiscoveredLocation;

/**
 * Where two slopes meet on a flat block, the block leans with them: the upper curve starts one block
 * further down the run, raised to the slope's height, so there is no flat step between the two.
 */
public final class TrackBlockEntityTilt {

    private TrackBlockEntityTilt() {}

    public static void tryApplySmoothing(TrackBlockEntity track) {
        if (track.smoothingAngle != null || track.getConnections().size() != 2) {
            return;
        }
        World world = track.getWorld();
        IBlockState state = world.getBlockState(track.getPos());
        if (!(state.getBlock() instanceof ITrackBlock block)) {
            return;
        }
        List<Vec3d> axes = block.getTrackAxes(world, track.getPos(), state);
        if (axes.size() != 1 || axes.get(0).y != 0) {
            return;
        }

        List<BezierConnection> slopes = new ArrayList<>(track.getConnections().values());
        BezierConnection low = slopes.get(0);
        BezierConnection high = slopes.get(1);
        if (low.starts.first().y == low.starts.second().y
            || high.starts.first().y == high.starts.second().y
            || low.axes.first().normalize().dotProduct(high.axes.first().normalize()) > -1 + 1 / 64.0D) {
            return;
        }
        if (low.starts.second().y > high.starts.second().y) {
            BezierConnection swap = low;
            low = high;
            high = swap;
        }
        Vec3d lowest = low.starts.second();
        Vec3d highest = high.starts.second();
        if (lowest.y > low.starts.first().y || highest.y < high.starts.first().y) {
            return;
        }

        Vec3d base = low.axes.first();
        double axisLength = base.x != 0 && base.z != 0 ? Math.sqrt(2) : 1;
        double slope = (highest.y - lowest.y) / (low.getLength() + high.getLength());
        Vec3d diff = high.starts.first().subtract(low.starts.first());
        boolean flip = diff.dotProduct(new Vec3d(1, 0, 2).normalize()) <= 0;
        Vec3d raised = diff.normalize()
            .add(0, MathHelper.clamp(slope, 0, 1 - 1 / 512.0D), 0)
            .normalize()
            .scale(axisLength);
        int pixels = MathHelper.clamp((int) (slope * axisLength * 16), 0, 15);

        replace(track, List.of(
            low.withStart(low.starts.first(), low.axes.first().add(0, -slope, 0).normalize(), 0),
            high.withStart(low.starts.first().add(raised),
                high.axes.first().add(0, slope, 0).normalize(), pixels)),
            Math.toDegrees(Math.atan2(slope, 1)) * (flip ? -1 : 1));
    }

    /** Lays the block flat again once one of its two slopes is gone. */
    static void undoSmoothing(TrackBlockEntity track) {
        List<BezierConnection> restored = new ArrayList<>();
        for (BezierConnection connection : track.getConnections().values()) {
            restored.add(restore(connection));
        }
        replace(track, restored, null);
    }

    private static BezierConnection restore(BezierConnection connection) {
        // A raised end goes back to the node point it stood on, and one already there stays.
        return connection.withStart(new TrackNodeLocation(connection.starts.first()).getLocation(),
            flatten(connection.axes.first()), 0);
    }

    private static Vec3d flatten(Vec3d axis) {
        return new Vec3d(axis.x, 0, axis.z).normalize();
    }

    /** Swaps the curves at both ends and lays the graph again, since their nodes move. */
    private static void replace(TrackBlockEntity track, List<BezierConnection> curves,
                                @Nullable Double angle) {
        World world = track.getWorld();
        IBlockState state = world.getBlockState(track.getPos());
        Collection<DiscoveredLocation> before = ((ITrackBlock) state.getBlock())
            .getConnected(world, track.getPos(), state, world.provider.getDimension());

        track.smoothingAngle = angle;
        for (BezierConnection curve : curves) {
            track.addConnection(curve);
            if (world.getTileEntity(curve.getKey()) instanceof TrackBlockEntity other) {
                other.addConnection(curve.secondary());
            }
        }
        TrackPropagator.onRailChanged(world, before);
    }

    public static boolean compareHandles(Vec3d first, Vec3d second) {
        TrackNodeLocation a = new TrackNodeLocation(first);
        TrackNodeLocation b = new TrackNodeLocation(second);
        return a.getX() == b.getX() && a.getZ() == b.getZ();
    }
}
