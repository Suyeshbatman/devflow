package com.devflow.ai.config;

import com.devflow.ai.job.AiTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic jobRequestedTopic() {
        return TopicBuilder.name(AiTopics.JOB_REQUESTED).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic jobCompletedTopic() {
        return TopicBuilder.name(AiTopics.JOB_COMPLETED).partitions(3).replicas(1).build();
    }
}
