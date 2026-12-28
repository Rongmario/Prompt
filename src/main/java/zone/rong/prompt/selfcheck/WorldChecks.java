/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck;

import zone.rong.prompt.selfcheck.world.AdvancementCheck;
import zone.rong.prompt.selfcheck.world.WhistleCheck;
import zone.rong.prompt.selfcheck.world.ComputerCraftCheck;
import zone.rong.prompt.selfcheck.world.CommandCheck;
import zone.rong.prompt.selfcheck.world.CompatCheck;
import zone.rong.prompt.selfcheck.world.SchematicannonCheck;
import zone.rong.prompt.selfcheck.world.DisplayLinkCheck;
import zone.rong.prompt.selfcheck.world.LecternControllerCheck;
import zone.rong.prompt.selfcheck.world.NixieCheck;
import zone.rong.prompt.selfcheck.world.PlacementCheck;
import zone.rong.prompt.selfcheck.world.ClipboardCheck;
import zone.rong.prompt.selfcheck.world.WorldshaperCheck;
import zone.rong.prompt.selfcheck.world.CurvedTrackCheck;
import zone.rong.prompt.selfcheck.world.VaultChuteCheck;
import zone.rong.prompt.selfcheck.world.TableClothShopCheck;
import zone.rong.prompt.selfcheck.world.FactoryGaugeCheck;
import zone.rong.prompt.selfcheck.world.StockKeeperCheck;
import zone.rong.prompt.selfcheck.world.PackageOrderCheck;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import zone.rong.prompt.selfcheck.world.CouplingAndSettingsCheck;
import zone.rong.prompt.selfcheck.world.ContraptionControlsCheck;
import zone.rong.prompt.selfcheck.world.DispenserCheck;
import zone.rong.prompt.selfcheck.world.ValueBoxCheck;
import zone.rong.prompt.selfcheck.world.WrenchCheck;
import zone.rong.prompt.selfcheck.world.BlockEntityLifecycleCheck;
import zone.rong.prompt.selfcheck.world.BurnersAndFluidsCheck;
import zone.rong.prompt.selfcheck.world.CartsAndActorsCheck;
import zone.rong.prompt.selfcheck.world.ClientBaseCheck;
import zone.rong.prompt.selfcheck.world.CartAndContactCheck;
import zone.rong.prompt.selfcheck.world.ContraptionCoreCheck;
import zone.rong.prompt.selfcheck.world.ContraptionMoversCheck;
import zone.rong.prompt.selfcheck.world.DecorationCheck;
import zone.rong.prompt.selfcheck.world.SchematicCheck;
import zone.rong.prompt.selfcheck.world.EquipmentCheck;
import zone.rong.prompt.selfcheck.world.FiltersCheck;
import zone.rong.prompt.selfcheck.world.GlueSelectionCheck;
import zone.rong.prompt.selfcheck.world.ItemLossCheck;
import zone.rong.prompt.selfcheck.world.ItemTransportCheck;
import zone.rong.prompt.selfcheck.world.ArmCheck;
import zone.rong.prompt.selfcheck.world.ControlsCheck;
import zone.rong.prompt.selfcheck.world.FluidTransportCheck;
import zone.rong.prompt.selfcheck.world.GoggleCheck;
import zone.rong.prompt.selfcheck.world.InventoryCheck;
import zone.rong.prompt.selfcheck.world.LogisticsCheck;
import zone.rong.prompt.selfcheck.world.KineticCoreCheck;
import zone.rong.prompt.selfcheck.world.KineticMachinesCheck;
import zone.rong.prompt.selfcheck.world.ChainRoutingCheck;
import zone.rong.prompt.selfcheck.world.PackagesCheck;
import zone.rong.prompt.selfcheck.world.PortableInterfaceCheck;
import zone.rong.prompt.selfcheck.world.ContraptionSeatCheck;
import zone.rong.prompt.selfcheck.world.MachineMovementCheck;
import zone.rong.prompt.selfcheck.world.ProductionCheck;
import zone.rong.prompt.selfcheck.world.RollerCheck;
import zone.rong.prompt.selfcheck.world.SailAndErrorCheck;
import zone.rong.prompt.selfcheck.world.RedstoneCheck;
import zone.rong.prompt.selfcheck.world.RedstoneUseCheck;
import zone.rong.prompt.selfcheck.world.ToolUseCheck;
import zone.rong.prompt.selfcheck.world.RelayRenderingCheck;
import zone.rong.prompt.selfcheck.world.SurvivalCheck;
import zone.rong.prompt.selfcheck.world.TrainsCheck;

