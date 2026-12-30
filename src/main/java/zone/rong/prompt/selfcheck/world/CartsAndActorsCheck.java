/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;
import net.minecraft.block.Block;
import net.minecraft.block.BlockBed;
import net.minecraft.block.BlockCarrot;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.BlockFarmland;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockPistonExtension;
import net.minecraft.block.BlockRail;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.BlockRailPowered;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartFurnace;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemDoor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityNote;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.contraptions.actors.AttachedActorBlock;
import zone.rong.prompt.content.contraptions.actors.seat.SeatBlock;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.contraptions.gantry.GantryCarriageBlock;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.content.contraptions.minecart.capability.CapabilityMinecartController;
import zone.rong.prompt.content.contraptions.minecart.capability.MinecartController;
import zone.rong.prompt.content.contraptions.mounted.CartAssembleRailType;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlock;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlockEntity;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.PistonState;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlockEntity;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonHeadBlock;
import zone.rong.prompt.content.contraptions.piston.PistonExtensionPoleBlock;
import zone.rong.prompt.content.contraptions.pulley.PulleyBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.crank.HandCrankBlock;
import zone.rong.prompt.content.kinetics.gantry.GantryShaftBlock;
import zone.rong.prompt.content.kinetics.motor.CreativeMotorBlockEntity;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.selfcheck.WorldCheck;

/** Coupled carts, the assembler's rail, clicks on a structure, its tools, seats and what it carries. */
public final class CartsAndActorsCheck implements WorldCheck {

    private static final Logger LOGGER = LogManager.getLogger("PromptWorldCheck");

    private final List<String> clickFailures = Collections.synchronizedList(new ArrayList<>());

    private WorldServer world;

    private AbstractContraptionEntity clicked;

    /** The block the clicked lever hangs on. */
    private BlockPos rig;

    private float yaw;
    private float pitch;

    private int clientTicks;

    private EntityItem rider;

    private volatile boolean clicksDone;

    @Override
    public void build(WorldServer world, BlockPos plot) {
        this.world = world;
        this.buildClicks();
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        this.readClicks(failures);

        BlockPos pos = plot.add(11, 30, 11);
        attempt(world, pos, "coupled carts waiting on each other", failures,
            what -> checkStalls(world, pos, what, failures));
        attempt(world, pos, "an activator rail", failures,
            what -> checkActivatorRail(world, pos, what, failures));
        attempt(world, pos, "a structure on two carts", failures,
            what -> checkSpanning(world, pos, what, failures));
        attempt(world, pos, "a furnace cart", failures,
            what -> checkFurnaceCart(world, pos, what, failures));
        attempt(world, pos, "the assembler item", failures,
            what -> checkAssemblerItem(world, pos, what, failures));
        attempt(world, pos, "a plough", failures, what -> checkPlough(world, pos, what, failures));
        attempt(world, pos, "a plough backing up", failures,
            what -> checkPloughBackwards(world, pos, what, failures));
        attempt(world, pos, "a harvester", failures,
            what -> checkHarvester(world, pos, what, failures));
        attempt(world, pos, "a seat", failures, what -> checkSeat(world, pos, what, failures));
        attempt(world, pos, "a furnished floor", failures,
            what -> checkFurniture(world, pos, what, failures));
        attempt(world, pos, "a carried pulley", failures,
            what -> checkCarriedPulley(world, pos, what, failures));
        attempt(world, pos, "a carried piston", failures,
            what -> checkCarriedPiston(world, pos, what, failures));
        attempt(world, pos, "a carried gantry", failures,
            what -> checkCarriedGantry(world, pos, what, failures));
        attempt(world, pos, "a piston running into a block", failures,
            what -> checkPistonPush(world, pos, what, failures));
    }

