package zone.rong.prompt.selfcheck.gametest;

import static zone.rong.prompt.selfcheck.gametest.GameTest.FIFTEEN_SECONDS;
import static zone.rong.prompt.selfcheck.gametest.GameTest.TEN_SECONDS;
import static zone.rong.prompt.selfcheck.gametest.GameTest.at;

import java.io.File;
import java.util.List;

import net.minecraft.block.BlockColored;
import net.minecraft.block.BlockStainedGlass;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import zone.rong.prompt.content.schematics.SchematicExport;
import zone.rong.prompt.content.schematics.SchematicFiles;
import zone.rong.prompt.content.schematics.SchematicItem;
import zone.rong.prompt.content.schematics.cannon.SchematicannonBlockEntity;

/** Create's {@code TestMisc} and {@code TestRegressions}. */
final class MiscTests {

    private MiscTests() {}

    static List<GameTest> tests() {
        return List.of(
            GameTest.of("misc/schematicannon", FIFTEEN_SECONDS, MiscTests::schematicannon),
            GameTest.of("misc/shearing", test -> {
                EntitySheep sheep = test.firstEntity(EntitySheep.class, at(2, 1, 2));
                BlockPos pos = sheep.getPosition();
                sheep.onSheared(ItemStack.EMPTY, test.world, pos, 0)
                    .forEach(wool -> sheep.entityDropItem(wool, 0.5F));
                test.succeedWhen(() -> test.check(
                    test.entities(EntityItem.class, at(0, -1, 0), at(4, 3, 4)).stream().anyMatch(
                        entity -> entity.getItem().getItem() == Item.getItemFromBlock(Blocks.WOOL)),
                    "no wool dropped"));
            }),
            GameTest.of("misc/smart_observer_blocks", test -> {
                test.pullLever(at(2, 2, 1));
                test.succeedWhen(() -> {
                    test.assertLamp(at(3, 4, 3), true);
                    test.assertLamp(at(1, 4, 3), false);
                });
            }),
            GameTest.of("misc/threshold_switch_pulley", test -> {
                test.runAt(10, () -> test.pullLever(at(3, 7, 1)));
                test.succeedWhen(() -> {
                    int level = test.blockEntity(at(1, 6, 1), ThresholdSwitchBlockEntity.class).getStockLevel();
                    int expected = test.absolute(at(2, 2, 1)).getY();
                    test.check(level == expected, "level is " + level + ", expected " + expected);
                });
            }),
            GameTest.of("misc/netherite_backtank", TEN_SECONDS, test -> {
                test.runAt(5, () -> {
                    EntityZombie zombie = test.spawn(new EntityZombie(test.world), at(2, 4, 3));
                    EntityArmorStand stand = test.firstEntity(EntityArmorStand.class, at(2, 2, 1));
                    for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
                        zombie.setItemStackToSlot(slot, stand.getItemStackFromSlot(slot).copy());
                    }
                });
                test.succeedWhen(() -> {
                    test.assertSecondsPassed(9);
                    test.check(test.count(EntityZombie.class, at(2, 2, 3)) > 0, "the zombie did not survive");
                });
            }),
            GameTest.of("regressions/issue9615_efficient_deployers", TEN_SECONDS, test -> {
                test.unpowerLever(at(2, 5, 0));
                test.succeedWhen(() -> {
                    test.assertBlock(Blocks.STAINED_GLASS, at(1, 3, 4));
                    test.assertProperty(at(1, 3, 4), BlockStainedGlass.COLOR, EnumDyeColor.LIME);
                });
            }));
    }

    private static void schematicannon(GameTestHelper test) {
        BlockPos first = test.absolute(at(5, 2, 1));
        BlockPos size = test.absolute(at(5, 4, 7)).subtract(first).add(1, 1, 1);
        File folder = SchematicFiles.uploads(test.world.getMinecraftServer(), "Deployer");
        File file = new File(folder, "schematicannon_gametest.nbt");
        test.check(SchematicExport.write(file, test.world, first, size), "the schematic could not be saved");
        ItemStack schematic = SchematicItem.create(AllItems.SCHEMATIC.get(), file.getName(), "Deployer", size);
        SchematicItem.deploy(schematic, new SchematicItem.Placement(test.absolute(at(1, 2, 1)), Rotation.NONE,
            Mirror.NONE));
        SchematicannonBlockEntity cannon = test.blockEntity(at(3, 2, 6), SchematicannonBlockEntity.class);
        cannon.inventory.setStackInSlot(0, schematic);
        cannon.state = SchematicannonBlockEntity.State.RUNNING;
        cannon.statusMsg = "running";
        test.succeedWhen(() -> {
            test.check(cannon.state == SchematicannonBlockEntity.State.STOPPED,
                "cannon not done: " + cannon.statusMsg);
            test.assertBlock(Blocks.WOOL, at(1, 4, 7));
            test.assertProperty(at(1, 4, 7), BlockColored.COLOR, EnumDyeColor.RED);
        });
    }
}
