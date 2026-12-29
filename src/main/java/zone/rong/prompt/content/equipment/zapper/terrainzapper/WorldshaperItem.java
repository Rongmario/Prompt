/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.zapper.terrainzapper;

import zone.rong.prompt.infrastructure.network.PromptNetwork;
import zone.rong.prompt.content.equipment.zapper.ZapperBeamPacket;
import zone.rong.prompt.AllSoundEvents;
import net.minecraft.util.EnumHandSide;
import net.minecraft.util.math.MathHelper;
import net.minecraft.tileentity.TileEntitySkull;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.tileentity.TileEntityBanner;
import net.minecraft.tileentity.TileEntity;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import zone.rong.prompt.foundation.utility.RaycastHelper;

/**
 * The creative terrain tool. It carries a brush, a tool and the block it works with, and reshapes
 * what the player is looking at.
 */
public class WorldshaperItem extends Item {

    public static final int RANGE = 128;

    private static final String BRUSH = "Brush";

    private static final String TOOL = "Tool";

    private static final String PARAMS = "Params";

    private static final String PLACEMENT = "Placement";

    private static final String PATTERN = "Pattern";

    /** The picked block's own data. */
    private static final String DATA = "BlockData";

    private static final String BLOCK = "Block";

    public WorldshaperItem() {
        this.setMaxStackSize(1);
    }

    public static TerrainBrush getBrush(ItemStack stack) {
        return choice(stack, BRUSH, TerrainBrush.values());
    }

    public static TerrainTool getTool(ItemStack stack) {
        TerrainTool tool = choice(stack, TOOL, TerrainTool.values());
        TerrainBrush brush = getBrush(stack);
        if (brush.supports(tool)) {
            return tool;
        }
        return brush == TerrainBrush.SURFACE ? TerrainTool.OVERLAY : TerrainTool.REPLACE;
    }

    public static PlacementOption getPlacement(ItemStack stack) {
        return choice(stack, PLACEMENT, PlacementOption.values());
    }

    public static PlacementPattern getPattern(ItemStack stack) {
        return choice(stack, PATTERN, PlacementPattern.values());
    }

    private static <E extends Enum<E>> E choice(ItemStack stack, String key, E[] values) {
        NBTTagCompound tag = stack.getTagCompound();
        return values[tag == null ? 0 : MathHelper.clamp(tag.getInteger(key), 0, values.length - 1)];
    }

    /** The brush's three parameters, held inside what it allows. */
    public static int[] getParams(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        int[] saved = tag == null ? new int[0] : tag.getIntArray(PARAMS);
        return clamp(getBrush(stack), saved.length == 3 ? saved : new int[] { 3, 3, 3 });
    }

    private static int[] clamp(TerrainBrush brush, int[] params) {
        int[] held = new int[3];
        for (int index = 0; index < 3; index++) {
            held[index] = MathHelper.clamp(params[index], brush.min(index), brush.max(index));
        }
        return held;
    }

    public static void configure(ItemStack stack, TerrainBrush brush, TerrainTool tool,
                                 PlacementOption placement, PlacementPattern pattern,
                                 int... params) {
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        tag.setInteger(BRUSH, brush.ordinal());
        tag.setInteger(TOOL, tool.ordinal());
        tag.setInteger(PLACEMENT, placement.ordinal());
        tag.setInteger(PATTERN, pattern.ordinal());
        tag.setIntArray(PARAMS, clamp(brush, params));
        stack.setTagCompound(tag);
    }

    public static boolean hasBlock(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && tag.hasKey(BLOCK);
    }