    /**
     * A structure hangs in front of the player with a wall of note blocks behind it, and the real
     * client clicks its lever. A note block counts every click that gets past.
     */
    private void buildClicks() {
        EntityPlayer player = this.realPlayer();
        this.rig = new BlockPos(player.posX, 7, player.posZ).south(3);
        for (BlockPos pos : this.wall()) {
            this.world.setBlockState(pos, Blocks.NOTEBLOCK.getDefaultState());
        }
        this.world.setBlockState(this.rig, Blocks.STONE.getDefaultState());
        this.world.setBlockState(this.rig.north(), Blocks.LEVER.getDefaultState()
            .withProperty(BlockLever.FACING, BlockLever.EnumOrientation.NORTH));
        this.clicked = lift(this.world, this.rig, EnumFacing.UP);
        this.world.spawnEntity(this.clicked);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private Iterable<BlockPos> wall() {
        return BlockPos.getAllInBox(this.rig.add(-1, -2, 1), this.rig.add(1, 3, 1));
    }

    private EntityPlayer realPlayer() {
        return this.world.getMinecraftServer().getPlayerList().getPlayers().get(0);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft client = Minecraft.getMinecraft();
        if (this.clicksDone || client.player == null || client.world == null
            || !(client.world.getEntityByID(this.clicked.getEntityId())
                instanceof AbstractContraptionEntity seen) || seen.getContraption() == null) {
            return;
        }

        // The structure can reach the client before the wall behind it does.
        if (client.world.getBlockState(this.rig.south()).getBlock() != Blocks.NOTEBLOCK) {
            return;
        }
        boolean start = event.phase == TickEvent.Phase.START;
        if (start) {
            this.clientTicks++;
            this.watchRider(client.world);
        }
        switch (this.clientTicks) {
            case 10, 50 -> {
                if (start) {
                    this.press(client);
                } else {
                    this.release(client);
                }
            }
            case 30 -> {
                if (start) {
                    this.expectLever("empty hands", true);
                    this.world.addScheduledTask(() -> this.realPlayer().setHeldItem(EnumHand.MAIN_HAND,
                        new ItemStack(Items.DIAMOND_SWORD)));
                }
            }
            case 70 -> {
                if (start) {
                    this.expectLever("a sword", false);
                    this.world.addScheduledTask(() -> this.clicksDone = true);
                }
            }
            default -> { }
        }
    }

    /** An item that only the client knows has to come to rest on the client's copy of the structure. */
    private void watchRider(World client) {
        if (this.clientTicks == 1) {
            this.rider = new EntityItem(client, this.rig.getX() + 0.5D, this.rig.getY() + 2,
                this.rig.getZ() + 0.5D, new ItemStack(Items.STICK));
            this.rider.motionX = 0;
            this.rider.motionZ = 0;
            client.spawnEntity(this.rider);
        } else if (this.clientTicks == 40) {
            if (Math.abs(this.rider.posY - this.rig.getY() - 1) > 0.1D) {
                this.clickFailures.add("an item on the client's structure came to rest at "
                    + this.rider.posY + ", expected " + (this.rig.getY() + 1));
            }
            this.rider.setDead();
        }
    }

    /** Vanilla's own order: the key goes down, the input event fires and the game acts on the key. */
    private void press(Minecraft client) {
        EntityPlayerSP player = client.player;
        this.yaw = player.rotationYaw;
        this.pitch = player.rotationPitch;
        Vec3d aim = new Vec3d(this.rig.north()).add(0.5D, 0.5D, 0.8125D)
            .subtract(player.getPositionEyes(1.0F));
        player.rotationYaw = (float) Math.toDegrees(MathHelper.atan2(-aim.x, aim.z));
        player.rotationPitch = (float) -Math.toDegrees(
            MathHelper.atan2(aim.y, Math.sqrt(aim.x * aim.x + aim.z * aim.z)));
        client.entityRenderer.getMouseOver(1.0F);
        if (client.world.getBlockState(client.objectMouseOver.getBlockPos()).getBlock()
            != Blocks.NOTEBLOCK) {
            this.clickFailures.add("the player looks at " + client.objectMouseOver
                + " past the clicked structure");
        }

        int key = client.gameSettings.keyBindUseItem.getKeyCode();
        KeyBinding.setKeyBindState(key, true);
        KeyBinding.onTick(key);
        FMLCommonHandler.instance().fireMouseInput();
    }

    private void release(Minecraft client) {
        KeyBinding.setKeyBindState(client.gameSettings.keyBindUseItem.getKeyCode(), false);
        client.player.rotationYaw = this.yaw;
        client.player.rotationPitch = this.pitch;
    }

    private void expectLever(String held, boolean powered) {
        this.world.addScheduledTask(() -> {
            IBlockState lever = this.clicked.getContraption().getBlocks().get(new BlockPos(0, 0, -1))
                .state();
            if (lever.getValue(BlockLever.POWERED) != powered) {
                this.clickFailures.add("one click with " + held + " left the carried lever "
                    + (powered ? "off" : "on"));
            }
        });
    }

    private void readClicks(List<String> failures) {
        MinecraftForge.EVENT_BUS.unregister(this);
        this.realPlayer().setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        failures.addAll(this.clickFailures);
        if (!this.clicksDone) {
            failures.add("the carried lever was only watched for " + this.clientTicks + " ticks");
        }
        for (BlockPos pos : this.wall()) {
            int note = ((TileEntityNote) this.world.getTileEntity(pos)).note;
            if (note != 0) {
                failures.add("a block behind the carried lever was clicked " + note + " times");
            }
            this.world.setBlockToAir(pos);
        }
        this.clicked.setDead();
    }

    private static void checkStalls(WorldServer world, BlockPos pos, String what,
                                    List<String> failures) {
        for (boolean leadingFirst : new boolean[] { true, false }) {
            MinecartController leading = cart(world, pos, EntityMinecart.Type.RIDEABLE);
            MinecartController trailing = cart(world, pos.south(3), EntityMinecart.Type.RIDEABLE);
            leading.coupleWith(true, trailing.cart().getUniqueID(), 3, false);
            trailing.coupleWith(false, leading.cart().getUniqueID(), 3, false);
            stallInternally(leading);
            stallInternally(trailing);

            MinecartController first = leadingFirst ? leading : trailing;
            MinecartController second = leadingFirst ? trailing : leading;
            for (int tick = 0; tick < 2; tick++) {
                first.tick();
                second.tick();
            }
            if (first.isStalled() || second.isStalled()) {
                failures.add(what + " never set off again");
            }

            second.setStalledExternally(true);
            first.tick();
            if (!first.isStalled()) {
                failures.add(what + " leave a stalled one behind");
            }
            world.removeEntityDangerously(leading.cart());
            world.removeEntityDangerously(trailing.cart());
        }
    }

    /** The state a cart is saved in while it waits for its partner. */
    private static void stallInternally(MinecartController controller) {
        controller.setStalledExternally(true);
        NBTTagCompound tag = controller.serializeNBT();
        tag.setTag("InternalStallData", tag.getCompoundTag("StallData"));
        tag.removeTag("StallData");
        controller.deserializeNBT(tag);
    }

    private static void checkActivatorRail(WorldServer world, BlockPos pos, String what,
                                           List<String> failures) {
        world.setBlockState(pos.down(), Blocks.STONE.getDefaultState());
        assembler(world, pos, CartAssembleRailType.REGULAR);
        world.setBlockState(pos.up(), Blocks.PLANKS.getDefaultState());
        MinecartController controller = cart(world, pos, EntityMinecart.Type.RIDEABLE);
        EntityMinecart cart = controller.cart();
        world.setBlockState(pos.west(), Blocks.REDSTONE_BLOCK.getDefaultState());
        use(world, pos, cart);
        expect(failures, "structures on a cart at " + what, 1, cart.getPassengers().size());

        world.setBlockToAir(pos.west());
        world.setBlockState(pos, Blocks.ACTIVATOR_RAIL.getDefaultState());
        controller.tick();
        world.updateEntity(cart);
        expect(failures, "structures left by " + what + " without power", 1,
            cart.getPassengers().size());

        world.setBlockState(pos.west(), Blocks.REDSTONE_BLOCK.getDefaultState());
        controller.tick();
        world.updateEntity(cart);
        expect(failures, "structures left by a powered " + what, 0, cart.getPassengers().size());
    }

    private static void checkSpanning(WorldServer world, BlockPos pos, String what,
                                      List<String> failures) {
        BlockPos far = pos.south(3);
        for (BlockPos rail : BlockPos.getAllInBox(pos.north(), far.south())) {
            world.setBlockState(rail.down(), Blocks.STONE.getDefaultState());
            world.setBlockState(rail, Blocks.RAIL.getDefaultState());
        }
        for (BlockPos end : new BlockPos[] { pos, far }) {
            assembler(world, end, CartAssembleRailType.REGULAR);
            world.setBlockState(end.west(), Blocks.REDSTONE_BLOCK.getDefaultState());
        }
        for (BlockPos plank : BlockPos.getAllInBox(pos.up(), far.up())) {
            world.setBlockState(plank, Blocks.PLANKS.getDefaultState());
        }
        glue(world, pos.up(), far.up());
        MinecartController leading = cart(world, pos, EntityMinecart.Type.RIDEABLE);
        MinecartController trailing = cart(world, far, EntityMinecart.Type.RIDEABLE);
        use(world, pos, leading.cart());
        expect(failures, "structures on the first cart of " + what, 1,
            leading.cart().getPassengers().size());
        if (!leading.hasContraptionCoupling(true) || !trailing.hasContraptionCoupling(false)) {
            failures.add(what + " did not couple them");
            return;
        }

        world.setBlockToAir(pos.west());
        use(world, pos, leading.cart());
        if (leading.cart().getPassengers().isEmpty() || !leading.isLeadingCoupling()
            || !trailing.isConnectedToCoupling()) {
            failures.add(what + " came down with only one of them on an assembler for it");
        }

        world.setBlockToAir(far.west());
        use(world, pos, leading.cart());
        expect(failures, "structures left on " + what, 0, leading.cart().getPassengers().size());
        if (leading.isLeadingCoupling() || trailing.isConnectedToCoupling()) {
            failures.add(what + " left them coupled");
        }
        for (BlockPos plank : BlockPos.getAllInBox(pos.up(), far.up())) {
            expectBlock(world, plank, Blocks.PLANKS, what, failures);
        }
        expect(failures, "items dropped by " + what, 0, drops(world, pos, null));
    }

    private static void checkFurnaceCart(WorldServer world, BlockPos pos, String what,
                                         List<String> failures) {
        world.setBlockState(pos.down(), Blocks.STONE.getDefaultState());
        assembler(world, pos, CartAssembleRailType.REGULAR);
        world.setBlockState(pos.up(), Blocks.PLANKS.getDefaultState());
        world.setBlockState(pos.west(), Blocks.REDSTONE_BLOCK.getDefaultState());
        EntityMinecartFurnace cart =
            (EntityMinecartFurnace) cart(world, pos, EntityMinecart.Type.FURNACE).cart();
        use(world, pos, cart);
        expect(failures, "structures on " + what, 1, cart.getPassengers().size());
        world.setBlockToAir(pos.west());
        cart.motionZ = 0.25D;
        use(world, pos, cart);
        expect(failures, "structures left on " + what, 0, cart.getPassengers().size());
        if (cart.pushX != 0 || cart.pushZ != 0.25D) {
            failures.add(what + " is pushed by " + cart.pushX + " and " + cart.pushZ);
        }
    }

    private static void checkAssemblerItem(WorldServer world, BlockPos pos, String what,
                                           List<String> failures) {
        Item item = Item.getItemFromBlock(AllBlocks.CART_ASSEMBLER.get());
        FakePlayer player = new FakePlayer(world, profile());
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(item, 2));
        world.setBlockState(pos.down(), Blocks.STONE.getDefaultState());
        player.getHeldItemMainhand().onItemUse(player, world, pos.down(), EnumHand.MAIN_HAND,
            EnumFacing.UP, 0.5F, 1, 0.5F);
        if (!world.isAirBlock(pos) || player.getHeldItemMainhand().getCount() != 2) {
            failures.add(what + " used on stone left " + world.getBlockState(pos));
        }

        // Set twice, because a lone rail turns north as it is placed.
        IBlockState curve = Blocks.RAIL.getDefaultState()
            .withProperty(BlockRail.SHAPE, BlockRailBase.EnumRailDirection.SOUTH_EAST);
        world.setBlockState(pos, curve);
        world.setBlockState(pos, curve);
        player.getHeldItemMainhand().onItemUse(player, world, pos, EnumHand.MAIN_HAND, EnumFacing.UP,
            0.5F, 0.1F, 0.5F);
        if (world.getBlockState(pos) != curve) {
            failures.add(what + " used on a curve left " + world.getBlockState(pos));
        }

        IBlockState rail = Blocks.GOLDEN_RAIL.getDefaultState()
            .withProperty(BlockRailPowered.SHAPE, BlockRailBase.EnumRailDirection.EAST_WEST);
        world.setBlockState(pos, rail);
        world.setBlockState(pos, rail);
        player.getHeldItemMainhand().onItemUse(player, world, pos, EnumHand.MAIN_HAND, EnumFacing.UP,
            0.5F, 0.1F, 0.5F);
        IBlockState placed = world.getBlockState(pos);
        IBlockState expected = AllBlocks.CART_ASSEMBLER.getDefaultState()
            .withProperty(CartAssemblerBlock.RAIL_SHAPE, BlockRailBase.EnumRailDirection.EAST_WEST)
            .withProperty(CartAssemblerBlock.RAIL_TYPE, CartAssembleRailType.POWERED_RAIL);
        if (placed != expected || player.getHeldItemMainhand().getCount() != 1) {
            failures.add(what + " used on a powered rail left " + placed + " and "
                + player.getHeldItemMainhand());
            return;
        }

        EntityMinecart cart = EntityMinecart.create(world, 0, 0, 0, EntityMinecart.Type.CHEST);
        AxisAlignedBB block = new AxisAlignedBB(pos);
        if (!collisions(world, pos, cart).isEmpty()
            || !collisions(world, pos, new EntityZombie(world)).equals(List.of(block))
            || !collisions(world, pos, player).equals(List.of(block.grow(-0.0625D, 0, 0)))) {
            failures.add("an assembler stops a cart with " + collisions(world, pos, cart)
                + ", a zombie with " + collisions(world, pos, new EntityZombie(world))
                + " and a player with " + collisions(world, pos, player));
        }

        world.destroyBlock(pos, true);
        expect(failures, "assemblers from a broken one", 1, drops(world, pos, item));
        expect(failures, "powered rails from a broken assembler", 1,
            drops(world, pos, Item.getItemFromBlock(Blocks.GOLDEN_RAIL)));
        expect(failures, "items from a broken assembler", 2, drops(world, pos, null));
    }

