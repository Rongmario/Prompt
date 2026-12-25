/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.worldgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.gen.NoiseGeneratorImproved;
import net.minecraft.world.gen.feature.WorldGenerator;

/**
 * Create's layered ore feature, a ball of stone cut into tilted and slightly wavy layers.
 *
 * <p>It reaches fifteen blocks from its middle. The middle has to be the corner that the four chunks
 * of a populated area share, or it would load the chunks around them.
 */
public class LayeredStoneGenerator extends WorldGenerator {

    private static final int SIZE = 32;
    private static final int REACH = SIZE / 2 - 1;
    private static final int WIDTH = REACH * 2 + 1;
    private static final float MAX_LAYER_DISPLACEMENT = 1.75F;
    private static final double NOISE_FREQUENCY = 0.125D;
    private static final float MAX_RADIAL_THRESHOLD_REDUCTION = 0.25F;

    /** One kind of layer. Each of its blocks is picked at random from the states. */
    public record Layer(int weight, int minSize, int maxSize, IBlockState... states) {}

    /** A layer of this ball, which starts at the given distance along the tilt, from -1 to 1. */
    private record Placed(Layer layer, float radialThreshold, float start) {}

    private final List<List<Layer>> patterns;
    private final Predicate<IBlockState> replaceable;

    public LayeredStoneGenerator(List<List<Layer>> patterns, Predicate<IBlockState> replaceable) {
        this.patterns = patterns;
        this.replaceable = replaceable;
    }

    @Override
    public boolean generate(World world, Random random, BlockPos center) {
        if (center.getY() >= world.getHeight(center).getY()) {
            return false;
        }
        List<Placed> layers = stack(this.patterns.get(random.nextInt(this.patterns.size())), random);

        // The cube root makes the layers lie flat more often than they stand up.
        float tiltY = (float) Math.cbrt(MathHelper.nextFloat(random, -1.0F, 1.0F));
        float tiltSide = MathHelper.sqrt(1.0F - tiltY * tiltY);
        float angle = random.nextFloat() * (float) Math.PI * 2.0F;
        float tiltX = MathHelper.cos(angle) * tiltSide;
        float tiltZ = MathHelper.sin(angle) * tiltSide;

        double[] displacement = noise(random);
        double[] roughness = noise(random);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int index = -1;

        // The order the noise is filled in.
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                for (int y = -REACH; y <= REACH; y++) {
                    index++;
                    float dx = x * 2.0F / SIZE;
                    float dy = y * 2.0F / SIZE;
                    float dz = z * 2.0F / SIZE;
                    float distanceSquared = dx * dx + dy * dy + dz * dz;
                    if (distanceSquared > 1) {
                        continue;
                    }

                    float along = tiltX * dx + tiltY * dy + tiltZ * dz
                        + (float) displacement[index] * MAX_LAYER_DISPLACEMENT / SIZE;
                    Placed placed = layers.get(0);
                    for (Placed next : layers) {
                        if (next.start <= along) {
                            placed = next;
                        }
                    }
                    double reduction = (1 - roughness[index]) / 2 * MAX_RADIAL_THRESHOLD_REDUCTION;
                    if (distanceSquared > placed.radialThreshold * (1 - reduction)) {
                        continue;
                    }

                    pos.setPos(center.getX() + x, center.getY() + y, center.getZ() + z);
                    if (!world.isOutsideBuildHeight(pos)
                        && this.replaceable.test(world.getBlockState(pos))) {
                        IBlockState[] states = placed.layer.states;
                        // Flag 16 leaves out the observers, which may sit in a chunk not made yet.
                        world.setBlockState(pos, states[random.nextInt(states.length)], 2 | 16);
                    }
                }
            }
        }
        return true;
    }

    /** Rolls layers until they fill the ball, never the same one twice in a row. */
    private static List<Placed> stack(List<Layer> pattern, Random random) {
        List<Layer> rolled = new ArrayList<>();
        List<Float> sizes = new ArrayList<>();
        float total = 0;
        Layer current = null;
        while (total < SIZE + 1) {
            current = roll(pattern, current, random);
            float size = MathHelper.nextFloat(random, current.minSize, current.maxSize);
            rolled.add(current);
            sizes.add(size);
            total += size;
        }

        List<Placed> layers = new ArrayList<>();
        float end = -(total - SIZE - 1) * random.nextFloat();
        for (int index = 0; index < rolled.size(); index++) {
            float start = layers.isEmpty() ? Float.NEGATIVE_INFINITY : end * 2.0F / (SIZE + 1) - 1.0F;
            end += sizes.get(index);
            if (end >= 0) {
                layers.add(new Placed(rolled.get(index), MathHelper.nextFloat(random, 0.5F, 1.0F), start));
            }
        }
        return layers;
    }

    private static Layer roll(List<Layer> pattern, @Nullable Layer previous, Random random) {
        List<Layer> choices = new ArrayList<>(pattern);
        choices.remove(previous);
        int number = random.nextInt(choices.stream().mapToInt(Layer::weight).sum());
        for (Layer layer : choices) {
            number -= layer.weight;
            if (number < 0) {
                return layer;
            }
        }
        throw new AssertionError();
    }

    private static double[] noise(Random random) {
        double[] values = new double[WIDTH * WIDTH * WIDTH];
        new NoiseGeneratorImproved(random).populateNoiseArray(values, 0, 0, 0, WIDTH, WIDTH, WIDTH,
            NOISE_FREQUENCY, NOISE_FREQUENCY, NOISE_FREQUENCY, 1);
        return values;
    }
}
