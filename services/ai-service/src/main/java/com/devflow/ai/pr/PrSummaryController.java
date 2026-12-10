package com.devflow.ai.pr;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class PrSummaryController {

    private final PrSummaryService prSummaryService;

    public PrSummaryController(PrSummaryService prSummaryService) {
        this.prSummaryService = prSummaryService;
    }

    // [ANNOTATION] POST /api/ai/pr-summary → 200 + PrSummaryResponse
    @PostMapping("/pr-summary")
    public PrSummaryResponse summarize(@Valid @RequestBody PrSummaryRequest request) {
        return prSummaryService.summarize(request);
    }
}
