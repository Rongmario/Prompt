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

    HORIZONTAL_KRYPPERS(2) {
        @Override
        public int index(int joined) {
            int left = bit(joined, LEFT);
            int right = bit(joined, RIGHT);
            return left == 0 && right == 0 ? 0 : right == 0 ? 3 : left == 0 ? 2 : 1;
        }
    },

    ROOF(4) {
        @Override
        public int index(int joined) {
            boolean up = bit(joined, UP) != 0;
            boolean down = bit(joined, DOWN) != 0;
            boolean left = bit(joined, LEFT) != 0;
            boolean right = bit(joined, RIGHT) != 0;
            boolean topLeft = bit(joined, TOP_LEFT) != 0;
            boolean topRight = bit(joined, TOP_RIGHT) != 0;
            boolean bottomLeft = bit(joined, BOTTOM_LEFT) != 0;
            boolean bottomRight = bit(joined, BOTTOM_RIGHT) != 0;

            boolean upDrops = down && !up && (left || right);
            boolean downDrops = !down && up && (left || right);
            boolean leftDrops = !left && right && (up || down);
            boolean rightDrops = left && !right && (up || down);

            if (upDrops) {
                return leftDrops ? bottomRight ? 0 : 5 : rightDrops ? bottomLeft ? 2 : 5 : 1;
            }
            if (downDrops) {
                return leftDrops ? topRight ? 8 : 5 : rightDrops ? topLeft ? 10 : 5 : 9;
            }
            if (leftDrops) {
                return 4;
            }
            if (rightDrops) {
                return 6;
            }
            if (!up || !down || !left || !right) {
                return 5;
            }
            if (bottomLeft && topRight) {
                if (topLeft && !bottomRight) {
                    return 12;
                }
                if (bottomRight && !topLeft) {
                    return 15;
                }
                if (!bottomRight && !topLeft) {
                    return 7;
                }
            }
            if (bottomRight && topLeft) {
                if (topRight && !bottomLeft) {
                    return 13;
                }
                if (bottomLeft && !topRight) {
                    return 14;
                }
                if (!bottomLeft && !topRight) {
                    return 11;
                }
            }
            return 5;
        }
    },

    /** Read from the shape of a stair, which {@code RoofCTBehaviour} puts into these four bits. */
    ROOF_STAIR(4) {
        @Override
        public int index(int joined) {
            int type = 2 * bit(joined, UP) + bit(joined, RIGHT);
            int turn = 2 * bit(joined, LEFT) + bit(joined, DOWN);
            int[][] tiles = { { 1, 6, 9, 4 }, { 14, 12, 13, 15 }, { 2, 10, 8, 0 }, { 5, 5, 5, 5 } };
            return tiles[type][turn];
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
