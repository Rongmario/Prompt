/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import net.minecraft.block.BlockStairs;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.api.contraption.BlockMovementChecks;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.decoration.copycat.CopycatBlockEntity;
import zone.rong.prompt.content.decoration.copycat.CopycatPanelBlock;
import zone.rong.prompt.content.decoration.palettes.MetalDoorBlock;
import zone.rong.prompt.content.decoration.placard.PlacardBlock;
import zone.rong.prompt.content.decoration.placard.PlacardBlockEntity;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.PlacementOption;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.PlacementPattern;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.TerrainBrush;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.TerrainTool;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.WorldshaperItem;
import zone.rong.prompt.content.kinetics.deployer.DeployerFakePlayer;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlock.Face;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * Slabs, doors, placards and copycats, all driven by hand in one go.
 */
public final class DecorationCheck implements WorldCheck {

    private static final GameProfile PROFILE =
        new GameProfile(UUID.fromString("0d7b5c5e-3c0b-4c0e-8f5c-2f6a9b1d4e77"), "decoration");

    private WorldServer world;

    private BlockPos plot;

    private FakePlayer player;

    @Override
    public void build(WorldServer world, BlockPos plot) {
        this.world = world;
        this.plot = plot;
        this.player = FakePlayerFactory.get(world, PROFILE);
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.look(0, 0);
        this.player.capabilities.isCreativeMode = false;
        this.readSlabs(failures);
        this.readDoors(failures);
        this.readPlacards(failures);
        this.readHangingPlacards(failures);
        this.readCopycats(failures);
        this.readWornProperties(failures);
        this.readDeployerCooldowns(failures);
        this.readRoofing(failures);
    }

    private void readRoofing(List<String> failures) {
        BlockPos pos = this.at(20, 2, 1);
        this.world.setBlockState(pos, block("exposed_copper_shingle_stairs").getDefaultState()
            .withProperty(BlockStairs.FACING, EnumFacing.WEST));

        ItemStack comb = new ItemStack(AllItems.HONEYCOMB.get(), 2);
        this.use(comb, pos, EnumFacing.UP, 1);
        this.use(comb, pos, EnumFacing.UP, 1);
        expect(failures, "waxed by honeycomb", this.world.getBlockState(pos).getBlock(),
            block("waxed_exposed_copper_shingle_stairs"));
        expect(failures, "honeycomb left after waxing once", comb.getCount(), 1);

        ItemStack axe = new ItemStack(Items.IRON_AXE);
        this.use(axe, pos, EnumFacing.UP, 1);
        expect(failures, "wax taken off by an axe", this.world.getBlockState(pos).getBlock(),
            block("exposed_copper_shingle_stairs"));
        this.use(axe, pos, EnumFacing.UP, 1);
        this.use(axe, pos, EnumFacing.UP, 1);
        expect(failures, "green scraped off by an axe", this.world.getBlockState(pos).getBlock(),
            block("copper_shingle_stairs"));
        expect(failures, "facing kept through waxing and scraping",
            this.world.getBlockState(pos).getValue(BlockStairs.FACING), EnumFacing.WEST);
        expect(failures, "uses taken off the axe", axe.getItemDamage(), 2);

        expect(failures, "copper greened to the last stage", this.greened(pos, "copper_shingles"),
            block("oxidized_copper_shingles"));
        expect(failures, "waxed copper greened", this.greened(pos, "waxed_copper_shingles"),
            block("waxed_copper_shingles"));
        this.world.setBlockState(pos.east(), block("copper_tiles").getDefaultState());
        expect(failures, "copper greened beside younger copper", this.greened(pos, "exposed_copper_shingles"),
            block("exposed_copper_shingles"));
        this.world.setBlockToAir(pos);
        this.world.setBlockToAir(pos.east());
    }

    /** What a block of roofing has become after a great many random ticks. */
    private Block greened(BlockPos pos, String name) {
        this.world.setBlockState(pos, block(name).getDefaultState());
        for (int i = 0; i < 2000; i++) {
            IBlockState state = this.world.getBlockState(pos);
            state.getBlock().updateTick(this.world, pos, state, this.world.rand);
        }
        return this.world.getBlockState(pos).getBlock();
    }

