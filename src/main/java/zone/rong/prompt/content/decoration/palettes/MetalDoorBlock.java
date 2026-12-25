/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.BlockDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.translation.I18n;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * One of Create's doors. It swings like a vanilla door.
 *
 * <p>Create's own doors slide into their frame and fold as they open, drawn by a renderer and a
 * {@code visible} state Prompt has no equivalent of. See {@code docs/divergences.md}.
 */
public class MetalDoorBlock extends BlockDoor {

    public MetalDoorBlock(BlockProperties properties) {
        super(properties.material());
        this.setSoundType(properties.soundValue());
        properties.applyTo(this);
    }

    /** {@link BlockDoor} asks for the name of a door item. */
    @Override
    public String getLocalizedName() {
        return I18n.translateToLocal(this.getTranslationKey() + ".name");
    }

    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT_MIPPED;
    }

    @Override
    public Item getItemDropped(IBlockState state, java.util.Random random, int fortune) {
        return state.getValue(HALF) == EnumDoorHalf.UPPER ? Items.AIR
            : Item.getItemFromBlock(this);
    }

    @Override
    public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
        return new ItemStack(this);
    }

    /** {@link BlockDoor} turns a hand away from anything made of iron. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            this.toggleDoor(world, pos, !isOpen(world, pos));
        }
        return true;
    }

    private static final class Items {

        static final Item AIR = net.minecraft.init.Items.AIR;

        private Items() {}
    }
}
