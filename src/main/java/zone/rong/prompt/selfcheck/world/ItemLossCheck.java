/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import com.mojang.authlib.GameProfile;
import net.minecraft.block.BlockPressurePlate;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.packager.PackagerBlock;
import zone.rong.prompt.content.logistics.packager.PackagerBlockEntity;
import zone.rong.prompt.content.logistics.packagePort.postbox.PostboxBlockEntity;
import zone.rong.prompt.content.logistics.packagerLink.LogisticsManager;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlock;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlockEntity;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.selfcheck.WorldCheck;

/** The ways items and fluids were lost or copied. */
public final class ItemLossCheck implements WorldCheck {

    private static final GameProfile PROFILE =
        new GameProfile(UUID.fromString("0d2a2a4e-8a52-4a57-9d0a-6b1f3b8a5c11"), "keeper");

    private final UUID network = UUID.randomUUID();

    @Override
    public void build(WorldServer world, BlockPos plot) {
        for (BlockPos chest : new BlockPos[] { plot.add(2, 1, 2), plot.add(4, 1, 2) }) {
            world.setBlockState(chest, Blocks.CHEST.getDefaultState());
            world.setBlockState(chest.up(), AllBlocks.PACKAGER.getDefaultState()
                .withProperty(PackagerBlock.FACING, EnumFacing.UP));
            world.setBlockState(chest.up(2), AllBlocks.STOCK_LINK.getDefaultState()
                .withProperty(PackagerLinkBlock.FACING, EnumFacing.DOWN));
            ((PackagerLinkBlockEntity) world.getTileEntity(chest.up(2))).behaviour
                .setFrequency(this.network);
        }
        IItemHandler stock = items(world, plot.add(2, 1, 2));
        for (int slot = 0; slot < stock.getSlots(); slot++) {
            stock.insertItem(slot, new ItemStack(Blocks.COBBLESTONE, 64), false);
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.readOrder(world, plot, failures);
        readPort(world, plot.add(8, 1, 2), failures);
        readTankParts(world, plot.add(2, 1, 8), failures);
        readTankTurns(world, plot.add(12, 20, 12), failures);
        readCapturedStates(world, plot.add(12, 40, 12), failures);
        readToolbox(world, plot.add(16, 1, 2), failures);
    }

    private void readOrder(WorldServer world, BlockPos plot, List<String> failures) {
        expect(failures, "stock two links see", LogisticsManager.getStockOf(this.network,
            new ItemStack(Blocks.COBBLESTONE)), 27 * 64);
        LogisticsManager.broadcastPackageRequest(this.network,
            LogisticsManager.RequestType.PLAYER, PackageOrderWithCrafts.simple(
                List.of(new BigItemStack(new ItemStack(Blocks.COBBLESTONE), 1000))), "Base");
        PackagerBlockEntity packager =
            (PackagerBlockEntity) world.getTileEntity(plot.add(2, 2, 2));
        int sent = count(packager.heldBox);
        for (BigItemStack queued : packager.getQueuedExitingPackages()) {
            sent += count(queued.stack) * queued.count;
        }
        expect(failures, "cobblestone sent for an order of 1000", sent, 1000);
    }

    private static int count(ItemStack box) {
        return box.isEmpty() ? 0
            : PackageItem.getContentsAsList(box).stream().mapToInt(ItemStack::getCount).sum();
    }

    private static void readPort(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, AllBlocks.postbox(net.minecraft.item.EnumDyeColor.WHITE)
            .getDefaultState());
        PostboxBlockEntity postbox = (PostboxBlockEntity) world.getTileEntity(pos);
        postbox.setAddressFilter("Base");
        ItemStack box = PackageItem.containing(List.of(new ItemStack(Items.APPLE)));
        PackageItem.addAddress(box, "Base");
        IItemHandler handler = items(world, pos);
        postbox.inventory.setStackInSlot(0, box);
        expect(failures, "arrived package taken out of a postbox",
            PackageItem.isPackage(handler.extractItem(0, 1, false)), true);
    }

    /** A 3x3x4 tank loses a corner, then its controller, and nothing that still fits is lost. */
    private static void readTankParts(WorldServer world, BlockPos pos, List<String> failures) {
        fillBox(world, pos, 3, 4, 3);
        FluidTankBlockEntity controller = tank(world, pos);
        expect(failures, "size of a 3x3x4 tank",
            controller.getWidth() + "x" + controller.getHeight(), "3x4");
        controller.getTank().fill(new FluidStack(FluidRegistry.WATER, 200_000), true);
        world.setBlockToAir(pos.add(2, 3, 2));
        tick(world, pos, 3, 4, 3);
        expect(failures, "water with a corner gone", water(world, pos, 3, 4, 3), 200_000);
        world.setBlockToAir(pos);
        tick(world, pos, 3, 4, 3);
        expect(failures, "water with the controller gone", water(world, pos, 3, 4, 3), 200_000);
        clear(world, pos, 3, 4, 3);
    }

