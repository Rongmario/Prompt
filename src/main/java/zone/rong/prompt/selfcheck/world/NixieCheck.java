/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlock;
import zone.rong.prompt.content.redstone.nixieTube.NixieTubeBlockEntity;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A row of nixie tubes that is written on and dyed, and a wall tube placed to read downwards. */
public class NixieCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                world.setBlockState(plot.add(x, 0, z), Blocks.STONE.getDefaultState());
            }
        }
        IBlockState tube = AllBlocks.ORANGE_NIXIE_TUBE.get().getDefaultState()
            .withProperty(NixieTubeBlock.FACING, EnumFacing.EAST);
        for (int x = 2; x <= 4; x++) {
            world.setBlockState(plot.add(x, 1, 2), tube);
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        EntityPlayerMP player = FakePlayerFactory.get(world,
            new GameProfile(UUID.randomUUID(), "[Painter]"));
        BlockPos first = plot.add(2, 1, 2);
        ItemStack tag = new ItemStack(Items.NAME_TAG);
        tag.setStackDisplayName("HELLO!");
        this.use(world, player, plot.add(3, 1, 2), tag);
        this.use(world, player, plot.add(4, 1, 2),
            new ItemStack(Items.DYE, 1, EnumDyeColor.RED.getDyeDamage()));

        StringBuilder shown = new StringBuilder();
        for (int x = 0; x < 3; x++) {
            BlockPos pos = first.add(x, 0, 0);
            if (world.getBlockState(pos).getBlock() != AllBlocks.nixieTube(EnumDyeColor.RED)
                || !(world.getTileEntity(pos) instanceof NixieTubeBlockEntity nixie)) {
                failures.add("one dye click did not turn the whole row of tubes red");
                return;
            }
            shown.append(nixie.getFirstCharacter()).append(nixie.getSecondCharacter());
        }
        if (!shown.toString().equals("HELLO!")) {
            failures.add("a dyed row reads " + shown + " where it was given HELLO!");
        }

        NixieTubeBlock block = AllBlocks.ORANGE_NIXIE_TUBE.get();
        // Looking north along an east facing wall's face, then south.
        player.rotationPitch = 0;
        IBlockState[] placed = new IBlockState[2];
        for (int i = 0; i < 2; i++) {
            player.rotationYaw = i * 180;
            player.rotationYawHead = player.rotationYaw;
            placed[i] = block.getStateForPlacement(world, first, EnumFacing.EAST, 0, 0, 0, 0,
                player, EnumHand.MAIN_HAND);
            if (block.getStateFromMeta(block.getMetaFromState(placed[i])) != placed[i]) {
                failures.add("a wall tube does not survive its metadata");
            }
        }
        if (NixieTubeBlock.getLeftNixieDirection(placed[0])
            == NixieTubeBlock.getLeftNixieDirection(placed[1])) {
            failures.add("a wall tube reads the same way whichever way it is placed");
        }
    }

    private void use(WorldServer world, EntityPlayerMP player, BlockPos pos, ItemStack stack) {
        player.setHeldItem(EnumHand.MAIN_HAND, stack);
        IBlockState state = world.getBlockState(pos);
        state.getBlock().onBlockActivated(world, pos, state, player, EnumHand.MAIN_HAND,
            EnumFacing.UP, 0.5F, 0.5F, 0.5F);
    }
}
