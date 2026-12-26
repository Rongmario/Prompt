/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.api.behaviour.MovingInteractionBehaviour;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.content.contraptions.actors.contraptionControls.ContraptionControlsBlockEntity;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Contraption controls filtered to drills switch the drill off and leave the harvester running. */
public class ContraptionControlsCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {}

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos at = plot.add(8, 40, 8);
        BlockPos[] blocks = { at, at.south(), at.south(2) };
        world.setBlockState(blocks[0], AllBlocks.MECHANICAL_DRILL.getDefaultState());
        world.setBlockState(blocks[1], AllBlocks.CONTRAPTION_CONTROLS.getDefaultState());
        // A harvester hangs off the block behind it.
        world.setBlockState(blocks[2], AllBlocks.MECHANICAL_HARVESTER.getDefaultState()
            .withProperty(AttachedActorBlock.FACING, EnumFacing.SOUTH));
        if (!(world.getTileEntity(blocks[1]) instanceof ContraptionControlsBlockEntity controls)) {
            failures.add("contraption controls have no block entity");
            return;
        }
        FilteringBehaviour filtering = controls.getBehaviour(FilteringBehaviour.TYPE);
        if (!filtering.setFilter(new ItemStack(AllBlocks.MECHANICAL_DRILL.get()))) {
            failures.add("contraption controls refuse a drill as their filter");
        }

        ControlledContraptionEntity entity =
            MachineMovementCheck.lift(world, blocks[0], blocks[1], blocks[2]);
        Contraption contraption = entity.getContraption();
        contraption.startMoving(world);
        MovementContext drill = null;
        MovementContext harvester = null;
        MovementContext console = null;
        for (var actor : contraption.getActors()) {
            if (actor.context.state.getBlock() == AllBlocks.MECHANICAL_DRILL.get()) {
                drill = actor.context;
            } else if (actor.context.state.getBlock() == AllBlocks.MECHANICAL_HARVESTER.get()) {
                harvester = actor.context;
            } else {
                console = actor.context;
            }
        }
        if (drill == null || harvester == null || console == null) {
            failures.add("a structure with a drill, a harvester and controls lost an actor");
            return;
        }

        EntityPlayer player = world.playerEntities.get(0);
        var click = MovingInteractionBehaviour.get(console.state);
        for (boolean off : new boolean[] { true, false, true }) {
            click.handlePlayerInteraction(player, EnumHand.MAIN_HAND, console.localPos, entity);
            if (drill.disabled != off || harvester.disabled) {
                failures.add("after switching the drills " + (off ? "off" : "on") + " the drill is "
                    + drill.disabled + " and the harvester " + harvester.disabled + " disabled");
            }
        }

        Contraption restored =
            Contraption.fromNBT(world, contraption.writeNBT(new NBTTagCompound(), false), false);
        restored.forEachActor((behaviour, context) -> {
            boolean off = context.state.getBlock() == AllBlocks.MECHANICAL_DRILL.get();
            if (context.disabled != off) {
                failures.add("a reloaded " + context.state.getBlock().getRegistryName() + " is disabled: "
                    + context.disabled);
            }
        });
    }
}