    private void readSlabs(List<String> failures) {
        int x = 0;
        for (String name : new String[] {"cut_andesite_slab", "small_tuff_brick_slab",
            "oxidized_copper_tile_slab"}) {
            BlockPos pos = this.at(x++, 0, 1);
            ItemStack slabs = new ItemStack(item(name), 2);
            this.use(slabs, pos.down(), EnumFacing.UP, 1);
            expect(failures, name + " half", this.world.getBlockState(pos).getValue(BlockSlab.HALF),
                BlockSlab.EnumBlockHalf.BOTTOM);
            this.use(slabs, pos, EnumFacing.UP, 0.5F);
            expect(failures, "two of " + name, this.world.getBlockState(pos).getBlock(),
                block(name + "_double"));
            expect(failures, name + " left over", slabs.getCount(), 0);
            this.harvest(pos);
            expect(failures, "dropped by the double " + name,
                this.dropped(pos, new ItemStack(item(name))), 2);
        }
    }

    private void readDoors(List<String> failures) {
        int x = 0;
        for (String name : new String[] {"andesite_door", "brass_door", "copper_door",
            "framed_glass_door", "train_door"}) {
            BlockPos pos = this.at(x, 0, 4);
            x += 2;
            Block door = block(name);
            ItemDoor.placeDoor(this.world, pos, EnumFacing.NORTH, door, false);
            this.use(ItemStack.EMPTY, pos, EnumFacing.SOUTH, 0.5F);
            expect(failures, name + " opened by hand", BlockDoor.isOpen(this.world, pos), true);
            this.use(ItemStack.EMPTY, pos.up(), EnumFacing.SOUTH, 0.5F);
            expect(failures, name + " closed by its top half", BlockDoor.isOpen(this.world, pos),
                false);
            this.expectPick(failures, name, pos, new ItemStack(item(name)));
        }
        BlockPos left = this.at(x, 0, 4);
        x += 3;
        ItemDoor.placeDoor(this.world, left, EnumFacing.NORTH, block("brass_door"), false);
        ItemDoor.placeDoor(this.world, left.east(), EnumFacing.NORTH, block("brass_door"), true);
        this.world.setBlockState(left.west(), Blocks.REDSTONE_BLOCK.getDefaultState());
        expect(failures, "a powered door opened", BlockDoor.isOpen(this.world, left), true);
        expect(failures, "its other leaf opened with it", BlockDoor.isOpen(this.world, left.east()), true);
        expect(failures, "an open door's block model shows", this.world.getBlockState(left.east())
            .getActualState(this.world, left.east()).getValue(MetalDoorBlock.VISIBLE), false);
        this.world.setBlockToAir(left.west());
        expect(failures, "both leaves shut without power",
            BlockDoor.isOpen(this.world, left) || BlockDoor.isOpen(this.world, left.east()), false);
        for (String name : new String[] {"framed_glass_trapdoor", "train_trapdoor"}) {
            BlockPos pos = this.at(x, 0, 4);
            x += 2;
            this.world.setBlockState(pos, block(name).getDefaultState());
            this.use(ItemStack.EMPTY, pos, EnumFacing.UP, 0.5F);
            expect(failures, name + " opened by hand",
                this.world.getBlockState(pos).getValue(BlockTrapDoor.OPEN), true);
            this.expectPick(failures, name, pos, new ItemStack(item(name)));
        }
    }

