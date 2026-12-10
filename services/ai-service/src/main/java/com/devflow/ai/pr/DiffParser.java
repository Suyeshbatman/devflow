package com.devflow.ai.pr;

import java.util.ArrayList;
import java.util.List;

// [CLASS] Static helpers only.
public final class DiffParser {

    // [CONSTRUCTOR]
    private DiffParser() {
    }

    // [STATIC METHOD]
    public static List<FileDiff> parse(String diff) {
        List<FileDiff> files = new ArrayList<>();

        // [LOCAL VARIABLE]s The STATE for the file currently being read (null path = "no file yet").
        String path = null;
        FileStatus status = null;
        int additions = 0;
        int deletions = 0;
        boolean inHunk = false;
        StringBuilder text = new StringBuilder();

        for (String line : diff.split("\\R")) {

            // A new file starts: save the previous one (if any), then reset the state.
            if (line.startsWith("diff --git ")) {
                if (path != null) {
                    files.add(new FileDiff(new FileStat(path, status, additions, deletions), text.toString()));
                }
                // "diff --git a/old/path b/new/path" → take what comes after the last " b/".
                path = line.substring(line.lastIndexOf(" b/") + 3);
                status = FileStatus.MODIFIED;     // the default, unless a header line says otherwise
                additions = 0;
                deletions = 0;
                inHunk = false;
                text = new StringBuilder();
            }

            if (path == null) {
                continue;     // [KEYWORD] continue: skip to the next line (text before the first file).
            }
            text.append(line).append('\n');

            if (!inHunk) {
                // HEADER area: lines that describe the file.
                if (line.startsWith("new file mode")) {
                    status = FileStatus.ADDED;
                } else if (line.startsWith("deleted file mode")) {
                    status = FileStatus.DELETED;
                } else if (line.startsWith("rename to ")) {
                    status = FileStatus.RENAMED;
                    path = line.substring("rename to ".length());
                } else if (line.startsWith("Binary files ")) {
                    status = FileStatus.BINARY;
                } else if (line.startsWith("@@")) {
                    inHunk = true;     // from here on, the lines are code
                }
            } else if (!line.startsWith("@@")) {
                // HUNK area: the first character says what the line is.
                if (line.startsWith("+")) {
                    additions++;
                } else if (line.startsWith("-")) {
                    deletions++;
                }
                // " " (context) and "\ No newline at end of file" are not counted.
            }
        }

        // The last file has no following "diff --git" line to trigger its save.
        if (path != null) {
            files.add(new FileDiff(new FileStat(path, status, additions, deletions), text.toString()));
        }
        if (files.isEmpty()) {
            throw new InvalidDiffException("No 'diff --git' headers found. Paste the output of 'git diff'.");
        }
        return files;
    }
}
