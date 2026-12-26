/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlock;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlockEntity;
import zone.rong.prompt.content.redstone.link.controller.LecternControllerBlockEntity;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerBindPacket;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerInputPacket;
import zone.rong.prompt.content.redstone.link.controller.LinkedControllerItem;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A linked controller put on a lectern, used from there and taken back with its bindings. */
public class LecternControllerCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                world.setBlockState(plot.add(x, 0, z), Blocks.STONE.getDefaultState());
            }
        }
        world.setBlockState(plot.add(2, 1, 2), AllBlocks.LECTERN.get().getDefaultState());
        world.setBlockState(plot.add(6, 1, 2), AllBlocks.REDSTONE_LINK.get().getDefaultState()
            .withProperty(RedstoneLinkBlock.RECEIVER, true));
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos lectern = plot.add(2, 1, 2);
        BlockPos receiver = plot.add(6, 1, 2);
        EntityPlayerMP player = FakePlayerFactory.get(world,
            new GameProfile(UUID.randomUUID(), "[Operator]"));
        player.setPosition(lectern.getX() + 0.5, lectern.getY(), lectern.getZ() + 1.5);

        RedstoneLinkBlockEntity link = (RedstoneLinkBlockEntity) world.getTileEntity(receiver);
        link.tuneTo(player, new ItemStack(Items.GHAST_TEAR), false);
        ItemStack controller = new ItemStack(AllItems.LINKED_CONTROLLER.get());
        player.setHeldItem(EnumHand.MAIN_HAND, controller);
        new LinkedControllerBindPacket(4, receiver).handle(player);
        this.expectBound(controller, "a key bound on a link", failures);

        controller.getItem().onItemUseFirst(player, world, lectern, EnumFacing.UP, 0.5F, 0.5F,
            0.5F, EnumHand.MAIN_HAND);
        if (!(world.getTileEntity(lectern) instanceof LecternControllerBlockEntity stand)) {
            failures.add("a controller used on an empty lectern did not stay there");
            return;
        }
        if (!player.getHeldItemMainhand().isEmpty()) {
            failures.add("putting a controller on a lectern left it in hand too");
        }
        this.expectBound(stand.getController(), "the controller on the lectern", failures);

        new LinkedControllerInputPacket(List.of(4), true, lectern).handle(player);
        if (link.getReceivedSignal() != 0) {
            failures.add("a lectern nobody is using still sent a key");
        }
        stand.tryStartUsing(player);
        new LinkedControllerInputPacket(List.of(4), true, lectern).handle(player);
        if (link.getReceivedSignal() != 15) {
            failures.add("a key pressed from a lectern did not power its receiver");
        }
        new LinkedControllerInputPacket(List.of(4), false, lectern).handle(player);
        stand.tryStopUsing(player);

        player.setSneaking(true);
        world.getBlockState(lectern).getBlock().onBlockActivated(world, lectern,
            world.getBlockState(lectern), player, EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 0.5F,
            0.5F);
        if (world.getBlockState(lectern).getBlock() != AllBlocks.LECTERN.get()) {
            failures.add("a sneaking click did not leave a bare lectern");
        }
        List<EntityItem> dropped = world.getEntitiesWithinAABB(EntityItem.class,
            new AxisAlignedBB(lectern).grow(3));
        if (dropped.size() != 1) {
            failures.add("taking the controller back dropped " + dropped.size() + " items");
            return;
        }
        this.expectBound(dropped.get(0).getItem(), "the controller taken back", failures);
        dropped.get(0).setDead();
    }

    private void expectBound(ItemStack controller, String what, List<String> failures) {
        if (LinkedControllerItem.getFrequencyItem(controller, 8).getItem() != Items.GHAST_TEAR) {
            failures.add(what + " lost the frequency of its fifth key");
        }
    }
}
