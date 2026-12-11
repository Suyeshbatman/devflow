package com.devflow.ai.review;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

class NumberedCodeTest {

    @Test
        // [METHOD] format(...) → parse(...) gives back the original lines with the right numbers.
    void formatAndParseRoundTrip() {
        String code = "int a = 1;\n\nreturn a;";

        String numbered = NumberedCode.format(code);

        assertThat(numbered).isEqualTo("   1 | int a = 1;\n   2 | \n   3 | return a;");
        assertThat(NumberedCode.parse(numbered))
                .extracting(NumberedCode.Line::number, NumberedCode.Line::text)
                .containsExactly(tuple(1, "int a = 1;"), tuple(2, ""), tuple(3, "return a;"));
    }

    @Test
        // [METHOD] \r\n (Windows) counts as ONE line break, not two.
    void windowsLineEndingsCountOnce() {
        assertThat(NumberedCode.lineCount("a\r\nb\r\nc")).isEqualTo(3);
    }
}
