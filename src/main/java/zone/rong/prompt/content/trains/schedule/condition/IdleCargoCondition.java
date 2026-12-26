/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.schedule.condition;

import zone.rong.prompt.foundation.utility.PromptLang;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.trains.entity.Carriage;
import zone.rong.prompt.content.trains.entity.Train;

/** Wait until nothing has been loaded or unloaded for a while. */
public class IdleCargoCondition extends ScheduleWaitCondition {

    /** How often the cargo is looked over. */
    private static final int INTERVAL = 10;

    public IdleCargoCondition() {
        this.data.setInteger("Ticks", 100);
    }

    @Override
    public ResourceLocation getId() {
        return new ResourceLocation(Prompt.ID, "idle");
    }

    @Override
    public boolean tickCompletion(World world, Train train, NBTTagCompound context) {
        int time = context.getInteger("Time") + 1;
        context.setInteger("Time", time);
        if (time % INTERVAL != 0) {
            return false;
        }
        int contents = contents(train);
        if (contents != context.getInteger("Contents")) {
            context.setInteger("Contents", contents);
            context.setInteger("Time", 0);
            return false;
        }
        return time >= this.data.getInteger("Ticks");
    }

    /** A digest of everything aboard, which changes when anything moves in or out. */
    private static int contents(Train train) {
        int[] digest = new int[1];
        for (Carriage carriage : train.carriages) {
            carriage.withStorage(storage -> {
                for (int slot = 0; slot < storage.getItems().getSlots(); slot++) {
                    ItemStack stack = storage.getItems().getStackInSlot(slot);
                    digest[0] = 31 * digest[0]
                        + (stack.isEmpty() ? 0 : stack.serializeNBT().hashCode());
                }
                for (IFluidTankProperties tank : storage.getFluids().getTankProperties()) {
                    FluidStack fluid = tank.getContents();
                    digest[0] = 31 * digest[0] + (fluid == null ? 0
                        : 31 * fluid.getFluid().getName().hashCode() + fluid.amount);
                }
            });
        }
        return digest[0];
    }

    @Override
    public String waitingStatus(World world, Train train, NBTTagCompound context) {
        return PromptLang.translateDirect("display_text.condition.idle",
            duration(this.data.getInteger("Ticks") - context.getInteger("Time"))).getString();
    }
}
