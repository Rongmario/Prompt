/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client.connected;


/**
 * How a connected sheet is laid out: a square grid of tiles, one of which is picked by which of a
 * face's eight neighbours join it.
 */
public enum CTType {

    HORIZONTAL(2) {
        @Override
        public int index(int joined) {
            return bit(joined, RIGHT) + 2 * bit(joined, LEFT);
        }
    },

    VERTICAL(2) {
        @Override
        public int index(int joined) {
            return bit(joined, UP) + 2 * bit(joined, DOWN);
        }
    },

    RECTANGLE(4) {
        @Override
        public int index(int joined) {
            int up = bit(joined, UP);
            int down = bit(joined, DOWN);
            int left = bit(joined, LEFT);
            int right = bit(joined, RIGHT);
            int x = left + right == 2 ? 2 : left == 1 ? 3 : right;
            int y = up + down == 2 ? 1 : up == 1 ? 2 : down == 1 ? 0 : 3;
            return x + 4 * y;
        }
    },

    OMNIDIRECTIONAL(8) {
        @Override
        public int index(int joined) {
            int up = bit(joined, UP);
            int down = bit(joined, DOWN);
            int left = bit(joined, LEFT);
            int right = bit(joined, RIGHT);
            int topLeft = bit(joined, TOP_LEFT);
            int topRight = bit(joined, TOP_RIGHT);
            int bottomLeft = bit(joined, BOTTOM_LEFT);
            int bottomRight = bit(joined, BOTTOM_RIGHT);
            int x = up + 2 * down;
            int y = left + 2 * right;
            int borders = 4 - up - down - left - right;

            if (borders == 0) {
                x += topRight + 2 * topLeft;
                y += 2 * bottomRight + bottomLeft;
            } else if (borders == 1) {
                if (right == 0 && topLeft + bottomLeft > 0) {
                    x = -1 + bottomLeft + 2 * topLeft;
                    y = 4;
                } else if (left == 0 && topRight + bottomRight > 0) {
                    x = -1 + bottomRight + 2 * topRight;
                    y = 5;
                } else if (down == 0 && topLeft + topRight > 0) {
                    x = -1 + topLeft + 2 * topRight;
                    y = 6;
                } else if (up == 0 && bottomLeft + bottomRight > 0) {
                    x = -1 + bottomLeft + 2 * bottomRight;
                    y = 7;
                }
            } else if (borders == 2 && topLeft + topRight + bottomLeft + bottomRight > 0) {
                x += 3;
            }
            return x + 8 * y;
        }
    };

    public static final int UP = 1;
    public static final int DOWN = 2;
    public static final int LEFT = 4;
    public static final int RIGHT = 8;
    public static final int TOP_LEFT = 16;
    public static final int TOP_RIGHT = 32;
    public static final int BOTTOM_LEFT = 64;
    public static final int BOTTOM_RIGHT = 128;

    private final int sheetSize;

    CTType(int sheetSize) {
        this.sheetSize = sheetSize;
    }

    /** How many tiles the sheet has each way. */
    public int sheetSize() {
        return this.sheetSize;
    }

    /**
     * @param joined the neighbours that join, where a corner is only set if both its sides are
     */
    public abstract int index(int joined);

    private static int bit(int joined, int neighbour) {
        return (joined & neighbour) != 0 ? 1 : 0;
    }
}
