package zone.rong.prompt.content.trains.track;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;

/** Create's track outlines, which reach well past the block. */
public final class TrackVoxelShapes {

    private static final VoxelShape ORTHOGONAL_Z = Shapes.boxPixels(-14, 0, 0, 30, 4, 16);
    private static final VoxelShape ORTHOGONAL_X = Shapes.boxPixels(0, 0, -14, 16, 4, 30);
    private static final VoxelShape DIAGONAL = diagonal();
    private static final VoxelShape OTHER_DIAGONAL =
        Shapes.rotate(DIAGONAL, EnumFacing.Axis.Y, 1);
    private static final Map<EnumFacing, VoxelShape> ASCENDING =
        Shapes.forHorizontal(ascending());

    /** Track running into a portal, which reaches half a block further towards it. */
    static final Map<EnumFacing, VoxelShape> PORTAL =
        Shapes.forHorizontal(Shapes.boxPixels(-14, 0, 0, 30, 4, 24));

    private static final Map<TrackShape, VoxelShape> SHAPES = new EnumMap<>(TrackShape.class);

    static {
        for (TrackShape shape : TrackShape.values()) {
            VoxelShape outline = Shapes.empty();
            for (Vec3d axis : shape.getAxes()) {
                outline = outline.or(along(axis));
            }
            SHAPES.put(shape, outline);
        }
        SHAPES.put(TrackShape.NONE, Shapes.boxPixels(0, 0, 0, 16, 4, 16));
    }

    private TrackVoxelShapes() {}

    public static VoxelShape of(TrackShape shape) {
        return SHAPES.get(shape);
    }

    private static VoxelShape along(Vec3d axis) {
        if (axis.y != 0) {
            return ASCENDING.get(EnumFacing.getFacingFromVector((float) axis.x, 0, (float) axis.z));
        }
        if (axis.x == 0) {
            return ORTHOGONAL_Z;
        }
        if (axis.z == 0) {
            return ORTHOGONAL_X;
        }
        return axis.x * axis.z > 0 ? DIAGONAL : OTHER_DIAGONAL;
    }

    /** A flight of steps climbing southwards. */
    private static VoxelShape ascending() {
        VoxelShape shape = Shapes.empty();
        for (int off = 0; off <= 12; off += 2) {
            shape = shape.or(Shapes.boxPixels(-14, off, off, 30, off + 4, off + 4));
        }
        return shape;
    }

    /** Squares stepping from one corner towards the other. */
    private static VoxelShape diagonal() {
        VoxelShape shape = Shapes.empty();
        for (int off = -12; off <= 12; off += 2) {
            shape = shape.or(Shapes.boxPixels(off, 0, off, 16 + off, 4, 16 + off));
        }
        return shape;
    }
}
