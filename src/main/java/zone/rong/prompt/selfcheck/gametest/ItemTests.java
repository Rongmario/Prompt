package zone.rong.prompt.selfcheck.gametest;

import static zone.rong.prompt.selfcheck.gametest.GameTest.TEN_SECONDS;
import static zone.rong.prompt.selfcheck.gametest.GameTest.at;
import static zone.rong.prompt.selfcheck.gametest.GameTest.block;
import static zone.rong.prompt.selfcheck.gametest.GameTest.box;
import static zone.rong.prompt.selfcheck.gametest.GameTest.item;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.item.ItemEnchantedBook;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.logistics.depot.DepotBlockEntity;
import zone.rong.prompt.content.logistics.tunnel.BrassTunnelBlockEntity.SelectionMode;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlockEntity;
import zone.rong.prompt.content.trains.display.FlapDisplayBlockEntity;
import zone.rong.prompt.content.trains.display.FlapDisplaySection;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

/** Create's {@code TestItems}. */
final class ItemTests {

    private ItemTests() {}

    static List<GameTest> tests() {
        return List.of(
            GameTest.of("items/andesite_tunnel_split", test -> {
                test.pullLever(at(2, 6, 2));
                test.succeedWhen(() -> {
                    test.assertContains(at(2, 2, 1), item("brass_ingot"));
                    test.assertContains(at(3, 2, 1), item("brass_ingot"));
                    test.assertContains(at(4, 2, 2), new ItemStack(item("brass_ingot"), 3));
                });
            }),
            GameTest.of("items/arm_multi_output", TEN_SECONDS, test -> {
                test.pullLever(at(2, 3, 1));
                test.succeedWhen(() -> {
                    for (BlockPos pos : box(6, 2, 1, 8, 2, 3)) {
                        test.assertProperty(pos, BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED);
                    }
                });
            }),
            GameTest.of("items/arm_purgatory", TEN_SECONDS, test -> {
                DepotBlockEntity first = test.blockEntity(at(3, 2, 1), DepotBlockEntity.class);
                DepotBlockEntity second = test.blockEntity(at(1, 2, 1), DepotBlockEntity.class);
                test.pullLever(at(2, 3, 2));
                test.succeedWhen(() -> {
                    test.assertSecondsPassed(5);
                    ItemStack one = first.getHeldItem();
                    ItemStack two = second.getHeldItem();
                    test.check(!one.isEmpty() || !two.isEmpty(), "no item present");
                    test.check(one.isEmpty() || one.getCount() == 1, "first depot holds " + one.getCount());
                    test.check(two.isEmpty() || two.getCount() == 1, "second depot holds " + two.getCount());
                });
            }),
            GameTest.of("items/attribute_filters", TEN_SECONDS, ItemTests::attributeFilters),
            GameTest.of("items/belt_coaster", TEN_SECONDS, test -> {
                test.pullLever(at(1, 5, 5));
                test.succeedWhen(() -> {
                    int output = test.total(at(3, 8, 6));
                    test.check(output == 27, "expected 27 items out, got " + output);
                    int input = test.total(at(1, 5, 6));
                    test.check(input == 2, "expected 2 items left, got " + input);
                });
            }),
            GameTest.of("items/brass_tunnel_filtering", test -> {
                test.pullLever(at(2, 3, 2));
                test.succeedWhen(() -> {
                    test.assertContains(at(3, 2, 2), new ItemStack(item("copper_ingot"), 13));
                    test.assertContains(at(4, 2, 3), new ItemStack(item("zinc_ingot"), 4));
                    test.assertContains(at(4, 2, 4), new ItemStack(Items.IRON_INGOT, 2));
                    test.assertContains(at(4, 2, 5), new ItemStack(Items.GOLD_INGOT, 24));
                    test.assertContains(at(3, 2, 6), new ItemStack(Items.DIAMOND, 17));
                });
            }),
            GameTest.of("items/brass_tunnel_prefer_nearest", TEN_SECONDS, test -> {
                test.pullLever(at(2, 3, 2));
                setTunnelModes(test, 3, SelectionMode.PREFER_NEAREST);
                test.succeedWhen(() -> box(5, 2, 1, 5, 2, 3)
                    .forEach(pos -> test.assertContains(pos, block("brass_casing"))));
            }),
            GameTest.of("items/brass_tunnel_round_robin", TEN_SECONDS,
                test -> tunnelMode(test, SelectionMode.ROUND_ROBIN, 3)),
            GameTest.of("items/brass_tunnel_split", test -> tunnelMode(test, SelectionMode.SPLIT, 2)),
            GameTest.of("items/brass_tunnel_sync_input", TEN_SECONDS, ItemTests::tunnelSyncInput),
            GameTest.of("items/smart_observer_belt_and_funnel", TEN_SECONDS, test -> {
                test.pullLever(at(6, 3, 2));
                test.succeedWhen(() -> {
                    test.assertSecondsPassed(9);
                    test.assertBlock(Blocks.DIAMOND_BLOCK, at(5, 2, 1));
                    test.assertBlock(Blocks.DIAMOND_BLOCK, at(2, 4, 6));
                    test.assertBlock(Blocks.AIR, at(6, 2, 1));
                    test.assertBlock(Blocks.AIR, at(1, 3, 6));
                });
            }),
            GameTest.of("items/smart_observer_chutes", test -> {
                test.pullLever(at(1, 5, 2));
                test.succeedWhen(() -> test.assertBlock(Blocks.DIAMOND_BLOCK, at(1, 5, 3)));
            }),
            GameTest.of("items/smart_observer_counting", test -> {
                int single = test.total(at(3, 2, 1));
                int twin = test.total(at(2, 2, 3));
                test.succeedWhen(() -> {
                    reading(test, at(2, 3, 1), single);
                    reading(test, at(1, 3, 3), twin);
                });
            }),
            GameTest.of("items/smart_observer_filtered_storage", test -> {
                test.pullLever(at(2, 3, 1));
                test.succeedWhen(() -> {
                    test.assertLamp(at(3, 2, 3), true);
                    test.assertLamp(at(1, 2, 3), false);
                });
            }),
            GameTest.of("items/smart_observer_storage", test -> {
                test.pullLever(at(1, 3, 2));
                test.succeedWhen(() -> test.assertLamp(at(1, 2, 3), true));
            }),
            GameTest.of("items/depot_display", TEN_SECONDS, ItemTests::depotDisplay),
            GameTest.of("items/threshold_switch", test -> {
                test.assertLamp(at(2, 3, 1), false);
                IItemHandler chest = test.items(at(1, 2, 1));
                for (int i = 0; i < 18; i++) {
                    ItemHandlerHelper.insertItem(chest, new ItemStack(Items.DIAMOND, 64), false);
                }
                test.succeedWhen(() -> test.assertLamp(at(2, 3, 1), true));
            }),
            GameTest.of("items/storages", TEN_SECONDS, test -> {
                Map<String, Integer> content = test.content(at(13, 3, 1));
                test.pullLever(at(12, 3, 2));
                test.succeedWhen(() -> test.assertContent(content, at(1, 3, 1)));
            }),
            GameTest.of("items/vault_comparator_output", test -> {
                List<BlockPos> nixies = List.of(at(3, 2, 1), at(4, 2, 4), at(5, 2, 7));
                nixies.forEach(pos -> test.assertNixiePower(pos, 0));
                test.whenSecondsPassed(1, () -> test.spawnItems(at(1, 4, 1), Items.BREAD, 64 * 9));
                test.whenSecondsPassed(2, () -> test.spawnItems(at(1, 5, 4), Items.BREAD, 64 * 77));
                test.whenSecondsPassed(3, () -> test.spawnItems(at(1, 6, 8), Items.BREAD, 64 * 240));
                test.succeedWhen(() -> nixies.forEach(pos -> test.assertNixiePower(pos, 7)));
            }),
            GameTest.of("items/depot_comparator_output", test -> test.succeedWhen(() -> {
                test.assertNixiePower(at(7, 2, 1), 15);
                test.assertNixiePower(at(5, 2, 1), 15);
                test.assertNixiePower(at(3, 2, 1), 15);
                test.assertNixiePower(at(1, 2, 1), 8);
            })),
            GameTest.of("items/fan_processing", TEN_SECONDS, test -> {
                box(2, 7, 3, 11, 7, 3).forEach(pos -> test.setBlock(pos, Blocks.REDSTONE_WIRE.getDefaultState()));
                test.pullLever(at(1, 7, 3));
                test.succeedWhen(() -> {
                    for (int x : new int[] { 1, 5, 7, 9, 11 }) {
                        test.assertLamp(at(x, 2, 1), true);
                    }
                });
            }));
    }