/** The plots and the checks that stand on them. */
final class WorldChecks {

    private static final Logger LOGGER = LogManager.getLogger("PromptWorldCheck");

    private static final int COLUMNS = 5;

    private static final int SPACING = 32;

    /** Every row stays inside the player's view distance and clear of the builds at the origin. */
    private static final int[] ROWS = { 48, 80, -56, -88, 112, -120, 144, -152, 176, -184, 208, -216 };

    private static final List<WorldCheck> CHECKS = List.of(
        new BlockEntityLifecycleCheck(),
        new KineticCoreCheck(),
        new KineticMachinesCheck(),
        new ContraptionMoversCheck(),
        new ContraptionCoreCheck(),
        new CartsAndActorsCheck(),
        new ItemTransportCheck(),
        new LogisticsCheck(),
        new ArmCheck(),
        new ControlsCheck(),
        new GoggleCheck(),
        new InventoryCheck(),
        new FluidTransportCheck(),
        new PackagesCheck(),
        new ChainRoutingCheck(),
        new FiltersCheck(),
        new RedstoneCheck(),
        new EquipmentCheck(),
        new BurnersAndFluidsCheck(),
        new TrainsCheck(),
        new DecorationCheck(),
        new SchematicCheck(),
        new SchematicannonCheck(),
        new CompatCheck(),
        new CommandCheck(),
        new ClientBaseCheck(),
        new RelayRenderingCheck(),
        new SurvivalCheck(),
        new ItemLossCheck(),
        new ProductionCheck(),
        new GlueSelectionCheck(),
        new PortableInterfaceCheck(),
        new MachineMovementCheck(),
        new ContraptionSeatCheck(),
        new RollerCheck(),
        new CartAndContactCheck(),
        new SailAndErrorCheck(),
        new CouplingAndSettingsCheck(),
        new ValueBoxCheck(),
        new WrenchCheck(),
        new DispenserCheck(),
        new ContraptionControlsCheck(),
        new PackageOrderCheck(),
        new TableClothShopCheck(),
        new VaultChuteCheck(),
        new CurvedTrackCheck(),
        new StockKeeperCheck(),
        new FactoryGaugeCheck(),
        new RedstoneUseCheck(),
        new ToolUseCheck(),
        new DisplayLinkCheck(),
        new LecternControllerCheck(),
        new NixieCheck(),
        new ClipboardCheck(),
        new WorldshaperCheck(),
        new PlacementCheck(),
        new ComputerCraftCheck(),
        new AdvancementCheck(),
        new WhistleCheck());

    private WorldChecks() {}

    static void build(WorldServer world, List<String> failures) {
        for (int i = 0; i < CHECKS.size(); i++) {
            WorldCheck check = CHECKS.get(i);
            BlockPos plot = plot(i);
            guard(name(check) + " build", failures, () -> check.build(world, plot));
        }
    }

    static void read(WorldServer world, List<String> failures) {
        for (int i = 0; i < CHECKS.size(); i++) {
            WorldCheck check = CHECKS.get(i);
            BlockPos plot = plot(i);
            guard(name(check) + " read", failures, () -> check.read(world, plot, failures));
        }
        LOGGER.info("read {} plots", CHECKS.size());
    }

    /** A check that throws has failed, and the ones after it still run. */
    static void guard(String what, List<String> failures, Runnable body) {
        try {
            body.run();
        } catch (RuntimeException | LinkageError | AssertionError error) {
            LOGGER.error("{} threw", what, error);
            failures.add(what + " threw " + error);
        }
    }

    private static BlockPos plot(int index) {
        return new BlockPos((index % COLUMNS - 2) * SPACING, 4, ROWS[index / COLUMNS]);
    }

    private static String name(WorldCheck check) {
        return check.getClass().getSimpleName();
    }
}
