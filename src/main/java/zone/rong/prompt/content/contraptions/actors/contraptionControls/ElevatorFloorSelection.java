/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.contraptionControls;

import java.util.List;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextComponentTranslation;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContraption;

/** The floor a console in an elevator cabin is scrolled to. */
public class ElevatorFloorSelection extends ContraptionControlsBlockEntity.Animation {

    public int currentIndex;
    public int targetY;
    public boolean onTarget = true;
    public String shortName = "";
    public String longName = "";

    public void update(ElevatorContraption elevator) {
        List<ElevatorContraption.Floor> floors = elevator.getFloors();
        if (floors.isEmpty()) {
            this.currentIndex = 0;
            this.shortName = "X";
            this.longName = "No Floors";
            this.onTarget = true;
            return;
        }

        this.currentIndex = MathHelper.clamp(this.currentIndex, 0, floors.size() - 1);
        ElevatorContraption.Floor floor = floors.get(this.currentIndex);
        this.targetY = floor.y();
        this.shortName = floor.shortName();
        this.longName = elevator.isTargetUnreachable(floor.y())
            ? new TextComponentTranslation("prompt.contraption.controls.floor_unreachable")
                .getUnformattedText()
            : floor.longName();
        this.onTarget = floor.y() == elevator.getClientYTarget();
    }
}
