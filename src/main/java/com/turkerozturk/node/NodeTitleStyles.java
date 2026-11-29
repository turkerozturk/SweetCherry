package com.turkerozturk.node;

/** CherryTree is_richtxt title flags: bold=1, italic=27, underline=28, strike=29. */
public final class NodeTitleStyles {
    private NodeTitleStyles() {}
    public static final long MASK = (1L << 27) | (1L << 28) | (1L << 29);
    public static long update(long bits, Boolean italic, Boolean underline, Boolean strike) {
        bits = flag(bits, 27, italic);
        bits = flag(bits, 28, underline);
        return flag(bits, 29, strike);
    }
    private static long flag(long bits, int position, Boolean value) {
        return value == null ? bits : value ? bits | (1L << position) : bits & ~(1L << position);
    }
    public static String css(long bits) {
        String decoration = ((bits & (1L << 28)) != 0 ? "underline " : "")
                + ((bits & (1L << 29)) != 0 ? "line-through" : "");
        return "font-style:" + ((bits & (1L << 27)) != 0 ? "italic" : "normal")
                + ";text-decoration:" + (decoration.isBlank() ? "none" : decoration.trim()) + ";";
    }
}