    private void readPlacards(List<String> failures) {
        BlockPos wall = this.at(1, 1, 7);
        BlockPos pos = wall.south();
        BlockPos behind = wall.north();
        this.world.setBlockState(wall, Blocks.STONE.getDefaultState());
        ItemStack placards = new ItemStack(item("placard"));
        this.use(placards, wall, EnumFacing.SOUTH, 0.5F);
        PlacardBlockEntity placard = (PlacardBlockEntity) this.world.getTileEntity(pos);
        expect(failures, "box of a placard on the block to its north",
            this.world.getBlockState(pos).getBoundingBox(this.world, pos),
            new AxisAlignedBB(0.125, 0.125, 0, 0.875, 0.875, 0.1875));

        ItemStack diamonds = new ItemStack(Items.DIAMOND, 3);
        this.use(diamonds, pos, EnumFacing.SOUTH, 0.5F);
        expect(failures, "diamonds left after filling a placard", diamonds.getCount(), 2);
        expect(failures, "a placard pulses when filled", placard.isPowered(), false);

        ItemStack dirt = new ItemStack(Blocks.DIRT);
        this.use(dirt, pos, EnumFacing.SOUTH, 0.5F);
        expect(failures, "dirt left after the wrong key", dirt.getCount(), 1);
        this.use(ItemStack.EMPTY, pos, EnumFacing.SOUTH, 0.5F);
        expect(failures, "a placard pulses for dirt or a bare hand", placard.isPowered(), false);
        expect(failures, "the placard's item after the wrong key", placard.getHeldItem().getItem(),
            Items.DIAMOND);

        this.use(diamonds, pos, EnumFacing.SOUTH, 0.5F);
        expect(failures, "diamonds left after the right key", diamonds.getCount(), 2);
        int powered = 0;
        while (this.world.isBlockPowered(behind) && powered < 40) {
            placard.tick();
            powered++;
        }
        expect(failures, "ticks a placard powers through its wall", powered, 19);

        ItemStack taken = this.punch(pos);
        expect(failures, "taken by punching a placard", taken.getItem(), Items.DIAMOND);
        expect(failures, "a punched placard is empty", placard.getHeldItem().isEmpty(), true);

        ItemStack filter = new ItemStack(AllItems.FILTER.get());
        FilterItem.setItems(filter, List.of(new ItemStack(Items.COAL)));
        placard.setHeldItem(filter.copy());
        this.use(diamonds, pos, EnumFacing.SOUTH, 0.5F);
        expect(failures, "a coal filter lets a diamond through", placard.isPowered(), false);
        this.use(new ItemStack(Items.COAL), pos, EnumFacing.SOUTH, 0.5F);
        expect(failures, "a coal filter lets coal through", placard.isPowered(), true);

        this.world.setBlockToAir(pos);
        expect(failures, "power left behind by a broken placard",
            this.world.isBlockPowered(behind), false);
        expect(failures, "filters dropped by a broken placard", this.dropped(pos, filter), 1);
    }

    private void readHangingPlacards(List<String> failures) {
        BlockPos support = this.at(5, 2, 7);
        this.world.setBlockState(support, Blocks.STONE.getDefaultState());
        this.look(-90, 0);
        for (EnumFacing side : new EnumFacing[] {EnumFacing.UP, EnumFacing.DOWN}) {
            this.use(new ItemStack(item("placard")), support, side, 0.5F);
        }
        this.expectPlacard(failures, support.up(), Face.FLOOR, EnumFacing.WEST);
        this.expectPlacard(failures, support.down(), Face.CEILING, EnumFacing.EAST);
        expect(failures, "a placard is brittle",
            BlockMovementChecks.isBrittle(AllBlocks.PLACARD.getDefaultState()), true);
        expect(failures, "a placard sticks to the block below it",
            BlockMovementChecks.isBlockAttachedTowards(this.world.getBlockState(support.up()),
                this.world, support.up(), EnumFacing.DOWN), true);

        this.world.setBlockToAir(support);
        for (BlockPos pos : new BlockPos[] {support.up(), support.down()}) {
            expect(failures, "a placard stays up with nothing behind it",
                this.world.isAirBlock(pos), true);
            expect(failures, "placards dropped by losing their support",
                this.dropped(pos, new ItemStack(item("placard"))), 1);
        }
        this.look(0, 0);
    }

    private void expectPlacard(List<String> failures, BlockPos pos, Face face, EnumFacing facing) {
        IBlockState state = this.world.getBlockState(pos);
        IBlockState wanted = AllBlocks.PLACARD.getDefaultState()
            .withProperty(PlacardBlock.FACE, face).withProperty(PlacardBlock.FACING, facing);
        expect(failures, "a hung placard", state, wanted);
        expect(failures, "a placard saved before floors and ceilings",
            state.getBlock().getStateFromMeta(facing.getHorizontalIndex()),
            wanted.withProperty(PlacardBlock.FACE, Face.WALL));
        expect(failures, "a hung placard's metadata",
            state.getBlock().getStateFromMeta(state.getBlock().getMetaFromState(state)), wanted);
    }

