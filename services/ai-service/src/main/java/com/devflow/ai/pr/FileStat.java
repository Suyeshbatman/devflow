package com.devflow.ai.pr;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// [RECORD] The exact numbers for one file, computed by Java (never by the AI).
public record FileStat(String path, FileStatus status, int additions, int deletions) {

    // [CONSTANT] Matches a line like "- services/x/pom.xml (MODIFIED, +4/-1)".
    //   (.+) = the path, (ADDED|...) = the status, (\d+) = the numbers.
    private static final Pattern PROMPT_LINE =
            Pattern.compile("^- (.+) \\((ADDED|MODIFIED|DELETED|RENAMED|BINARY), \\+(\\d+)/-(\\d+)\\)$");

    // [METHOD] How one file is described in the prompt.
    public String toPromptLine() {
        return "- " + path + " (" + status + ", +" + additions + "/-" + deletions + ")";
    }

    // [STATIC METHOD] Read those lines back (used by the mock summarizer).
    public static List<FileStat> parsePromptLines(String text) {
        List<FileStat> result = new ArrayList<>();
        for (String line : text.split("\\R")) {
            Matcher m = PROMPT_LINE.matcher(line);
            if (m.matches()) {
                result.add(new FileStat(m.group(1), FileStatus.valueOf(m.group(2)),
                        Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4))));
            }
        }
        return result;
    }
}
