/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.KineticsConfig;
import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;

/**
 * Why a structure refused to assemble. Thrown during capture and shown back to the player by the
 * block that tried.
 *
 * <p>Create carries a translated component and an optional position. Prompt ships no lang file, so
 * the message is the reason's own plain text.
 */
public class AssemblyException extends Exception {

    private static final long serialVersionUID = 1L;

    /** Set when the failure is about one block rather than the structure as a whole. */
    public @Nullable BlockPos position;

    public final ITextComponent component;

    public AssemblyException(ITextComponent component) {
        super(component.getUnformattedText());
        this.component = component;
    }

    public AssemblyException(String langKey, Object... args) {
        this(PromptLang.translateDirect("gui.assembly.exception." + langKey, args));
    }

    public static AssemblyException unmovableBlock(BlockPos pos, IBlockState state) {
        AssemblyException exception = new AssemblyException("unmovableBlock", pos.getX(),
            pos.getY(), pos.getZ(), new TextComponentTranslation(state.getBlock().getTranslationKey() + ".name"));
        exception.position = pos;
        return exception;
    }

    public static AssemblyException structureTooLarge(int limit) {
        return new AssemblyException("structureTooLarge", limit);
    }

    public static AssemblyException unloadedChunk(BlockPos pos) {
        return new AssemblyException("chunkNotLoaded", pos.getX(), pos.getY(), pos.getZ())
            .withPosition(pos);
    }

    public static AssemblyException noPistonPoles() {
        return new AssemblyException("noPistonPoles");
    }

    public static AssemblyException tooManyPistonPoles() {
        return new AssemblyException("tooManyPistonPoles", KineticsConfig.MAX_PISTON_POLES);
    }

    public static AssemblyException notEnoughSails(int found) {
        return new AssemblyException("not_enough_sails", found, KineticsConfig.MINIMUM_WINDMILL_SAILS);
    }

    public AssemblyException withPosition(BlockPos pos) {
        this.position = pos;
        return this;
    }

    public NBTTagCompound serialize() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Component", ITextComponent.Serializer.componentToJson(this.component));
        if (this.position != null) {
            tag.setLong("Position", this.position.toLong());
        }
        return tag;
    }

    public static @Nullable AssemblyException deserialize(NBTTagCompound tag) {
        if (!tag.hasKey("Component")) {
            return null;
        }
        AssemblyException exception = new AssemblyException(
            ITextComponent.Serializer.jsonToComponent(tag.getString("Component")));
        if (tag.hasKey("Position")) {
            exception.position = BlockPos.fromLong(tag.getLong("Position"));
        }
        return exception;
    }
}
