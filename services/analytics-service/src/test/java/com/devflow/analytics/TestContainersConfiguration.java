package com.devflow.analytics;

import com.devflow.analytics.messaging.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
// [CLASS] Everything analytics needs, as throwaway containers.
public class TestContainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer("postgres:17");
    }

    @Bean
    @ServiceConnection
    KafkaContainer kafkaContainer() {
        return new KafkaContainer("apache/kafka:4.1.1");
    }

    // [ANNOTATION] [BG-STARTUP ③] name = "redis": tells Boot this generic container is a Redis server.
    @Bean
    @ServiceConnection(name = "redis")
    // [METHOD] "<?>" = a WILDCARD generic: "a GenericContainer of some type we don't care about".
    GenericContainer<?> redisContainer() {
        // [METHOD CALL] withExposedPorts(6379): Redis's port inside the container (mapped to a random port outside).
        return new GenericContainer<>("redis:8").withExposedPorts(6379);
    }

    // [ANNOTATION] + [METHOD] In tests WE play the marketplace, so we create its topic.
    @Bean
    NewTopic orderPlacedTopic() {
        return TopicBuilder.name(Topics.ORDER_PLACED).partitions(3).replicas(1).build();
    }
}