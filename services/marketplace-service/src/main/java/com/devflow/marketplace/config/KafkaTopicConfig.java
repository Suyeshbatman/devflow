package com.devflow.marketplace.config;

import com.devflow.marketplace.messaging.KafkaTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
// [CLASS] At startup, Spring's KafkaAdmin finds every NewTopic bean and creates any topic that
//   doesn't exist yet (existing topics are left alone).
public class KafkaTopicConfig {
    @Bean
    public NewTopic orderPlacedTopic(){
        // [STATIC METHOD CALL] TopicBuilder.name(...) → [METHOD CALL]s → build() → a NewTopic OBJECT.
        return TopicBuilder.name(KafkaTopics.ORDER_PLACED)
                // 3 partitions: up to 3 consumers in one group can share the work in parallel.
                .partitions(3)
                // 1 copy of each partition (we have ONE broker; production uses 3).
                .replicas(1)
                .build();
    }

}