    /** The block the shaper places, picked by sneak-clicking one in the world. */
    public static IBlockState getBlock(ItemStack stack, World world) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey(BLOCK)) {
            return net.minecraft.init.Blocks.STONE.getDefaultState();
        }
        net.minecraft.block.Block block = net.minecraft.block.Block
            .getBlockFromName(tag.getString(BLOCK));
        return block == null ? net.minecraft.init.Blocks.STONE.getDefaultState()
            : block.getStateFromMeta(tag.getInteger("Meta"));
    }

    private static void pick(ItemStack stack, EntityPlayer player, BlockPos pos) {
        setBlock(stack, player.world.getBlockState(pos));
        NBTTagCompound tag = stack.getTagCompound();
        tag.removeTag(DATA);
        // Only blocks whose data is decoration, since copying an inventory would copy its items. A
        // sign's text can run commands, so that takes a creative player.
        TileEntity held = player.world.getTileEntity(pos);
        if (held instanceof TileEntityBanner || held instanceof TileEntitySkull
            || held instanceof TileEntitySign && player.isCreative()) {
            tag.setTag(DATA, held.writeToNBT(new NBTTagCompound()));
        }
    }

    private static void setBlock(ItemStack stack, IBlockState state) {
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound() : new NBTTagCompound();
        tag.setString(BLOCK, String.valueOf(state.getBlock().getRegistryName()));
        tag.setInteger("Meta", state.getBlock().getMetaFromState(state));
        stack.setTagCompound(tag);
    }

    /** Takes the block the player looks at, however far the shaper reaches. */
    public static void pickTarget(ItemStack stack, EntityPlayer player) {
        if (player.isSneaking()) {
            return;
        }
        Vec3d origin = player.getPositionEyes(1.0F);
        RayTraceResult hit = player.world.rayTraceBlocks(origin,
            RaycastHelper.getTraceTarget(player, RANGE, origin), false, false, false);
        if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) {
            pick(stack, player, hit.getBlockPos());
        }
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!player.isSneaking()) {
            return EnumActionResult.PASS;
        }
        if (!world.isRemote) {
            pick(player.getHeldItem(hand), player, pos);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack shaper = player.getHeldItem(hand);
        if (player.isSneaking()) {
            if (world.isRemote) {
                WorldshaperScreens.open(player, hand);
            }
            return new ActionResult<>(EnumActionResult.SUCCESS, shaper);
        }
        if (world.isRemote) {
            return new ActionResult<>(EnumActionResult.SUCCESS, shaper);
        }

        Vec3d origin = player.getPositionEyes(1.0F);
        RayTraceResult hit = world.rayTraceBlocks(origin,
            RaycastHelper.getTraceTarget(player, RANGE, origin), false, false, false);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
            return new ActionResult<>(EnumActionResult.FAIL, shaper);
        }

        TerrainBrush brush = getBrush(shaper);
        TerrainTool tool = getTool(shaper);
        int[] params = getParams(shaper);
        BlockPos target = hit.getBlockPos()
            .add(brush.offset(hit.sideHit, params, getPlacement(shaper)));
        List<BlockPos> positions = brush.gather(world, target, hit.sideHit, params, tool);
        getPattern(shaper).apply(positions, world.rand);
        tool.apply(world, positions, hit.sideHit, getBlock(shaper, world),
            shaper.hasTagCompound() && shaper.getTagCompound().hasKey(DATA)
                ? shaper.getTagCompound().getCompoundTag(DATA) : null);
        // The server tells the client of a cooldown, and a deployer has no client.
        if (!(player instanceof FakePlayer)) {
            player.getCooldownTracker().setCooldown(this, 2);
        }
        fireBeam(world, player, hand, hit.hitVec);
        return new ActionResult<>(EnumActionResult.SUCCESS, shaper);
    }

    private static void fireBeam(World world, EntityPlayer player, EnumHand hand, Vec3d end) {
        boolean mainHand = hand == EnumHand.MAIN_HAND;
        int side = mainHand == (player.getPrimaryHand() == EnumHandSide.RIGHT) ? -1 : 1;
        Vec3d barrel = player.getPositionEyes(1.0F).add(new Vec3d(side * 0.35, -0.1, 1)
            .rotatePitch((float) Math.toRadians(-player.rotationPitch))
            .rotateYaw((float) Math.toRadians(-player.rotationYaw)));
        AllSoundEvents.WORLDSHAPER_PLACE.playOnServer(world, player.getPosition(), 0.1F, mainHand ? 0.1F : 0.9F);
        PromptNetwork.sendToClientsTracking(world, player.getPosition(),
            new ZapperBeamPacket(player.getEntityId(), barrel, end));
    }
}
