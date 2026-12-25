/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.psi;

/**
 * The fluid half of the portable interface.
 */
public class PortableFluidInterfaceBlockEntity extends PortableStorageInterfaceBlockEntity {

    @Override
    protected boolean handlesFluids() {
        return true;
    }
}