    private static List<AxisAlignedBB> collisions(World world, BlockPos pos, Entity entity) {
        List<AxisAlignedBB> boxes = new ArrayList<>();
        world.getBlockState(pos).addCollisionBoxToList(world, pos, new AxisAlignedBB(pos), boxes, entity,
            false);
        return boxes;
    }

    private static void checkPlough(WorldServer world, BlockPos pos, String what,
                                    List<String> failures) {
        buildField(world, pos);
        world.setBlockState(pos.east(6), Blocks.SNOW_LAYER.getDefaultState());
        world.setBlockState(pos.east(6).down(), Blocks.STONE.getDefaultState());
        EntityPig pig = new EntityPig(world);
        pig.setPosition(pos.getX() + 2.5D, pos.getY(), pos.getZ() + 0.5D);
        world.spawnEntity(pig);

        drag(world, pos, AllBlocks.MECHANICAL_PLOUGH.getDefaultState(), 0.25D, 9);
        for (int x : new int[] { 1, 2, 5 }) {
            expectBlock(world, pos.east(x).down(), Blocks.FARMLAND, what, failures);
        }
        for (int x : new int[] { 3, 4, 6 }) {
            expectBlock(world, pos.east(x), Blocks.AIR, what, failures);
        }
        for (int x : new int[] { 7, 8 }) {
            expectBlock(world, pos.east(x), Blocks.WHEAT, what, failures);
            expectBlock(world, pos.east(x).down(), Blocks.FARMLAND, what, failures);
        }
        if (drops(world, pos, Items.SNOWBALL) == 0) {
            failures.add(what + " kept no snowball");
        }
        expect(failures, "wheat dropped by " + what, 0, drops(world, pos, Items.WHEAT));
        if (pig.motionX <= 0 || pig.getHealth() < pig.getMaxHealth()) {
            failures.add(what + " threw a pig at " + pig.motionX + " and left it "
                + pig.getHealth() + " health");
        }
    }

