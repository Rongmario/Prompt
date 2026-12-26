/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.belt.BeltHelper;
import zone.rong.prompt.content.kinetics.belt.BeltSlicer;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.kinetics.belt.item.BeltConnectorItem;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.logistics.box.PackageEntity;
import zone.rong.prompt.content.logistics.box.PackageStyles;
import zone.rong.prompt.content.logistics.chute.ChuteBlockEntity;
import zone.rong.prompt.content.logistics.depot.DepotBehaviour;
import zone.rong.prompt.content.logistics.depot.EjectorBlock;
import zone.rong.prompt.content.logistics.depot.EjectorBlockEntity;
import zone.rong.prompt.content.logistics.depot.EjectorPlacementPacket;
import zone.rong.prompt.content.logistics.funnel.BeltFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.FunnelBlock;
import zone.rong.prompt.content.logistics.tunnel.BrassTunnelBlockEntity;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Belts under the hand and the wrench, and what funnels, depots, chutes and ejectors accept. */
public final class LogisticsCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        // One belt to shorten, two to join, and a turning one for a dropped item and a pig.
        belt(world, plot.add(1, 0, 1), 5);
        belt(world, plot.add(1, 0, 3), 3);
        belt(world, plot.add(4, 0, 3), 3);
        belt(world, plot.add(1, 0, 6), 6);
        motor(world, plot.add(1, 0, 5), EnumFacing.SOUTH, 64);

        // A funnel on its back over a chest, watched by a smart observer, and one for a package.
        for (int x : new int[] {1, 4}) {
            world.setBlockState(plot.add(x, 0, 10), Blocks.CHEST.getDefaultState());
            world.setBlockState(plot.add(x, 1, 10), AllBlocks.ANDESITE_FUNNEL.get().getDefaultState()
                .withProperty(FunnelBlock.FACING, EnumFacing.UP));
        }
        world.setBlockState(plot.add(2, 1, 10), AllBlocks.CONTENT_OBSERVER.get().getDefaultState()
            .withProperty(SmartObserverBlock.FACING, EnumFacing.WEST));

        // A depot with a funnel drawing from it into a chest.
        world.setBlockState(plot.add(8, 0, 10), AllBlocks.DEPOT.get().getDefaultState());
        world.setBlockState(plot.add(8, 1, 11), Blocks.CHEST.getDefaultState());
        world.setBlockState(plot.add(8, 1, 10), AllBlocks.ANDESITE_BELT_FUNNEL.get().getDefaultState()
            .withProperty(BeltFunnelBlock.HORIZONTAL_FACING, EnumFacing.NORTH)
            .withProperty(BeltFunnelBlock.SHAPE, BeltFunnelBlock.Shape.PULLING));
        world.setBlockState(plot.add(11, 0, 10), AllBlocks.DEPOT.get().getDefaultState());

        // A fan lifting an item up three chutes into a chest.
        motor(world, plot.add(14, 0, 10), EnumFacing.UP, 256);
        world.setBlockState(plot.add(14, 1, 10), AllBlocks.ENCASED_FAN.get().getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));
        for (int y = 2; y <= 4; y++) {
            world.setBlockState(plot.add(14, y, 10), AllBlocks.CHUTE.get().getDefaultState());
        }
        world.setBlockState(plot.add(14, 5, 10), Blocks.CHEST.getDefaultState());

        world.setBlockState(plot.add(17, 0, 10), AllBlocks.WEIGHTED_EJECTOR.get().getDefaultState()
            .withProperty(EjectorBlock.HORIZONTAL_FACING, EnumFacing.NORTH));
        motor(world, plot.add(16, 0, 10), EnumFacing.EAST, 128);

        belt(world, plot.add(1, 0, 14), 3);
        world.setBlockState(plot.add(2, 0, 13), AllBlocks.DEPOT.get().getDefaultState());
        world.setBlockState(plot.add(2, 0, 15), AllBlocks.DEPOT.get().getDefaultState());
        world.setBlockState(plot.add(2, 1, 14), AllBlocks.BRASS_TUNNEL.get().getDefaultState());
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        FakePlayer player = FakePlayerFactory.getMinecraft(world);
        player.capabilities.isCreativeMode = true;
        try {
            this.checkShortening(world, plot.add(1, 0, 1), player, failures);
            this.checkJoining(world, plot.add(1, 0, 3), player, failures);
        } finally {
            player.capabilities.isCreativeMode = false;
        }
        this.checkHand(world, plot.add(1, 0, 6), player, failures);
        this.checkFunnels(world, plot, failures);
        this.checkDepots(world, plot, player, failures);
        this.checkChutes(world, plot, failures);
        this.checkEjector(world, plot.add(17, 0, 10), player, failures);
        this.checkTunnel(world, plot.add(2, 1, 14), failures);
    }

    private void checkShortening(WorldServer world, BlockPos start, FakePlayer player,
                                 List<String> failures) {
        insert(world, start.east(2), new ItemStack(Items.IRON_INGOT));
        List<BlockPos> chain = BeltBlock.getBeltChain(world, controller(world, start).getPos());
        BlockPos end = chain.get(chain.size() - 1);
        BlockPos step = end.subtract(chain.get(chain.size() - 2));
        IBlockState state = world.getBlockState(end);
        BeltSlicer.useWrench(state, world, end, player, EnumFacing.UP,
            new Vec3d(0.5, 0.8, 0.5).add(new Vec3d(step).scale(0.4)));
        expect(failures, "length of a belt after wrenching its end", 4,
            controller(world, chain.get(0)).beltLength);
        expect(failures, "items on the shortened belt", 1, items(world, chain.get(0)));
    }

    private void checkJoining(WorldServer world, BlockPos start, FakePlayer player,
                              List<String> failures) {
        insert(world, start.east(1), new ItemStack(Items.IRON_INGOT));
        insert(world, start.east(4), new ItemStack(Items.GOLD_INGOT));
        BlockPos near = start.east(2);
        BeltSlicer.useConnector(world.getBlockState(near), world, near, player,
            new Vec3d(0.9, 0.8, 0.5));
        expect(failures, "length of two joined belts", 6, controller(world, start).beltLength);
        expect(failures, "items on the joined belt", 2, items(world, start));
    }

    private void checkHand(WorldServer world, BlockPos start, FakePlayer player,
                           List<String> failures) {
        BlockPos pos = start.east(2);
        world.getBlockState(pos).getBlock().addCollisionBoxToList(world.getBlockState(pos), world, pos,
            new AxisAlignedBB(pos), new ArrayList<>(), null, false);
        BeltBlockEntity belt = controller(world, start);
        for (TransportedItemStack item : new ArrayList<>(belt.getInventory().getTransportedItems())) {
            belt.getInventory().getTransportedItems().remove(item);
        }

        EntityItem dropped = new EntityItem(world, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5,
            new ItemStack(Items.IRON_INGOT));
        dropped.motionY = -0.1;
        world.spawnEntity(dropped);
        world.getBlockState(pos).getBlock().onEntityCollision(world, pos, world.getBlockState(pos),
            dropped);
        expect(failures, "items on a belt one was dropped onto", 1, items(world, start));

        player.inventory.clear();
        TransportedItemStack riding = belt.getInventory().getTransportedItems().isEmpty() ? null
            : belt.getInventory().getTransportedItems().get(0);
        if (riding != null) {
            BlockPos under = BeltHelper.getPositionForOffset(belt, (int) riding.beltPosition);
            world.getBlockState(under).getBlock().onBlockActivated(world, under,
                world.getBlockState(under), player, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.8F, 0.5F);
            expect(failures, "items left after an empty hand took one", 0, items(world, start));
        }

        EntityPig pig = new EntityPig(world);
        pig.setPosition(pos.getX() + 0.5, pos.getY() + 13 / 16.0, pos.getZ() + 0.5);
        world.spawnEntity(pig);
        world.getBlockState(pos).getBlock().onEntityCollision(world, pos, world.getBlockState(pos), pig);
        double before = pig.posX;
        for (int tick = 0; tick < 10; tick++) {
            belt.update();
        }
        if (Math.abs(pig.posX - before) < 0.2) {
            failures.add("a turning belt left a pig where it stood");
        }
        pig.setDead();
    }

    private void checkFunnels(WorldServer world, BlockPos plot, List<String> failures) {
        DirectBeltInputBehaviour input = BlockEntityBehaviour.get(world, plot.add(1, 1, 10),
            DirectBeltInputBehaviour.TYPE);
        input.handleInsertion(new ItemStack(Items.IRON_INGOT), EnumFacing.UP, false);
        expect(failures, "items thrown down into an upward funnel that reached the chest", 1,
            count(world, plot.add(1, 0, 10)));
        expect(failures, "a smart observer beside a funnel pulses on a transfer", true,
            world.getBlockState(plot.add(2, 1, 10))
            .getActualState(world, plot.add(2, 1, 10)).getValue(SmartObserverBlock.POWERED));

        BlockPos funnel = plot.add(4, 1, 10);
        PackageEntity box = PackageEntity.fromItemStack(world,
            new Vec3d(funnel.getX() + 0.5, funnel.getY() + 0.5, funnel.getZ() + 0.5),
            new ItemStack(PackageStyles.ALL_BOXES.get(0)));
        world.spawnEntity(box);
        world.getBlockState(funnel).getBlock().onEntityCollision(world, funnel,
            world.getBlockState(funnel), box);
        expect(failures, "packages a collecting funnel took", 1, count(world, funnel.down()));
    }

    private void checkDepots(WorldServer world, BlockPos plot, FakePlayer player,
                             List<String> failures) {
        BlockPos feeding = plot.add(8, 0, 10);
        DepotBehaviour depot = BlockEntityBehaviour.get(world, feeding, DepotBehaviour.TYPE);
        insert(world, feeding, new ItemStack(Items.IRON_INGOT));
        depot.tick();
        expect(failures, "items a depot passed into the funnel on it", 1,
            count(world, plot.add(8, 1, 11)));

        BlockPos landing = plot.add(11, 0, 10);
        PackageEntity box = PackageEntity.fromItemStack(world,
            new Vec3d(landing.getX() + 0.5, landing.getY() + 13 / 16.0, landing.getZ() + 0.5),
            new ItemStack(PackageStyles.ALL_BOXES.get(0)));
        world.spawnEntity(box);
        world.getBlockState(landing).getBlock().onLanded(world, box);
        DepotBehaviour held = BlockEntityBehaviour.get(world, landing, DepotBehaviour.TYPE);
        expect(failures, "packages that landed on a depot", 1, held.getHeldItemStack().getCount());
        if (held.getHeldItem() != null) {
            held.getHeldItem().locked = true;
            expect(failures, "items taken off a depot a machine is working on", 0,
                held.itemHandler.extractItem(0, 1, true).getCount());
            held.removeHeldItem();
        }
    }

    private void checkChutes(WorldServer world, BlockPos plot, List<String> failures) {
        ChuteBlockEntity bottom = (ChuteBlockEntity) world.getTileEntity(plot.add(14, 2, 10));
        if (bottom.getItemMotion() <= 0) {
            failures.add("a fan below a chute lifts nothing: motion " + bottom.getItemMotion());
            return;
        }
        bottom.setItem(new ItemStack(Items.IRON_INGOT), 0.5F);
        for (int tick = 0; tick < 100; tick++) {
            for (int y = 2; y <= 4; y++) {
                ((ChuteBlockEntity) world.getTileEntity(plot.add(14, y, 10))).update();
            }
        }
        expect(failures, "items lifted up a chute column into a chest", 1,
            count(world, plot.add(14, 5, 10)));
    }

    private void checkEjector(WorldServer world, BlockPos pos, FakePlayer player,
                              List<String> failures) {
        player.setPosition(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
        new EjectorPlacementPacket(pos, 8, 0, EnumFacing.EAST).handle(player);
        EjectorBlockEntity ejector = (EjectorBlockEntity) world.getTileEntity(pos);
        expect(failures, "the ejector's aim after placement", pos.east(8), ejector.getTargetPosition());

        ejector.getStackSize().setValue(16);
        if (ejector.getState() != EjectorBlockEntity.State.CHARGED) {
            failures.add("the aimed ejector was " + ejector.getState() + ", expected it wound up");
            return;
        }
        insert(world, pos, new ItemStack(Items.IRON_INGOT, 5));
        settle(ejector);
        expect(failures, "an ejector set to 16 waits with 5", EjectorBlockEntity.State.CHARGED,
            ejector.getState());
        if (world.getBlockState(pos).getComparatorInputOverride(world, pos) == 0) {
            failures.add("a loaded ejector reads nothing on a comparator");
        }
        insert(world, pos, new ItemStack(Items.IRON_INGOT, 11));
        settle(ejector);
        if (ejector.getState() == EjectorBlockEntity.State.CHARGED) {
            failures.add("an ejector set to 16 did not throw 16");
        }
    }

    private static void settle(EjectorBlockEntity ejector) {
        for (int tick = 0; tick < 12 && ejector.getState() == EjectorBlockEntity.State.CHARGED; tick++) {
            ejector.update();
        }
    }

    private void checkTunnel(WorldServer world, BlockPos pos, List<String> failures) {
        BrassTunnelBlockEntity tunnel = (BrassTunnelBlockEntity) world.getTileEntity(pos);
        tunnel.getFiltering().side(EnumFacing.NORTH).setFilter(new ItemStack(Items.IRON_INGOT));
        tunnel.getFiltering().side(EnumFacing.SOUTH).setFilter(new ItemStack(Items.GOLD_INGOT));
        for (EnumFacing side : new EnumFacing[] {EnumFacing.NORTH, EnumFacing.SOUTH}) {
            boolean north = side == EnumFacing.NORTH;
            expect(failures, "the " + side + " tunnel side passes iron", north,
                tunnel.testFlapFilter(side, new ItemStack(Items.IRON_INGOT)));
            expect(failures, "the " + side + " tunnel side passes gold", !north,
                tunnel.testFlapFilter(side, new ItemStack(Items.GOLD_INGOT)));
        }
    }

    private static void belt(WorldServer world, BlockPos start, int length) {
        IBlockState shaft = AllBlocks.SHAFT.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Z);
        world.setBlockState(start, shaft);
        world.setBlockState(start.east(length - 1), shaft);
        BeltConnectorItem.createBelts(world, start, start.east(length - 1));
    }

    private static void motor(WorldServer world, BlockPos pos, EnumFacing facing, int speed) {
        world.setBlockState(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, facing));
        ((CreativeMotorBlockEntity) world.getTileEntity(pos)).setGeneratedSpeed(speed);
    }

    private static BeltBlockEntity controller(WorldServer world, BlockPos pos) {
        return BeltHelper.getControllerBE(world, pos);
    }

    private static int items(WorldServer world, BlockPos pos) {
        BeltBlockEntity belt = controller(world, pos);
        belt.getInventory().write();
        return belt.getInventory().getTransportedItems().size();
    }

    private static void insert(WorldServer world, BlockPos pos, ItemStack stack) {
        IItemHandler handler = world.getTileEntity(pos)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
        handler.insertItem(0, stack, false);
    }

    private static int count(WorldServer world, BlockPos pos) {
        IItemHandler handler = world.getTileEntity(pos)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        int count = 0;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            count += handler.getStackInSlot(slot).getCount();
        }
        return count;
    }

    private static void expect(List<String> failures, String what, Object expected, Object actual) {
        if (!expected.equals(actual)) {
            failures.add(what + ": " + actual + ", expected " + expected);
        }
    }
}
