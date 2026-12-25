/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.block.BlockDispenser;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;

import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A mounted dispenser shoots and a mounted dropper drops, out of their own slots. */
public class DispenserCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {}

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos at = plot.add(8, 40, 8);
        BlockPos[] blocks = { at, at.south() };
        world.setBlockState(blocks[0], Blocks.DISPENSER.getDefaultState()
            .withProperty(BlockDispenser.FACING, EnumFacing.EAST));
        world.setBlockState(blocks[1], Blocks.DROPPER.getDefaultState()
            .withProperty(BlockDispenser.FACING, EnumFacing.EAST));
        ((TileEntityDispenser) world.getTileEntity(blocks[0]))
            .setInventorySlotContents(0, new ItemStack(Items.ARROW, 16));
        ((TileEntityDispenser) world.getTileEntity(blocks[1]))
            .setInventorySlotContents(0, new ItemStack(Blocks.COBBLESTONE, 16));

        ControlledContraptionEntity entity = MachineMovementCheck.lift(world, blocks[0], blocks[1]);
        for (var actor : entity.getContraption().getActors()) {
            MovementContext context = actor.context;
            MovementBehaviour behaviour = MovementBehaviour.REGISTRY.get(context.state.getBlock());
            if (behaviour == null) {
                continue;
            }
            context.rotation = vector -> vector;
            context.motion = new Vec3d(0, 0, 0.5);
            behaviour.visitNewPosition(context, blocks[context.state.getBlock() == Blocks.DISPENSER ? 0 : 1]);
            int left = context.getItemStorage().getStackInSlot(0).getCount();
            if (left != 15) {
                failures.add("a mounted " + context.state.getBlock().getRegistryName() + " kept " + left
                    + " of 16");
            }
        }

        AxisAlignedBB around = new AxisAlignedBB(at).grow(6);
        List<EntityArrow> arrows = world.getEntitiesWithinAABB(EntityArrow.class, around);
        List<EntityItem> items = world.getEntitiesWithinAABB(EntityItem.class, around);
        if (arrows.size() != 1 || arrows.get(0).motionZ < 0.3 || arrows.get(0).motionX < 0.3) {
            failures.add("a mounted dispenser shot " + arrows.size() + " arrows without its motion");
        }
        if (items.size() != 1) {
            failures.add("a mounted dropper dropped " + items.size() + " stacks");
        }
        arrows.forEach(EntityArrow::setDead);
        items.forEach(EntityItem::setDead);
    }
}
