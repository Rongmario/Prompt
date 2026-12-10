/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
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
