/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.selfcheck.world;

import com.mojang.authlib.GameProfile;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.block.Block;
import net.minecraft.block.BlockColored;
import net.minecraft.block.BlockRedstoneComparator;
import net.minecraft.block.BlockStone;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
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
import zone.rong.prompt.content.equipment.toolbox.ToolboxEquipPacket;
import zone.rong.prompt.content.equipment.toolbox.ToolboxHandler;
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

    private volatile String clientBlueprint = "no blueprint";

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
        BlueprintEntity blueprint = new BlueprintEntity(world, this.at(8, 0, 3), EnumFacing.SOUTH);
        for (int slot = 0; slot < BlueprintEntity.SLOTS; slot++) {
            blueprint.setGhost(slot, new ItemStack(slot == 4 ? Blocks.AIR : Blocks.PLANKS));
        }
        world.spawnEntity(blueprint);

        MinecraftForge.EVENT_BUS.register(this);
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
            new AxisAlignedBB(this.at(8, 0, 3)))) {
            this.clientBlueprint = describe(blueprint);
        }
    }

    private static String describe(BlueprintEntity blueprint) {
        return blueprint.facingDirection + " " + blueprint.getEntityBoundingBox() + " "
            + Stream.iterate(0, slot -> slot < BlueprintEntity.SLOTS, slot -> slot + 1)
                .map(blueprint::getGhost).toList();
    }

    @SubscribeEvent
    public void onPlace(BlockEvent.PlaceEvent event) {
        if (event.getPos().equals(this.refused)) {
            event.setCanceled(true);
        }
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.readBacktanks(failures);
        this.readDiving(failures);
        this.readBlueprint(failures);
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
        BlueprintEntity blueprint = this.world.getEntitiesWithinAABB(BlueprintEntity.class,
            new AxisAlignedBB(this.at(8, 0, 3))).get(0);
        String server = describe(blueprint);
        if (!server.equals(this.clientBlueprint)) {
            failures.add("the client's blueprint is " + this.clientBlueprint + ", the server's "
                + server);
        }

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
        for (int slot = 0; slot < BlueprintEntity.SLOTS; slot++) {
            blueprint.setGhost(slot, slot == 4 ? ItemStack.EMPTY : filter.copy());
        }
        this.craft(blueprint, stack(oak, 4), stack(spruce, 4));
        expect(failures, "chests from two kinds of planks a filter lets through",
            this.carried(new ItemStack(chest)), 1);

        Item[] cake = {Items.MILK_BUCKET, Items.MILK_BUCKET, Items.MILK_BUCKET,
            Items.SUGAR, Items.EGG, Items.SUGAR, Items.WHEAT, Items.WHEAT, Items.WHEAT};
        for (int slot = 0; slot < BlueprintEntity.SLOTS; slot++) {
            blueprint.setGhost(slot, new ItemStack(cake[slot]));
        }
        ItemStack milk = new ItemStack(Items.MILK_BUCKET);
        this.craft(blueprint, milk.copy(), milk.copy(), milk.copy(), new ItemStack(Items.SUGAR, 2),
            new ItemStack(Items.EGG), new ItemStack(Items.WHEAT, 3));
        expect(failures, "cakes", this.carried(new ItemStack(Items.CAKE)), 1);
        expect(failures, "buckets left after a cake", this.carried(new ItemStack(Items.BUCKET)), 3);
    }

    private void craft(BlueprintEntity blueprint, ItemStack... carried) {
        this.clearPlayer();
        for (ItemStack stack : carried) {
            this.player.inventory.addItemStackToInventory(stack);
        }
        blueprint.processInitialInteract(this.player, EnumHand.MAIN_HAND);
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
                this.player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
                this.player.interactionManager.tryHarvestBlock(pos);
            } else {
                this.world.setBlockToAir(this.at(16, 0, 2));
            }
            List<EntityItem> dropped = this.dropped(pos);
            expect(failures, "clipboards dropped", dropped.size(), 1);
            if (dropped.size() == 1 && !ClipboardEntry.isWritten(dropped.get(0).getItem())) {
                failures.add("a clipboard " + (harvest ? "mined" : "that lost its wall")
                    + " dropped blank");
            }
            dropped.forEach(item -> this.world.removeEntityDangerously(item));
            this.put(16, 0, 2, Blocks.STONE.getDefaultState());
        }

        ItemStack held = new ItemStack(AllBlocks.CLIPBOARD.get());
        held.setStackDisplayName("Orders");
        this.clearPlayer();
        this.player.inventory.setInventorySlotContents(0, held);
        ClipboardEntry line = new ClipboardEntry(false, "x".repeat(5000));
        line.displayItem(new ItemStack(Items.BOW), 1);
        line.icon.addEnchantment(Enchantments.POWER, 5);
        NBTTagCompound forged = new NBTTagCompound();
        ClipboardEntry.writePages(forged,
            Collections.nCopies(200, Collections.nCopies(200, line)));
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
        if (pages.size() >= 200 || pages.get(0).size() >= 200 || first.text.length() >= 5000
            || first.icon.hasTagCompound()) {
            failures.add("a clipboard edit was taken at full size");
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
        this.world.setBlockToAir(this.at(20, 0, 4));
        if (!this.world.isAirBlock(hung)) {
            failures.add("a bell stayed up without a wall");
        }
        expect(failures, "bells dropped for want of a wall", this.dropped(hung).size(), 1);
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

        IBlockState red = Blocks.WOOL.getDefaultState()
            .withProperty(BlockColored.COLOR, EnumDyeColor.RED);
        ItemStack redWool = new ItemStack(Blocks.WOOL, 1, EnumDyeColor.RED.getMetadata());
        this.expectCopy(failures, "with only white wool to spare", wand, pos, copy, red, false,
            new ItemStack(Blocks.WOOL));
        expect(failures, "white wool left after placing red", this.carried(
            new ItemStack(Blocks.WOOL)), 1);

        this.refused = copy;
        this.expectCopy(failures, "where placing is refused", wand, pos, copy, red, false, redWool);
        this.refused = null;
        expect(failures, "red wool left after a refused copy", this.carried(redWool), 1);

        EntityVillager bystander = new EntityVillager(this.world);
        bystander.setNoAI(true);
        bystander.setPosition(copy.getX() + 0.5, copy.getY(), copy.getZ() + 0.5);
        this.world.spawnEntity(bystander);
        this.expectCopy(failures, "onto a villager", wand, pos, copy, red, false, redWool);
        this.world.removeEntityDangerously(bystander);

        this.expectCopy(failures, "onto free ground", wand, pos, copy, red, true, redWool);
        expect(failures, "red wool left after a copy", this.carried(redWool), 0);

        IBlockState granite = stone.withProperty(BlockStone.VARIANT, BlockStone.EnumType.GRANITE);
        this.world.setBlockToAir(copy);
        this.expectCopy(failures, "of granite", wand, pos, copy, granite, true,
            new ItemStack(Blocks.STONE, 1, BlockStone.EnumType.GRANITE.getMetadata()));
    }

    private void expectCopy(List<String> failures, String what, ItemStack wand, BlockPos pos,
                            BlockPos copy, IBlockState state, boolean copied, ItemStack carried) {
        this.clearPlayer();
        this.player.inventory.addItemStackToInventory(carried.copy());
        SymmetryWandItem.apply(this.world, wand, this.player, pos, state);
        if ((this.world.getBlockState(copy) == state) != copied) {
            failures.add("mirroring " + what + " left " + this.world.getBlockState(copy));
        }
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
        for (double ahead : new double[] {-1.5, 1.6}) {
            this.clearPlayer();
            ItemStack idle = new ItemStack(AllItems.SAND_PAPER.get());
            this.player.setHeldItem(EnumHand.MAIN_HAND, idle);
            EntityItem lying = new EntityItem(this.world, this.player.posX, this.player.posY,
                this.player.posZ + ahead, quartz.copy());
            this.world.spawnEntity(lying);
            item.onItemRightClick(this.world, this.player, EnumHand.MAIN_HAND);
            if (SandPaperItem.polishing(idle).isEmpty() == (ahead > 0)) {
                failures.add("sand paper " + (ahead > 0 ? "missed" : "took") + " an item lying "
                    + (ahead > 0 ? "where the player looks" : "behind the player"));
            }
            lying.setDead();
            this.world.removeEntityDangerously(lying);
        }
        this.player.resetActiveHand();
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
        Predicate<EntityItem> isCobble = item -> item.getItem().getItem() == cobble.getItem();
        expect(failures, "cobblestone in all", this.carried(cobble) + this.dropped(pos).stream()
            .filter(isCobble).mapToInt(item -> item.getItem().getCount()).sum(), 40);
        expect(failures, "dirt in all", this.carried(dirt) + this.dropped(pos).stream()
            .filter(item -> item.getItem().getItem() == dirt.getItem())
            .mapToInt(item -> item.getItem().getCount()).sum(), 15);
        this.clearPlayer();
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
