/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import zone.rong.prompt.content.equipment.blueprint.BlueprintContainer;
import net.minecraftforge.items.ItemStackHandler;
import com.mojang.authlib.GameProfile;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import net.minecraft.block.Block;
import net.minecraft.block.BlockColored;
import net.minecraft.block.BlockRedstoneComparator;
import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntityComparator;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.equipment.armor.BacktankBlockEntity;
import zone.rong.prompt.content.equipment.armor.BacktankUtil;
import zone.rong.prompt.content.contraptions.mounted.CartAssembleRailType;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlock;
import zone.rong.prompt.content.equipment.bell.AbstractBellBlock;
import zone.rong.prompt.content.equipment.bell.AbstractBellBlockEntity;
import zone.rong.prompt.content.equipment.blueprint.BlueprintEntity;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlock;
import zone.rong.prompt.content.equipment.clipboard.ClipboardBlockEntity;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEditPacket;
import zone.rong.prompt.content.equipment.clipboard.ClipboardEntry;
import zone.rong.prompt.content.equipment.sandPaper.SandPaperItem;
import zone.rong.prompt.content.equipment.symmetryWand.SymmetryWandItem;
import zone.rong.prompt.content.equipment.symmetryWand.mirror.PlaneMirror;
import zone.rong.prompt.content.equipment.toolbox.ToolboxBlockEntity;
import zone.rong.prompt.content.equipment.toolbox.ToolboxContainer;
import zone.rong.prompt.content.equipment.toolbox.ToolboxEquipPacket;
import zone.rong.prompt.content.equipment.toolbox.ToolboxHandler;
import zone.rong.prompt.content.equipment.toolbox.ToolboxInventory;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.content.logistics.filter.FilterItem;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * Worn, held and wall-hung equipment. A backtank fills and a blueprint reaches the client while the
 * world runs. The rest is driven by hand in one go.
 */
public final class EquipmentCheck implements WorldCheck {

    private static final GameProfile PROFILE =
        new GameProfile(UUID.fromString("6e1f0d6c-3f0e-4a57-9a53-0a3f1f0b8d11"), "equipment");

    private WorldServer world;

    private BlockPos plot;

    private FakePlayer player;

    /** Where the next mirrored placement is refused, as a claim would. */
    private BlockPos refused;

    /** What the client shows of each blueprint, by the block it hangs in. */
    private final Map<BlockPos, String> clientBlueprints = new ConcurrentHashMap<>();

    @Override
    public void build(WorldServer world, BlockPos plot) {
        this.world = world;
        this.plot = plot;
        this.player = FakePlayerFactory.get(world, PROFILE);
        this.player.capabilities.isCreativeMode = false;

        this.placeBacktank(this.at(2, 0, 2));
        this.put(2, 1, 2, AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.DOWN));
        ((CreativeMotorBlockEntity) world.getTileEntity(this.at(2, 1, 2))).setGeneratedSpeed(128);
        this.put(3, 0, 2, Blocks.UNPOWERED_COMPARATOR.getDefaultState()
            .withProperty(BlockRedstoneComparator.FACING, EnumFacing.WEST));

        this.put(8, 0, 2, Blocks.STONE.getDefaultState());
        BlueprintEntity blueprint = new BlueprintEntity(world, this.at(8, 0, 3), EnumFacing.SOUTH,
            EnumFacing.DOWN);
        recipe(blueprint, 0, Items.AIR, ring(new ItemStack(Blocks.PLANKS)));
        world.spawnEntity(blueprint);
        for (int x = 12; x <= 14; x++) {
            for (int y = 1; y <= 3; y++) {
                this.put(x, y, 16, Blocks.STONE.getDefaultState());
            }
        }
        world.spawnEntity(new BlueprintEntity(world, this.at(13, 2, 17), EnumFacing.SOUTH,
            EnumFacing.DOWN));
        this.put(8, 3, 7, Blocks.STONE.getDefaultState());
        this.layBlueprint(EnumFacing.UP);
        this.layBlueprint(EnumFacing.DOWN);