    private static void checkPloughBackwards(WorldServer world, BlockPos pos, String what,
                                             List<String> failures) {
        buildField(world, pos);
        List<IBlockState> before = field(world, pos);
        drag(world, pos.east(10), AllBlocks.MECHANICAL_PLOUGH.getDefaultState(), -0.25D, 9);
        if (!before.equals(field(world, pos))) {
            failures.add(what + " turned " + before + " into " + field(world, pos));
        }
    }

    /** Grass running east, bare but for tall grass on the third and fourth, then two ripe wheat. */
    private static void buildField(WorldServer world, BlockPos pos) {
        for (int x = 1; x <= 8; x++) {
            BlockPos cell = pos.east(x);
            world.setBlockState(cell.down(), x < 7 ? Blocks.GRASS.getDefaultState()
                : Blocks.FARMLAND.getDefaultState().withProperty(BlockFarmland.MOISTURE, 7));
            if (x == 3 || x == 4) {
                world.setBlockState(cell, Blocks.TALLGRASS.getDefaultState()
                    .withProperty(BlockTallGrass.TYPE, BlockTallGrass.EnumType.GRASS));
            } else if (x >= 7) {
                world.setBlockState(cell, Blocks.WHEAT.getDefaultState()
                    .withProperty(BlockCrops.AGE, 7));
            }
        }
    }

