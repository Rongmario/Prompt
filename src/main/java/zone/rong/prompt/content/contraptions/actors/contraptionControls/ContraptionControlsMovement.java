/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.contraptionControls;

import zone.rong.prompt.content.contraptions.elevator.ElevatorContraption;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jspecify.annotations.Nullable;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.client.ContraptionControlsRenderer;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;

public class ContraptionControlsMovement implements MovementBehaviour {

    @Override
    public @Nullable ItemStack canBeDisabledVia(MovementContext context) {
        return null;
    }

    /** A console in an elevator picks floors, so it switches nothing. */
    @Override
    public void startMoving(MovementContext context) {
        if (context.contraption instanceof ElevatorContraption && context.blockEntityData != null) {
            context.blockEntityData.removeTag("Filter");
        }
    }

    /** Leaves the block as switched as the structure's actors are. */
    @Override
    public void stopMoving(MovementContext context) {
        if (context.blockEntityData != null) {
            context.blockEntityData.setBoolean("Disabled", isSwitchedOff(context));
        }
    }

    public static ItemStack getFilter(MovementContext context) {
        NBTTagCompound data = context.blockEntityData;
        return data == null ? ItemStack.EMPTY : new ItemStack(data.getCompoundTag("Filter"));
    }

    public static boolean isSwitchedOff(MovementContext context) {
        return context.contraption.isActorTypeDisabled(getFilter(context))
            || context.contraption.isActorTypeDisabled(ItemStack.EMPTY);
    }

    public static boolean isSameFilter(ItemStack first, ItemStack second) {
        return first.isEmpty() && second.isEmpty()
            || ItemHandlerHelper.canItemStacksStack(first, second);
    }

    public static ContraptionControlsBlockEntity.Animation getAnimation(MovementContext context) {
        if (context.temporaryData instanceof ContraptionControlsBlockEntity.Animation animation) {
            return animation;
        }
        ContraptionControlsBlockEntity.Animation created =
            context.contraption instanceof ElevatorContraption
                ? new ElevatorFloorSelection() : new ContraptionControlsBlockEntity.Animation();
        context.temporaryData = created;
        return created;
    }

    @Override
    public void tick(MovementContext context) {
        if (!context.world.isRemote) {
            return;
        }
        ContraptionControlsBlockEntity.Animation animation = getAnimation(context);
        if (!(context.contraption instanceof ElevatorContraption elevator)
            || !(animation instanceof ElevatorFloorSelection selection)
            || elevator.entity == null) {
            animation.tick(isSwitchedOff(context));
            return;
        }

        selection.update(elevator);
        int currentY = (int) Math.round(elevator.entity.posY + elevator.getContactYOffset());
        selection.spin(elevator.getClientYTarget(), currentY);
    }

    @Override
    public boolean disableBlockEntityRendering() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInContraption(MovementContext context, ContraptionWorld renderWorld,
                                    PoseStack pose, MultiBufferSource buffer, float partialTick,
                                    int packedLight) {
        ContraptionControlsRenderer.renderInContraption(context, pose, buffer, partialTick, packedLight);
    }
}
