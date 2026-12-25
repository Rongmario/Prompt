/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.actors.psi.PortableStorageInterfaceBlock;
import zone.rong.prompt.content.contraptions.actors.psi.PortableStorageInterfaceBlockEntity;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A structure driven past a standing storage interface, stopped and emptied only as a pair. */
public class PortableInterfaceCheck implements WorldCheck {

    private static final int TICKS = 250;

    @Override
    public void build(WorldServer world, BlockPos plot) {}

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.run(world, plot.add(4, 40, 6), true, false, "a pair of interfaces", failures);
        this.run(world, plot.add(4, 46, 6), true, true, "a powered interface", failures);
        this.run(world, plot.add(4, 52, 6), false, false, "a structure without an interface", failures);
    }

    private void run(WorldServer world, BlockPos corner, boolean paired, boolean powered, String what,
                     List<String> failures) {
        BlockPos chest = corner;
        BlockPos riding = corner.east();
        BlockPos standingPos = corner.east(3);
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        if (paired) {
            world.setBlockState(riding, facing(EnumFacing.EAST));
        }
        world.setBlockState(standingPos, facing(EnumFacing.WEST));
        world.spawnEntity(new SuperGlueEntity(world, SuperGlueEntity.span(chest, riding)));
        items(world, chest).insertItem(0, new ItemStack(Items.DIAMOND, 5), false);

        BearingContraption contraption = new BearingContraption(false, EnumFacing.UP);
        try {
            contraption.assemble(world, chest.down());
        } catch (AssemblyException e) {
            throw new IllegalStateException(e);
        }
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        ControlledContraptionEntity entity = new ControlledContraptionEntity(world);
        entity.setContraption(contraption);

        PortableStorageInterfaceBlockEntity standing =
            (PortableStorageInterfaceBlockEntity) world.getTileEntity(standingPos);
        standing.update();
        if (powered) {
            world.setBlockState(standingPos.up(), Blocks.REDSTONE_BLOCK.getDefaultState());
        }

        BlockPos anchor = contraption.anchor;
        double z = anchor.getZ() - 3;
        int stalled = 0;
        int taken = 0;
        for (int tick = 0; tick < TICKS; tick++) {
            if (!entity.isStalled()) {
                z += 0.1;
            }
            entity.setPosition(anchor.getX(), anchor.getY(), z);
            entity.onUpdate();
            standing.update();
            if (entity.isStalled()) {
                stalled++;
            }
            IItemHandler handed = items(world, standingPos);
            for (int slot = 0; slot < handed.getSlots(); slot++) {
                taken += handed.extractItem(slot, 64, false).getCount();
            }
        }

        boolean connects = paired && !powered;
        if (connects ? stalled < 40 : stalled != 0) {
            failures.add(what + " stalled for " + stalled + " ticks");
        }
        if (taken != (connects ? 5 : 0)) {
            failures.add(what + " handed out " + taken + " items");
        }
        if (entity.isStalled() || z < anchor.getZ() + 2) {
            failures.add(what + " never moved on");
        }
        entity.setDead();
        world.setBlockToAir(standingPos.up());
        world.setBlockToAir(standingPos);
    }

    private static IBlockState facing(EnumFacing facing) {
        return AllBlocks.PORTABLE_STORAGE_INTERFACE.getDefaultState()
            .withProperty(PortableStorageInterfaceBlock.FACING, facing);
    }

    private static IItemHandler items(WorldServer world, BlockPos pos) {
        return world.getTileEntity(pos)
            .getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, EnumFacing.UP);
    }
}
