/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.WorldServer;

import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.bearing.BearingBlock;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.contraptions.bearing.MechanicalBearingBlockEntity;
import zone.rong.prompt.content.decoration.copycat.CopycatBlockEntity;
import zone.rong.prompt.selfcheck.WorldCheck;

/** What counts as a sail, which way dye spreads, and a failed assembly saying why. */
public class SailAndErrorCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {}

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.checkCopycatSail(world, plot.add(4, 40, 4), failures);
        this.checkDye(world, plot.add(10, 40, 10), failures);
        this.checkError(world, plot.add(16, 40, 16), failures);
    }

    private void checkCopycatSail(WorldServer world, BlockPos panel, List<String> failures) {
        world.setBlockState(panel, AllBlocks.COPYCAT_PANEL.getDefaultState());
        ((CopycatBlockEntity) world.getTileEntity(panel)).setMaterial(Blocks.WOOL.getDefaultState());
        BearingContraption contraption = new BearingContraption(false, EnumFacing.UP);
        try {
            contraption.assemble(world, panel.down());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        if (contraption.getSailBlocks() != 1) {
            failures.add("a woollen copycat panel counted as " + contraption.getSailBlocks() + " sails");
        }
        world.setBlockToAir(panel);
    }

    private void checkDye(WorldServer world, BlockPos middle, List<String> failures) {
        IBlockState sail = AllBlocks.SAIL.getDefaultState();
        for (BlockPos at : new BlockPos[] { middle, middle.west(), middle.east() }) {
            world.setBlockState(at, sail);
        }
        EntityPlayer player = world.playerEntities.get(0);
        ItemStack held = player.getHeldItemMainhand();
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.DYE, 4, EnumDyeColor.RED.getDyeDamage()));
        for (int click = 0; click < 2; click++) {
            world.getBlockState(middle).getBlock().onBlockActivated(world, middle, world.getBlockState(middle),
                player, EnumHand.MAIN_HAND, EnumFacing.UP, 0.1F, 0.6F, 0.5F);
        }
        player.setHeldItem(EnumHand.MAIN_HAND, held);
        IBlockState red = AllBlocks.dyedSail(EnumDyeColor.RED).getDefaultState();
        if (world.getBlockState(middle) != red || world.getBlockState(middle.west()) != red
            || world.getBlockState(middle.east()) != sail) {
            failures.add("dye clicked twice near a sail's west edge did not spread west first");
        }
    }

    private void checkError(WorldServer world, BlockPos pos, List<String> failures) {
        world.setBlockState(pos, AllBlocks.MECHANICAL_BEARING.getDefaultState()
            .withProperty(BearingBlock.FACING, EnumFacing.UP));
        world.setBlockState(pos.up(), Blocks.BEDROCK.getDefaultState());
        MechanicalBearingBlockEntity bearing = (MechanicalBearingBlockEntity) world.getTileEntity(pos);
        bearing.assemble();
        List<ITextComponent> lines = new ArrayList<>();
        bearing.addExceptionToTooltip(lines);
        StringBuilder said = new StringBuilder();
        lines.forEach(line -> said.append(line.getUnformattedText()).append(' '));
        if (!said.toString().contains(Blocks.BEDROCK.getLocalizedName())) {
            failures.add("a bearing stopped by bedrock said '" + said.toString().trim() + "'");
        }
    }
}
