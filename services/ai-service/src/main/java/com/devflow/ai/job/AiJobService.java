package com.devflow.ai.job;

import com.devflow.ai.outbox.OutboxWriter;
import com.devflow.ai.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import java.util.UUID;

@Service
public class AiJobService {

    private final AiJobRepository jobRepository;
    private final OutboxWriter outboxWriter;
    private final JsonMapper jsonMapper;

    public AiJobService(AiJobRepository jobRepository, OutboxWriter outboxWriter, JsonMapper jsonMapper) {
        this.jobRepository = jobRepository;
        this.outboxWriter = outboxWriter;
        this.jsonMapper = jsonMapper;
    }

    // [ANNOTATION] [BG-REQUEST ①] ONE transaction: the job row + the outbox row.
    @Transactional
    // [METHOD] [PARAMETER] request: the already-validated request record (a PrSummaryRequest or ReviewRequest).
    public AiJobResponse submit(JobType type, Object request, CurrentUser user) {
        AiJob job = jobRepository.save(new AiJob(user.id(), type, jsonMapper.writeValueAsString(request)));
        // The id was generated during save(), so it's available here, before the commit.
        outboxWriter.enqueue(AiTopics.JOB_REQUESTED, job.getId().toString(), new JobRequestedEvent(job.getId()));
        return AiJobResponse.from(job, jsonMapper);
    }

    // [ANNOTATION] + [METHOD]
    @Transactional(readOnly = true)
    public AiJobResponse get(UUID id, CurrentUser user) {
        AiJob job = jobRepository.findById(id).orElseThrow(() -> new JobNotFoundException(id));
        if (!user.admin() && !job.isOwnedBy(user.id())) {
            throw new JobNotFoundException(id);     // not yours → the same 404 (don't reveal it exists)
        }
        return AiJobResponse.from(job, jsonMapper);
    }
}
