package com.devflow.ai.pr;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;

class DiffChunkerTest {

    // [STATIC METHOD] A fake file whose text is exactly n characters long.
    private static FileDiff fileOfLength(int n) {
        // [METHOD CALL] "x".repeat(n): a String of n x's.
        return new FileDiff(new FileStat("f", FileStatus.MODIFIED, 0, 0), "x".repeat(n));
    }

    @Test
        // [METHOD] 40 + 40 fits in 100; adding another 40 would not → 2 chunks.
    void groupsFilesWithoutExceedingTheLimit() {
        List<String> chunks = DiffChunker.chunk(List.of(fileOfLength(40), fileOfLength(40), fileOfLength(40)), 100);

        assertThat(chunks).hasSize(2);
        assertThat(chunks.get(0)).hasSize(80);
        assertThat(chunks.get(1)).hasSize(40);
    }

    @Test
        // [METHOD] One file bigger than a chunk → cut, with a marker saying how much was dropped.
    void truncatesAFileLargerThanOneChunk() {
        List<String> chunks = DiffChunker.chunk(List.of(fileOfLength(250)), 100);

        assertThat(chunks).hasSize(1);
        assertThat(chunks.getFirst()).startsWith("x".repeat(100)).contains("[... truncated 150 characters ...]");
    }
}
