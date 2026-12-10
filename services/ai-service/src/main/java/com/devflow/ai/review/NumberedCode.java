package com.devflow.ai.review;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// [CLASS] Formats and parses numbered code lines like "   7 | return x;".
public final class NumberedCode {

    // [CONSTANT] A REGULAR EXPRESSION (a text pattern) matching one numbered line:
    //   ^\s*      optional spaces at the start
    //   (\d+)     GROUP 1: one or more digits (the line number)
    //   " \| ?"   a space, a "|" (escaped, because | is special in regex), an optional space
    //   (.*)$     GROUP 2: the rest of the line (the code)
    private static final Pattern NUMBERED_LINE = Pattern.compile("^\\s*(\\d+) \\| ?(.*)$");

    // [RECORD] One parsed line.
    public record Line(int number, String text) {
    }

    // [CONSTRUCTOR] private: static helpers only.
    private NumberedCode() {
    }

    // [STATIC METHOD] "a\nb" → "   1 | a\n   2 | b"
    public static String format(String code) {
        // [LOCAL VARIABLE] split("\\R", -1): split on ANY line break (\n or \r\n, so Windows files work too);
        //   -1 keeps trailing empty lines.
        String[] lines = code.split("\\R", -1);
        // [LOCAL VARIABLE] StringBuilder: an efficient way to build a long String piece by piece.
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            // %4d = a number padded to 4 characters, so the "|" lines up.
            out.append(String.format("%4d | %s", i + 1, lines[i]));
            if (i < lines.length - 1) {
                out.append('\n');
            }
        }
        return out.toString();
    }

    // [STATIC METHOD] How many lines the code has (used to reject impossible line numbers).
    public static int lineCount(String code) {
        return code.split("\\R", -1).length;
    }

    // [STATIC METHOD] Extract the numbered lines from any text (other lines are ignored).
    public static List<Line> parse(String text) {
        List<Line> result = new ArrayList<>();
        for (String raw : text.split("\\R")) {
            // [LOCAL VARIABLE] Matcher: applies the pattern to one line.
            Matcher m = NUMBERED_LINE.matcher(raw);
            if (m.matches()) {
                // group(1) = the digits, group(2) = the code. Integer.parseInt turns "7" into 7.
                result.add(new Line(Integer.parseInt(m.group(1)), m.group(2)));
            }
        }
        return result;
    }
}
