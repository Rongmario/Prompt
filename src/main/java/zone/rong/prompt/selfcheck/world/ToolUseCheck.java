/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockSapling;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllEnchantments;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.equipment.armor.BacktankUtil;
import zone.rong.prompt.content.equipment.bell.SoulPulseEffect;
import zone.rong.prompt.content.equipment.extendoGrip.ExtendoGripInteractionPacket;
import zone.rong.prompt.content.equipment.potatoCannon.PotatoProjectileEntity;
import zone.rong.prompt.selfcheck.WorldCheck;

/** The wrench on vanilla parts, fertilizer, bells and the cardboard set. */
public class ToolUseCheck implements WorldCheck {

    @Override
    public void build(WorldServer world, BlockPos plot) {
        for (int x = 0; x < 20; x++) {
            for (int z = 0; z < 20; z++) {
                world.setBlockState(plot.add(x, 0, z), Blocks.DIRT.getDefaultState());
            }
        }
        world.setBlockState(plot.add(2, 1, 2), Blocks.UNPOWERED_REPEATER.getDefaultState());
        world.setBlockState(plot.add(4, 1, 2), AllBlocks.toolbox(net.minecraft.item.EnumDyeColor.BROWN)
            .getDefaultState());

        world.setBlockState(plot.add(10, 1, 10), Blocks.SAPLING.getDefaultState());
        world.setBlockState(plot.add(11, 4, 10), Blocks.STONE.getDefaultState());

        for (BlockPos at : BlockPos.getAllInBox(plot.add(16, 1, 14), plot.add(17, 1, 15))) {
            world.setBlockState(at, Blocks.SAPLING.getDefaultState()
                .withProperty(BlockSapling.TYPE, BlockPlanks.EnumType.DARK_OAK), 2);
        }

        BlockPos bell = plot.add(14, 2, 2);
        world.setBlockState(bell.down(2), Blocks.SOUL_SAND.getDefaultState());
        world.setBlockState(bell.down(), Blocks.FIRE.getDefaultState());
        world.setBlockState(bell, AllBlocks.PECULIAR_BELL.getDefaultState(), 2);

        world.setBlockState(plot.add(2, 1, 18), Blocks.TORCH.getDefaultState());
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        EntityPlayerMP player = FakePlayerFactory.get(world,
            new GameProfile(UUID.randomUUID(), "[Wrencher]"));
        // Breaking a block tells the client, so there has to be somewhere to tell.
        player.connection = new NetHandlerPlayServer(world.getMinecraftServer(),
            new NetworkManager(EnumPacketDirection.SERVERBOUND), player);
        player.setPosition(plot.getX() + 6, plot.getY() + 1, plot.getZ() + 6);
        player.setSneaking(true);
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(AllItems.WRENCH.get()));
        for (int x : new int[] {2, 4}) {
            AllItems.WRENCH.get().onItemUse(player, world, plot.add(x, 1, 2), EnumHand.MAIN_HAND,
                EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        }
        if (!world.isAirBlock(plot.add(2, 1, 2)) || !holds(player, Items.REPEATER)
            || !world.isAirBlock(plot.add(4, 1, 2))) {
            failures.add("a sneaking wrench did not pick up a repeater and a toolbox");
        }

        BlockPos sapling = plot.add(10, 1, 10);
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(AllItems.TREE_FERTILIZER.get()));
        for (int attempt = 0; attempt < 5
            && world.getBlockState(sapling).getBlock() instanceof BlockSapling; attempt++) {
            AllItems.TREE_FERTILIZER.get().onItemUse(player, world, sapling, EnumHand.MAIN_HAND,
                EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        }
        if (world.getBlockState(sapling).getBlock() instanceof BlockSapling
            || world.getBlockState(plot.add(11, 4, 10)).getBlock() != Blocks.STONE) {
            failures.add("fertilizer under a roof left " + world.getBlockState(sapling) + " below "
                + world.getBlockState(plot.add(11, 4, 10)));
        }

        ItemStack two = new ItemStack(AllItems.TREE_FERTILIZER.get(), 2);
        player.setHeldItem(EnumHand.MAIN_HAND, two);
        BlockPos corner = plot.add(16, 1, 14);
        for (int attempt = 0; attempt < 5 && two.getCount() == 2; attempt++) {
            AllItems.TREE_FERTILIZER.get().onItemUse(player, world, corner, EnumHand.MAIN_HAND,
                EnumFacing.UP, 0.5F, 0.5F, 0.5F);
        }
        if (two.getCount() != 1 || world.getBlockState(corner).getBlock() != Blocks.LOG2
            || world.getBlockState(corner.add(1, 0, 1)).getBlock() != Blocks.LOG2) {
            failures.add("four dark oak saplings grew " + world.getBlockState(corner));
        }

        EntityMinecartEmpty cart = new EntityMinecartEmpty(world, plot.getX() + 6, plot.getY() + 1,
            plot.getZ() + 4);
        world.spawnEntity(cart);
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(AllItems.WRENCH.get()));
        MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(player, cart));
        if (!cart.isDead) {
            failures.add("a wrench did not break a minecart in one hit");
        }

        if (world.getBlockState(plot.add(14, 2, 2)).getBlock() != AllBlocks.HAUNTED_BELL.get()) {
            failures.add("a peculiar bell over soul fire stayed " + world.getBlockState(plot.add(14, 2, 2)));
        }

        SoulPulseEffect pulse = new SoulPulseEffect(plot.add(2, 1, 14), 10);
        List<BlockPos> spots = IntStream.range(0, SoulPulseEffect.MAX_DISTANCE).boxed()
            .flatMap(layer -> pulse.spawnsIn(world, layer).stream()).toList();
        if (!spots.contains(plot.add(2, 1, 12)) || !SoulPulseEffect.isDark(world, plot.add(6, 1, 2))
            || SoulPulseEffect.isDark(world, plot.add(2, 1, 17))) {
            failures.add("a haunted bell's pulse marked " + spots.size() + " spots wrongly");
        }

        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(AllItems.CARDBOARD_SWORD.get()));
        EntityCow cow = new EntityCow(world);
        cow.setPosition(plot.getX() + 6, plot.getY() + 1, plot.getZ() + 8);
        world.spawnEntity(cow);
        float health = cow.getHealth();
        boolean swung = MinecraftForge.EVENT_BUS.post(new AttackEntityEvent(player, cow));
        if (!swung || cow.getHealth() != health || cow.motionX * cow.motionX
            + cow.motionZ * cow.motionZ < 0.1) {
            failures.add("a cardboard sword did not just knock a cow back");
        }

        player.setItemStackToSlot(EntityEquipmentSlot.HEAD, new ItemStack(AllItems.CARDBOARD_HELMET.get()));
        player.setItemStackToSlot(EntityEquipmentSlot.CHEST, new ItemStack(AllItems.CARDBOARD_CHESTPLATE.get()));
        player.setItemStackToSlot(EntityEquipmentSlot.LEGS, new ItemStack(AllItems.CARDBOARD_LEGGINGS.get()));
        player.setItemStackToSlot(EntityEquipmentSlot.FEET, new ItemStack(AllItems.CARDBOARD_BOOTS.get()));
        EntityZombie zombie = new EntityZombie(world);
        zombie.setPosition(plot.getX() + 8, plot.getY() + 1, plot.getZ() + 8);
        zombie.setAttackTarget(player);
        zombie.ticksExisted = 16;
        MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingUpdateEvent(zombie));
        if (zombie.getAttackTarget() != null) {
            failures.add("a zombie kept after a player hiding in cardboard");
        }
        player.setSneaking(false);
        player.inventory.clear();

        ItemStack tank = new ItemStack(AllItems.COPPER_BACKTANK.get());
        tank.addEnchantment(AllEnchantments.CAPACITY, 3);
        BacktankUtil.setAir(tank, 9000);
        player.setItemStackToSlot(EntityEquipmentSlot.CHEST, tank);
        ItemStack cannon = new ItemStack(AllItems.POTATO_CANNON.get());
        player.setHeldItem(EnumHand.MAIN_HAND, cannon);
        player.inventory.addItemStackToInventory(new ItemStack(Items.POTATO, 16));
        for (int shot = 0; shot < 10; shot++) {
            AllItems.POTATO_CANNON.get().onItemRightClick(world, player, EnumHand.MAIN_HAND);
        }
        if (BacktankUtil.getAir(tank) != 1800 - 10 * 4 || cannon.getItemDamage() != 0) {
            failures.add("ten shots left " + BacktankUtil.getAir(tank) + " air and "
                + cannon.getItemDamage() + " wear");
        }

        player.setItemStackToSlot(EntityEquipmentSlot.CHEST, ItemStack.EMPTY);
        ItemStack grip = new ItemStack(AllItems.EXTENDO_GRIP.get());
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        player.setHeldItem(EnumHand.OFF_HAND, grip);
        MinecraftForge.EVENT_BUS.post(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
        EntityCow near = new EntityCow(world);
        near.setPosition(player.posX + 7, player.posY, player.posZ);
        EntityCow far = new EntityCow(world);
        far.setPosition(player.posX + 20, player.posY, player.posZ);
        world.spawnEntity(near);
        world.spawnEntity(far);
        new ExtendoGripInteractionPacket(near.getEntityId()).handle(player);
        new ExtendoGripInteractionPacket(far.getEntityId()).handle(player);
        if (near.getHealth() == near.getMaxHealth() || far.getHealth() != far.getMaxHealth()
            || grip.getItemDamage() != 1) {
            failures.add("a grip hit 7 and 20 blocks out left " + near.getHealth() + ", "
                + far.getHealth() + " and " + grip.getItemDamage() + " wear");
        }
        player.inventory.clear();
        near.setDead();
        far.setDead();

        BlockPos soil = plot.add(6, 0, 16);
        world.setBlockState(soil, Blocks.FARMLAND.getDefaultState(), 2);
        shoot(world, new ItemStack(Items.POTATO), soil.getX() + 0.5, soil.getY() + 1.5,
            soil.getZ() + 0.5, 0, -1, null);
        if (world.getBlockState(soil.up()).getBlock() != Blocks.POTATOES) {
            failures.add("a potato shot at farmland left " + world.getBlockState(soil.up()));
        }

        EntityCow fed = cowAt(world, plot.add(10, 1, 6));
        shoot(world, new ItemStack(Items.FISH, 1, 3), fed.posX - 1.5, fed.posY + 0.7, fed.posZ,
            1, 0, null);
        if (!fed.isPotionActive(MobEffects.POISON)) {
            failures.add("a pufferfish shot did not poison");
        }
        EntityCow powered = cowAt(world, plot.add(14, 1, 6));
        ItemStack strong = new ItemStack(AllItems.POTATO_CANNON.get());
        strong.addEnchantment(Enchantments.POWER, 3);
        shoot(world, new ItemStack(Items.POTATO), powered.posX - 1.5, powered.posY + 0.7,
            powered.posZ, 1, 0, strong);
        if (Math.abs(powered.getMaxHealth() - powered.getHealth() - 8.0F) > 0.01F) {
            failures.add("a Power III potato took " + (powered.getMaxHealth() - powered.getHealth()));
        }
        EntityCow caked = cowAt(world, plot.add(18, 1, 6));
        PotatoProjectileEntity cake = shoot(world, new ItemStack(Items.CAKE), caked.posX - 1.5,
            caked.posY + 0.7, caked.posZ, 1, 0, null);
        caked.setPosition(caked.posX, caked.posY, caked.posZ + 1);
        cake.onUpdate();
        if (cake.isDead || Math.abs(cake.posZ - caked.posZ) > 0.5) {
            failures.add("a cake did not stick to a cow and move with it");
        }
        for (int tick = 0; tick < 40 && !cake.isDead; tick++) {
            cake.onUpdate();
        }
        if (!cake.isDead) {
            failures.add("a stuck cake never slid off");
        }
        fed.setDead();
        powered.setDead();
        caked.setDead();
        cow.setDead();
    }

    private static EntityCow cowAt(WorldServer world, BlockPos pos) {
        EntityCow cow = new EntityCow(world);
        cow.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        world.spawnEntity(cow);
        return cow;
    }

    /** One tick of a shot set just short of what it is aimed at. */
    private static PotatoProjectileEntity shoot(WorldServer world, ItemStack ammo, double x,
                                                double y, double z, double motionX,
                                                double motionY, ItemStack cannon) {
        PotatoProjectileEntity shot = new PotatoProjectileEntity(world);
        shot.setAmmo(ammo);
        if (cannon != null) {
            shot.setEnchantments(cannon);
        }
        shot.setPosition(x, y, z);
        shot.motionX = motionX * 2;
        shot.motionY = motionY * 2;
        shot.onUpdate();
        return shot;
    }

    private static boolean holds(EntityPlayer player, Item item) {
        return player.inventory.mainInventory.stream().anyMatch(stack -> stack.getItem() == item);
    }
}
