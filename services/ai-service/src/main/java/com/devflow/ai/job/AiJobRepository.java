package com.devflow.ai.job;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.UUID;

public interface AiJobRepository extends JpaRepository<AiJob, UUID> {

    // [METHOD] (declared) 1 = we claimed it; 0 = already RUNNING/finished (a duplicate message) → skip.
    @Modifying
    @Query(value = """
            UPDATE ai_jobs SET status = 'RUNNING', started_at = now()
            WHERE id = :id AND status = 'QUEUED'
            """, nativeQuery = true)
    int claim(@Param("id") UUID id);
}
