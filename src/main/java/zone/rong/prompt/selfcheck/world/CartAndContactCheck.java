/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.block.BlockDispenser;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.OrientedContraptionEntity;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContactBlock;
import zone.rong.prompt.content.contraptions.mounted.MinecartContraptionItem;
import zone.rong.prompt.content.redstone.contact.RedstoneContactBlock;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Cart contraptions out of a dispenser and on a furnace cart, and an elevator contact's signal. */
public class CartAndContactCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        BlockPos contact = plot.add(4, 1, 4);
        world.setBlockState(contact, AllBlocks.ELEVATOR_CONTACT.getDefaultState()
            .withProperty(ElevatorContactBlock.FACING, EnumFacing.EAST));
        world.setBlockState(contact.east(), AllBlocks.REDSTONE_CONTACT.getDefaultState()
            .withProperty(ElevatorContactBlock.FACING, EnumFacing.WEST));
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.checkContact(world, plot.add(4, 1, 4), failures);
        this.checkCarts(world, plot.add(10, 40, 10), failures);
    }

    private void checkContact(WorldServer world, BlockPos contact, List<String> failures) {
        if (!world.getBlockState(contact).getValue(ElevatorContactBlock.POWERING)) {
            failures.add("an elevator contact facing a redstone contact gave no signal");
        }
        world.setBlockToAir(contact.east());
        if (!world.isUpdateScheduled(contact, AllBlocks.ELEVATOR_CONTACT.get())) {
            failures.add("an elevator contact did not notice the contact in front of it go");
        }
        world.getBlockState(contact).getBlock().updateTick(world, contact, world.getBlockState(contact), world.rand);
        if (world.getBlockState(contact).getValue(ElevatorContactBlock.POWERING)) {
            failures.add("an elevator contact kept its signal with nothing in front of it");
        }
        EntityPlayer player = world.playerEntities.get(0);
        AllBlocks.ELEVATOR_CONTACT.get().onWrenched(world.getBlockState(contact), world, contact, EnumFacing.UP,
            player);
        if (world.getBlockState(contact).getBlock() != AllBlocks.REDSTONE_CONTACT.get()
            || RedstoneContactBlock.facingOf(world.getBlockState(contact)) != EnumFacing.SOUTH) {
            failures.add("a wrenched elevator contact did not turn into a redstone contact");
        }
    }

    private void checkCarts(WorldServer world, BlockPos chest, List<String> failures) {
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        ((TileEntityChest) world.getTileEntity(chest)).setInventorySlotContents(0, new ItemStack(Items.COAL, 2));
        ControlledContraptionEntity lifted = MachineMovementCheck.lift(world, chest);

        OrientedContraptionEntity carried =
            OrientedContraptionEntity.create(world, lifted.getContraption(), EnumFacing.EAST);
        EntityMinecartFurnace cart = new EntityMinecartFurnace(world, chest.getX() + 0.5, chest.getY(),
            chest.getZ() + 0.5);
        carried.startRiding(cart, true);
        carried.onUpdate();
        int first = cart.fuel;
        cart.fuel = 0;
        carried.onUpdate();
        int left = carried.getContraption().getStorage().getItems().getStackInSlot(0).getCount();
        if (first < 3000 || cart.fuel < 3000 || left != 0) {
            failures.add("a furnace cart took fuel " + first + " then " + cart.fuel + " leaving " + left + " coal");
        }

        BlockPos dispenser = chest.south(5);
        BlockPos rail = dispenser.east();
        world.setBlockState(rail.down(), Blocks.STONE.getDefaultState());
        world.setBlockState(rail, Blocks.RAIL.getDefaultState());
        world.setBlockState(dispenser, Blocks.DISPENSER.getDefaultState()
            .withProperty(BlockDispenser.FACING, EnumFacing.EAST));
        TileEntityDispenser held = (TileEntityDispenser) world.getTileEntity(dispenser);
        held.setInventorySlotContents(0, MinecartContraptionItem.create(EntityMinecart.Type.RIDEABLE, carried));
        world.getBlockState(dispenser).getBlock()
            .updateTick(world, dispenser, world.getBlockState(dispenser), world.rand);

        List<EntityMinecart> carts = world.getEntitiesWithinAABB(EntityMinecart.class, new AxisAlignedBB(rail));
        if (carts.size() != 1 || carts.get(0).getPassengers().isEmpty() || !held.getStackInSlot(0).isEmpty()) {
            failures.add("a dispenser set down " + carts.size() + " cart contraptions on the rail");
        }
        for (EntityMinecart placed : carts) {
            placed.getPassengers().forEach(entity -> entity.setDead());
            placed.setDead();
        }
        carried.setDead();
        cart.setDead();
    }
}