        MinecraftForge.EVENT_BUS.register(this);
    }

    /** Uses a blueprint on the top or the underside of a block while looking east. */
    private void layBlueprint(EnumFacing side) {
        BlockPos support = this.at(8, 3, 7);
        this.clearPlayer();
        this.player.setPositionAndRotation(support.getX() - 2, support.getY(), support.getZ(), -90,
            0);
        ItemStack stack = new ItemStack(AllItems.CRAFTING_BLUEPRINT.get());
        this.player.setHeldItem(EnumHand.MAIN_HAND, stack);
        stack.onItemUse(this.player, this.world, support, EnumHand.MAIN_HAND, side, 0.5F, 0.5F,
            0.5F);
    }

    /** Uses an empty, worn down, renamed and enchanted tank on the ground. */
    private void placeBacktank(BlockPos pos) {
        ItemStack stack = new ItemStack(AllItems.COPPER_BACKTANK.get(), 1, 7);
        stack.addEnchantment(Enchantments.PROTECTION, 2);
        stack.setStackDisplayName("Lungs");
        this.clearPlayer();
        this.player.setPosition(pos.getX() + 2.5, pos.getY(), pos.getZ() + 2.5);
        this.player.setHeldItem(EnumHand.MAIN_HAND, stack);
        stack.onItemUse(this.player, this.world, pos.down(), EnumHand.MAIN_HAND, EnumFacing.UP,
            0.5F, 1, 0.5F);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        WorldClient client = Minecraft.getMinecraft().world;
        if (event.phase != TickEvent.Phase.END || client == null) {
            return;
        }
        for (BlueprintEntity blueprint : client.getEntitiesWithinAABB(BlueprintEntity.class,
            new AxisAlignedBB(this.at(8, 0, 3), this.at(9, 5, 8)))) {
            this.clientBlueprints.put(blueprint.getHangingPosition(), describe(blueprint));
        }
    }

    /** Eight of an item around an empty middle. */
    private static ItemStack[] ring(ItemStack item) {
        ItemStack[] grid = new ItemStack[9];
        for (int slot = 0; slot < 9; slot++) {
            grid[slot] = slot == 4 ? ItemStack.EMPTY : item.copy();
        }
        return grid;
    }

    private static void recipe(BlueprintEntity blueprint, int section, Item shown,
                               ItemStack[] grid) {
        ItemStackHandler items = new ItemStackHandler(BlueprintEntity.SLOTS);
        for (int slot = 0; slot < 9; slot++) {
            items.setStackInSlot(slot, grid[slot]);
        }
        // Only an item on show makes a section craft, so a chest stands for any recipe here.
        items.setStackInSlot(BlueprintEntity.DISPLAY, new ItemStack(
            shown == Items.AIR ? Item.getItemFromBlock(Blocks.CHEST) : shown));
        blueprint.setSection(section, items, false);
    }

    /** A three wide sheet, two of whose sections are filled in through their menus. */
    private void readLargeBlueprint(List<String> failures) {
        List<BlueprintEntity> found = this.world.getEntitiesWithinAABB(BlueprintEntity.class,
            new AxisAlignedBB(this.at(13, 2, 17)));
        expect(failures, "sheets on a three by three wall", found.size(), 1);
        if (found.isEmpty()) {
            return;
        }
        BlueprintEntity sheet = found.get(0);
        expect(failures, "how wide a sheet hung on it", sheet.size(), 3);
        BlueprintContainer corner = new BlueprintContainer(this.player, sheet, 0);
        for (int slot = 0; slot < 9; slot++) {
            corner.setGhost(slot, ring(new ItemStack(Blocks.PLANKS))[slot]);
        }
        BlueprintContainer opposite = new BlueprintContainer(this.player, sheet, 8);
        opposite.setGhost(0, new ItemStack(Items.COAL));
        opposite.setGhost(3, new ItemStack(Items.STICK));
        BlueprintEntity loaded = new BlueprintEntity(this.world);
        loaded.readFromNBT(sheet.writeToNBT(new NBTTagCompound()));
        if (loaded.getStack(0, BlueprintEntity.DISPLAY).getItem()
            != Item.getItemFromBlock(Blocks.CHEST)) {
            failures.add("a reloaded sheet lost its bottom left recipe's display");
        }
        expect(failures, "torches shown at its top right",
            loaded.getStack(8, BlueprintEntity.DISPLAY).getCount(), 4);

        this.clearPlayer();
        this.player.inventory.addItemStackToInventory(new ItemStack(Blocks.PLANKS, 24));
        this.player.inventory.addItemStackToInventory(new ItemStack(Items.COAL));
        this.player.inventory.addItemStackToInventory(new ItemStack(Items.STICK));
        this.player.setSneaking(true);
        sheet.applyPlayerInteraction(this.player, new Vec3d(-1, -1, 0), EnumHand.MAIN_HAND);
        sheet.applyPlayerInteraction(this.player, new Vec3d(1, 1, 0), EnumHand.MAIN_HAND);
        this.player.setSneaking(false);
        expect(failures, "chests from a sneaking click",
            this.carried(new ItemStack(Blocks.CHEST)), 3);
        expect(failures, "torches from the far section",
            this.carried(new ItemStack(Blocks.TORCH)), 4);
        sheet.setDead();
    }

    private static String describe(BlueprintEntity blueprint) {
        return blueprint.facingDirection + " yaw "
            + MathHelper.wrapDegrees(blueprint.rotationYaw) + " pitch " + blueprint.rotationPitch
            + " " + blueprint.getEntityBoundingBox() + " "
            + Stream.iterate(0, slot -> slot < BlueprintEntity.SLOTS, slot -> slot + 1)
                .map(slot -> blueprint.getStack(0, slot)).toList();
    }

    @SubscribeEvent
    public void onPlace(BlockEvent.PlaceEvent event) {
        if (event.getPos().equals(this.refused)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPos().equals(this.refused)) {
            event.setCanceled(true);
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.readBacktanks(failures);
        this.readDiving(failures);
        this.readBlueprint(failures);
        this.readLargeBlueprint(failures);
        this.readClipboards(failures);
        this.readBells(failures);
        this.readSymmetry(failures);
        this.readSandPaper(failures);
        this.readToolbox(failures);
        MinecraftForge.EVENT_BUS.unregister(this);
    }

    private void readBacktanks(List<String> failures) {
        BlockPos pos = this.at(2, 0, 2);
        if (!(this.world.getTileEntity(pos) instanceof BacktankBlockEntity tank)) {
            failures.add("using a backtank on the ground placed none");
            return;
        }
        if (tank.airLevel < 50) {
            failures.add("a backtank turned from above holds " + tank.airLevel + " air");
        }
        int air = tank.airLevel;
        int output = ((TileEntityComparator) this.world.getTileEntity(this.at(3, 0, 2)))
            .getOutputSignal();
        expect(failures, "comparator beside the backtank", output, 1 + air * 14 / 900);

        this.click(pos, this.player, EnumFacing.NORTH, 0.5F);
        if (this.world.isAirBlock(pos)) {
            failures.add("a fake player put a backtank on");
            return;
        }
        EntityPlayer real = this.world.getMinecraftServer().getPlayerList().getPlayers().get(0);
        ItemStack worn = real.getItemStackFromSlot(EntityEquipmentSlot.CHEST);
        ItemStack held = real.getHeldItemMainhand();
        real.setItemStackToSlot(EntityEquipmentSlot.CHEST, ItemStack.EMPTY);
        real.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        this.click(pos, real, EnumFacing.NORTH, 0.5F);
        this.expectTank(failures, "worn backtank",
            real.getItemStackFromSlot(EntityEquipmentSlot.CHEST), air);
        real.setItemStackToSlot(EntityEquipmentSlot.CHEST, worn);
        real.setHeldItem(EnumHand.MAIN_HAND, held);
        expect(failures, "items dropped by putting a backtank on", this.dropped(pos).size(), 0);

        BlockPos spare = this.at(5, 0, 2);
        this.placeBacktank(spare);
        this.world.setBlockToAir(spare);
        expect(failures, "items left by a backtank a contraption took",
            this.dropped(spare).size(), 0);
        this.placeBacktank(spare);
        ((BacktankBlockEntity) this.world.getTileEntity(spare)).airLevel = 40;
        this.player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        this.player.interactionManager.tryHarvestBlock(spare);
        List<EntityItem> dropped = this.dropped(spare);
        expect(failures, "backtanks dropped by breaking one", dropped.size(), 1);
        if (dropped.size() == 1) {
            this.expectTank(failures, "dropped backtank", dropped.get(0).getItem(), 40);
        }
    }

    private void expectTank(List<String> failures, String what, ItemStack stack, int air) {
        if (stack.getItem() != AllItems.COPPER_BACKTANK.get() || BacktankUtil.getAir(stack) != air
            || !"Lungs".equals(stack.getDisplayName()) || stack.getItemDamage() != 7
            || EnchantmentHelper.getEnchantmentLevel(Enchantments.PROTECTION, stack) != 2) {
            failures.add("the " + what + " is " + stack + " " + stack.getTagCompound()
                + ", expected " + air + " air");
        }
    }

    private void readDiving(List<String> failures) {
        this.well(this.at(12, 0, 2), Blocks.WATER);
        ItemStack copper = new ItemStack(AllItems.COPPER_DIVING_HELMET.get());
        ItemStack tank = new ItemStack(AllItems.COPPER_BACKTANK.get());

        expect(failures, "breath after 300 ticks with a helmet and no tank",
            this.dive(300, copper).getAir(), 0);
        expect(failures, "breath after 300 ticks with a helmet and an empty tank",
            this.dive(300, copper, tank).getAir(), 0);
        BacktankUtil.setAir(tank, 900);
        EntityVillager diver = this.dive(400, copper, tank);
        expect(failures, "breath after 400 ticks with a full tank", diver.getAir(), 299);
        expect(failures, "air left in that tank", BacktankUtil.getAir(
            diver.getItemStackFromSlot(EntityEquipmentSlot.CHEST)), 880);
        expect(failures, "potion effects from diving", diver.getActivePotionEffects().size(), 0);

        this.well(this.at(12, 0, 2), Blocks.LAVA);
        ItemStack helmet = new ItemStack(AllItems.NETHERITE_DIVING_HELMET.get());
        ItemStack boots = new ItemStack(AllItems.NETHERITE_DIVING_BOOTS.get());
        ItemStack lavaTank = new ItemStack(AllItems.NETHERITE_BACKTANK.get());
        BacktankUtil.setAir(lavaTank, 900);
        if (this.dive(40, helmet).getHealth() == 20) {
            failures.add("a netherite helmet alone keeps lava off");
        }
        if (this.dive(40, helmet, lavaTank).getHealth() == 20) {
            failures.add("a netherite helmet and tank without boots keep lava off");
        }
        diver = this.dive(40, helmet, lavaTank, boots);
        expect(failures, "health in lava in full netherite gear", (int) diver.getHealth(), 20);
        expect(failures, "air left in the netherite tank", BacktankUtil.getAir(
            diver.getItemStackFromSlot(EntityEquipmentSlot.CHEST)), 898);
        this.well(this.at(12, 0, 2), Blocks.AIR);
    }

    /** Two blocks of a fluid in a stone shaft. */
    private void well(BlockPos bottom, Block fluid) {
        for (int y = 0; y < 2; y++) {
            for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
                this.world.setBlockState(bottom.up(y).offset(side), Blocks.STONE.getDefaultState());
            }
            this.world.setBlockState(bottom.up(y), fluid.getDefaultState(), 2);
        }
    }

    private EntityVillager dive(int ticks, ItemStack... armor) {
        BlockPos bottom = this.at(12, 0, 2);
        EntityVillager diver = new EntityVillager(this.world);
        diver.setNoAI(true);
        diver.setPosition(bottom.getX() + 0.5, bottom.getY(), bottom.getZ() + 0.5);
        for (ItemStack piece : armor) {
            diver.setItemStackToSlot(EntityLiving.getSlotForItemStack(piece), piece.copy());
        }
        for (int tick = 0; tick < ticks; tick++) {
            diver.ticksExisted++;
            diver.onUpdate();
        }
        return diver;
    }

    private void readBlueprint(List<String> failures) {
        List<BlueprintEntity> hung = this.world.getEntitiesWithinAABB(BlueprintEntity.class,
            new AxisAlignedBB(this.at(8, 0, 3), this.at(9, 5, 8)));
        expect(failures, "blueprints on a wall, a floor and a ceiling", hung.size(), 3);
        for (BlueprintEntity any : hung) {
            String server = describe(any);
            String client = this.clientBlueprints.get(any.getHangingPosition());
            if (!server.equals(client)) {
                failures.add("the client's blueprint is " + client + ", the server's " + server);
            }
            BlueprintEntity loaded = new BlueprintEntity(this.world);
            loaded.readFromNBT(any.writeToNBT(new NBTTagCompound()));
            if (!server.equals(describe(loaded))) {
                failures.add("a blueprint saved as " + server + " loads as " + describe(loaded));
            }
            if (!any.onValidSurface()) {
                failures.add("the blueprint facing " + any.facingDirection + " would fall off");
            }
        }
        BlockPos sheet = this.at(8, 3, 7);
        this.expectSheet(failures, hung, EnumFacing.UP, -90, sheet.getY() + 1);
        this.expectSheet(failures, hung, EnumFacing.DOWN, 90, sheet.getY() - 0.0625D);
        this.world.setBlockToAir(sheet);
        for (BlueprintEntity any : hung) {
            if (any.facingDirection.getAxis().isVertical() && any.onValidSurface()) {
                failures.add("the blueprint facing " + any.facingDirection + " hangs in the air");
            }
        }
        BlueprintEntity blueprint = this.world.getEntitiesWithinAABB(BlueprintEntity.class,
            new AxisAlignedBB(this.at(8, 0, 3))).get(0);

        ItemStack oak = new ItemStack(Blocks.PLANKS);
        ItemStack spruce = new ItemStack(Blocks.PLANKS, 1, 1);
        Item chest = Item.getItemFromBlock(Blocks.CHEST);
        this.craft(blueprint, stack(oak, 5));
        expect(failures, "planks left after a blueprint short of three", this.carried(oak), 5);
        this.craft(blueprint, stack(oak, 8));
        expect(failures, "chests from 8 planks", this.carried(new ItemStack(chest)), 1);
        expect(failures, "planks left after crafting a chest", this.carried(oak), 0);

        ItemStack filter = new ItemStack(AllItems.FILTER.get());
        FilterItem.setItems(filter, List.of(oak, spruce));
        recipe(blueprint, 0, Items.AIR, ring(filter));
        this.craft(blueprint, stack(oak, 4), stack(spruce, 4));
        expect(failures, "chests from two kinds of planks a filter lets through",
            this.carried(new ItemStack(chest)), 1);

        Item[] cake = {Items.MILK_BUCKET, Items.MILK_BUCKET, Items.MILK_BUCKET,
            Items.SUGAR, Items.EGG, Items.SUGAR, Items.WHEAT, Items.WHEAT, Items.WHEAT};
        recipe(blueprint, 0, Items.CAKE,
            Stream.of(cake).map(ItemStack::new).toArray(ItemStack[]::new));
        ItemStack milk = new ItemStack(Items.MILK_BUCKET);
        this.craft(blueprint, milk.copy(), milk.copy(), milk.copy(), new ItemStack(Items.SUGAR, 2),
            new ItemStack(Items.EGG), new ItemStack(Items.WHEAT, 3));
        expect(failures, "cakes", this.carried(new ItemStack(Items.CAKE)), 1);
        expect(failures, "buckets left after a cake", this.carried(new ItemStack(Items.BUCKET)), 3);
    }

    /** A sheet laid while looking east has its top to the east. */
    private void expectSheet(List<String> failures, List<BlueprintEntity> hung, EnumFacing facing,
                             float pitch, double bottom) {
        for (BlueprintEntity sheet : hung) {
            AxisAlignedBB box = sheet.getEntityBoundingBox();
            if (sheet.facingDirection == facing && sheet.rotationPitch == pitch
                && MathHelper.wrapDegrees(sheet.rotationYaw) == 90 && box.minY == bottom
                && box.maxY == bottom + 0.0625D && box.maxX - box.minX == 1) {
                return;
            }
        }
        failures.add("no blueprint lies flat facing " + facing + ", only "
            + hung.stream().map(EquipmentCheck::describe).toList());
    }

    private void craft(BlueprintEntity blueprint, ItemStack... carried) {
        this.clearPlayer();
        for (ItemStack stack : carried) {
            this.player.inventory.addItemStackToInventory(stack);
        }
        blueprint.applyPlayerInteraction(this.player, Vec3d.ZERO, EnumHand.MAIN_HAND);
    }

    private void readClipboards(List<String> failures) {
        NBTTagCompound data = new NBTTagCompound();
        ClipboardEntry.writePages(data, List.of(List.of(new ClipboardEntry(true, "lay track"))));

        BlockPos pos = this.at(16, 0, 3);
        this.put(16, 0, 2, Blocks.STONE.getDefaultState());
        IBlockState board = AllBlocks.CLIPBOARD.get().getDefaultState()
            .withProperty(ClipboardBlock.FACE, ClipboardBlock.Face.WALL)
            .withProperty(ClipboardBlock.FACING, EnumFacing.SOUTH);
        for (boolean harvest : new boolean[] {false, true}) {
            this.world.setBlockState(pos, board);
            ((ClipboardBlockEntity) this.world.getTileEntity(pos)).setData(data.copy());
            if (harvest) {
                this.clearPlayer();
                board.getBlock().onBlockClicked(this.world, pos, this.player);
                if (this.world.isAirBlock(pos)) {
                    failures.add("a fake player took a clipboard by clicking it");
                }
                this.player.interactionManager.tryHarvestBlock(pos);
            } else {
                this.world.setBlockToAir(this.at(16, 0, 2));
            }
            List<EntityItem> dropped = this.dropped(pos);
            expect(failures, "clipboards dropped", dropped.size(), 1);
            if (dropped.size() == 1 && !ClipboardEntry.isWritten(dropped.get(0).getItem())) {
                failures.add("a clipboard " + (harvest ? "broken by hand" : "that lost its wall")
                    + " dropped blank");
            }
            dropped.forEach(item -> this.world.removeEntityDangerously(item));
            this.put(16, 0, 2, Blocks.STONE.getDefaultState());
        }

        this.world.setBlockState(pos, board);
        this.put(16, 0, 2, Blocks.OAK_FENCE.getDefaultState());
        if (this.world.isAirBlock(pos)) {
            failures.add("a clipboard fell off a fence");
        }
        this.world.setBlockToAir(pos);
        this.clearPlayer();
        ItemStack placing = new ItemStack(AllBlocks.CLIPBOARD.get());
        this.player.setHeldItem(EnumHand.MAIN_HAND, placing);
        this.player.setPositionAndRotation(pos.getX() + 0.5, pos.getY(), pos.getZ() - 2, 0, 0);
        placing.onItemUse(this.player, this.world, pos.down(), EnumHand.MAIN_HAND, EnumFacing.UP,
            0.5F, 1, 0.5F);
        if (!this.world.isAirBlock(pos)) {
            failures.add("a clipboard was put down without sneaking");
        }
        this.player.setSneaking(true);
        placing.onItemUse(this.player, this.world, pos.down(), EnumHand.MAIN_HAND, EnumFacing.UP,
            0.5F, 1, 0.5F);
        this.player.setSneaking(false);
        IBlockState laid = this.world.getBlockState(pos);
        if (laid != board.withProperty(ClipboardBlock.FACE, ClipboardBlock.Face.FLOOR)
            .withProperty(ClipboardBlock.FACING, EnumFacing.NORTH)) {
            failures.add("a clipboard put down while facing south is " + laid);
        }

        ItemStack held = new ItemStack(AllBlocks.CLIPBOARD.get());
        held.setStackDisplayName("Orders");
        this.clearPlayer();
        this.player.inventory.setInventorySlotContents(0, held);
        ClipboardEntry line = new ClipboardEntry(false, "x".repeat(300));
        line.displayItem(new ItemStack(Items.BOW), 1);
        line.icon.addEnchantment(Enchantments.POWER, 5);
        NBTTagCompound forged = new NBTTagCompound();
        ClipboardEntry.writePages(forged,
            Collections.nCopies(70, Collections.nCopies(70, line)));
        NBTTagList enchantments = new NBTTagList();
        NBTTagCompound sharpness = new NBTTagCompound();
        sharpness.setShort("id", (short) Enchantment.getEnchantmentID(Enchantments.SHARPNESS));
        sharpness.setShort("lvl", (short) 100);
        enchantments.appendTag(sharpness);
        forged.setTag("ench", enchantments);
        new ClipboardEditPacket(0, null, forged).handle(this.player);
        List<List<ClipboardEntry>> pages = ClipboardEntry.readPages(held);
        if (held.isItemEnchanted() || !"Orders".equals(held.getDisplayName())) {
            failures.add("a clipboard edit changed the item to " + held.getTagCompound().getKeySet());
        }
        ClipboardEntry first = pages.get(0).get(0);
        if (pages.size() != 70 || pages.get(0).size() != 70 || first.text.length() != 300
            || !first.icon.isItemEnchanted()) {
            failures.add("a clipboard edit lost some of what was written");
        }
        held.clearCustomName();
        new ClipboardEditPacket(0, null, new NBTTagCompound()).handle(this.player);
        if (held.hasTagCompound()) {
            failures.add("a clipboard wiped clean keeps " + held.getTagCompound().getKeySet());
        }
        this.world.setBlockToAir(pos);
    }

    private void readBells(List<String> failures) {
        BlockPos pos = this.at(20, 0, 2);
        IBlockState state = AllBlocks.PECULIAR_BELL.get().getDefaultState();
        this.world.setBlockState(pos, state);
        AbstractBellBlockEntity bell = (AbstractBellBlockEntity) this.world.getTileEntity(pos);

        this.click(pos, this.player, EnumFacing.UP, 1);
        this.click(pos, this.player, EnumFacing.EAST, 0.5F);
        this.click(pos, this.player, EnumFacing.NORTH, 0.9F);
        if (bell.isRinging) {
            failures.add("a bell rang from its top, its closed side or its bar");
        }
        this.click(pos, this.player, EnumFacing.NORTH, 0.5F);
        if (!bell.isRinging) {
            failures.add("a bell did not ring from its open side");
        }

        for (int tick = 0; tick < 73; tick++) {
            bell.tick();
        }
        boolean swinging = bell.isRinging;
        bell.tick();
        if (!swinging || bell.isRinging) {
            failures.add("a bell does not swing for 74 ticks");
        }
        EntitySnowball snowball = new EntitySnowball(this.world, pos.getX() + 0.5,
            pos.getY() + 0.5, pos.getZ() - 1);
        snowball.motionZ = 2;
        snowball.onUpdate();
        if (!bell.isRinging) {
            failures.add("a bell did not ring when hit by a snowball");
        }
        this.world.setBlockState(pos.up(), Blocks.OAK_FENCE.getDefaultState());
        this.world.setBlockState(pos,
            state.withProperty(AbstractBellBlock.ATTACHMENT, AbstractBellBlock.Attachment.CEILING));
        bell = (AbstractBellBlockEntity) this.world.getTileEntity(pos);
        bell.isRinging = false;
        this.click(pos, this.player, EnumFacing.EAST, 0.5F);
        if (bell.isRinging) {
            failures.add("a bell under a fence rang from its closed side");
        }
        this.click(pos, this.player, EnumFacing.NORTH, 0.5F);
        if (!bell.isRinging) {
            failures.add("a bell under a fence did not ring from its open side");
        }
        this.world.setBlockState(pos, state);
        this.world.setBlockToAir(pos.up());
        bell = (AbstractBellBlockEntity) this.world.getTileEntity(pos);

        bell.isRinging = false;
        this.put(21, 0, 2, Blocks.REDSTONE_BLOCK.getDefaultState());
        if (!bell.isRinging) {
            failures.add("a bell did not ring on being powered");
        }
        bell.ringingTicks = 10;
        for (int update = 0; update < 5; update++) {
            state.neighborChanged(this.world, pos, Blocks.STONE, pos.east());
        }
        expect(failures, "ticks into its ring for a bell updated while powered", bell.ringingTicks,
            10);
        this.world.setBlockToAir(pos.east());
        this.put(21, 0, 2, Blocks.REDSTONE_BLOCK.getDefaultState());
        expect(failures, "ticks into its ring for a bell powered again", bell.ringingTicks, 0);
        this.world.setBlockToAir(pos.east());
        this.world.setBlockToAir(pos);

        this.put(20, 0, 2, Blocks.STONE.getDefaultState());
        this.put(20, 0, 4, Blocks.STONE.getDefaultState());
        BlockPos hung = this.at(20, 0, 3);
        this.world.setBlockState(hung, AllBlocks.HAUNTED_BELL.get().getDefaultState()
            .withProperty(AbstractBellBlock.ATTACHMENT, AbstractBellBlock.Attachment.DOUBLE_WALL)
            .withProperty(AbstractBellBlock.FACING, EnumFacing.SOUTH));
        AbstractBellBlockEntity haunted = (AbstractBellBlockEntity) this.world.getTileEntity(hung);
        haunted.ring(this.world, hung, EnumFacing.EAST);
        for (int tick = 0; tick < 64; tick++) {
            haunted.tick();
        }
        boolean early = haunted.ring(this.world, hung, EnumFacing.EAST);
        haunted.tick();
        if (early || !haunted.ring(this.world, hung, EnumFacing.EAST)) {
            failures.add("a haunted bell rang again " + (early ? "before" : "no sooner than after")
                + " 65 ticks");
        }

        this.world.setBlockToAir(this.at(20, 0, 2));
        IBlockState left = this.world.getBlockState(hung);
        if (left.getBlock() != AllBlocks.HAUNTED_BELL.get()
            || left.getValue(AbstractBellBlock.ATTACHMENT)
                != AbstractBellBlock.Attachment.SINGLE_WALL
            || left.getValue(AbstractBellBlock.FACING) != EnumFacing.NORTH) {
            failures.add("a bell between two walls became " + left + " on losing one");
        }
        AxisAlignedBB box = left.getBoundingBox(this.world, hung);
        if (box.maxZ != 1 || box.minZ != 0.1875D) {
            failures.add("a bell hung from its south wall is outlined as " + box);
        }
        float[] depth = {1, 0};
        IBakedModel model = Minecraft.getMinecraft().getBlockRendererDispatcher()
            .getModelForState(left);
        for (EnumFacing side : new EnumFacing[] {null, EnumFacing.NORTH, EnumFacing.SOUTH}) {
            for (BakedQuad quad : model.getQuads(left, side, 0)) {
                for (int vertex = 0; vertex < 4; vertex++) {
                    float z = Float.intBitsToFloat(
                        quad.getVertexData()[vertex * quad.getFormat().getIntegerSize() + 2]);
                    depth[0] = Math.min(depth[0], z);
                    depth[1] = Math.max(depth[1], z);
                }
            }
        }
        if (depth[0] < 0.1F || depth[1] < 0.99F) {
            failures.add("the bracket of a bell on its south wall runs from " + depth[0] + " to "
                + depth[1]);
        }
        this.put(20, 0, 2, Blocks.STONE.getDefaultState());
        if (this.world.getBlockState(hung).getValue(AbstractBellBlock.ATTACHMENT)
            != AbstractBellBlock.Attachment.DOUBLE_WALL) {
            failures.add("a bell did not take hold of a second wall");
        }
        haunted.isRinging = false;
        this.put(21, 0, 3, Blocks.REDSTONE_BLOCK.getDefaultState());
        if (!haunted.isRinging || haunted.ringDirection.getAxis() != EnumFacing.Axis.X) {
            failures.add("a powered bell between two walls swings " + haunted.ringDirection);
        }
        this.world.setBlockToAir(this.at(21, 0, 3));
        this.world.setBlockToAir(this.at(20, 0, 2));
        this.world.setBlockToAir(this.at(20, 0, 4));
        if (!this.world.isAirBlock(hung)) {
            failures.add("a bell stayed up without a wall");
        }
        expect(failures, "bells dropped for want of a wall", this.dropped(hung).size(), 1);

        this.put(20, 0, 2, Blocks.OAK_FENCE.getDefaultState());
        this.clearPlayer();
        this.player.setPosition(hung.getX() + 0.5, hung.getY(), hung.getZ() + 3);
        ItemStack hanging = new ItemStack(AllBlocks.PECULIAR_BELL.get());
        this.player.setHeldItem(EnumHand.MAIN_HAND, hanging);
        hanging.onItemUse(this.player, this.world, hung.north(), EnumHand.MAIN_HAND,
            EnumFacing.SOUTH, 0.5F, 0.5F, 0.5F);
        IBlockState stood = this.world.getBlockState(hung);
        if (stood.getBlock() != AllBlocks.PECULIAR_BELL.get()
            || stood.getValue(AbstractBellBlock.ATTACHMENT) != AbstractBellBlock.Attachment.FLOOR) {
            failures.add("a bell used on the side of a fence became " + stood);
        }
        this.world.setBlockToAir(hung);
        this.world.setBlockToAir(hung.north());
    }

    /** The mirror stands between the block the player works on and its copy. */
    private void readSymmetry(List<String> failures) {
        BlockPos pos = this.at(6, 0, 10);
        BlockPos copy = this.at(2, 0, 10);
        ItemStack wand = new ItemStack(AllItems.WAND_OF_SYMMETRY.get());
        BlockPos centre = this.at(4, 0, 10);
        PlaneMirror mirror =
            new PlaneMirror(new Vec3d(centre.getX(), centre.getY(), centre.getZ()));
        mirror.setOrientation(PlaneMirror.Align.YZ.ordinal());
        SymmetryWandItem.setMirror(wand, mirror);
        SymmetryWandItem.setEnabled(wand, true);
        IBlockState stone = Blocks.STONE.getDefaultState();
        this.clearPlayer();
        this.player.setPosition(centre.getX(), centre.getY(), centre.getZ() + 4);
        ItemStack fresh = new ItemStack(AllItems.WAND_OF_SYMMETRY.get());
        this.player.setHeldItem(EnumHand.MAIN_HAND, fresh);
        fresh.onItemUse(this.player, this.world, pos.down(), EnumHand.MAIN_HAND, EnumFacing.UP,
            0.5F, 1, 0.5F);
        if (!SymmetryWandItem.isEnabled(fresh)) {
            failures.add("a fake player could not set up a wand");
        }
        this.clearPlayer();

        this.world.setBlockState(pos, stone);
        this.world.setBlockState(copy, Blocks.BEDROCK.getDefaultState());
        SymmetryWandItem.remove(this.world, wand, this.player, pos);
        if (this.world.getBlockState(copy).getBlock() != Blocks.BEDROCK) {
            failures.add("breaking stone removed the bedrock across the mirror");
        }

        this.world.setBlockState(copy, stone);
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        pickaxe.addEnchantment(Enchantments.SILK_TOUCH, 1);
        this.player.setHeldItem(EnumHand.MAIN_HAND, pickaxe);
        SymmetryWandItem.remove(this.world, wand, this.player, pos);
        List<EntityItem> dropped = this.dropped(copy);
        if (!this.world.isAirBlock(copy) || dropped.size() != 1
            || dropped.get(0).getItem().getItem() != Item.getItemFromBlock(Blocks.STONE)) {
            failures.add("silk touch across the mirror left " + this.world.getBlockState(copy)
                + " and dropped " + dropped);
        }

        if (pickaxe.getItemDamage() != 1) {
            failures.add("breaking stone across the mirror wore the pickaxe by "
                + pickaxe.getItemDamage());
        }
        dropped.forEach(item -> this.world.removeEntityDangerously(item));

        this.clearPlayer();
        this.player.inventory.setInventorySlotContents(1, wand);
        this.world.setBlockState(copy, stone);
        MinecraftForge.EVENT_BUS.post(
            new BlockEvent.BreakEvent(this.world, pos, stone, this.player));
        dropped = this.dropped(copy);
        if (!this.world.isAirBlock(copy) || dropped.size() != 1) {
            failures.add("breaking stone by hand left " + this.world.getBlockState(copy)
                + " across the mirror and dropped " + dropped);
        }
        dropped.forEach(item -> this.world.removeEntityDangerously(item));

        this.world.setBlockState(copy, stone);
        this.refused = copy;
        for (boolean creative : new boolean[] { false, true }) {
            this.player.capabilities.isCreativeMode = creative;
            MinecraftForge.EVENT_BUS.post(
                new BlockEvent.BreakEvent(this.world, pos, stone, this.player));
            SymmetryWandItem.apply(this.world, wand, this.player, pos, Blocks.DIRT.getDefaultState());
            if (this.world.getBlockState(copy) != stone) {
                failures.add("a claim across the mirror was left with " + this.world.getBlockState(copy)
                    + (creative ? " in creative" : " in survival"));
                this.world.setBlockState(copy, stone);
            }
        }
        this.refused = null;
        SymmetryWandItem.apply(this.world, wand, this.player, pos, Blocks.DIRT.getDefaultState());
        if (this.world.getBlockState(copy).getBlock() != Blocks.DIRT) {
            failures.add("a creative copy left " + this.world.getBlockState(copy));
        }
        this.player.capabilities.isCreativeMode = false;
        this.world.setBlockToAir(copy);

        IBlockState red = Blocks.WOOL.getDefaultState()
            .withProperty(BlockColored.COLOR, EnumDyeColor.RED);
        ItemStack redWool = new ItemStack(Blocks.WOOL, 1, EnumDyeColor.RED.getMetadata());
        ItemStack whiteWool = new ItemStack(Blocks.WOOL);
        this.expectCopy(failures, "with only white wool to spare", pos, copy, red, false, 0,
            redWool, wand, whiteWool);
        expect(failures, "white wool left after placing red", this.carried(whiteWool), 1);

        // As in Create, a copy is paid for before anything can refuse it.
        this.refused = copy;
        this.expectCopy(failures, "where placing is refused", pos, copy, red, false, 0,
            stack(redWool, 2), wand);
        this.refused = null;

        EntityVillager bystander = new EntityVillager(this.world);
        bystander.setNoAI(true);
        bystander.setPosition(copy.getX() + 0.5, copy.getY(), copy.getZ() + 0.5);
        this.world.spawnEntity(bystander);
        this.expectCopy(failures, "onto a villager", pos, copy, red, false, 1, stack(redWool, 2),
            wand);
        this.world.removeEntityDangerously(bystander);

        this.expectCopy(failures, "the last red wool", pos, copy, red, false, 0, redWool, wand);
        this.expectCopy(failures, "two red wool", pos, copy, red, true, 0, stack(redWool, 2), wand);
        this.expectCopy(failures, "a full stack", pos, copy, red, true, 62, stack(redWool, 64),
            wand);
        this.expectCopy(failures, "wool paid for from another slot", pos, copy, red, true, 4,
            redWool, wand, stack(redWool, 5));
        ItemStack granite = new ItemStack(Blocks.STONE, 1, BlockStone.EnumType.GRANITE.getMetadata());
        this.expectCopy(failures, "granite", pos, copy,
            stone.withProperty(BlockStone.VARIANT, BlockStone.EnumType.GRANITE), true, 0,
            stack(granite, 2), wand);

        ItemStack second = wand.copy();
        PlaneMirror across = new PlaneMirror(
            new Vec3d(centre.getX(), centre.getY(), centre.getZ() + 1));
        across.setOrientation(PlaneMirror.Align.XY.ordinal());
        SymmetryWandItem.setMirror(second, across);
        this.expectCopy(failures, "with two wands", pos, copy, red, true, 6, stack(redWool, 10),
            wand, second);
        for (BlockPos other : new BlockPos[] {pos.south(2), copy.south(2)}) {
            if (this.world.getBlockState(other) != red) {
                failures.add("two wands left " + this.world.getBlockState(other) + " in a corner");
            }
            this.world.setBlockToAir(other);
        }
        this.world.setBlockToAir(pos);

        IBlockState assembler = AllBlocks.CART_ASSEMBLER.getDefaultState()
            .withProperty(CartAssemblerBlock.RAIL_TYPE, CartAssembleRailType.POWERED_RAIL);
        ItemStack rail = new ItemStack(Blocks.GOLDEN_RAIL);
        ItemStack assemblerItem = new ItemStack(AllBlocks.CART_ASSEMBLER.get());
        this.expectAssembler(failures, wand, pos, copy, assembler, assembler.getBlock(), 0, rail,
            assemblerItem);
        this.expectAssembler(failures, wand, pos, copy, assembler, Blocks.GOLDEN_RAIL, 0, rail);
        this.expectAssembler(failures, wand, pos, copy, assembler, Blocks.AIR, 1, assemblerItem);
    }

    /** Places the first of the carried stacks by hand, as a player would. */
    private void expectCopy(List<String> failures, String what, BlockPos pos, BlockPos copy,
                            IBlockState state, boolean copied, int left, ItemStack... carried) {
        this.world.setBlockToAir(pos);
        this.world.setBlockToAir(copy);
        this.clearPlayer();
        for (int slot = 0; slot < carried.length; slot++) {
            this.player.inventory.setInventorySlotContents(slot, carried[slot].copy());
        }
        this.player.getHeldItemMainhand().onItemUse(this.player, this.world, pos.down(),
            EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1, 0.5F);
        if (this.world.getBlockState(pos) != state
            || (this.world.getBlockState(copy) == state) != copied) {
            failures.add("mirroring " + what + " left " + this.world.getBlockState(pos) + " and "
                + this.world.getBlockState(copy));
        }
        expect(failures, "blocks left after mirroring " + what, this.carried(carried[0]), left);
    }

    private void expectAssembler(List<String> failures, ItemStack wand, BlockPos pos, BlockPos copy,
                                 IBlockState assembler, Block copied, int left,
                                 ItemStack... carried) {
        this.world.setBlockToAir(copy);
        this.clearPlayer();
        for (ItemStack stack : carried) {
            this.player.inventory.addItemStackToInventory(stack.copy());
        }
        SymmetryWandItem.apply(this.world, wand, this.player, pos, assembler);
        String what = "mirroring a cart assembler with " + List.of(carried);
        if (this.world.getBlockState(copy).getBlock() != copied) {
            failures.add(what + " left " + this.world.getBlockState(copy));
        }
        expect(failures, "items left after " + what,
            Stream.of(carried).mapToInt(this::carried).sum(), left);
        this.world.setBlockToAir(copy);
    }

    private void readSandPaper(List<String> failures) {
        ItemStack quartz = new ItemStack(AllItems.ROSE_QUARTZ.get());
        ItemStack paper = new ItemStack(AllItems.SAND_PAPER.get());
        SandPaperItem item = AllItems.SAND_PAPER.get();
        this.clearPlayer();
        this.player.setHeldItem(EnumHand.MAIN_HAND, paper);
        this.player.setHeldItem(EnumHand.OFF_HAND, quartz.copy());
        item.onItemRightClick(this.world, this.player, EnumHand.MAIN_HAND);
        if (SandPaperItem.polishing(paper).isEmpty()) {
            failures.add("sand paper did not take the rose quartz");
        }
        item.onPlayerStoppedUsing(paper, this.world, this.player, 27);
        expect(failures, "rose quartz after letting go early", this.carried(quartz), 1);
        if (!SandPaperItem.polishing(paper).isEmpty()) {
            failures.add("sand paper kept an item after letting go early");
        }

        // The player looks down and south, and reaches the ground 1.62 blocks ahead.
        BlockPos stand = this.at(12, 0, 12);
        this.player.setPositionAndRotation(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0,
            45);
        this.expectAimed(failures, quartz, "behind the player", 0, -1.5, false);
        this.expectAimed(failures, quartz, "where the player looks", 0, 1.6, true);

        // The view meets the ground 2.9 blocks ahead.
        this.player.rotationPitch = 29.2F;
        this.expectAimed(failures, quartz, "2.8 blocks ahead", 0, 2.8, true);
        this.expectAimed(failures, quartz, "3.3 blocks ahead", 0, 3.3, false);

        // The view ends in the air, 3.38 blocks below the player's feet.
        this.player.setPositionAndRotation(stand.getX() + 0.5, stand.getY() + 10,
            stand.getZ() + 0.5, 0, 90);
        this.expectAimed(failures, quartz, "near the end of the player's reach", -2.8, 0, true);
        this.player.resetActiveHand();
        this.player.setPosition(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5);
    }

    private void expectAimed(List<String> failures, ItemStack quartz, String where, double up,
                             double ahead, boolean taken) {
        this.clearPlayer();
        ItemStack idle = new ItemStack(AllItems.SAND_PAPER.get());
        this.player.setHeldItem(EnumHand.MAIN_HAND, idle);
        EntityItem lying = new EntityItem(this.world, this.player.posX, this.player.posY + up,
            this.player.posZ + ahead, quartz.copy());
        this.world.spawnEntity(lying);
        AllItems.SAND_PAPER.get().onItemRightClick(this.world, this.player, EnumHand.MAIN_HAND);
        if (SandPaperItem.polishing(idle).isEmpty() == taken) {
            failures.add("sand paper " + (taken ? "missed" : "took") + " an item " + where);
        }
        lying.setDead();
        this.world.removeEntityDangerously(lying);
    }

    /** Every step ends with the same cobblestone and dirt, wherever it lies. */
    private void readToolbox(List<String> failures) {
        BlockPos pos = this.at(18, 0, 12);
        ItemStack cobble = new ItemStack(Blocks.COBBLESTONE);
        ItemStack dirt = new ItemStack(Blocks.DIRT);
        this.world.setBlockState(pos, AllBlocks.toolbox(EnumDyeColor.RED).get().getDefaultState());
        ToolboxBlockEntity toolbox = (ToolboxBlockEntity) this.world.getTileEntity(pos);
        toolbox.inventory.distributeToCompartment(stack(cobble, 40), 0, false);
        toolbox.inventory.distributeToCompartment(stack(dirt, 10), 1, false);
        this.clearPlayer();
        this.player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 2.5);

        new ToolboxEquipPacket(pos, 0, 0).handle(this.player);
        toolbox.tick();
        this.expectHotbar(failures, "after borrowing cobblestone", 0, cobble, 32);
        new ToolboxEquipPacket(pos, 0, 1).handle(this.player);
        toolbox.tick();
        this.expectHotbar(failures, "after borrowing it again into the next slot", 0, cobble, 0);
        this.expectHotbar(failures, "after borrowing it again", 1, cobble, 32);
        if (ToolboxHandler.data(this.player).hasKey("0")) {
            failures.add("the first hotbar slot is still on loan");
        }

        this.player.setPosition(pos.getX() + 30, pos.getY(), pos.getZ());
        new ToolboxEquipPacket(pos, 1, 1).handle(this.player);
        if (!ToolboxHandler.data(this.player).hasKey("1")) {
            failures.add("asking for dirt from 30 blocks away ended the loan of cobblestone");
        }
        new ToolboxEquipPacket(pos, -1, 1).handle(this.player);
        this.expectHotbar(failures, "after giving it back from 30 blocks away", 1, cobble, 32);
        this.player.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 2.5);

        this.player.inventory.setInventorySlotContents(2, stack(dirt, 5));
        new ToolboxEquipPacket(pos, 0, 2).handle(this.player);
        toolbox.tick();
        this.expectHotbar(failures, "after borrowing over dirt", 2, cobble, 8);
        expect(failures, "dirt in the toolbox after that",
            toolbox.inventory.getStackInSlot(4).getCount(), 15);

        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        this.player.inventory.setInventorySlotContents(3, sword.copy());
        new ToolboxEquipPacket(pos, 1, 3).handle(this.player);
        toolbox.tick();
        this.expectHotbar(failures, "after borrowing over a sword", 3, dirt, 15);
        expect(failures, "swords carried after that", this.carried(sword), 1);

        this.world.destroyBlock(pos, true);
        this.expectHotbar(failures, "after breaking the toolbox", 2, cobble, 0);
        this.expectHotbar(failures, "after breaking the toolbox", 3, dirt, 0);
        expect(failures, "cobblestone in all",
            this.carried(cobble) + this.stored(pos, cobble), 40);
        expect(failures, "dirt in all", this.carried(dirt) + this.stored(pos, dirt), 15);

        this.dropped(pos).forEach(item -> this.world.removeEntityDangerously(item));
        this.readToolboxLoans(failures, pos, cobble);
        this.clearPlayer();
    }

    private void readToolboxLoans(List<String> failures, BlockPos pos, ItemStack cobble) {
        this.world.setBlockState(pos, AllBlocks.toolbox(EnumDyeColor.RED).get().getDefaultState());
        ToolboxBlockEntity toolbox = (ToolboxBlockEntity) this.world.getTileEntity(pos);
        ToolboxInventory inventory = toolbox.inventory;
        this.clearPlayer();

        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        inventory.setStackInSlot(8, sword.copy());
        new ToolboxEquipPacket(pos, 2, 0).handle(this.player);
        toolbox.tick();
        this.expectHotbar(failures, "after borrowing one put in by hand", 0, sword, 1);
        this.player.inventory.getStackInSlot(0).setItemDamage(5);
        toolbox.tick();
        if (!ToolboxHandler.data(this.player).hasKey("0")) {
            failures.add("a borrowed sword is off loan once it wears");
        }
        if (inventory.filters.get(2).isEmpty()) {
            failures.add("a compartment forgot its item on being emptied");
        }
        new ToolboxEquipPacket(pos, -1, 0).handle(this.player);
        expect(failures, "wear on the sword that came back",
            inventory.getStackInSlot(8).getItemDamage(), 5);

        inventory.insertItem(9, sword.copy(), false);
        inventory.extractItem(8, 1, false);
        expect(failures, "swords in front once the first is gone",
            inventory.getStackInSlot(8).getCount(), 1);
        expect(failures, "wear on the sword moved up",
            inventory.getStackInSlot(8).getItemDamage(), 0);
        ItemStack box = new ItemStack(Blocks.PURPLE_SHULKER_BOX);
        expect(failures, "shulker boxes a toolbox turned away",
            inventory.insertItem(12, box, false).getCount(), 1);

        inventory.distributeToCompartment(stack(cobble, 40), 0, false);
        new ToolboxEquipPacket(pos, 0, 1).handle(this.player);
        toolbox.tick();
        this.player.openContainer = new ToolboxContainer(this.player.inventory, toolbox);
        this.player.inventory.getStackInSlot(1).setCount(20);
        toolbox.tick();
        this.player.openContainer = this.player.inventoryContainer;
        this.expectHotbar(failures, "after moving some of a loan in the open toolbox", 1, cobble, 0);
        expect(failures, "cobblestone put back by that", inventory.getStackInSlot(0).getCount(), 28);

        new ToolboxEquipPacket(pos, 0, 1).handle(this.player);
        inventory.distributeToCompartment(stack(cobble, 12), 0, false);
        toolbox.tick();
        this.expectHotbar(failures, "after borrowing before logging out", 1, cobble, 32);
        this.player.isDead = true;
        this.world.destroyBlock(pos, true);
        this.player.isDead = false;
        expect(failures, "cobblestone dropped by a toolbox whose borrower logged out",
            this.stored(pos, cobble), 8);
        ToolboxHandler.data(this.player).removeTag("1");
    }

    /** How much of a thing sits inside the toolbox items lying around. */
    private int stored(BlockPos pos, ItemStack of) {
        int total = 0;
        for (EntityItem item : this.dropped(pos)) {
            NBTTagCompound data = item.getItem().getSubCompound("BlockEntityTag");
            if (data == null) {
                continue;
            }
            ToolboxInventory inventory = new ToolboxInventory(null);
            inventory.deserializeNBT(data.getCompoundTag("Inventory"));
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                total += stack.isItemEqual(of) ? stack.getCount() : 0;
            }
        }
        return total;
    }

    private void expectHotbar(List<String> failures, String when, int slot, ItemStack of,
                              int count) {
        ItemStack stack = this.player.inventory.getStackInSlot(slot);
        if (stack.getCount() != count || count > 0 && !stack.isItemEqual(of)) {
            failures.add("hotbar slot " + slot + " holds " + stack + " " + when + ", expected "
                + count + " of " + of.getDisplayName());
        }
    }

    private static ItemStack stack(ItemStack of, int count) {
        ItemStack stack = of.copy();
        stack.setCount(count);
        return stack;
    }

    private static void expect(List<String> failures, String what, int actual, int expected) {
        if (actual != expected) {
            failures.add(what + ": " + actual + ", expected " + expected);
        }
    }

    private void clearPlayer() {
        this.player.inventory.clear();
        this.player.inventory.currentItem = 0;
    }

    private int carried(ItemStack of) {
        int total = 0;
        for (int slot = 0; slot < this.player.inventory.getSizeInventory(); slot++) {
            ItemStack stack = this.player.inventory.getStackInSlot(slot);
            total += stack.isItemEqual(of) ? stack.getCount() : 0;
        }
        return total;
    }

    private List<EntityItem> dropped(BlockPos pos) {
        return this.world.getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(pos).grow(0.5));
    }

    private void click(BlockPos pos, EntityPlayer by, EnumFacing side, float hitY) {
        IBlockState state = this.world.getBlockState(pos);
        state.getBlock().onBlockActivated(this.world, pos, state, by, EnumHand.MAIN_HAND, side,
            0.5F, hitY, 0.5F);
    }

    private BlockPos at(int x, int y, int z) {
        return this.plot.add(x, y, z);
    }

    private void put(int x, int y, int z, IBlockState state) {
        this.world.setBlockState(this.at(x, y, z), state);
    }
}
