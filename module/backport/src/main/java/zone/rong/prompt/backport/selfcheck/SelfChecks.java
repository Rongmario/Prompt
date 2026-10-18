/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.selfcheck;

/**
 * Entry point for the backport layer's self-checks. Run with {@code ./gradlew selfCheck}, which
 * enables asserts. Nothing here needs a running game.
 */
public final class SelfChecks {

    private SelfChecks() {}

    public static void main(String[] args) {
        if (!assertsEnabled()) {
            throw new IllegalStateException("Run with -ea, the checks are assertions");
        }
        check("NbtOps", NbtOpsSelfCheck::run);
        check("StreamCodec", StreamCodecSelfCheck::run);
        check("DataComponents", DataComponentSelfCheck::run);
        check("BackportCodecs", BackportCodecsSelfCheck::run);
        check("Text", TextSelfCheck::run);
        check("Registry", RegistrySelfCheck::run);
        check("Shapes", ShapeSelfCheck::run);
        check("Render", RenderSelfCheck::run);
        check("Registrate", RegistrateSelfCheck::run);
        System.out.println("backport self-checks passed");
    }

    private static void check(String name, Runnable check) {
        check.run();
        System.out.println("  ok " + name);
    }

    @SuppressWarnings("AssertWithSideEffects")
    private static boolean assertsEnabled() {
        boolean enabled = false;
        assert enabled = true;
        return enabled;
    }
}
