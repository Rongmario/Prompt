package zone.rong.prompt.client;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.common.property.IExtendedBlockState;
import zone.rong.prompt.content.trains.track.TrackBlock;
import zone.rong.prompt.content.trains.track.TrackShape;
import zone.rong.prompt.content.trains.track.TrackTurnBlock;
import zone.rong.prompt.foundation.utility.VecHelper;

/** A curve end's flat rails, leant to meet the slopes either side. */
class TiltedTrackModel extends BakedModelWrapper<IBakedModel> {

    TiltedTrackModel(IBakedModel wrapped) {
        super(wrapped);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable IBlockState state, @Nullable EnumFacing side,
                                    long rand) {
        List<BakedQuad> quads = super.getQuads(state, side, rand);
        if (!(state instanceof IExtendedBlockState extended)) {
            return quads;
        }
        Double lean = extended.getValue(TrackTurnBlock.TILT);
        if (lean == null || quads.isEmpty()) {
            return quads;
        }
        TrackShape shape = state.getValue(TrackBlock.SHAPE);
        double turn = switch (shape) {
            case PD -> 45;
            case ZO -> 90;
            case ND -> 135;
            default -> 0;
        };
        Vec3d pivot = shape == TrackShape.PD || shape == TrackShape.ND
            ? new Vec3d((MathHelper.SQRT_2 - 1) / 2, 0, 0) : Vec3d.ZERO;

        List<BakedQuad> leant = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            int[] data = quad.getVertexData().clone();
            int stride = quad.getFormat().getIntegerSize();
            for (int vertex = 0; vertex < 4; vertex++) {
                int at = vertex * stride;
                Vec3d v = new Vec3d(Float.intBitsToFloat(data[at]),
                    Float.intBitsToFloat(data[at + 1]) - 0.25D, Float.intBitsToFloat(data[at + 2]));
                v = VecHelper.rotateCentered(v, turn, EnumFacing.Axis.Y).add(pivot);
                v = VecHelper.rotate(v, Math.abs(lean), EnumFacing.Axis.Z).subtract(pivot);
                v = VecHelper.rotateCentered(v, (lean < 0 ? 180 : 0) - turn, EnumFacing.Axis.Y);
                data[at] = Float.floatToRawIntBits((float) v.x);
                data[at + 1] = Float.floatToRawIntBits((float) (v.y + 0.25D));
                data[at + 2] = Float.floatToRawIntBits((float) v.z);
            }
            leant.add(new BakedQuad(data, quad.getTintIndex(), quad.getFace(), quad.getSprite(),
                quad.shouldApplyDiffuseLighting(), quad.getFormat()));
        }
        return leant;
    }
}
