/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.AxisAlignedBB;
import zone.rong.prompt.content.logistics.chute.ChuteBlockEntity;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.BlockLever;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.box.PackageEntity;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.box.PackageStyles;
import zone.rong.prompt.content.logistics.chainConveyor.ChainConveyorBlockEntity;
import zone.rong.prompt.content.logistics.packager.PackagerBlock;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlock;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlockEntity;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlockEntity;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Package entities, addresses, the stock ticker and the chain conveyor. */
public final class PackagesCheck implements WorldCheck {

    private static final int CHAIN_LENGTH = 8;

    /** The driven wheel of a pair whose chain is taken off. */
    private static final BlockPos UNCHAINED = new BlockPos(4, 1, 4);

    /** The driven wheel of a pair where that wheel is broken. */
    private static final BlockPos BROKEN = new BlockPos(4, 1, 10);

    private static final BlockPos CHEST = new BlockPos(4, 0, 18);

    private static final BlockPos TICKER = new BlockPos(12, 0, 18);

    private static final BlockPos FURNACE = new BlockPos(20, 0, 18);

    private static final BlockPos CHUTE = new BlockPos(20, 1, 2);

    @Override
    public void build(WorldServer world, BlockPos plot) {
        buildWheels(world, plot.add(UNCHAINED));
        buildWheels(world, plot.add(BROKEN));

        BlockPos chest = plot.add(CHEST);
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        world.setBlockState(chest.up(), AllBlocks.PACKAGER.getDefaultState()
            .withProperty(PackagerBlock.FACING, EnumFacing.UP));
        world.setBlockState(chest.up(2), AllBlocks.STOCK_LINK.getDefaultState()
            .withProperty(PackagerLinkBlock.FACING, EnumFacing.DOWN));
        world.setBlockState(plot.add(TICKER), AllBlocks.STOCK_TICKER.getDefaultState());

        BlockPos furnace = plot.add(FURNACE);
        world.setBlockState(furnace, Blocks.FURNACE.getDefaultState());
        ((TileEntityFurnace) world.getTileEntity(furnace))
            .setInventorySlotContents(1, new ItemStack(Items.COAL, 8));
        world.setBlockState(furnace.west(), AllBlocks.PACKAGER.getDefaultState()
            .withProperty(PackagerBlock.FACING, EnumFacing.WEST));
        world.setBlockState(furnace.up(), Blocks.LEVER.getDefaultState()
            .withProperty(BlockLever.FACING, BlockLever.EnumOrientation.UP_X));

        IItemHandler stock = world.getTileEntity(chest)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
        for (int slot = 0; slot < stock.getSlots(); slot++) {
            stock.insertItem(slot, new ItemStack(Items.IRON_INGOT, 64), false);
        }

        UUID network = UUID.randomUUID();
        ((PackagerLinkBlockEntity) world.getTileEntity(chest.up(2))).behaviour
            .setFrequency(network);
        StockTickerBlockEntity ticker =
            (StockTickerBlockEntity) world.getTileEntity(plot.add(TICKER));
        ticker.behaviour.setFrequency(network);
        ticker.getFiltering().setFilter(new ItemStack(Items.IRON_INGOT));

        BlockPos chute = plot.add(CHUTE);
        world.setBlockState(chute.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(chute, AllBlocks.CHUTE.getDefaultState());
        world.spawnEntity(PackageEntity.fromItemStack(world,
            new Vec3d(chute.getX() + 0.5, chute.getY() + 1.5, chute.getZ() + 0.5),
            PackageItem.containing(List.of(new ItemStack(Items.APPLE)))));
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        readEntity(world, plot, failures);
        readAddresses(failures);
        readTicker(world, plot, failures);
        readPowerThroughTarget(world, plot.add(FURNACE), failures);
        readWheels(world, plot, failures);
        readPlacement(world, plot, failures);
        readChute(world, plot.add(CHUTE), failures);
        readDamage(world, plot, failures);
    }

    private static void readChute(WorldServer world, BlockPos pos, List<String> failures) {
        ChuteBlockEntity chute = (ChuteBlockEntity) world.getTileEntity(pos);
        if (!PackageItem.isPackage(chute.getItem())) {
            failures.add("a package landing on a chute did not go in");
        }
    }

    private static void readDamage(WorldServer world, BlockPos plot, List<String> failures) {
        Vec3d at = new Vec3d(plot.add(16, 2, 2));
        PackageEntity burnt = PackageEntity.fromItemStack(world, at,
            PackageItem.containing(List.of(new ItemStack(Items.APPLE))));
        world.spawnEntity(burnt);
        burnt.attackEntityFrom(DamageSource.IN_FIRE, 1);
        burnt.attackEntityFrom(DamageSource.IN_FIRE, 1);
        if (burnt.isDead || !burnt.isBurning()) {
            failures.add("a touch of fire did not leave a package burning and whole");
        }
        burnt.attackEntityFrom(DamageSource.GENERIC, 1);
        boolean spilled = world.getEntitiesWithinAABB(EntityItem.class,
                new AxisAlignedBB(at, at).grow(1.5))
            .stream().anyMatch(item -> item.getItem().getItem() == Items.APPLE);
        if (!burnt.isDead || !spilled) {
            failures.add("a struck package did not break and spill what it held");
        }
    }

    /** A motor under one wheel, and a chain from it to a wheel with no drive of its own. */
    private static void buildWheels(WorldServer world, BlockPos driven) {
        BlockPos far = driven.east(CHAIN_LENGTH);
        world.setBlockState(driven.down(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));
        world.setBlockState(driven, AllBlocks.CHAIN_CONVEYOR.getDefaultState());
        world.setBlockState(far, AllBlocks.CHAIN_CONVEYOR.getDefaultState());
        wheel(world, driven).addConnection(far.subtract(driven));
        wheel(world, far).addConnection(driven.subtract(far));
    }

    private static ChainConveyorBlockEntity wheel(WorldServer world, BlockPos pos) {
        return (ChainConveyorBlockEntity) world.getTileEntity(pos);
    }

    /** What the client builds from the spawn packet is the same box at the same size. */
    private static void readEntity(WorldServer world, BlockPos plot, List<String> failures) {
        ItemStack box = new ItemStack(PackageStyles.ALL_BOXES.stream()
            .filter(item -> item.getStyle().width() == 10 && item.getStyle().height() == 8)
            .findFirst().orElseThrow());
        PackageItem.addAddress(box, "Base North");

        PackageEntity sent = PackageEntity.fromItemStack(world, new Vec3d(plot), box);
        PackageEntity received = new PackageEntity(world);
        if (!(sent instanceof IEntityAdditionalSpawnData)) {
            failures.add("a package entity sends no spawn data, so clients never learn its box");
            return;
        }
        ByteBuf buffer = Unpooled.buffer();
        ((IEntityAdditionalSpawnData) sent).writeSpawnData(buffer);
        ((IEntityAdditionalSpawnData) received).readSpawnData(buffer);

        if (!ItemStack.areItemStacksEqual(box, received.getBox())) {
            failures.add("a package entity sent " + box + " and the client got "
                + received.getBox());
        }
        if (received.width != 10 / 16.0F || received.height != 8 / 16.0F) {
            failures.add("a ten by eight package is " + received.width + " by " + received.height
                + " blocks on the client");
        }
    }

    private static void readAddresses(List<String> failures) {
        expectMatch("Base North", "*North", true, failures);
        expectMatch("Base South", "*North", false, failures);
        expectMatch("Farm 1 A", "Farm*A", true, failures);
        expectMatch("Farm 1 B", "Farm*A", false, failures);
        expectMatch("Farm*A", "Farm 1 A", true, failures);
        expectMatch("Farm 1", "Farm ?", true, failures);
        expectMatch("Farm 12", "Farm ?", false, failures);
        expectMatch("Farm 2", "Farm [1-3]", true, failures);
        expectMatch("Farm 4", "Farm [1-3]", false, failures);
        expectMatch("Farm B", "Farm {A,B}", true, failures);
        expectMatch("Farm C", "Farm {A,B}", false, failures);
        expectMatch("Farm C", "Farm {!A}", true, failures);
        expectMatch("Farm A", "Farm {!A}", false, failures);
        expectMatch("Farm *", "Farm \\*", true, failures);
        expectMatch("Farm 1", "Farm \\*", false, failures);
        expectMatch("Farm (1)", "Farm (?)", true, failures);
        expectMatch("Farm 1", "Farm.1", false, failures);
        expectMatch("", "", true, failures);
        expectMatch("Farm", "", false, failures);
        expectMatch("", "*", true, failures);
        expectMatch("", "Farm*", false, failures);

        // A set Java cannot read matches nothing.
        expectMatch("Farm", "Farm[[]", false, failures);
    }

    private static void expectMatch(String box, String filter, boolean expected,
                                    List<String> failures) {
        if (PackageItem.matchAddress(box, filter) != expected) {
            failures.add("a package for '" + box + "' was " + (expected ? "refused" : "taken")
                + " by '" + filter + "'");
        }
    }

    private static void readTicker(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos ticker = plot.add(TICKER);
        PackagerBlockEntity packager =
            (PackagerBlockEntity) world.getTileEntity(plot.add(CHEST).up());

        world.setBlockState(ticker.east(), Blocks.REDSTONE_BLOCK.getDefaultState());
        for (int i = 0; i < 5; i++) {
            // A packager still busy with the last box would hide the extra requests.
            packager.animationTicks = 0;
            world.neighborChanged(ticker, Blocks.STONE, ticker.up());
        }
        expectBoxes(packager, 1, "a powered stock ticker and five neighbour updates", failures);

        packager.animationTicks = 0;
        world.setBlockToAir(ticker.east());
        expectBoxes(packager, 1, "taking the power away", failures);
        world.setBlockState(ticker.east(), Blocks.REDSTONE_BLOCK.getDefaultState());
        expectBoxes(packager, 2, "a second pulse", failures);
    }

    /** The lever sits on the furnace, so the packager is powered by its own target. */
    private static void readPowerThroughTarget(WorldServer world, BlockPos furnace,
                                               List<String> failures) {
        BlockPos lever = furnace.up();
        world.getBlockState(lever).getBlock().onBlockActivated(world, lever,
            world.getBlockState(lever), null, EnumHand.MAIN_HAND, EnumFacing.UP, 0, 0, 0);
        expectBoxes((PackagerBlockEntity) world.getTileEntity(furnace.west()), 1,
            "a lever on its furnace", failures);
    }

    private static void expectBoxes(PackagerBlockEntity packager, int expected, String after,
                                    List<String> failures) {
        int boxes = packager.heldBox.isEmpty() ? 0 : 1;
        for (BigItemStack queued : packager.queuedExitingPackages) {
            boxes += queued.count;
        }
        if (boxes != expected) {
            failures.add("after " + after + " the packager made " + boxes + " boxes, expected "
                + expected);
        }
    }

    private static void readWheels(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos unchained = plot.add(UNCHAINED);
        BlockPos broken = plot.add(BROKEN);
        for (BlockPos driven : new BlockPos[] { unchained, broken }) {
            float speed = wheel(world, driven).getSpeed();
            float farSpeed = wheel(world, driven.east(CHAIN_LENGTH)).getSpeed();
            if (speed == 0 || speed != farSpeed) {
                failures.add("a wheel at " + speed + " turns the one on its chain at " + farSpeed);
            }
        }

        BlockPos offset = new BlockPos(CHAIN_LENGTH, 0, 0);
        ChainConveyorBlockEntity far = wheel(world, unchained.add(offset));
        wheel(world, unchained).removeConnection(offset);
        far.removeConnection(BlockPos.ORIGIN.subtract(offset));
        if (far.getSpeed() != 0) {
            failures.add("a wheel still turns at " + far.getSpeed() + " with its chain gone");
        }
        if (wheel(world, unchained).getSpeed() == 0) {
            failures.add("taking the chain off stopped the wheel on the motor");
        }

        world.setBlockToAir(broken);
        float left = wheel(world, broken.add(offset)).getSpeed();
        if (left != 0) {
            failures.add("a wheel still turns at " + left + " with the wheel driving it broken");
        }
    }

    private static void readPlacement(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos wheel = plot.add(UNCHAINED);
        if (AllBlocks.CHAIN_CONVEYOR.get().canPlaceBlockAt(world, wheel.add(1, 0, 1))) {
            failures.add("a chain conveyor may be placed against another one");
        }
        if (!AllBlocks.CHAIN_CONVEYOR.get().canPlaceBlockAt(world, wheel.add(2, 0, 0))) {
            failures.add("a chain conveyor may not be placed two blocks from another one");
        }
        EnumFacing.Axis axis = AllBlocks.CHAIN_CONVEYOR.get().getStateForPlacement(world,
            wheel.add(2, 0, 0), EnumFacing.EAST, 0, 0, 0, 0, null, EnumHand.MAIN_HAND)
            .getValue(RotatedPillarKineticBlock.AXIS);
        if (axis != EnumFacing.Axis.Y) {
            failures.add("a chain conveyor placed against a wall turns about " + axis);
        }
    }
}
