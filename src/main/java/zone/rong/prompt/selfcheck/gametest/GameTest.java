package zone.rong.prompt.selfcheck.gametest;

import java.util.function.Consumer;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.Prompt;

/**
 * One of Create's game tests.
 *
 * @param structure the structure's path under Create's {@code structure/gametest} folder
 * @param timeout ticks before the test counts as failed
 */
record GameTest(String structure, int timeout, Consumer<GameTestHelper> body) {

    static final int DEFAULT = 100;

    static final int TEN_SECONDS = 200;

    static final int FIFTEEN_SECONDS = 300;

    static final int TWENTY_SECONDS = 400;

    static final int THIRTY_SECONDS = 600;

    static GameTest of(String structure, Consumer<GameTestHelper> body) {
        return new GameTest(structure, DEFAULT, body);
    }

    static GameTest of(String structure, int timeout, Consumer<GameTestHelper> body) {
        return new GameTest(structure, timeout, body);
    }

    static BlockPos at(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }

    static Iterable<BlockPos> box(int x1, int y1, int z1, int x2, int y2, int z2) {
        return BlockPos.getAllInBox(at(x1, y1, z1), at(x2, y2, z2));
    }

    static Item item(String name) {
        return Item.REGISTRY.getObject(new ResourceLocation(Prompt.ID, name));
    }

    static Block block(String name) {
        return Block.REGISTRY.getObject(new ResourceLocation(Prompt.ID, name));
    }
}