    private void readCopycats(List<String> failures) {
        BlockPos pos = this.at(1, 0, 12);
        this.look(0, 90);
        this.use(new ItemStack(item("copycat_panel")), pos.down(), EnumFacing.UP, 1);
        IBlockState panel = this.world.getBlockState(pos);
        expect(failures, "a panel laid while looking down", panel.getValue(CopycatPanelBlock.FACING),
            EnumFacing.DOWN);
        expect(failures, "height of a panel", panel.getBoundingBox(this.world, pos).maxY, 0.1875D);
        this.look(0, 0);

        CopycatBlockEntity copycat = (CopycatBlockEntity) this.world.getTileEntity(pos);
        for (Block refused : new Block[] {Blocks.OAK_STAIRS, Blocks.STONE_SLAB, Blocks.CHEST,
            Blocks.SAPLING, Blocks.VINE, Blocks.CAULDRON, Blocks.GLASS_PANE, Blocks.CACTUS,
            block("andesite_scaffolding")}) {
            Item item = Item.getItemFromBlock(refused);
            if (item == Items.AIR) {
                item = Items.CAULDRON;
            }
            this.use(new ItemStack(item), pos, EnumFacing.NORTH, 0.5F);
            expect(failures, "a copycat wears " + refused, copycat.hasMaterial(), false);
            this.world.setBlockToAir(pos.north());
        }

        ItemStack glass = new ItemStack(Blocks.GLASS, 2);
        this.use(glass, pos, EnumFacing.NORTH, 0.5F);
        expect(failures, "worn after using glass", copycat.getMaterial().getBlock(), Blocks.GLASS);
        expect(failures, "glass left after dressing a panel", glass.getCount(), 1);
        ItemStack stone = new ItemStack(Blocks.STONE, 2);
        this.use(stone, pos, EnumFacing.NORTH, 0.5F);
        expect(failures, "worn after using stone on glass", copycat.getMaterial().getBlock(),
            Blocks.GLASS);
        expect(failures, "stone used on a dressed panel goes beside it",
            this.world.getBlockState(pos.north()).getBlock(), Blocks.STONE);
        this.world.setBlockToAir(pos.north());

        NBTTagCompound saved = copycat.writeToNBT(new NBTTagCompound());
        expect(failures, "the material as saved", saved.getCompoundTag("Material").getString("Name"),
            "minecraft:glass");
        CopycatBlockEntity loaded = new CopycatBlockEntity();
        loaded.readFromNBT(saved);
        expect(failures, "the material as loaded", loaded.getMaterial().getBlock(), Blocks.GLASS);
        saved.removeTag("Item");
        loaded.readFromNBT(saved);
        expect(failures, "a material with no item behind it loads", loaded.hasMaterial(), false);

        NBTTagCompound older = copycat.writeToNBT(new NBTTagCompound());
        older.removeTag("Item");
        older.setInteger("Material", Block.getStateId(Blocks.WOOL.getStateFromMeta(14)));
        loaded.readFromNBT(older);
        expect(failures, "the material of an older save", loaded.getMaterial(),
            Blocks.WOOL.getStateFromMeta(14));
        expect(failures, "the item of an older save", loaded.getConsumedItem().toString(),
            new ItemStack(Blocks.WOOL, 1, 14).toString());

        ItemStack wrench = new ItemStack(AllItems.WRENCH.get());
        this.use(wrench, pos, EnumFacing.NORTH, 0.5F);
        expect(failures, "a wrenched copycat still wears something", copycat.hasMaterial(), false);
        expect(failures, "glass handed back by the wrench", this.carried(Blocks.GLASS), 1);

        this.use(new ItemStack(Blocks.WOOL, 1, 14), pos, EnumFacing.NORTH, 0.5F);
        this.use(new ItemStack(Blocks.WOOL, 1, 11), pos, EnumFacing.NORTH, 0.5F);
        expect(failures, "worn after using blue wool on red",
            copycat.getMaterial(), Blocks.WOOL.getStateFromMeta(14));
        this.world.setBlockToAir(pos.north());
        this.harvest(pos);
        expect(failures, "wool dropped by a broken copycat",
            this.dropped(pos, new ItemStack(Blocks.WOOL, 1, 14)), 1);
        expect(failures, "panels dropped by a broken copycat",
            this.dropped(pos, new ItemStack(item("copycat_panel"))), 1);

        this.readTurning(failures);
        this.readCreative(failures);
        this.readTrapdoor(failures);
    }

