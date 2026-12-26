/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayerFactory;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.client.ClipboardScreen;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlockEntity;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEntry;
import zone.rong.prompt.content.redstone.link.RedstoneLinkBlockEntity;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Settings carried by a clipboard between blocks, lines merged from a board, and typing. */
public class ClipboardCheck implements WorldCheck {

    private final List<String> typed = new ArrayList<>();

    private boolean typingRan;

    @Override
    public void build(WorldServer world, BlockPos plot) {
        for (int x = 0; x < 12; x++) {
            for (int z = 0; z < 9; z++) {
                world.setBlockState(plot.add(x, 0, z), Blocks.STONE.getDefaultState());
            }
        }
        for (int x = 1; x <= 3; x += 2) {
            world.setBlockState(plot.add(x, 1, 2),
                AllBlocks.CONTENT_OBSERVER.get().getDefaultState());
            world.setBlockState(plot.add(x, 1, 5),
                AllBlocks.REDSTONE_LINK.get().getDefaultState());
        }
        world.setBlockState(plot.add(7, 1, 2), AllBlocks.CLIPBOARD.get().getDefaultState()
            .withProperty(zone.rong.prompt.content.equipment.clipboard.ClipboardBlock.FACE,
                zone.rong.prompt.content.equipment.clipboard.ClipboardBlock.Face.FLOOR));
        Minecraft.getMinecraft().addScheduledTask(this::type);
    }

    /** Types into an editor that is never shown, so no other check sees a window open. */
    private void type() {
        class Typist extends ClipboardScreen {

            Typist() {
                super(0, null);
            }

            void key(char character, int code) throws java.io.IOException {
                this.keyTyped(character, code);
            }
        }
        try {
            Typist screen = new Typist();
            screen.setWorldAndResolution(Minecraft.getMinecraft(), 427, 240);
            if (screen.entries().size() != 1 || !screen.entries().get(0).text.isEmpty()) {
                return;
            }
            String long_ = "a line long enough that it has to wrap onto a second row of the page";
            for (char character : long_.toCharArray()) {
                screen.key(character, 0);
            }
            screen.key('\r', 28);
            screen.key('b', 0);
            screen.key('c', 0);
            screen.key(' ', 203);
            screen.key(' ', 14);
            screen.drawScreen(0, 0, 0);
            for (ClipboardEntry entry : screen.entries()) {
                this.typed.add(entry.text);
            }
            if (!this.typed.equals(List.of(long_, "c"))) {
                this.typed.add(0, "wrong");
            }
            this.typingRan = true;
        } catch (java.io.IOException error) {
            this.typed.add(error.toString());
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        EntityPlayerMP player = FakePlayerFactory.get(world,
            new GameProfile(UUID.randomUUID(), "[Clerk]"));
        player.setPosition(plot.getX() + 4, plot.getY() + 1, plot.getZ() + 4);
        ItemStack clipboard = new ItemStack(AllBlocks.CLIPBOARD.get());
        player.setHeldItem(EnumHand.MAIN_HAND, clipboard);

        FilteringBehaviour from = this.filter(world, plot.add(1, 1, 2));
        FilteringBehaviour to = this.filter(world, plot.add(3, 1, 2));
        from.setFilter(new ItemStack(Items.EMERALD));
        this.use(player, plot.add(1, 1, 2));
        this.punch(player, plot.add(3, 1, 2));
        if (to.getFilter().getItem() != Items.EMERALD) {
            failures.add("a filter was not carried over by a clipboard");
        }

        RedstoneLinkBlockEntity first =
            (RedstoneLinkBlockEntity) world.getTileEntity(plot.add(1, 1, 5));
        RedstoneLinkBlockEntity second =
            (RedstoneLinkBlockEntity) world.getTileEntity(plot.add(3, 1, 5));
        first.tuneTo(player, new ItemStack(Items.EMERALD), true);
        this.use(player, plot.add(1, 1, 5));
        this.punch(player, plot.add(3, 1, 5));
        if (!second.getNetworkKey().equals(first.getNetworkKey())) {
            failures.add("a pair of frequencies was not carried over by a clipboard");
        }

        ClipboardBlockEntity board =
            (ClipboardBlockEntity) world.getTileEntity(plot.add(7, 1, 2));
        NBTTagCompound data = new NBTTagCompound();
        ClipboardEntry.writePages(data,
            List.of(List.of(new ClipboardEntry(false, "iron"), new ClipboardEntry(true, "tin"))));
        board.setData(data);
        this.use(player, plot.add(7, 1, 2));
        this.use(player, plot.add(7, 1, 2));
        List<List<ClipboardEntry>> merged = ClipboardEntry.readPages(clipboard);
        if (merged.size() != 1 || merged.get(0).size() != 2) {
            failures.add("using a clipboard on a board did not take over its two lines once");
        }

        if (this.typed.contains("wrong") || !this.typingRan) {
            failures.add("typing in the clipboard editor left " + this.typed);
        }
    }

    private FilteringBehaviour filter(WorldServer world, BlockPos pos) {
        return ((SmartBlockEntity) world.getTileEntity(pos)).getBehaviour(FilteringBehaviour.TYPE);
    }

    private void use(EntityPlayerMP player, BlockPos pos) {
        ForgeHooks.onRightClickBlock(player, EnumHand.MAIN_HAND, pos, EnumFacing.UP,
            new Vec3d(pos).add(0.5, 0.5, 0.5));
    }

    private void punch(EntityPlayerMP player, BlockPos pos) {
        ForgeHooks.onLeftClickBlock(player, pos, EnumFacing.UP,
            new Vec3d(pos).add(0.5, 0.5, 0.5));
    }
}
