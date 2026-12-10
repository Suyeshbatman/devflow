package com.devflow.ai.provider;

import com.devflow.ai.review.NumberedCode;
import com.devflow.ai.review.ReviewResult;
import com.devflow.ai.review.ReviewResult.Category;
import com.devflow.ai.review.ReviewResult.Issue;
import com.devflow.ai.review.ReviewResult.Severity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// [CLASS] package-private: only MockAiProvider uses it.
final class MockCodeReviewer {

    // [CONSTANT]s The test switches.
    static final String FORCE_INVALID_ONCE = "MOCK_INVALID_JSON";
    static final String FORCE_ALWAYS_INVALID = "MOCK_ALWAYS_INVALID";

    // [CONSTRUCTOR]
    private MockCodeReviewer() {
    }

    // [STATIC METHOD] Apply the rules to every numbered line in the prompt.
    static ReviewResult review(String userMessage) {
        List<Issue> issues = new ArrayList<>();

        for (NumberedCode.Line line : NumberedCode.parse(userMessage)) {
            String text = line.text();
            // Compare in upper case so "select" and "SELECT" both match.
            String upper = text.toUpperCase(Locale.ROOT);
            int n = line.number();

            if (upper.matches(".*PASSWORD\\s*=\\s*\".*")) {
                issues.add(issue(n, Severity.HIGH, Category.SECURITY, "Hard-coded credential",
                        "A secret is written directly in the source code, so anyone with the code can read it.",
                        "Load secrets from environment variables or a secret store."));
            }
            boolean hasSql = upper.contains("SELECT ") || upper.contains("INSERT ")
                    || upper.contains("UPDATE ") || upper.contains("DELETE ");
            if (hasSql && (text.matches(".*\"\\s*\\+.*") || text.matches(".*\\+\\s*\".*"))) {
                issues.add(issue(n, Severity.CRITICAL, Category.SECURITY, "Possible SQL injection",
                        "The SQL query is built by concatenating strings, so user input can change the query.",
                        "Use a PreparedStatement with ? parameters, or a repository method."));
            }
            if (text.contains("== \"") || text.contains("\" ==")) {
                issues.add(issue(n, Severity.HIGH, Category.BUG, "String compared with ==",
                        "== compares object identity, not text, so equal strings can compare as different.",
                        "Use \"VALUE\".equals(variable)."));
            }
            if (text.contains("catch (Exception") || text.contains("catch (Throwable")) {
                issues.add(issue(n, Severity.MEDIUM, Category.MAINTAINABILITY, "Overly broad catch",
                        "Catching every exception hides real failures and makes bugs hard to find.",
                        "Catch only the specific exceptions you can handle, and log the rest."));
            }
            if (text.contains("System.out.print")) {
                issues.add(issue(n, Severity.LOW, Category.STYLE, "Use a logger",
                        "System.out has no log levels, no timestamps, and can't be turned off.",
                        "Use an SLF4J Logger (log.info / log.debug)."));
            }
            if (upper.contains("TODO") || upper.contains("FIXME")) {
                issues.add(issue(n, Severity.LOW, Category.MAINTAINABILITY, "Unfinished work",
                        "A TODO/FIXME marks code that is known to be incomplete.",
                        "Finish it, or track it in an issue tracker."));
            }
            if (text.length() > 120) {
                issues.add(issue(n, Severity.LOW, Category.STYLE, "Line too long",
                        "Lines over 120 characters are hard to read and review.",
                        "Split the expression across several lines."));
            }
        }

        // [LOCAL VARIABLE] Score: start at 10 and subtract a penalty per severity (never below 1).
        int penalty = issues.stream().mapToInt(i -> switch (i.severity()) {
            case CRITICAL -> 4;
            case HIGH -> 3;
            case MEDIUM -> 2;
            case LOW -> 1;
        }).sum();
        int score = Math.max(1, 10 - penalty);

        // Keep within the contract's 20-issue limit. subList(0, n) = the first n elements.
        List<Issue> capped = issues.size() > 20 ? issues.subList(0, 20) : issues;
        String summary = "Mock review (rule-based, no AI used): found " + capped.size() + " issue(s).";
        return new ReviewResult(summary, score, capped);
    }

    // [STATIC METHOD] A shortcut for building an Issue.
    private static Issue issue(int line, Severity s, Category c, String title, String why, String fix) {
        return new Issue(line, s, c, title, why, fix);
    }
}