    private static void attributeFilters(GameTestHelper test) {
        ItemStack book = ItemEnchantedBook.getEnchantedItemStack(new EnchantmentData(Enchantments.PROTECTION, 1));
        ItemStack sword = new ItemStack(Items.GOLDEN_SWORD, 1, 1);
        List<ItemStack> outputs = List.of(new ItemStack(block("brass_block")), new ItemStack(Items.APPLE),
            new ItemStack(Items.WATER_BUCKET), book, sword, new ItemStack(Items.IRON_HELMET),
            new ItemStack(Items.COAL));
        test.pullLever(at(2, 3, 1));
        test.succeedWhen(() -> {
            for (int i = 0; i < outputs.size(); i++) {
                test.assertContains(at(3 + i, 2, 1), outputs.get(i));
            }
            // Create picks the potato out as compostable, and 1.12.2 has no composter, so it runs on.
            test.assertContains(at(11, 2, 2), Items.POTATO);
            test.check(test.total(at(11, 2, 2)) == 1, "more than the potato ran on");
        });
    }

    private static void setTunnelModes(GameTestHelper test, int count, SelectionMode mode) {
        for (int z = 1; z <= count; z++) {
            BlockEntityBehaviour.get(test.world, test.absolute(at(3, 3, z)), ScrollValueBehaviour.TYPE)
                .setValue(mode.ordinal());
        }
    }

