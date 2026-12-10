package com.devflow.ai.pr;

import com.devflow.ai.provider.AiCompletion;
import com.devflow.ai.provider.AiPrompt;
import com.devflow.ai.provider.AiProvider;
import com.devflow.ai.provider.AiTask;
import com.devflow.ai.structured.StructuredAiClient;
import com.devflow.ai.structured.StructuredResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PrSummaryService {

    // [CONSTANT]s
    private static final Logger log = LoggerFactory.getLogger(PrSummaryService.class);
    // Diffs up to this size go to the AI in ONE call; anything bigger is chunked.
    private static final int SINGLE_CALL_MAX_CHARS = 12_000;
    private static final int CHUNK_MAX_CHARS = 12_000;

    // [FIELD]s: the plain provider for the notes calls, the structured client for the final JSON.
    private final AiProvider aiProvider;
    private final StructuredAiClient structuredAi;

    // [CONSTRUCTOR]
    public PrSummaryService(AiProvider aiProvider, StructuredAiClient structuredAi) {
        this.aiProvider = aiProvider;
        this.structuredAi = structuredAi;
    }

    // [METHOD]
    public PrSummaryResponse summarize(PrSummaryRequest request) {
        // ---- 1. The facts (exact, free) ----
        List<FileDiff> files = DiffParser.parse(request.diff());
        List<FileStat> stats = files.stream().map(FileDiff::stat).toList();
        int additions = stats.stream().mapToInt(FileStat::additions).sum();
        int deletions = stats.stream().mapToInt(FileStat::deletions).sum();
        String statsText = PrPrompts.statsText(stats, additions, deletions);
        String title = (request.title() == null || request.title().isBlank()) ? "(no title)" : request.title();

        boolean chunked = request.diff().length() > SINGLE_CALL_MAX_CHARS;
        int inputTokens = 0;
        int outputTokens = 0;
        int calls = 0;
        String finalUserMessage;

        if (!chunked) {
            // ---- 2a. Small: the whole diff in one go ----
            finalUserMessage = PrPrompts.finalFromDiff(title, statsText, request.diff());
        } else {
            // ---- 2b. Large: MAP, one notes call per chunk ----
            List<String> chunks = DiffChunker.chunk(files, CHUNK_MAX_CHARS);
            log.info("Diff of {} chars split into {} chunks", request.diff().length(), chunks.size());

            StringBuilder notes = new StringBuilder();
            for (int i = 0; i < chunks.size(); i++) {
                AiCompletion c = aiProvider.complete(new AiPrompt(
                        PrPrompts.CHUNK_SYSTEM, PrPrompts.chunk(i + 1, chunks.size(), chunks.get(i)),
                        400, AiTask.PR_CHUNK_NOTES));
                notes.append("Part ").append(i + 1).append(":\n").append(c.text()).append("\n\n");
                inputTokens += c.inputTokens();
                outputTokens += c.outputTokens();
                calls++;
            }
            // REDUCE: the final call sees the notes, not the raw diff.
            finalUserMessage = PrPrompts.finalFromNotes(title, statsText, notes.toString());
        }

        // ---- 3. The final structured call (with the repair retry inside) ----
        StructuredResult<PrSummaryResult> result = structuredAi.complete(
                new AiPrompt(PrPrompts.FINAL_SYSTEM, finalUserMessage, 1500, AiTask.PR_SUMMARY),
                PrSummaryResult.class,
                value -> { });    // no extra checks: the annotations cover it

        inputTokens += result.inputTokens();
        outputTokens += result.outputTokens();
        calls += result.attempts();

        return new PrSummaryResponse(result.value(), stats, additions, deletions,
                result.provider(), result.model(), inputTokens, outputTokens, calls, chunked);
    }
}
