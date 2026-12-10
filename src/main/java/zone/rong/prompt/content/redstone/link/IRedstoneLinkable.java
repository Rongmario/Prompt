/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.redstone.link;

import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.redstone.link.RedstoneLinkNetworkHandler.FrequencyPair;

/**
 * Anything that can sit on a redstone link network: a link block, or a key held down on a linked
 * controller.
 */
public interface IRedstoneLinkable {

    FrequencyPair getNetworkKey();

    BlockPos getLocation();

    int getTransmittedStrength();

    boolean isListening();

    void setReceivedStrength(int power);

    boolean isAlive();
}
