package com.devflow.ai.pr;

import com.devflow.ai.TestSupport;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
// [IMPORT] tuple(...): builds a row of expected values for extracting(...).containsExactly(...).
import static org.assertj.core.groups.Tuple.tuple;

// Pure unit tests: no Spring, no I/O.
class DiffParserTest {

    @Test
        // [METHOD] Every file: path, status, and exact counts, in order.
    void parsesEveryFileStatusAndCount() {
        List<FileDiff> files = DiffParser.parse(TestSupport.SAMPLE_DIFF);

        // [METHOD CALL] extracting(...) pulls several values out of each element; containsExactly checks them IN ORDER.
        assertThat(files).extracting(f -> f.stat().path(), f -> f.stat().status(),
                        f -> f.stat().additions(), f -> f.stat().deletions())
                .containsExactly(
                        tuple("src/App.java", FileStatus.MODIFIED, 3, 1),
                        tuple("src/New.java", FileStatus.ADDED, 2, 0),
                        tuple("old.txt", FileStatus.DELETED, 0, 1),
                        tuple("Renamed.java", FileStatus.RENAMED, 0, 0),
                        tuple("logo.png", FileStatus.BINARY, 0, 0));
    }

    @Test
        // [METHOD] The "+++ b/..." / "--- a/..." HEADERS must not be counted as changes.
    void headerLinesAreNotCounted() {
        FileDiff added = DiffParser.parse(TestSupport.SAMPLE_DIFF).get(1);   // New.java
        // It has "+++ b/src/New.java" in its header, but only 2 real added lines.
        assertThat(added.stat().additions()).isEqualTo(2);
    }

    @Test
        // [METHOD] Each file keeps its own raw text (needed for chunking).
    void eachFileKeepsItsOwnText() {
        FileDiff app = DiffParser.parse(TestSupport.SAMPLE_DIFF).getFirst();
        assertThat(app.text()).startsWith("diff --git a/src/App.java").contains("+++x;").doesNotContain("New.java");
    }

    @Test
        // [METHOD] Text that isn't a diff → InvalidDiffException (→ 400 in the API).
    void rejectsTextWithoutDiffHeaders() {
        assertThatThrownBy(() -> DiffParser.parse("hello world"))
                .isInstanceOf(InvalidDiffException.class)
                .hasMessageContaining("diff --git");
    }
}