    private static List<IBlockState> field(WorldServer world, BlockPos pos) {
        List<IBlockState> states = new ArrayList<>();
        for (int x = 1; x <= 8; x++) {
            states.add(world.getBlockState(pos.east(x)));
            states.add(world.getBlockState(pos.east(x).down()));
        }
        return states;
    }

    private static void checkHarvester(WorldServer world, BlockPos pos, String what,
                                       List<String> failures) {
        IBlockState ripe = Blocks.CARROTS.getDefaultState().withProperty(BlockCarrot.AGE, 7);
        for (int x = 1; x <= 9; x++) {
            world.setBlockState(pos.east(x).down(), Blocks.FARMLAND.getDefaultState());
            world.setBlockState(pos.east(x), ripe);
        }
        ControlledContraptionEntity entity =
            tool(world, pos, AllBlocks.MECHANICAL_HARVESTER.getDefaultState());
        int owed = 0;
        for (int step = 1; step <= 36; step++) {
            // A crop asks the world's dice for its drops, so the same seed gives the same answer.
            world.rand.setSeed(step);
            NonNullList<ItemStack> own = NonNullList.create();
            ripe.getBlock().getDrops(own, world, pos, ripe, 0);
            int standing = standing(world, pos, ripe);
            world.rand.setSeed(step);
            entity.setPosition(pos.getX() + step * 0.25D, pos.getY(), pos.getZ());
            entity.onUpdate();
            if (standing(world, pos, ripe) < standing) {
                owed += own.stream().mapToInt(ItemStack::getCount).sum();
            }
        }
        entity.setDead();
        for (int x = 1; x <= 9; x++) {
            if (world.getBlockState(pos.east(x)) != Blocks.CARROTS.getDefaultState()) {
                failures.add(what + " left " + world.getBlockState(pos.east(x)));
            }
        }
        expect(failures, "carrots from " + what, owed - 9, drops(world, pos, Items.CARROT));
        clear(world, pos);

        world.setBlockState(pos.east(2), Blocks.LEAVES.getDefaultState()
            .withProperty(BlockLeaves.DECAYABLE, false).withProperty(BlockLeaves.CHECK_DECAY, false));
        drag(world, pos, AllBlocks.MECHANICAL_HARVESTER.getDefaultState(), 0.25D, 3);
        expectBlock(world, pos.east(2), Blocks.AIR, what, failures);
        expect(failures, "leaves from " + what, 1,
            drops(world, pos, Item.getItemFromBlock(Blocks.LEAVES)));
        expect(failures, "items from leaves", 1, drops(world, pos, null));
    }

    private static int standing(WorldServer world, BlockPos pos, IBlockState state) {
        int standing = 0;
        for (int x = 1; x <= 9; x++) {
            standing += world.getBlockState(pos.east(x)) == state ? 1 : 0;
        }
        return standing;
    }

    private static void checkSeat(WorldServer world, BlockPos pos, String what,
                                  List<String> failures) {
        EntityPlayer player = new EntityPlayer(world, profile()) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        player.setPosition(pos.getX() + 2, pos.getY(), pos.getZ());
        world.setBlockState(pos, AllBlocks.seat(EnumDyeColor.WHITE).getDefaultState());
        EntityPig pig = pig(world, pos.west(2));
        SeatBlock.sitDown(world, pos, pig);
        pig.getRidingEntity().updatePassenger(pig);
        expectHeight(pig, pos.getY() + 0.4125D, what, failures);

        click(world, pos, player);
        if (pig.isRiding() || !player.isRiding()) {
            failures.add("clicking " + what + " with a pig on it left the pig "
                + pig.getRidingEntity() + " and the player " + player.getRidingEntity());
            return;
        }
        player.getRidingEntity().updatePassenger(player);
        expectHeight(player, pos.getY() - 0.1875D, what, failures);

        player.setHeldItem(EnumHand.MAIN_HAND,
            new ItemStack(Items.DYE, 1, EnumDyeColor.RED.getDyeDamage()));
        click(world, pos, player);
        expectBlock(world, pos, AllBlocks.seat(EnumDyeColor.RED).get(), what + " dyed red", failures);
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        player.dismountRidingEntity();

        BlockPos leash = pos.south(3);
        player.setPosition(leash.getX() + 2, leash.getY(), leash.getZ());
        world.setBlockState(leash, AllBlocks.seat(EnumDyeColor.WHITE).getDefaultState());
        EntityPig led = pig(world, leash.west(2));
        led.setLeashHolder(player, false);
        click(world, leash, player);
        if (!led.isRiding() || player.isRiding()) {
            failures.add("clicking " + what + " with a pig on a lead seated " + player.getRidingEntity());
        }

        BlockPos last = pos.north(3);
        world.setBlockState(last, AllBlocks.seat(EnumDyeColor.WHITE).getDefaultState());
        EntityZombie zombie = new EntityZombie(world);
        zombie.setPosition(last.getX() + 0.5D, last.getY() + 1, last.getZ() + 0.5D);
        zombie.setNoAI(true);
        world.spawnEntity(zombie);
        SeatBlock.sitDown(world, last, zombie);
        if (!zombie.isAIDisabled()) {
            failures.add(what + " gave a zombie its AI back");
        }
    }

