/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.girder;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.contraptions.StructureTransform;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.fluids.pipes.FluidPipeBlock;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/** The bracket fitted to a shaft, cogwheel or straight pipe. */
public class BracketedBlockEntityBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<BracketedBlockEntityBehaviour> TYPE = new BehaviourType<>();

    private @Nullable IBlockState bracket;

    public BracketedBlockEntityBehaviour(SmartBlockEntity blockEntity) {
        super(blockEntity);
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    public @Nullable IBlockState getBracket() {
        return this.bracket;
    }

    public void setBracket(@Nullable IBlockState bracket) {
        this.bracket = bracket;
        this.blockEntity.markDirty();
        this.blockEntity.sendData();
        World world = this.getWorld();
        if (world == null || world.isRemote) {
            return;
        }
        Block block = this.blockEntity.getBlockType();
        // A pipe stops joining from the side while it is held, and picks its joins up once freed.
        world.notifyNeighborsOfStateChange(this.getPos(), block, false);
        if (block instanceof FluidPipeBlock) {
            FluidPipeBlock.updateOpenSides(world, this.getPos(), null, null);
        }
    }

    /** A wrench takes the bracket off before it does anything else. */
    public static boolean tryRemove(World world, BlockPos pos, EntityPlayer player) {
        BracketedBlockEntityBehaviour behaviour = get(world, pos, TYPE);
        if (behaviour == null || behaviour.bracket == null) {
            return false;
        }
        if (!world.isRemote) {
            if (!player.isCreative()) {
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(behaviour.bracket.getBlock()));
            }
            behaviour.setBracket(null);
            IWrenchable.playRemoveSound(world, pos);
        }
        return true;
    }

    public void transform(StructureTransform transform) {
        if (this.bracket != null) {
            this.setBracket(transform.apply(this.bracket));
        }
    }

    @Override
    public void write(NBTTagCompound tag, boolean clientPacket) {
        this.writeSafe(tag);
    }

    @Override
    public void writeSafe(NBTTagCompound tag) {
        if (this.bracket != null) {
            tag.setTag("Bracket", NBTUtil.writeBlockState(new NBTTagCompound(), this.bracket));
        }
    }

    @Override
    public void read(NBTTagCompound tag, boolean clientPacket) {
        IBlockState previous = this.bracket;
        this.bracket = tag.hasKey("Bracket") ? NBTUtil.readBlockState(tag.getCompoundTag("Bracket")) : null;
        if (clientPacket && previous != this.bracket && this.getWorld() != null) {
            this.getWorld().markBlockRangeForRenderUpdate(this.getPos(), this.getPos());
        }
    }

    @Override
    public void destroy() {
        if (this.bracket != null) {
            Block.spawnAsEntity(this.getWorld(), this.getPos(), new ItemStack(this.bracket.getBlock()));
            this.bracket = null;
        }
    }
}
