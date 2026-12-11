package com.devflow.notification.messaging;

import com.devflow.notification.dto.AiJobNotification;
import com.devflow.notification.event.AiJobCompletedEvent;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class AiJobNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(AiJobNotificationListener.class);

    private final JsonMapper jsonMapper;
    private final SimpMessagingTemplate messagingTemplate;

    public AiJobNotificationListener(JsonMapper jsonMapper, SimpMessagingTemplate messagingTemplate) {
        this.jsonMapper = jsonMapper;
        this.messagingTemplate = messagingTemplate;
    }

    // [ANNOTATION] [BG-THREAD ①] Its own container and consumer thread, in the notification-service group.
    @KafkaListener(topics = Topics.AI_JOB_COMPLETED)
    // [METHOD]
    public void onJobCompleted(ConsumerRecord<String, String> record) {
        AiJobCompletedEvent event;
        try {
            event = jsonMapper.readValue(record.value(), AiJobCompletedEvent.class);
        } catch (JacksonException ex) {
            log.warn("Skipping unreadable AI job event at offset {}", record.offset());
            return;
        }
        // PR_SUMMARY → "PR summary", CODE_REVIEW → "code review"
        String what = "PR_SUMMARY".equals(event.jobType()) ? "PR summary" : "code review";
        String message = "SUCCEEDED".equals(event.status())
                ? "Your " + what + " is ready"
                : "Your " + what + " failed";

        messagingTemplate.convertAndSendToUser(event.ownerId().toString(), "/queue/notifications",
                new AiJobNotification("AI_JOB", event.jobId(), event.status(), message, event.occurredAt()));
        log.info("Pushed AI job notification for job {} to user {}", event.jobId(), event.ownerId());
    }
}