    private static EntityPig pig(WorldServer world, BlockPos pos) {
        EntityPig pig = new EntityPig(world);
        pig.setPosition(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        world.spawnEntity(pig);
        return pig;
    }

    private static void click(WorldServer world, BlockPos pos, EntityPlayer player) {
        IBlockState state = world.getBlockState(pos);
        state.getBlock().onBlockActivated(world, pos, state, player, EnumHand.MAIN_HAND, EnumFacing.UP,
            0.5F, 0.5F, 0.5F);
    }

    private static void expectHeight(Entity rider, double height, String what, List<String> failures) {
        if (Math.abs(rider.posY - height) > 0.001D) {
            failures.add(what + " puts " + rider.getName() + " at " + rider.posY + ", expected " + height);
        }
    }

    /** What stands on or hangs off a floor has to outlast the moment the floor is not there. */
    private static void checkFurniture(WorldServer world, BlockPos pos, String what,
                                       List<String> failures) {
        for (BlockPos floor : BlockPos.getAllInBox(pos.add(-2, 0, -2), pos.add(2, 0, 2))) {
            world.setBlockState(floor, Blocks.PLANKS.getDefaultState());
            if (Math.abs(floor.getX() - pos.getX()) == 2) {
                world.setBlockState(floor.up(), Blocks.FLOWER_POT.getDefaultState());
            }
        }
        glue(world, pos.add(-2, 0, -2), pos.add(2, 0, 2));
        for (int x = 0; x <= 1; x++) {
            ItemDoor.placeDoor(world, pos.add(x, 1, 0), EnumFacing.EAST, Blocks.OAK_DOOR, false);
        }
        IBlockState crank = AllBlocks.HAND_CRANK.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.SOUTH);
        for (int x = -2; x <= 2; x++) {
            world.setBlockState(pos.add(x, 0, 3), crank);
        }
        IBlockState foot = Blocks.BED.getDefaultState()
            .withProperty(BlockHorizontal.FACING, EnumFacing.EAST)
            .withProperty(BlockBed.PART, BlockBed.EnumPartType.FOOT);
        world.setBlockState(pos.add(0, 1, -2), foot, 2);
        world.setBlockState(pos.add(1, 1, -2),
            foot.withProperty(BlockBed.PART, BlockBed.EnumPartType.HEAD), 2);
        glue(world, pos.add(0, 0, -2), pos.add(0, 1, -2));

        // Dust tells everything around it when it is taken and when it is laid.
        BlockPos[] loud = { pos.add(-1, 1, 0), pos.add(0, 1, 1), pos.add(1, 1, -1), pos.add(0, 1, -1) };
        for (BlockPos dust : loud) {
            world.setBlockState(dust, Blocks.REDSTONE_WIRE.getDefaultState());
        }

        for (int turn = 0; turn < 4; turn++) {
            Contraption contraption = assemble(world, pos, EnumFacing.UP);
            expect(failures, "blocks of " + what, 25 + 10 + 4 + 5 + 2 + 4, contraption.getBlocks().size());
            contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
            contraption.addBlocksToWorld(world, new StructureTransform(contraption.anchor, 0, 90, 0));
            int[] found = new int[4];
            for (BlockPos at : BlockPos.getAllInBox(pos.add(-3, 0, -3), pos.add(3, 2, 3))) {
                Block block = world.getBlockState(at).getBlock();
                found[0] += block == Blocks.FLOWER_POT ? 1 : 0;
                found[1] += block instanceof BlockDoor ? 1 : 0;
                found[2] += block instanceof HandCrankBlock ? 1 : 0;
                found[3] += block instanceof BlockBed ? 1 : 0;
            }
            expect(failures, "flower pots on " + what, 10, found[0]);
            expect(failures, "door halves on " + what, 4, found[1]);
            expect(failures, "cranks on " + what, 5, found[2]);
            expect(failures, "bed halves on " + what, 2, found[3]);
            expect(failures, "items dropped by " + what, 0, drops(world, pos, null));
        }
    }

    private static void checkCarriedPulley(WorldServer world, BlockPos pos, String what,
                                           List<String> failures) {
        world.setBlockState(pos, AllBlocks.ROPE_PULLEY.getDefaultState());
        world.setBlockState(pos.down(), AllBlocks.ROPE.getDefaultState());
        world.setBlockState(pos.down(2), AllBlocks.ROPE.getDefaultState());
        world.setBlockState(pos.down(3), AllBlocks.PULLEY_MAGNET.getDefaultState());
        world.setBlockState(pos.down(4), Blocks.PLANKS.getDefaultState());
        carry(world, pos, 5, what, failures, () -> {
            for (int y = 1; y <= 3; y++) {
                if (!PulleyBlock.isRope(world.getBlockState(pos.down(y)).getBlock())) {
                    failures.add(what + " has " + world.getBlockState(pos.down(y)) + " for rope");
                }
            }
            expectBlock(world, pos.down(4), Blocks.PLANKS, what, failures);
        });
    }