    private static void tunnelMode(GameTestHelper test, SelectionMode mode, int outputHeight) {
        test.pullLever(at(2, 3, 2));
        setTunnelModes(test, 3, mode);
        test.succeedWhen(() -> {
            int items = 0;
            for (BlockPos out : box(7, outputHeight, 1, 7, outputHeight, 3)) {
                test.assertContains(out, block("brass_casing"));
                items += test.total(out);
            }
            test.check(items == 10, "expected 10 items, got " + items);
        });
    }

    private static void tunnelSyncInput(GameTestHelper test) {
        List<BlockPos> outputs = List.of(at(7, 2, 1), at(7, 2, 2), at(7, 2, 3));
        test.pullLever(at(1, 3, 2));
        for (int z = 1; z <= 3; z++) {
            BlockEntityBehaviour.get(test.world, test.absolute(at(5, 3, z)), ScrollValueBehaviour.TYPE)
                .setValue(SelectionMode.SYNCHRONIZE.ordinal());
        }
        test.succeedWhen(() -> {
            if (test.secondsPassed() < 9) {
                test.setBlock(at(3, 4, 1), Blocks.AIR.getDefaultState());
                test.assertSecondsPassed(3);
                outputs.forEach(test::assertEmpty);
                test.setBlock(at(3, 4, 2), Blocks.AIR.getDefaultState());
                test.assertSecondsPassed(6);
                outputs.forEach(test::assertEmpty);
                test.setBlock(at(3, 4, 3), Blocks.AIR.getDefaultState());
                test.assertSecondsPassed(9);
            } else {
                outputs.forEach(out -> test.assertContains(out, block("brass_casing")));
            }
        });
    }

    private static void reading(GameTestHelper test, BlockPos nixie, int expected) {
        String text = test.blockEntity(nixie, NixieTubeBlockEntity.class).getFullText().trim();
        test.check(text.equals(Integer.toString(expected)),
            "nixie at " + GameTestHelper.text(nixie) + " reads '" + text + "', expected " + expected);
    }

    private static void depotDisplay(GameTestHelper test) {
        List<DepotBlockEntity> depots = List.of(test.blockEntity(at(2, 2, 1), DepotBlockEntity.class),
            test.blockEntity(at(1, 2, 1), DepotBlockEntity.class));
        test.pullLever(at(2, 5, 0));
        test.pullLever(at(1, 5, 0));
        test.succeedWhen(() -> {
            FlapDisplayBlockEntity display =
                test.blockEntity(at(5, 3, 1), FlapDisplayBlockEntity.class).getController();
            test.check(display != null && display.getLines().size() >= 2, "the display has no lines yet");
            for (int i = 0; i < 2; i++) {
                StringBuilder text = new StringBuilder();
                for (FlapDisplaySection section : display.getLines().get(i).getSections()) {
                    text.append(section.text == null ? "" : section.text);
                }
                String shown = text.toString().trim().toLowerCase(Locale.ROOT);
                String name = depots.get(i).getHeldItem().getDisplayName().toLowerCase(Locale.ROOT);
                test.check(shown.equals(name), "wanted '" + name + "', the display shows '" + shown + "'");
            }
        });
    }
}
