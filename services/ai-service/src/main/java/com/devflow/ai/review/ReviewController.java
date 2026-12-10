package com.devflow.ai.review;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class ReviewController {

    // [FIELD]
    private final ReviewService reviewService;

    // [CONSTRUCTOR]
    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // [ANNOTATION] POST /api/ai/review → 200 + ReviewResponse
    @PostMapping("/review")
    public ReviewResponse review(@Valid @RequestBody ReviewRequest request) {
        return reviewService.review(request);
    }
}