    /** A wide tank half full of lava turns a quarter, and another stands on its head. */
    private static void readTankTurns(WorldServer world, BlockPos pos, List<String> failures) {
        for (float[] turn : new float[][] { { 0, 90 }, { 180, 0 } }) {
            String how = "lava in a 2x2x3 tank turned " + (turn[0] == 0 ? "sideways" : "over");
            fillBox(world, pos, 2, 3, 2);
            tank(world, pos).getTank().fill(new FluidStack(FluidRegistry.LAVA, 48_000), true);
            for (int round = 0; round < 3; round++) {
                BlockPos corner = turn(world, pos, turn[0], turn[1]);
                tick(world, corner, 2, 3, 2);
                FluidTankBlockEntity controller = tank(world, corner);
                expect(failures, how, controller.getTank().getFluidAmount(), 48_000);
                expect(failures, "size of the " + how,
                    controller.getWidth() + "x" + controller.getHeight(), "2x3");
                clear(world, pos.add(-3, -3, -3), 8, 9, 8);
                fillBox(world, pos, 2, 3, 2);
                tank(world, pos).getTank().fill(new FluidStack(FluidRegistry.LAVA, 48_000), true);
            }
            clear(world, pos, 2, 3, 2);
        }
    }

    private static void readCapturedStates(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, Blocks.PLANKS.getDefaultState());
        world.setBlockState(pos.up(), Blocks.STONE_PRESSURE_PLATE.getDefaultState()
            .withProperty(BlockPressurePlate.POWERED, true), 2);
        turn(world, pos, 0, 0);
        expect(failures, "pressure plate that rode along",
            world.getBlockState(pos.up()).getBlock() == Blocks.STONE_PRESSURE_PLATE
                && !world.getBlockState(pos.up()).getValue(BlockPressurePlate.POWERED), true);
        clear(world, pos, 1, 2, 1);
    }

    private static void readToolbox(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(pos, AllBlocks.toolbox(net.minecraft.item.EnumDyeColor.BROWN)
            .getDefaultState());
        ((ToolboxBlockEntity) world.getTileEntity(pos)).inventory
            .insertItem(0, new ItemStack(Items.APPLE, 7), false);
        EntityPlayer player = new EntityPlayer(world, PROFILE) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        world.getBlockState(pos).getBlock().onBlockClicked(world, pos, player);
        ItemStack held = player.inventory.getStackInSlot(0);
        expect(failures, "punched toolbox leaves the world", world.isAirBlock(pos), true);
        expect(failures, "items dropped by punching a toolbox", dropped(world, pos), 0);

        player.setHeldItem(EnumHand.MAIN_HAND, held);
        player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 3.5);
        held.onItemUse(player, world, pos.down(), EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1.0F,
            0.5F);
        TileEntity placed = world.getTileEntity(pos);
        expect(failures, "apples in a toolbox set down again",
            placed instanceof ToolboxBlockEntity toolbox
                ? toolbox.inventory.getStackInSlot(0).getCount() : -1, 7);

        world.setBlockToAir(pos);
        expect(failures, "items dropped by a broken toolbox", dropped(world, pos), 1);
        for (EntityItem item : world.getEntitiesWithinAABB(EntityItem.class,
            new AxisAlignedBB(pos).grow(3))) {
            item.setDead();
        }
        world.setBlockToAir(pos.down());
    }

    private static int dropped(WorldServer world, BlockPos pos) {
        return world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(pos).grow(3)).size();
    }

    /** Assembles what stands on the block below, moves it, and gives back the new low corner. */
    private static BlockPos turn(WorldServer world, BlockPos pos, float x, float y) {
        BearingContraption contraption = new BearingContraption(false, EnumFacing.UP);
        try {
            if (!contraption.assemble(world, pos.down())) {
                throw new IllegalStateException("nothing to assemble at " + pos);
            }
        } catch (AssemblyException e) {
            throw new IllegalStateException(e);
        }
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        StructureTransform transform = new StructureTransform(contraption.anchor, x, y, 0);
        contraption.addBlocksToWorld(world, transform);
        return contraption.getBlocks().keySet().stream().map(transform::apply)
            .reduce((a, b) -> new BlockPos(Math.min(a.getX(), b.getX()),
                Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ())))
            .orElseThrow();
    }

    private static void fillBox(WorldServer world, BlockPos pos, int x, int y, int z) {
        for (BlockPos part : BlockPos.getAllInBox(pos, pos.add(x - 1, y - 1, z - 1))) {
            world.setBlockState(part, AllBlocks.FLUID_TANK.getDefaultState());
        }
        tick(world, pos, x, y, z);
    }

    private static void tick(WorldServer world, BlockPos pos, int x, int y, int z) {
        for (int round = 0; round < 3; round++) {
            for (BlockPos part : BlockPos.getAllInBox(pos, pos.add(x - 1, y - 1, z - 1))) {
                if (world.getTileEntity(part) instanceof SmartBlockEntity blockEntity) {
                    blockEntity.update();
                }
            }
        }
    }

    private static int water(WorldServer world, BlockPos pos, int x, int y, int z) {
        int total = 0;
        for (BlockPos part : BlockPos.getAllInBox(pos, pos.add(x - 1, y - 1, z - 1))) {
            if (world.getTileEntity(part) instanceof FluidTankBlockEntity tank && tank.isController()) {
                total += tank.getTank().getFluidAmount();
            }
        }
        return total;
    }

    private static void clear(WorldServer world, BlockPos pos, int x, int y, int z) {
        for (BlockPos part : BlockPos.getAllInBox(pos, pos.add(x - 1, y - 1, z - 1))) {
            world.setBlockToAir(part);
        }
    }

    private static FluidTankBlockEntity tank(WorldServer world, BlockPos pos) {
        return (FluidTankBlockEntity) world.getTileEntity(pos);
    }

    private static IItemHandler items(WorldServer world, BlockPos pos) {
        return world.getTileEntity(pos)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
    }

    private static void expect(List<String> failures, String what, Object found, Object wanted) {
        if (!Objects.equals(found, wanted)) {
            failures.add(what + " is " + found + ", expected " + wanted);
        }
    }
}
