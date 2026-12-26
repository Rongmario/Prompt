/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.box.PackageStyles;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorPackage;
import zone.rong.prompt.content.logistics.packagePort.PackagePortTarget;
import zone.rong.prompt.content.logistics.packagePort.frogport.FrogportBlockEntity;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * Three wheels in a Y, with a frogport beside the wheel at the end of one leg and another beside
 * the chain of the other. Boxes must find their own port.
 */
public final class ChainRoutingCheck implements WorldCheck {

    private static final BlockPos HUB = new BlockPos(9, 3, 3);

    private static final BlockPos LEG_A = new BlockPos(-6, 0, 5);

    private static final BlockPos LEG_B = new BlockPos(6, 0, 5);

    private static final BlockPos PORT_A = LEG_A.add(0, -1, 2);

    private static final BlockPos PORT_B = new BlockPos(3, -1, 3);

    /** Long enough for several laps of every wheel at the motor's speed. */
    private static final int LIMIT = 3000;

    @Override
    public void build(WorldServer world, BlockPos plot) {
        BlockPos hub = plot.add(HUB);
        world.setBlockState(hub.down(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));
        world.setBlockState(hub, AllBlocks.CHAIN_CONVEYOR.getDefaultState());
        for (BlockPos leg : new BlockPos[] { LEG_A, LEG_B }) {
            world.setBlockState(hub.add(leg), AllBlocks.CHAIN_CONVEYOR.getDefaultState());
            wheel(world, hub).addConnection(leg);
            wheel(world, hub.add(leg)).addConnection(BlockPos.ORIGIN.subtract(leg));
        }
        buildPort(world, hub.add(PORT_A), "A",
            new PackagePortTarget.Chain(LEG_A.subtract(PORT_A), 0, BlockPos.ORIGIN, false));
        buildPort(world, hub.add(PORT_B), "B",
            new PackagePortTarget.Chain(BlockPos.ORIGIN.subtract(PORT_B), 3, LEG_B, false));
    }

    private static void buildPort(WorldServer world, BlockPos pos, String address,
                                  PackagePortTarget target) {
        world.setBlockState(pos.down(), Blocks.CHEST.getDefaultState());
        world.setBlockState(pos, AllBlocks.PACKAGE_FROGPORT.getDefaultState());
        FrogportBlockEntity port = (FrogportBlockEntity) world.getTileEntity(pos);
        port.setAddressFilter(address);
        port.setTarget(target);
    }

    private static ChainConveyorBlockEntity wheel(WorldServer world, BlockPos pos) {
        return (ChainConveyorBlockEntity) world.getTileEntity(pos);
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos hub = plot.add(HUB);
        ChainConveyorBlockEntity wheel = wheel(world, hub);
        if (wheel.getSpeed() == 0) {
            failures.add("the motor did not turn the hub wheel");
            return;
        }

        wheel.addLoopingPackage(new ChainConveyorPackage(180, box("A")));
        wheel.addLoopingPackage(new ChainConveyorPackage(200, box("B")));
        run(world, hub, () -> boxes(world, hub.add(PORT_A), "A") == 1
            && boxes(world, hub.add(PORT_B), "B") == 1);
        expect(failures, "box for A in the chest under port A",
            boxes(world, hub.add(PORT_A), "A"), 1);
        expect(failures, "box for B in the chest under port B",
            boxes(world, hub.add(PORT_B), "B"), 1);

        ItemHandlerHelper.insertItem(chest(world, hub.add(PORT_A)), box("B"), false);
        run(world, hub, () -> boxes(world, hub.add(PORT_B), "B") == 2);
        expect(failures, "box for B sent from under port A",
            boxes(world, hub.add(PORT_B), "B"), 2);

        for (int i = wheel.packageCount(); i < 20; i++) {
            wheel.addLoopingPackage(new ChainConveyorPackage(i * 18, box("Nowhere")));
        }
        if (wheel.canAcceptPackagesFor(BlockPos.ORIGIN)) {
            failures.add("a wheel holding " + wheel.packageCount() + " boxes took a 21st");
        }
    }

    private static void run(WorldServer world, BlockPos hub, java.util.function.BooleanSupplier done) {
        for (int i = 0; i < LIMIT && !done.getAsBoolean(); i++) {
            for (BlockPos offset : new BlockPos[] {
                BlockPos.ORIGIN, LEG_A, LEG_B, PORT_A, PORT_B }) {
                ((ITickable) world.getTileEntity(hub.add(offset))).update();
            }
        }
    }

    private static ItemStack box(String address) {
        ItemStack box = PackageStyles.getDefaultBox();
        PackageItem.addAddress(box, address);
        return box;
    }

    private static IItemHandler chest(WorldServer world, BlockPos port) {
        return world.getTileEntity(port.down())
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
    }

    private static int boxes(WorldServer world, BlockPos port, String address) {
        IItemHandler chest = chest(world, port);
        int found = 0;
        for (int slot = 0; slot < chest.getSlots(); slot++) {
            ItemStack stack = chest.getStackInSlot(slot);
            if (PackageItem.isPackage(stack) && address.equals(PackageItem.getAddress(stack))) {
                found += stack.getCount();
            }
        }
        return found;
    }

    private static void expect(List<String> failures, String what, int actual, int expected) {
        if (actual != expected) {
            failures.add(what + ": " + actual + ", expected " + expected);
        }
    }
}
