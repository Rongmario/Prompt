/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.scoreboard.IScoreCriteria;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlock;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlockEntity;
import zone.rong.prompt.content.redstone.lectern.LecternBlockEntity;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.trains.display.FlapDisplayBlock;
import zone.rong.prompt.content.trains.display.FlapDisplayBlockEntity;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.selfcheck.WorldCheck;

/** A link placed by two clicks, writing to signs and a lectern from a distance. */
public class DisplayLinkCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        for (int x = 0; x < 20; x++) {
            for (int z = 0; z < 20; z++) {
                world.setBlockState(plot.add(x, 0, z), Blocks.STONE.getDefaultState());
            }
        }
        BlockPos chest = plot.add(2, 1, 2);
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        TileEntityChest stored = (TileEntityChest) world.getTileEntity(chest);
        stored.setInventorySlotContents(0, new ItemStack(Items.IRON_INGOT, 5));
        stored.setInventorySlotContents(1, new ItemStack(Blocks.COBBLESTONE, 7));
        world.setBlockState(chest.east(), AllBlocks.CONTENT_OBSERVER.get().getDefaultState()
            .withProperty(SmartObserverBlock.FACING, EnumFacing.WEST));

        world.setBlockState(plot.add(9, 1, 7), Blocks.STANDING_SIGN.getDefaultState(), 2);
        world.setBlockState(plot.add(12, 1, 7), Blocks.STANDING_SIGN.getDefaultState(), 2);
        world.setBlockState(plot.add(9, 1, 11), AllBlocks.LECTERN.get().getDefaultState());

        for (BlockPos board : BlockPos.getAllInBox(plot.add(15, 1, 3), plot.add(16, 2, 3))) {
            world.setBlockState(board, AllBlocks.DISPLAY_BOARD.get().getDefaultState()
                .withProperty(FlapDisplayBlock.HORIZONTAL_FACING, EnumFacing.SOUTH));
        }
        BlockPos cog = plot.add(14, 1, 3);
        BlockPos motor = cog.north();
        world.setBlockState(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.SOUTH));
        ((CreativeMotorBlockEntity) world.getTileEntity(motor)).setGeneratedSpeed(64);
        world.setBlockState(cog, AllBlocks.COGWHEEL.getDefaultState()
            .withProperty(RotatedPillarKineticBlock.AXIS, EnumFacing.Axis.Z));

        world.setBlockState(plot.add(2, 1, 12), Blocks.COMMAND_BLOCK.getDefaultState());
        BlockPos table = plot.add(15, 1, 15);
        world.setBlockState(table, Blocks.ENCHANTING_TABLE.getDefaultState());
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) == 2 || Math.abs(z) == 2) {
                    world.setBlockState(table.add(x, 0, z), Blocks.BOOKSHELF.getDefaultState());
                }
            }
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos observer = plot.add(3, 1, 2);
        BlockPos sign = plot.add(9, 1, 7);

        EntityPlayerMP player = FakePlayerFactory.get(world,
            new GameProfile(UUID.randomUUID(), "[Linker]"));
        player.setPosition(plot.getX() + 6, plot.getY() + 1, plot.getZ() + 6);
        Item item = Item.getItemFromBlock(AllBlocks.DISPLAY_LINK.get());
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(item, 2));
        item.onItemUseFirst(player, world, sign, EnumFacing.UP, 0.5F, 0.5F, 0.5F,
            EnumHand.MAIN_HAND);
        item.onItemUseFirst(player, world, observer, EnumFacing.EAST, 1.0F, 0.5F, 0.5F,
            EnumHand.MAIN_HAND);
        if (!(world.getTileEntity(observer.east()) instanceof DisplayLinkBlockEntity list)
            || !list.getTargetPosition().equals(sign)) {
            failures.add("two clicks did not leave a display link pointed at the first");
            return;
        }

        DisplayLinkBlockEntity total = this.link(world, observer.up(), EnumFacing.UP, sign);
        NBTTagCompound label = new NBTTagCompound();
        label.setString("Label", "Total");
        total.configure("count_items", label, 1);
        list.configure("list_items", new NBTTagCompound(), 0);
        this.expectLine(world, sign, 0, "7 Cobblestone", failures);
        this.expectLine(world, sign, 1, "Total 12", failures);

        this.readBoard(world, plot, observer, failures);

        BlockPos stand = plot.add(9, 1, 11);
        LecternBlockEntity lectern = (LecternBlockEntity) world.getTileEntity(stand);
        lectern.setBook(new ItemStack(Items.WRITABLE_BOOK));
        DisplayLinkBlockEntity writer =
            this.link(world, observer.south(), EnumFacing.SOUTH, stand);
        writer.configure("list_items", new NBTTagCompound(), 2);
        lectern.setPage(1);
        if (lectern.getBook().getItem() != Items.WRITTEN_BOOK || lectern.pageCount() != 3
            || !lectern.pageText(2).contains("5 Iron Ingot")
            || lectern.comparatorSignal() != 8) {
            failures.add("lectern holds " + lectern.getBook() + " with " + lectern.pageCount()
                + " pages, signal " + lectern.comparatorSignal());
        }

        NBTTagCompound saved = writer.writeToNBT(new NBTTagCompound());
        DisplayLinkBlockEntity loaded = new DisplayLinkBlockEntity();
        loaded.setWorld(world);
        loaded.readFromNBT(saved);
        if (loaded.getActiveSource() != writer.getActiveSource() || loaded.getTargetLine() != 2
            || !loaded.getTargetPosition().equals(stand)) {
            failures.add("display link loaded as line " + loaded.getTargetLine() + " at "
                + loaded.getTargetPosition());
        }

        Scoreboard scoreboard = world.getScoreboard();
        ScoreObjective objective = scoreboard.getObjective("linked");
        if (objective == null) {
            objective = scoreboard.addScoreObjective("linked", IScoreCriteria.DUMMY);
        }
        scoreboard.getOrCreateScore("Alex", objective).setScorePoints(1500);
        BlockPos board = plot.add(12, 1, 7);
        BlockPos command = plot.add(2, 1, 12);
        NBTTagCompound named = new NBTTagCompound();
        named.setString("Objective", "linked");
        this.link(world, command.up(), EnumFacing.UP, board).configure("scoreboard", named, 0);
        this.expectLine(world, board, 0, "Alex 1k", failures);

        this.link(world, plot.add(15, 2, 15), EnumFacing.UP, board)
            .configure("max_enchant_level", new NBTTagCompound(), 1);
        this.expectLine(world, board, 1, "30", failures);
    }

    /** Seen from the south the west column is on the left, and its top block holds the text. */
    private void readBoard(WorldServer world, BlockPos plot, BlockPos observer, List<String> failures) {
        BlockPos corner = plot.add(15, 2, 3);
        FlapDisplayBlockEntity controller =
            ((FlapDisplayBlockEntity) world.getTileEntity(plot.add(16, 1, 3))).getController();
        if (!controller.getPos().equals(corner) || controller.xSize != 2 || controller.ySize != 2) {
            failures.add("four boards join as " + controller.xSize + "x" + controller.ySize
                + " held at " + controller.getPos());
            return;
        }
        this.link(world, observer.north(), EnumFacing.NORTH, corner)
            .configure("list_items", new NBTTagCompound(), 0);
        // Loading the saved board lays the text out on its flaps as a client would.
        FlapDisplayBlockEntity loaded = new FlapDisplayBlockEntity();
        loaded.setWorld(world);
        loaded.readFromNBT(controller.writeToNBT(new NBTTagCompound()));
        List<String> flaps = loaded.getLines().get(0).getSections().stream()
            .map(section -> section.shown)
            .toList();
        if (!flaps.equals(List.of("   7", "", "CO"))) {
            failures.add("a board lays seven cobblestone out as " + flaps);
        }
        int digits = loaded.getLines().get(0).getSections().getFirst().options().length;
        if (digits != 11) {
            failures.add("a number flap turns through " + digits + " characters");
        }
    }

    private DisplayLinkBlockEntity link(WorldServer world, BlockPos pos, EnumFacing facing,
                                        BlockPos target) {
        world.setBlockState(pos, AllBlocks.DISPLAY_LINK.get().getDefaultState()
            .withProperty(DisplayLinkBlock.FACING, facing));
        DisplayLinkBlockEntity link = (DisplayLinkBlockEntity) world.getTileEntity(pos);
        link.setTarget(target);
        return link;
    }

    private void expectLine(WorldServer world, BlockPos sign, int line, String expected,
                            List<String> failures) {
        String found = ((TileEntitySign) world.getTileEntity(sign)).signText[line]
            .getUnformattedText();
        if (!found.equals(expected)) {
            failures.add("linked sign line " + line + " reads '" + found + "', not '" + expected
                + "'");
        }
    }
}
