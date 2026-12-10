package com.devflow.ai.provider;

import com.devflow.ai.pr.FileStat;
import com.devflow.ai.pr.PrSummaryResult;
import com.devflow.ai.pr.PrSummaryResult.RiskLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// [CLASS] package-private.
final class MockPrSummarizer {

    // [CONSTRUCTOR]
    private MockPrSummarizer() {
    }

    // [STATIC METHOD] The map phase: one note per file header found in the chunk.
    static String notes(String userMessage) {
        StringBuilder out = new StringBuilder();
        for (String line : userMessage.split("\\R")) {
            if (line.startsWith("diff --git ")) {
                out.append("- Changed ").append(line.substring(line.lastIndexOf(" b/") + 3)).append('\n');
            }
        }
        return out.isEmpty() ? "- No file headers in this part" : out.toString();
    }

    // [STATIC METHOD] The final summary, from the file facts in the prompt.
    static PrSummaryResult summarize(String userMessage) {
        List<FileStat> files = FileStat.parsePromptLines(userMessage);
        int additions = files.stream().mapToInt(FileStat::additions).sum();
        int deletions = files.stream().mapToInt(FileStat::deletions).sum();

        List<String> reasons = new ArrayList<>();
        // [LOCAL VARIABLE] .anyMatch(...): true if at least one element matches the condition.
        boolean sensitive = files.stream().anyMatch(f -> {
            String p = f.path().toLowerCase(Locale.ROOT);
            return p.contains("security") || p.contains("auth") || p.contains("jwt")
                    || p.contains("db/migration") || p.endsWith(".sql");
        });
        if (sensitive) {
            reasons.add("Touches security- or database-related files");
        }
        if (files.size() > 15) {
            reasons.add("Large change: " + files.size() + " files");
        }
        if (deletions > additions && deletions > 50) {
            reasons.add("Removes more code than it adds (" + deletions + " lines deleted)");
        }
        RiskLevel risk = sensitive ? RiskLevel.HIGH : (reasons.isEmpty() ? RiskLevel.LOW : RiskLevel.MEDIUM);
        if (reasons.isEmpty()) {
            reasons.add("Small, localized change");
        }

        // Up to 10 "changes": one per file.
        List<String> changes = files.stream().limit(10)
                .map(f -> f.status() + " " + f.path() + " (+" + f.additions() + "/-" + f.deletions() + ")")
                .toList();

        List<String> checklist = new ArrayList<>();
        if (files.stream().anyMatch(f -> f.path().contains("/test/"))) {
            checklist.add("Run the updated tests and check they fail without the change");
        }
        if (files.stream().anyMatch(f -> f.path().contains("db/migration"))) {
            checklist.add("Apply the migration to a copy of real data and verify it");
        }
        if (files.stream().anyMatch(f -> f.path().endsWith(".yaml") || f.path().endsWith(".yml"))) {
            checklist.add("Check the configuration change in every environment");
        }
        checklist.add("Run the full test suite");

        String summary = "Mock summary (rule-based, no AI used): " + files.size() + " file(s) changed, +"
                + additions + "/-" + deletions + " lines.";
        return new PrSummaryResult(summary, risk, reasons, changes, checklist);
    }
}
