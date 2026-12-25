/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.collision;

import java.util.Arrays;

/**
 * Many boxes as six parallel arrays of centres and half extents.
 *
 * <p>A structure of arrays rather than a list of objects, because the sweep runs fifteen separating
 * axis tests per candidate and a large structure offers thousands of candidates. The filter pass
 * then touches three arrays in order and the test pass touches six, with no pointer chase per test.
 */
public class BoxList {

    private static final int DEFAULT_CAPACITY = 16;

    public double[] centerX = new double[DEFAULT_CAPACITY];
    public double[] centerY = new double[DEFAULT_CAPACITY];
    public double[] centerZ = new double[DEFAULT_CAPACITY];
    public double[] extentsX = new double[DEFAULT_CAPACITY];
    public double[] extentsY = new double[DEFAULT_CAPACITY];
    public double[] extentsZ = new double[DEFAULT_CAPACITY];

    public int size;

    /**
     * Appends to a {@link BoxList}, converting corners to centre and extents as it goes, and
     * shifting everything by a whole block offset. Pass one of these where a {@link BoxConsumer}
     * is wanted.
     */
    public static class Populate implements BoxConsumer {

        public int offsetX;
        public int offsetY;
        public int offsetZ;

        private final BoxList list;

        public Populate(BoxList list) {
            this.list = list;
        }

        @Override
        public void accept(double x1, double y1, double z1, double x2, double y2, double z2) {
            this.append(
                this.offsetX + 0.5 * (x2 + x1),
                this.offsetY + 0.5 * (y2 + y1),
                this.offsetZ + 0.5 * (z2 + z1),
                0.5 * (x2 - x1),
                0.5 * (y2 - y1),
                0.5 * (z2 - z1));
        }

        public void append(double centerX, double centerY, double centerZ, double extentsX,
                           double extentsY, double extentsZ) {
            if (this.list.size == this.list.centerX.length) {
                this.list.grow();
            }

            int index = this.list.size;
            this.list.centerX[index] = centerX;
            this.list.centerY[index] = centerY;
            this.list.centerZ[index] = centerZ;
            this.list.extentsX[index] = extentsX;
            this.list.extentsY[index] = extentsY;
            this.list.extentsZ[index] = extentsZ;
            this.list.size++;
        }

        public void appendFrom(BoxList other, int index) {
            this.append(other.centerX[index], other.centerY[index], other.centerZ[index],
                other.extentsX[index], other.extentsY[index], other.extentsZ[index]);
        }
    }

    private void grow() {
        int capacity = this.centerX.length * 2;
        this.centerX = Arrays.copyOf(this.centerX, capacity);
        this.centerY = Arrays.copyOf(this.centerY, capacity);
        this.centerZ = Arrays.copyOf(this.centerZ, capacity);
        this.extentsX = Arrays.copyOf(this.extentsX, capacity);
        this.extentsY = Arrays.copyOf(this.extentsY, capacity);
        this.extentsZ = Arrays.copyOf(this.extentsZ, capacity);
    }
}
