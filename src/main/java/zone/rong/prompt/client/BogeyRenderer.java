/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.client;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;

/**
 * Draws one bogey. The pose is already at the bogey's own origin, with the track running along Z.
 */
@SideOnly(Side.CLIENT)
public interface BogeyRenderer {

    void render(NBTTagCompound bogeyData, float wheelAngle, PoseStack pose,
                MultiBufferSource buffer, int packedLight, int packedOverlay);
}