    private static void checkCarriedPiston(WorldServer world, BlockPos pos, String what,
                                           List<String> failures) {
        world.setBlockState(pos, AllBlocks.STICKY_MECHANICAL_PISTON.getDefaultState()
            .withProperty(MechanicalPistonBlock.FACING, EnumFacing.EAST));
        ((MechanicalPistonBlockEntity) world.getTileEntity(pos)).setPistonState(PistonState.EXTENDED);
        world.setBlockState(pos.west(), pole());
        world.setBlockState(pos.east(), pole());
        world.setBlockState(pos.east(2), AllBlocks.MECHANICAL_PISTON_HEAD.getDefaultState()
            .withProperty(MechanicalPistonHeadBlock.FACING, EnumFacing.EAST)
            .withProperty(MechanicalPistonHeadBlock.TYPE, BlockPistonExtension.EnumPistonType.STICKY));
        world.setBlockState(pos.east(3), Blocks.PLANKS.getDefaultState());
        carry(world, pos, 5, what, failures, () -> {
            expectBlock(world, pos.west(), AllBlocks.PISTON_EXTENSION_POLE.get(), what, failures);
            expectBlock(world, pos.east(2), AllBlocks.MECHANICAL_PISTON_HEAD.get(), what, failures);
            expectBlock(world, pos.east(3), Blocks.PLANKS, what, failures);
        });
    }

    private static void checkCarriedGantry(WorldServer world, BlockPos pos, String what,
                                           List<String> failures) {
        for (int x = 0; x <= 2; x++) {
            world.setBlockState(pos.east(x), AllBlocks.GANTRY_SHAFT.getDefaultState()
                .withProperty(GantryShaftBlock.FACING, EnumFacing.EAST));
        }
        world.setBlockState(pos.east().up(), AllBlocks.GANTRY_CARRIAGE.getDefaultState()
            .withProperty(GantryCarriageBlock.FACING, EnumFacing.UP));
        world.setBlockState(pos.east().up(2), Blocks.PLANKS.getDefaultState());
        carry(world, pos, 5, what, failures, () -> {
            expectBlock(world, pos.east().up(), AllBlocks.GANTRY_CARRIAGE.get(), what, failures);
            expectBlock(world, pos.east().up(2), Blocks.PLANKS, what, failures);
        });
    }

    /** Lifts what holds onto {@code pos} without glue and sets it straight back down. */
    private static void carry(WorldServer world, BlockPos pos, int blocks, String what,
                              List<String> failures, Runnable landed) {
        Contraption contraption = assemble(world, pos, EnumFacing.DOWN);
        expect(failures, "blocks of " + what, blocks, contraption.getBlocks().size());
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        contraption.addBlocksToWorld(world, new StructureTransform(contraption.anchor, 0, 0, 0));
        landed.run();
        expect(failures, "items dropped by " + what, 0, drops(world, pos, null));
    }

    /** The first plank stops at the second, and then both go on together. */
    private static void checkPistonPush(WorldServer world, BlockPos pos, String what,
                                        List<String> failures) {
        world.setBlockState(pos, AllBlocks.MECHANICAL_PISTON.getDefaultState()
            .withProperty(MechanicalPistonBlock.FACING, EnumFacing.EAST)
            .withProperty(MechanicalPistonBlock.AXIS_ALONG_FIRST_COORDINATE, true));
        for (int x = 1; x <= 5; x++) {
            world.setBlockState(pos.west(x), pole());
        }
        world.setBlockState(pos.east(), Blocks.PLANKS.getDefaultState());
        world.setBlockState(pos.east(4), Blocks.BOOKSHELF.getDefaultState());
        world.setBlockState(pos.down(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.UP));
        ((CreativeMotorBlockEntity) world.getTileEntity(pos.down())).setGeneratedSpeed(-32);
        for (int tick = 0; tick < 140; tick++) {
            for (AbstractContraptionEntity entity : world.getEntities(AbstractContraptionEntity.class,
                entity -> !entity.isDead && area(pos).contains(entity.getPositionVector()))) {
                world.updateEntity(entity);
            }
            for (TileEntity blockEntity : new ArrayList<>(world.loadedTileEntityList)) {
                if (blockEntity instanceof ITickable tickable && !blockEntity.isInvalid()
                    && area(pos).contains(VecHelper.getCenterOf(blockEntity.getPos()))) {
                    tickable.update();
                }
            }
        }
        expectBlock(world, pos.east(6), Blocks.PLANKS, what, failures);
        expectBlock(world, pos.east(7), Blocks.BOOKSHELF, what, failures);
        expect(failures, "items dropped by " + what, 0, drops(world, pos, null));
    }

    private static IBlockState pole() {
        return AllBlocks.PISTON_EXTENSION_POLE.getDefaultState()
            .withProperty(PistonExtensionPoleBlock.FACING, EnumFacing.EAST);
    }

