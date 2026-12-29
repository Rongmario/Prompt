package zone.rong.prompt.selfcheck.gametest;

import static zone.rong.prompt.selfcheck.gametest.GameTest.FIFTEEN_SECONDS;
import static zone.rong.prompt.selfcheck.gametest.GameTest.TEN_SECONDS;
import static zone.rong.prompt.selfcheck.gametest.GameTest.TWENTY_SECONDS;
import static zone.rong.prompt.selfcheck.gametest.GameTest.at;
import static zone.rong.prompt.selfcheck.gametest.GameTest.box;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import net.minecraft.block.BlockCauldron;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.BlockPlanks;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionUtils;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.fluids.valve.FluidValveBlock;
import zone.rong.prompt.content.kinetics.crank.ValveHandleBlockEntity;
import zone.rong.prompt.content.kinetics.gauge.SpeedGaugeBlockEntity;
import zone.rong.prompt.content.kinetics.gauge.StressGaugeBlockEntity;
import zone.rong.prompt.content.kinetics.waterwheel.WaterWheelBlockEntity;

/** Create's {@code TestFluids}. */
final class FluidTests {

    private FluidTests() {}

    static List<GameTest> tests() {
        return List.of(
            GameTest.of("fluids/hose_pulley_transfer", TWENTY_SECONDS, FluidTests::hosePulley),
            GameTest.of("fluids/in_world_pumping_out", test -> {
                test.pullLever(at(4, 3, 3));
                test.succeedWhen(() -> {
                    test.assertWater(at(2, 2, 2), true);
                    test.assertTankEmpty(at(5, 2, 2));
                });
            }),
            GameTest.of("fluids/in_world_pumping_in", test -> {
                test.pullLever(at(4, 3, 3));
                test.succeedWhen(() -> {
                    test.assertBlock(Blocks.AIR, at(2, 2, 2));
                    test.assertFluid(new FluidStack(FluidRegistry.WATER, 1000), at(5, 2, 2));
                });
            }),
            GameTest.of("fluids/steam_engine", test -> {
                test.pullLever(at(4, 3, 3));
                test.succeedWhen(() -> {
                    float capacity = test.blockEntity(at(5, 2, 5), StressGaugeBlockEntity.class).getCapacity();
                    test.check(Math.abs(capacity - 2048) <= 1, "capacity is " + capacity);
                    float speed = Math.abs(test.blockEntity(at(4, 2, 5), SpeedGaugeBlockEntity.class).getSpeed());
                    test.check(Math.abs(speed - 16) <= 1, "speed is " + speed);
                });
            }),
            GameTest.of("fluids/3_pipe_combine", TWENTY_SECONDS, test -> {
                BlockPos[] tanks = { at(5, 2, 1), at(5, 2, 2), at(5, 2, 3) };
                int initial = test.fluidIn(tanks);
                test.flip(at(2, 2, 2));
                test.succeedWhen(() -> {
                    test.assertSecondsPassed(13);
                    for (BlockPos tank : tanks) {
                        test.assertTankEmpty(tank);
                    }
                    int moved = test.fluidIn(at(1, 2, 2));
                    test.check(moved == initial, "expected " + initial + " to move, got " + moved);
                });
            }),
            GameTest.of("fluids/3_pipe_split", TEN_SECONDS, test -> {
                BlockPos[] tanks = { at(5, 2, 1), at(5, 2, 2), at(5, 2, 3) };
                int total = test.fluidIn(tanks) + test.fluidIn(at(1, 2, 2));
                test.flip(at(2, 2, 2));
                test.succeedWhen(() -> {
                    test.assertSecondsPassed(7);
                    test.assertTankEmpty(at(1, 2, 2));
                    int split = test.fluidIn(tanks);
                    test.check(split == total, "expected " + total + " in the tanks, got " + split);
                });
            }),
            GameTest.of("fluids/large_waterwheel", TEN_SECONDS, test -> waterwheel(test, at(4, 3, 2), 4, 512,
                at(6, 2, 2), at(2, 2, 2), List.of(at(4, 5, 1), at(4, 5, 3)), at(3, 8, 1), at(5, 7, 1))),
            GameTest.of("fluids/small_waterwheel", TEN_SECONDS, test -> waterwheel(test, at(3, 2, 2), 8, 256,
                at(4, 2, 2), at(2, 2, 2), List.of(at(3, 3, 1), at(3, 3, 3)), at(2, 6, 1), at(4, 5, 1))),
            GameTest.of("fluids/waterwheel_materials", FIFTEEN_SECONDS, FluidTests::waterwheelMaterials),
            GameTest.of("fluids/smart_observer_pipes", test -> {
                test.pullLever(at(3, 3, 1));
                test.succeedWhen(() -> {
                    test.assertFluid(new FluidStack(FluidRegistry.WATER, 2000), at(1, 2, 4));
                    test.assertBlock(Blocks.DIAMOND_BLOCK, at(3, 4, 4));
                });
            }),
            GameTest.of("fluids/threshold_switch", TWENTY_SECONDS, FluidTests::thresholdSwitch),
            GameTest.of("fluids/open_pipes", FluidTests::openPipes),
            GameTest.of("fluids/spouting", TEN_SECONDS, FluidTests::spouting));
    }

    private static void hosePulley(GameTestHelper test) {
        test.pullLever(at(7, 7, 5));
        test.succeedWhen(() -> {
            test.assertSecondsPassed(15);
            box(2, 3, 2, 4, 5, 4).forEach(pos -> test.assertWater(pos, true));
            box(8, 3, 2, 10, 5, 4).forEach(pos -> test.assertBlock(Blocks.AIR, pos));
            NBTTagCompound saved = test.blockEntity(at(4, 7, 3), TileEntity.class)
                .writeToNBT(new NBTTagCompound());
            test.check(FluidStack.loadFluidStackFromNBT(saved.getCompoundTag("Tank")) == null,
                "the pulley still holds " + saved.getCompoundTag("Tank"));
        });
    }

