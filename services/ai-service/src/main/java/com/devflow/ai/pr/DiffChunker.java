package com.devflow.ai.pr;

import java.util.ArrayList;
import java.util.List;

final class DiffChunker {

    // [CONSTRUCTOR]
    private DiffChunker() {
    }

    // [STATIC METHOD] Group files into chunks of at most maxChars characters each.
    static List<String> chunk(List<FileDiff> files, int maxChars) {
        List<String> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (FileDiff file : files) {
            String t = file.text();
            if (t.length() > maxChars) {
                t = t.substring(0, maxChars) + "\n[... truncated " + (t.length() - maxChars) + " characters ...]\n";
            }
            // Adding this file would overflow the current chunk → close it and start a new one.
            if (!current.isEmpty() && current.length() + t.length() > maxChars) {
                chunks.add(current.toString());
                current = new StringBuilder();
            }
            current.append(t);
        }
        if (!current.isEmpty()) {
            chunks.add(current.toString());
        }
        return chunks;
    }
}