    private static void assembler(WorldServer world, BlockPos pos, CartAssembleRailType type) {
        world.setBlockState(pos, AllBlocks.CART_ASSEMBLER.getDefaultState()
            .withProperty(CartAssemblerBlock.RAIL_SHAPE, BlockRailBase.EnumRailDirection.NORTH_SOUTH)
            .withProperty(CartAssemblerBlock.RAIL_TYPE, type));
    }

    /** Waits out the assembler's cooldown and has it deal with the cart. */
    private static void use(WorldServer world, BlockPos pos, EntityMinecart cart) {
        CartAssemblerBlockEntity assembler = (CartAssemblerBlockEntity) world.getTileEntity(pos);
        for (int tick = 0; tick < 10; tick++) {
            assembler.tick();
        }
        assembler.tryAssemble(cart);
    }

    private static MinecartController cart(WorldServer world, BlockPos pos, EntityMinecart.Type type) {
        EntityMinecart cart = EntityMinecart.create(world, pos.getX() + 0.5D, pos.getY(),
            pos.getZ() + 0.5D, type);
        world.spawnEntity(cart);
        MinecartController controller = CapabilityMinecartController.controllerOf(cart);
        controller.tick();
        CapabilityMinecartController.tick(world);
        return controller;
    }

    /** Pulls a tool facing east along a row at {@code step} blocks a tick. */
    private static void drag(WorldServer world, BlockPos pos, IBlockState tool, double step,
                             int distance) {
        ControlledContraptionEntity entity = tool(world, pos, tool);
        double travelled = 0;
        for (int tick = 0; tick < 400 && Math.abs(travelled) < distance; tick++) {
            if (!entity.isStalled()) {
                travelled += step;
                entity.setPosition(pos.getX() + travelled, pos.getY(), pos.getZ());
            }
            entity.onUpdate();
        }
        entity.setDead();
    }

    private static ControlledContraptionEntity tool(WorldServer world, BlockPos pos, IBlockState tool) {
        world.setBlockState(pos.west(), Blocks.PLANKS.getDefaultState());
        world.setBlockState(pos, tool.withProperty(AttachedActorBlock.FACING, EnumFacing.EAST));
        glue(world, pos.west(), pos);
        ControlledContraptionEntity entity = lift(world, pos, EnumFacing.UP);
        entity.onUpdate();
        return entity;
    }

    /** Takes a structure out of the world and leaves it hanging where it was, with nothing moving it. */
    private static ControlledContraptionEntity lift(WorldServer world, BlockPos pos,
                                                    EnumFacing bearing) {
        Contraption contraption = assemble(world, pos, bearing);
        contraption.removeBlocksFromWorld(world, BlockPos.ORIGIN);
        ControlledContraptionEntity entity = new ControlledContraptionEntity(world);
        entity.setContraption(contraption);
        entity.setPosition(pos.getX(), pos.getY(), pos.getZ());
        return entity;
    }

    private static Contraption assemble(WorldServer world, BlockPos pos, EnumFacing bearing) {
        BearingContraption contraption = new BearingContraption(false, bearing);
        try {
            contraption.assemble(world, pos.offset(bearing.getOpposite()));
        } catch (AssemblyException e) {
            throw new IllegalStateException(e);
        }
        return contraption;
    }

    private static void glue(WorldServer world, BlockPos from, BlockPos to) {
        world.spawnEntity(new SuperGlueEntity(world, SuperGlueEntity.span(from, to)));
    }

    private static GameProfile profile() {
        return new GameProfile(UUID.randomUUID(), "[Prompt check]");
    }

    private static void attempt(WorldServer world, BlockPos pos, String what, List<String> failures,
                                Consumer<String> check) {
        try {
            check.accept(what);
        } catch (RuntimeException e) {
            LOGGER.error("{} threw", what, e);
            failures.add(what + " threw " + e);
        }
        clear(world, pos);
    }

    private static void clear(WorldServer world, BlockPos pos) {
        // The first sweep can set a moving structure down behind itself.
        for (int sweep = 0; sweep < 2; sweep++) {
            for (BlockPos at : BlockPos.getAllInBox(pos.add(-11, -6, -6), pos.add(12, 6, 6))) {
                if (!world.isAirBlock(at)) {
                    world.setBlockState(at, Blocks.AIR.getDefaultState(), 2);
                }
            }
            for (Entity entity : world.getEntitiesWithinAABB(Entity.class, area(pos))) {
                // Killing a cart alone would leave it for the next check to find.
                world.removeEntityDangerously(entity);
            }
        }
    }

    private static AxisAlignedBB area(BlockPos pos) {
        return new AxisAlignedBB(pos.add(-11, -12, -11), pos.add(13, 7, 13));
    }

    private static int drops(WorldServer world, BlockPos pos, Item item) {
        int found = 0;
        for (EntityItem entity : world.getEntitiesWithinAABB(EntityItem.class, area(pos))) {
            if (item == null || entity.getItem().getItem() == item) {
                found += entity.getItem().getCount();
            }
        }
        return found;
    }

    private static void expectBlock(WorldServer world, BlockPos pos, Block block, String what,
                                    List<String> failures) {
        if (world.getBlockState(pos).getBlock() != block) {
            failures.add(what + " left " + world.getBlockState(pos) + " instead of "
                + block.getRegistryName());
        }
    }

    private static void expect(List<String> failures, String what, int expected, int found) {
        if (found != expected) {
            failures.add(what + ": expected " + expected + ", found " + found);
        }
    }
}
