package zone.rong.prompt.selfcheck.gametest;

import static zone.rong.prompt.selfcheck.gametest.GameTest.TEN_SECONDS;
import static zone.rong.prompt.selfcheck.gametest.GameTest.TWENTY_SECONDS;
import static zone.rong.prompt.selfcheck.gametest.GameTest.at;
import static zone.rong.prompt.selfcheck.gametest.GameTest.block;
import static zone.rong.prompt.selfcheck.gametest.GameTest.box;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.block.BlockCrops;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidStack;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsMovement;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsMovingInteraction;
import zone.rong.prompt.content.contraptions.bearing.MechanicalBearingBlockEntity;
import zone.rong.prompt.content.contraptions.elevator.ElevatorPulleyBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencedGearshiftBlock;

/** Create's {@code TestContraptions}. */
final class ContraptionTests {

    private ContraptionTests() {}

    static List<GameTest> tests() {
        return List.of(
            GameTest.of("contraptions/arrow_dispenser", TEN_SECONDS, ContraptionTests::arrowDispenser),
            GameTest.of("contraptions/crop_farming", TEN_SECONDS, test -> {
                test.pullLever(at(4, 3, 1));
                test.succeedWhen(() -> test.assertAnyContained(at(1, 3, 12), Items.WHEAT, Items.POTATO, Items.CARROT));
            }),
            GameTest.of("contraptions/mounted_item_extract", TWENTY_SECONDS, test -> {
                BlockPos barrel = at(1, 3, 2);
                Map<String, Integer> content = test.content(barrel);
                test.pullLever(at(1, 5, 1));
                test.succeedWhen(() -> {
                    test.assertContent(content, at(4, 2, 1));
                    test.powerLever(at(1, 5, 1));
                    test.assertEmpty(barrel);
                });
            }),
            GameTest.of("contraptions/mounted_fluid_drain", TEN_SECONDS, test -> {
                BlockPos tank = at(1, 3, 2);
                FluidStack fluid = test.tank(tank);
                test.check(fluid != null, "tank empty before starting");
                test.pullLever(at(1, 5, 1));
                test.succeedWhen(() -> {
                    test.assertFluid(fluid, at(4, 2, 1));
                    test.powerLever(at(1, 5, 1));
                    test.assertTankEmpty(tank);
                });
            }),
            GameTest.of("contraptions/ploughing", test -> {
                test.pullLever(at(3, 3, 2));
                test.succeedWhen(() -> test.assertBlock(Blocks.FARMLAND, at(4, 2, 1)));
            }),
            GameTest.of("contraptions/redstone_contacts", test -> {
                test.pullLever(at(1, 3, 2));
                test.succeedWhen(() -> test.assertBlock(Blocks.DIAMOND_BLOCK, at(5, 10, 1)));
            }),
            GameTest.of("contraptions/controls", TEN_SECONDS, ContraptionTests::controls),
            GameTest.of("contraptions/elevator", ContraptionTests::elevator),
            GameTest.of("contraptions/roller_filling", test -> {
                test.pullLever(at(7, 6, 1));
                test.succeedWhen(() -> {
                    test.assertSecondsPassed(4);
                    for (BlockPos pos : box(1, 2, 1, 4, 3, 3)) {
                        boolean existing = pos.getZ() == 2;
                        test.assertBlock(block(existing ? "railway_casing" : "andesite_casing"), pos);
                    }
                    box(1, 4, 2, 4, 4, 2).forEach(pos -> test.assertBlock(block("track"), pos));
                    test.assertEmpty(at(2, 5, 2));
                });
            }),
            GameTest.of("contraptions/roller_paving_and_clearing", TEN_SECONDS, test -> {
                test.pullLever(at(8, 5, 1));
                test.succeedWhen(() -> {
                    test.assertSecondsPassed(9);
                    box(1, 2, 1, 4, 2, 1).forEach(pos -> test.assertBlock(block("andesite_casing"), pos));
                    test.assertBlock(Blocks.AIR, at(2, 3, 1));
                });
            }),
            GameTest.of("contraptions/dispensers_dont_fight", test -> {
                test.pullLever(at(2, 3, 1));
                test.succeedWhen(() -> {
                    test.check(test.count(EntityArrow.class, at(6, 4, 1)) == 3,
                        "expected 3 arrows, found " + test.count(EntityArrow.class, at(6, 4, 1)));
                    test.check(test.count(EntityArrow.class, at(6, 6, 1)) == 0, "arrows at the top");
                    test.assertBlock(Blocks.DISPENSER, at(3, 4, 1));
                    test.assertContains(at(3, 4, 1), new ItemStack(Items.ARROW, 2));
                });
            }),
            GameTest.of("contraptions/dispensers_refill", test -> {
                test.pullLever(at(2, 3, 1));
                BlockPos barrel = at(2, 4, 1);
                BlockPos dispenser = barrel.east();
                test.succeedWhen(() -> {
                    test.assertBlock(Blocks.DISPENSER, dispenser);
                    test.assertContains(dispenser, new ItemStack(Items.SPECTRAL_ARROW, 2));
                    test.assertEmpty(barrel);
                });
            }),
            GameTest.of("contraptions/vaults_protect_fuel", test -> {
                test.pullLever(at(2, 2, 1));
                test.runAt(10, () -> test.pullLever(at(2, 2, 1)));
                test.succeedWhen(() -> {
                    test.assertLamp(at(1, 3, 3), false);
                    test.assertLamp(at(3, 3, 3), true);
                });
            }));
    }

