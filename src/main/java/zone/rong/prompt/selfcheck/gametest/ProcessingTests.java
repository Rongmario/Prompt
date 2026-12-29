package zone.rong.prompt.selfcheck.gametest;

import static zone.rong.prompt.selfcheck.gametest.GameTest.TEN_SECONDS;
import static zone.rong.prompt.selfcheck.gametest.GameTest.THIRTY_SECONDS;
import static zone.rong.prompt.selfcheck.gametest.GameTest.TWENTY_SECONDS;
import static zone.rong.prompt.selfcheck.gametest.GameTest.at;
import static zone.rong.prompt.selfcheck.gametest.GameTest.block;
import static zone.rong.prompt.selfcheck.gametest.GameTest.item;

import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.items.IItemHandler;

/** Create's {@code TestProcessing}. */
final class ProcessingTests {

    private ProcessingTests() {}

    static List<GameTest> tests() {
        return List.of(
            GameTest.of("processing/brass_mixing", TEN_SECONDS, test -> {
                test.pullLever(at(2, 3, 2));
                test.succeedWhen(() -> test.assertContains(at(7, 3, 1), item("brass_ingot")));
            }),
            GameTest.of("processing/brass_mixing_2", TWENTY_SECONDS, test -> {
                test.pullLever(at(3, 3, 5));
                test.whenSecondsPassed(7, () -> test.pullLever(at(3, 3, 5)));
                test.whenSecondsPassed(10, () -> test.pullLever(at(3, 3, 1)));
                test.succeedWhen(() -> test.assertContains(at(1, 2, 3), item("brass_ingot")));
            }),
            GameTest.of("processing/potion_brewing", THIRTY_SECONDS, test -> {
                test.pullLever(at(2, 3, 4));
                test.whenSecondsPassed(15, () -> test.pullLever(at(7, 3, 2)));
                test.succeedWhen(() -> test.assertContains(at(8, 3, 5), potion(PotionTypes.HEALING)));
            }),
            GameTest.of("processing/spout_crafting", TEN_SECONDS, test -> {
                test.pullLever(at(2, 3, 2));
                test.succeedWhen(() -> test.assertContains(at(5, 3, 1), Items.REDSTONE));
            }),
            GameTest.of("processing/crushing_wheel_crafting", TEN_SECONDS, test -> {
                test.pullLever(at(2, 3, 2));
                test.pullLever(at(6, 3, 2));
                test.pullLever(at(3, 7, 3));
                test.succeedWhen(() -> test.assertContains(at(1, 4, 3),
                    new ItemStack(block("crushing_wheel"), 2)));
            }),
            GameTest.of("processing/precision_mechanism_crafting", TWENTY_SECONDS, test -> {
                BlockPos output = at(11, 3, 1);
                test.pullLever(at(6, 3, 6));
                test.succeedWhen(() -> {
                    test.assertContains(output, item("precision_mechanism"));
                    test.assertAnyContained(output, item("golden_sheet"), item("andesite_alloy"),
                        item("cogwheel"), Items.GOLD_NUGGET, item("shaft"), item("crushed_raw_gold"),
                        Items.IRON_INGOT, Items.CLOCK);
                });
            }),
            GameTest.of("processing/sand_washing", TEN_SECONDS, test -> {
                test.pullLever(at(5, 3, 1));
                test.succeedWhen(() -> test.assertContains(at(8, 3, 2), Items.CLAY_BALL));
            }),
            GameTest.of("processing/stone_cobble_sand_crushing", TEN_SECONDS, test -> {
                test.pullLever(at(2, 3, 1));
                test.succeedWhen(() -> test.assertContains(at(1, 6, 2),
                    new ItemStack(net.minecraft.init.Blocks.SAND, 5)));
            }),
            GameTest.of("processing/track_crafting", TEN_SECONDS, test -> {
                BlockPos output = at(7, 3, 2);
                ItemStack expected = new ItemStack(block("track"), 6);
                test.pullLever(at(2, 3, 1));
                test.succeedWhen(() -> {
                    test.assertContains(output, expected);
                    IItemHandler handler = test.items(output);
                    int left = expected.getCount();
                    for (int slot = 0; slot < handler.getSlots() && left > 0; slot++) {
                        if (handler.getStackInSlot(slot).isItemEqual(expected)) {
                            left -= handler.extractItem(slot, left, false).getCount();
                        }
                    }
                    test.assertEmpty(output);
                });
            }),
            GameTest.of("processing/water_filling_bottle", test -> {
                test.pullLever(at(3, 3, 3));
                test.succeedWhen(() -> test.assertContains(at(2, 2, 4), potion(PotionTypes.WATER)));
            }),
            GameTest.of("processing/wheat_milling", test -> {
                test.pullLever(at(1, 7, 1));
                test.succeedWhen(() -> test.assertContains(at(1, 2, 1), new ItemStack(item("wheat_flour"), 3)));
            }));
    }

    private static ItemStack potion(PotionType type) {
        return PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM), type);
    }
}
