package com.devflow.ai.provider;

// [ENUM] The kind of work a prompt asks for.
public enum AiTask {
    GENERAL,       // [CONSTANT] free-form question (the playground)
    CODE_REVIEW,    // [CONSTANT] structured code review (this step)
    PR_CHUNK_NOTES,   // [CONSTANT] NEW: the map phase (plain-text notes)
    PR_SUMMARY        // [CONSTANT] NEW: the final structured PR summary
}