    private static void arrowDispenser(GameTestHelper test) {
        test.pullLever(at(2, 3, 1));
        test.succeedWhen(() -> {
            test.assertSecondsPassed(7);
            int arrows = test.entities(EntityArrow.class, at(0, 5, 0), at(4, 5, 4)).size();
            test.check(arrows == 4, "expected 4 arrows, found " + arrows);
            test.powerLever(at(2, 3, 1));
            test.assertContains(at(2, 5, 2), Items.ARROW);
        });
    }

    private static void controls(GameTestHelper test) {
        BlockPos button = at(5, 5, 4);
        AtomicInteger step = new AtomicInteger(1);
        List<BlockPos> dirt = List.of(at(4, 2, 6), at(2, 2, 4), at(4, 2, 2));
        List<BlockPos> wheat = List.of(at(4, 3, 7), at(1, 3, 4), at(4, 3, 1));
        test.whenSecondsPassed(1, () -> test.pressButton(button));
        test.succeedWhen(() -> {
            test.assertBlock(Blocks.STONE_BUTTON, button);
            test.assertProperty(at(4, 5, 4), SequencedGearshiftBlock.STATE, 0);
            if (step.get() == 4) {
                return;
            }
            MechanicalBearingBlockEntity bearing =
                test.blockEntity(at(4, 4, 4), MechanicalBearingBlockEntity.class);
            test.check(bearing.getMovedContraption() != null, "contraption not assembled");
            Contraption contraption = bearing.getMovedContraption().getContraption();
            switch (step.get()) {
                case 1 -> {
                    test.assertBlock(Blocks.FARMLAND, dirt.get(0));
                    test.assertProperty(wheat.get(0), BlockCrops.AGE, 0);
                    toggle(test, contraption, "mechanical_harvester");
                }
                case 2 -> {
                    test.assertBlock(Blocks.FARMLAND, dirt.get(1));
                    test.assertProperty(wheat.get(1), BlockCrops.AGE, 7);
                    toggle(test, contraption, "mechanical_plough");
                }
                default -> {
                    test.assertBlock(Blocks.DIRT, dirt.get(2));
                    test.assertProperty(wheat.get(2), BlockCrops.AGE, 7);
                }
            }
            test.pressButton(button);
            test.fail("waiting after step " + step.getAndIncrement());
        });
    }

    /** Uses the contraption's controls for one kind of actor, as a player would. */
    private static void toggle(GameTestHelper test, Contraption contraption, String actor) {
        for (var entry : contraption.getInteractors().entrySet()) {
            if (!(entry.getValue() instanceof ContraptionControlsMovingInteraction controls)) {
                continue;
            }
            for (Contraption.Actor candidate : contraption.getActors()) {
                if (candidate.info.pos().equals(entry.getKey()) && candidate.context != null
                    && ContraptionControlsMovement.getFilter(candidate.context).getItem()
                        == GameTest.item(actor)) {
                    controls.handlePlayerInteraction(FakePlayerFactory.getMinecraft(test.world),
                        EnumHand.MAIN_HAND, entry.getKey(), contraption.entity);
                    return;
                }
            }
        }
        test.fail("no controls for " + actor);
    }

    private static void elevator(GameTestHelper test) {
        BlockPos pulley = at(5, 12, 3);
        BlockPos lever = at(1, 11, 2);
        test.runAt(1, () -> test.spawn(new EntityCow(test.world), at(4, 4, 2)));
        test.runAt(15, () -> test.blockEntity(pulley, ElevatorPulleyBlockEntity.class).clicked());
        test.succeedWhen(() -> {
            test.assertSecondsPassed(1);
            if (!test.leverPowered(lever)) {
                test.firstEntity(ControlledContraptionEntity.class, at(4, 2, 2));
                test.assertLamp(at(2, 12, 2), false);
                test.assertLamp(at(2, 3, 2), true);
                test.check(test.blockEntity(at(5, 12, 1), ElevatorPulleyBlockEntity.class).getMirrorParent() != null,
                    "secondary pulley has no parent");
                test.pullLever(lever);
                test.fail("waiting for the elevator to rise");
            }
            test.assertLamp(at(2, 12, 2), true);
            test.assertLamp(at(2, 3, 2), false);
            test.check(test.count(EntityCow.class, at(4, 13, 2)) > 0, "the cow did not ride up");
            test.blockEntity(pulley, ElevatorPulleyBlockEntity.class).clicked();
        });
    }
}
