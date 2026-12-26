/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.display;

/**
 * A setting a source shows on the link's screen, kept in the link's config under {@code key}. With
 * choices it steps through them and stores the index, without any it is a line of text.
 */
public record DisplayOption(String key, String title, String... choices) {}
