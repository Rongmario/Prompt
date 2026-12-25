/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.utility;

import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Turns the wildcards players write in addresses into a regular expression. Mirrors Catnip's
 * {@code Glob}.
 *
 * <p>{@code *} stands for any run of characters and {@code ?} for one. {@code [a-c]} and
 * {@code [!a-c]} are sets, <code>{north,south}</code> lists alternatives, <code>{!north}</code>
 * rules them out, and a backslash takes the next character literally.
 */
public final class Glob {

    private static final String META_CHARS = ".^$+{[]|()\\*?";

    private static final char END = 0;

    private Glob() {}

    public static String toRegexPattern(String glob, String fallback) {
        try {
            String regex = toRegexPattern(glob);

            // Java is stricter about sets and look-behinds than the checks below.
            Pattern.compile(regex);
            return regex;
        } catch (PatternSyntaxException invalid) {
            return fallback;
        }
    }

    public static String toRegexPattern(String glob) throws PatternSyntaxException {
        StringBuilder regex = new StringBuilder("^");
        boolean inGroup = false;
        boolean isNegative = false;
        boolean isAnchored = true;

        int i = 0;
        while (i < glob.length()) {
            char c = glob.charAt(i++);
            switch (c) {
                case '*' -> {
                    regex.append(".*");
                    isAnchored &= inGroup;
                }
                case '{' -> {
                    if (inGroup) {
                        throw new PatternSyntaxException("Cannot nest groups", glob, i - 1);
                    }
                    inGroup = true;
                    isNegative = next(glob, i) == '!';
                    if (isNegative) {
                        regex.append(isAnchored ? "(?!" : "(?<!");
                        i++;
                    } else {
                        regex.append("(?:");
                    }
                }
                case '}' -> {
                    if (!inGroup) {
                        regex.append('}');
                        isAnchored = true;
                        continue;
                    }
                    inGroup = false;
                    regex.append(')');
                    if (isAnchored && isNegative) {
                        regex.append(".*");
                        isAnchored = false;
                    }
                }
                default -> {
                    isAnchored |= !inGroup;
                    switch (c) {
                        case '?' -> regex.append('.');
                        case ',' -> regex.append(inGroup ? '|' : ',');
                        case '[' -> i = appendSet(glob, i, regex);
                        case '\\' -> {
                            if (i == glob.length()) {
                                throw new PatternSyntaxException("No character to escape", glob,
                                    i - 1);
                            }
                            appendLiteral(regex, glob.charAt(i++));
                        }
                        default -> appendLiteral(regex, c);
                    }
                }
            }
        }

        if (inGroup) {
            throw new PatternSyntaxException("Missing '}'", glob, i - 1);
        }
        return regex.append('$').toString();
    }

    /** Copies a set across from just after its opening bracket, and returns where it ended. */
    private static int appendSet(String glob, int i, StringBuilder regex) {
        if (next(glob, i) == ']' || next(glob, i) == '!' && next(glob, i + 1) == ']') {
            throw new PatternSyntaxException("Cannot have set with no entries", glob, i);
        }

        regex.append('[');
        if (next(glob, i) == '^') {
            regex.append("\\^");
            i++;
        } else {
            if (next(glob, i) == '!') {
                regex.append('^');
                i++;
            }
            if (next(glob, i) == '-') {
                regex.append('-');
                i++;
            }
        }

        boolean hasRangeStart = false;
        char last = 0;
        while (i < glob.length()) {
            char c = glob.charAt(i++);
            if (c == ']') {
                regex.append(']');
                return i;
            }

            if (c == '\\') {
                if (i == glob.length()) {
                    throw new PatternSyntaxException("No character to escape", glob, i - 1);
                }
                char escaped = glob.charAt(i++);
                if (escaped == ']' || escaped == '-' || escaped == '\\') {
                    regex.append('\\');
                }
                regex.append(escaped);
                continue;
            }

            regex.append(c);
            if (c != '-') {
                hasRangeStart = true;
                last = c;
                continue;
            }

            if (!hasRangeStart) {
                throw new PatternSyntaxException("Invalid range", glob, i - 1);
            }
            char end = next(glob, i);
            if (end == END) {
                break;
            }
            i++;
            if (end == ']') {
                regex.append(']');
                return i;
            }
            if (end < last) {
                throw new PatternSyntaxException("Invalid range", glob, i - 3);
            }
            regex.append(end);
            hasRangeStart = false;
        }
        throw new PatternSyntaxException("Missing ']'", glob, i - 1);
    }

    private static void appendLiteral(StringBuilder regex, char c) {
        if (META_CHARS.indexOf(c) != -1) {
            regex.append('\\');
        }
        regex.append(c);
    }

    private static char next(String glob, int i) {
        return i < glob.length() ? glob.charAt(i) : END;
    }
}
