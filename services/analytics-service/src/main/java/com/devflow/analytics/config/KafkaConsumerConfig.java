package com.devflow.analytics.config;

import com.devflow.analytics.event.InvalidEventException;
import com.devflow.analytics.messaging.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.core.JacksonException;

@Configuration
// [CLASS] What happens when processing a Kafka message FAILS.
public class KafkaConsumerConfig {
    // [ANNOTATION] + [METHOD] The dead-letter topic is OURS (the consumer's), so WE create it.
    //   Same partition count as the source topic, so a failed record keeps its partition number.
    @Bean
    public NewTopic orderPlacedDeadLetterTopic() {
        return TopicBuilder.name(Topics.ORDER_PLACED_DLT).partitions(3).replicas(1).build();
    }

    // [ANNOTATION] + [METHOD] Spring Boot plugs a CommonErrorHandler bean like this into every @KafkaListener.
    //   [PARAMETER] template: Boot's KafkaTemplate (String serializers, from application.yaml).
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template){
        // [LOCAL VARIABLE] + [CONSTRUCTOR CALL] The RECOVERER runs after the retries are exhausted.
        //   The [LAMBDA] (record, ex) -> ... picks the destination: our DLT, same partition number.
        //   The original key and value are copied, and Spring adds headers describing the error.
        var recoverer = new DeadLetterPublishingRecoverer(template,
                (record, ex) -> new TopicPartition(Topics.ORDER_PLACED_DLT, record.partition()));

        // [LOCAL VARIABLE] + [CONSTRUCTOR CALL] First try + 2 retries, 1 second apart. Then → recoverer.
        //   Good for TEMPORARY problems (the database restarting, a network blip).
        var errorHandler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2L));

        // [METHOD CALL] PERMANENT problems: don't retry, send to the DLT immediately.
        //   (The handler also checks the exception's CAUSES, so wrapped exceptions are recognized.)
        errorHandler.addNotRetryableExceptions(JacksonException.class, InvalidEventException.class);

        return errorHandler;
    }
}