    private static void waterwheel(GameTestHelper test, BlockPos wheel, float rpm, float units, BlockPos leftEnd,
                                   BlockPos rightEnd, List<BlockPos> edges, BlockPos openLever, BlockPos leftLever) {
        test.pullLever(openLever);
        test.succeedWhen(() -> {
            edges.forEach(pos -> test.assertWater(pos, false));
            test.assertWater(rightEnd, true);
            boolean oneSided = test.leverPowered(leftLever);
            test.assertWater(leftEnd, !oneSided);
            float speed = test.blockEntity(wheel.north(), SpeedGaugeBlockEntity.class).getSpeed();
            float capacity = test.blockEntity(wheel.south(), StressGaugeBlockEntity.class).getCapacity();
            test.check(Math.abs(speed - (oneSided ? rpm : 0)) <= 0.01F, "speed is " + speed);
            test.check(Math.abs(capacity - (oneSided ? units : 0)) <= 0.01F, "capacity is " + capacity);
            if (!oneSided) {
                test.powerLever(leftLever);
                test.fail("waiting for one side to stop flowing");
            }
        });
    }

    private static void waterwheelMaterials(GameTestHelper test) {
        List<BlockPlanks.EnumType> planks = new ArrayList<>(List.of(BlockPlanks.EnumType.values()));
        List<BlockPos> chests = List.of(at(6, 4, 2), at(6, 4, 3));
        test.runAt(3, () -> chests.forEach(chest -> planks.forEach(plank -> ItemHandlerHelper.insertItem(
            test.items(chest), new ItemStack(Blocks.PLANKS, 1, plank.getMetadata()), false))));
        test.pullLever(at(5, 3, 1));
        test.succeedWhen(() -> {
            BlockPlanks.EnumType plank = planks.get(0);
            for (BlockPos wheel : List.of(at(4, 2, 2), at(3, 3, 3))) {
                var material = test.blockEntity(wheel, WaterWheelBlockEntity.class).material;
                test.check(material == Blocks.PLANKS.getDefaultState().withProperty(BlockPlanks.VARIANT, plank),
                    "the wheel at " + GameTestHelper.text(wheel) + " has not taken " + plank + ", but " + material);
            }
            planks.remove(0);
            for (BlockPos chest : chests) {
                IItemHandler deployer = test.items(chest.down(2));
                for (int slot = 0; slot < deployer.getSlots(); slot++) {
                    deployer.extractItem(slot, Integer.MAX_VALUE, false);
                }
            }
            test.check(planks.isEmpty(), planks.size() + " kinds of planks left");
        });
    }

    private static void thresholdSwitch(GameTestHelper test) {
        BlockPos lamp = at(1, 3, 1);
        test.succeedWhen(() -> {
            if (!test.state(at(4, 2, 3)).getValue(FluidValveBlock.ENABLED)) {
                open(test, at(4, 2, 4));
                test.fail("filling the first four buckets");
            } else if (!test.state(at(2, 2, 3)).getValue(FluidValveBlock.ENABLED)) {
                test.assertTankEmpty(at(5, 2, 3));
                test.assertLamp(lamp, false);
                open(test, at(2, 2, 4));
                test.fail("filling the second four buckets");
            } else if (!test.state(at(3, 3, 1)).getValue(FluidValveBlock.ENABLED)) {
                test.assertTankEmpty(at(1, 2, 3));
                test.assertLamp(lamp, true);
                open(test, at(3, 3, 2));
                test.fail("draining");
            }
            test.assertTankEmpty(at(2, 2, 1));
            test.assertLamp(lamp, false);
        });
    }

    private static void open(GameTestHelper test, BlockPos handle) {
        test.blockEntity(handle, ValveHandleBlockEntity.class).activate(false);
    }

    private static void openPipes(GameTestHelper test) {
        EntityZombie first = test.spawn(new EntityZombie(test.world), at(4, 2, 1));
        EntityZombie second = test.spawn(new EntityZombie(test.world), at(4, 2, 3));
        test.pullLever(at(2, 4, 2));
        AtomicBoolean applying = new AtomicBoolean(true);
        test.succeedWhen(() -> {
            if (applying.get()) {
                test.check(first.isBurning(), "not ignited");
                test.check(!second.getActivePotionEffects().isEmpty(), "no effects");
                applying.set(false);
                test.pullLever(at(2, 4, 2));
                test.pullLever(at(3, 5, 2));
                test.fail("waiting for the effects to be removed");
            }
            test.check(!first.isBurning(), "not extinguished");
            test.check(second.getActivePotionEffects().isEmpty(), "still has effects");
        });
    }

    /** 1.12.2 has no lava cauldron and no mud, so those two outputs go unchecked. */
    private static void spouting(GameTestHelper test) {
        BlockPos farmland = at(3, 2, 3);
        BlockPos depot = at(5, 2, 1);
        test.pullLever(at(2, 3, 2));
        test.succeedWhen(() -> {
            test.assertProperty(farmland, BlockFarmland.MOISTURE, 7);
            test.assertProperty(farmland.east(4), BlockCauldron.LEVEL, 3);
            test.assertContains(depot, Items.WATER_BUCKET);
            test.assertContains(depot.east(), PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM),
                PotionTypes.WATER));
            test.assertContains(depot.east(2), Blocks.GRASS);
        });
    }
}