    /** A log goes on along the clicked face, turns on a second click and with a contraption. */
    private void readTurning(List<String> failures) {
        BlockPos pos = this.at(4, 0, 12);
        CopycatBlockEntity copycat = this.placeStep(pos);
        ItemStack logs = new ItemStack(Blocks.LOG, 4);
        this.use(logs, pos, EnumFacing.EAST, 0.5F);
        expect(failures, "a log put on from the east lies along",
            copycat.getMaterial().getValue(BlockLog.LOG_AXIS), BlockLog.EnumAxis.X);
        this.use(logs, pos, EnumFacing.EAST, 0.5F);
        expect(failures, "a log used again lies along",
            copycat.getMaterial().getValue(BlockLog.LOG_AXIS), BlockLog.EnumAxis.Y);
        expect(failures, "logs left after dressing and turning", logs.getCount(), 3);

        CopycatBlockEntity beside = this.placeStep(pos.south());
        this.use(logs, pos.south(), EnumFacing.EAST, 0.5F);
        expect(failures, "a log put on beside another lies along",
            beside.getMaterial().getValue(BlockLog.LOG_AXIS), BlockLog.EnumAxis.Y);

        this.placeStep(pos.south());
        this.use(new ItemStack(Blocks.DIRT), pos.south(), EnumFacing.EAST, 0.5F);
        CopycatBlockEntity podzol = this.placeStep(pos.south(2));
        this.use(new ItemStack(Blocks.DIRT, 1, 2), pos.south(2), EnumFacing.EAST, 0.5F);
        expect(failures, "podzol put on beside dirt", podzol.getMaterial(),
            Blocks.DIRT.getStateFromMeta(2));

        copycat.setMaterial(Blocks.LOG.getDefaultState()
            .withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.X));
        new StructureTransform(BlockPos.ORIGIN, 0, 90, 0).apply(copycat);
        expect(failures, "a log turned a quarter with a contraption lies along",
            copycat.getMaterial().getValue(BlockLog.LOG_AXIS), BlockLog.EnumAxis.Z);
    }

    private void readCreative(List<String> failures) {
        BlockPos pos = this.at(7, 0, 12);
        this.player.setHeldItem(EnumHand.OFF_HAND, new ItemStack(Blocks.DIAMOND_BLOCK, 2));
        CopycatBlockEntity copycat = this.placeStep(pos);
        expect(failures, "worn from the off hand", copycat.getMaterial().getBlock(),
            Blocks.DIAMOND_BLOCK);
        expect(failures, "left in the off hand", this.player.getHeldItemOffhand().getCount(), 1);
        this.player.setHeldItem(EnumHand.OFF_HAND, ItemStack.EMPTY);

        BlockPos clicked = pos.south(2);
        this.placeStep(clicked);
        this.use(new ItemStack(Blocks.LAPIS_BLOCK), clicked, EnumFacing.EAST, 0.5F);
        IBlockState state = this.world.getBlockState(clicked);
        this.player.capabilities.isCreativeMode = true;
        state.getBlock().removedByPlayer(state, this.world, clicked, this.player, false);
        this.player.capabilities.isCreativeMode = false;
        expect(failures, "lapis blocks dropped by a creative break",
            this.dropped(clicked, new ItemStack(Blocks.LAPIS_BLOCK)), 0);
    }

    private void readTrapdoor(List<String> failures) {
        BlockPos pos = this.at(10, 0, 12);
        this.world.setBlockState(pos, AllBlocks.COPYCAT_PANEL.getDefaultState()
            .withProperty(CopycatPanelBlock.FACING, EnumFacing.NORTH));
        CopycatBlockEntity copycat = (CopycatBlockEntity) this.world.getTileEntity(pos);
        this.use(new ItemStack(Blocks.TRAPDOOR), pos, EnumFacing.SOUTH, 0.75F);
        expect(failures, "a trapdoor on a panel to the north", copycat.getMaterial(),
            Blocks.TRAPDOOR.getDefaultState().withProperty(BlockTrapDoor.OPEN, true)
                .withProperty(BlockTrapDoor.HALF, BlockTrapDoor.DoorHalf.TOP)
                .withProperty(BlockTrapDoor.FACING, EnumFacing.SOUTH));
    }

    private void readWornProperties(List<String> failures) {
        BlockPos pos = this.at(14, 0, 12);
        this.placeStep(pos);
        this.use(new ItemStack(Blocks.GLOWSTONE), pos, EnumFacing.EAST, 0.5F);
        expect(failures, "light of a copycat in glowstone",
            this.world.getLightFor(EnumSkyBlock.BLOCK, pos), 15);
        expect(failures, "light beside a copycat in glowstone",
            this.world.getLightFor(EnumSkyBlock.BLOCK, pos.up()), 14);
        this.expectPick(failures, "a dressed copycat", pos, new ItemStack(Blocks.GLOWSTONE));
        this.player.setSneaking(true);
        this.expectPick(failures, "a dressed copycat while sneaking", pos,
            new ItemStack(item("copycat_step")));
        this.player.setSneaking(false);
        this.use(new ItemStack(AllItems.WRENCH.get()), pos, EnumFacing.EAST, 0.5F);
        expect(failures, "light of a copycat stripped of glowstone",
            this.world.getLightFor(EnumSkyBlock.BLOCK, pos), 0);

        for (Block worn : new Block[] {Blocks.ICE, Blocks.OBSIDIAN, Blocks.WOOL, Blocks.PLANKS}) {
            this.placeStep(pos);
            this.use(new ItemStack(worn), pos, EnumFacing.EAST, 0.5F);
            IBlockState state = this.world.getBlockState(pos);
            Block copycat = state.getBlock();
            BlockPos plain = pos.east(2);
            IBlockState material = worn.getDefaultState();
            this.world.setBlockState(plain, material);
            String what = " of a copycat in " + worn;
            expect(failures, "slipperiness" + what,
                copycat.getSlipperiness(state, this.world, pos, this.player),
                worn.getSlipperiness(material, this.world, plain, this.player));
            expect(failures, "sound" + what,
                copycat.getSoundType(state, this.world, pos, this.player),
                worn.getSoundType(material, this.world, plain, this.player));
            expect(failures, "blast resistance" + what,
                copycat.getExplosionResistance(this.world, pos, null, null),
                worn.getExplosionResistance(this.world, plain, null, null));
            for (Item tool : new Item[] {Items.AIR, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE}) {
                this.player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(tool));
                expect(failures, "digging speed" + what + " with " + tool,
                    state.getPlayerRelativeBlockHardness(this.player, this.world, pos),
                    material.getPlayerRelativeBlockHardness(this.player, this.world, plain));
                expect(failures, "harvesting" + what + " with " + tool,
                    copycat.canHarvestBlock(this.world, pos, this.player),
                    worn.canHarvestBlock(this.world, plain, this.player));
            }
            this.world.setBlockToAir(plain);
        }
    }

    /** A deployer has no client to tell of a cooldown. */
    private void readDeployerCooldowns(List<String> failures) {
        DeployerFakePlayer deployer = new DeployerFakePlayer(this.world);
        BlockPos below = this.at(20, 0, 18);
        this.world.setBlockState(below, Blocks.STONE.getDefaultState());
        deployer.setPositionAndRotation(below.getX() + 0.5, below.getY() + 2, below.getZ() + 0.5, 0,
            90);
        deployer.inventory.setInventorySlotContents(9, new ItemStack(Items.POTATO));
        ItemStack shaper = new ItemStack(AllItems.WORLDSHAPER.get());
        WorldshaperItem.configure(shaper, TerrainBrush.CUBOID, TerrainTool.FILL,
            PlacementOption.MERGED, PlacementPattern.SOLID, 1, 1, 1);
        for (ItemStack stack : new ItemStack[] {new ItemStack(AllItems.POTATO_CANNON.get()), shaper,
            new ItemStack(AllItems.LINKED_CONTROLLER.get())}) {
            deployer.setHeldItem(EnumHand.MAIN_HAND, stack);
            try {
                stack.useItemRightClick(this.world, deployer, EnumHand.MAIN_HAND);
            } catch (NullPointerException e) {
                failures.add("a deployer using " + stack + " threw " + e);
            }
        }
        deployer.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        deployer.interactionManager.tryHarvestBlock(below);
        expect(failures, "left of the stone a deployer mined", this.world.isAirBlock(below), true);
        expect(failures, "cobblestone a deployer kept",
            deployer.inventory.hasItemStack(new ItemStack(Blocks.COBBLESTONE)), true);
        expect(failures, "potatoes left after a deployer fired one",
            deployer.inventory.getStackInSlot(9).getCount(), 0);
    }

    private CopycatBlockEntity placeStep(BlockPos pos) {
        this.world.setBlockToAir(pos);
        this.use(new ItemStack(item("copycat_step")), pos.down(), EnumFacing.UP, 1);
        return (CopycatBlockEntity) this.world.getTileEntity(pos);
    }

    /** What a real player's right click does, block first and then the item. */
    private void use(ItemStack stack, BlockPos pos, EnumFacing side, float hitY) {
        this.player.setHeldItem(EnumHand.MAIN_HAND, stack);
        this.player.interactionManager.processRightClickBlock(this.player, this.world, stack,
            EnumHand.MAIN_HAND, pos, side, 0.5F, hitY, 0.5F);
    }

    private ItemStack punch(BlockPos pos) {
        this.player.inventory.clear();
        this.world.getBlockState(pos).getBlock().onBlockClicked(this.world, pos, this.player);
        return this.player.inventory.mainInventory.stream().filter(stack -> !stack.isEmpty())
            .findFirst().orElse(ItemStack.EMPTY);
    }

    /** Forge tells a harvesting player's client first, and a fake player has none. */
    private void harvest(BlockPos pos) {
        IBlockState state = this.world.getBlockState(pos);
        TileEntity blockEntity = this.world.getTileEntity(pos);
        state.getBlock().removedByPlayer(state, this.world, pos, this.player, true);
        state.getBlock().harvestBlock(this.world, this.player, pos, state, blockEntity,
            new ItemStack(Items.IRON_PICKAXE));
    }

    private void look(float yaw, float pitch) {
        this.player.setPositionAndRotation(this.plot.getX() + 0.5, this.plot.getY(),
            this.plot.getZ() + 22.5, yaw, pitch);
        this.player.inventory.clear();
    }

    private void expectPick(List<String> failures, String what, BlockPos pos, ItemStack wanted) {
        IBlockState state = this.world.getBlockState(pos);
        ItemStack picked =
            state.getBlock().getPickBlock(state, null, this.world, pos, (EntityPlayer) this.player);
        expect(failures, "picked from " + what, picked.toString(), wanted.toString());
    }

    private int carried(Block block) {
        return this.player.inventory.mainInventory.stream()
            .filter(stack -> stack.getItem() == Item.getItemFromBlock(block))
            .mapToInt(ItemStack::getCount).sum();
    }

    private int dropped(BlockPos pos, ItemStack wanted) {
        return this.world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(pos).grow(0.5))
            .stream().map(EntityItem::getItem).filter(wanted::isItemEqual)
            .mapToInt(ItemStack::getCount).sum();
    }

    private static Block block(String name) {
        return Block.REGISTRY.getObject(new ResourceLocation("prompt", name));
    }

    private static Item item(String name) {
        return Item.REGISTRY.getObject(new ResourceLocation("prompt", name));
    }

    private BlockPos at(int x, int y, int z) {
        return this.plot.add(x, y, z);
    }

    private static void expect(List<String> failures, String what, Object found, Object wanted) {
        if (!Objects.equals(found, wanted)) {
            failures.add(what + " is " + found + ", expected " + wanted);
        }
    }
}
