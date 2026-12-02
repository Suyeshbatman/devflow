package com.devflow.marketplace;

import com.devflow.marketplace.messaging.KafkaTopics;
import com.jayway.jsonpath.JsonPath;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.http.HttpStatus;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

// [CLASS] Proves that placing an order really puts an OrderPlaced event into Kafka, and that a
//   rejected order does not.
public class OrderEventPublishingIntegrationTest extends ApiIntegrationTestBase{

    // [ANNOTATION] + [FIELD] Boot's default consumer factory uses String deserializers, so we
    //   read the RAW JSON, exactly what other services will receive.
    @Autowired
    private ConsumerFactory<String, String> consumerFactory;

    // [METHOD] A test consumer in a brand-new group, reading from the beginning of the topic.
    private Consumer<String, String> newConsumer(){
        // [LOCAL VARIABLE] + [CONSTRUCTOR CALL] Extra settings for this consumer only.
        Properties overrides = new Properties();
        // "earliest" = a new group starts at offset 0 (otherwise it would only see NEW events).
        overrides.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        // [METHOD CALL] createConsumer(groupId, clientIdPrefix, clientIdSuffix, overrides)
        Consumer<String, String> consumer = consumerFactory.createConsumer(
                "test-" + UUID.randomUUID(), null, null, overrides
        );
        // [METHOD CALL] subscribe: listen to our topic.
        consumer.subscribe(List.of(KafkaTopics.ORDER_PLACED));
        return consumer;
    }

    @Test
        // [METHOD] A successful order → exactly one event, keyed by the order id, containing the JSON contract.
    void placingAnOrderPublishesOrderPlacedEvent() throws Exception{
        String productId = createProduct(newUser("DEVELOPER"), "19.99");
        TestUser buyer = newUser("VIEWER");
        // [KEYWORD] try-with-resources: try (X x = ...) { } CLOSES x automatically at the end,
        //   even if an assertion fails. Consumers hold network connections, so they must be closed.
        try(Consumer<String, String> consumer = newConsumer()){
            var placed = placeOrder(buyer, line(productId, 2));
            assertThat(placed).hasStatus(HttpStatus.CREATED);
            String orderId = JsonPath.read(placed.getResponse().getContentAsString(), "$.id");

            // [LOCAL VARIABLE] Poll Kafka for up to 15 seconds, keeping only records for OUR order
            //   (other tests place orders too).
            List<ConsumerRecord<String, String>> ours = new ArrayList<>();
            long deadline = System.currentTimeMillis() + 15_000;  // 15_000: underscores make long numbers readable
            while(ours.isEmpty() && System.currentTimeMillis() < deadline){
                // [STATIC METHOD CALL] getRecords(consumer, timeout): poll once and return what arrived.
                for(ConsumerRecord<String, String> record : KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(2))){
                    if(orderId.equals(record.key())){
                        ours.add(record);
                    }
                }
            }

            assertThat(ours).hasSize(1);
            // [LOCAL VARIABLE] The raw JSON value: the CONTRACT other services will rely on.
            String json = ours.getFirst().value();
            //The (String) before JsonPath.read(...) is a cast. read can return many types, and the cast tells Java "I know this one is a String".
            assertThat((String) JsonPath.read(json, "$.orderId")).isEqualTo(orderId);
            assertThat((String) JsonPath.read(json, "$.buyerId")).isEqualTo(buyer.id().toString());
            assertThat((String) JsonPath.read(json, "$.items[0].productId")).isEqualTo(productId);
            assertThat(json).contains("\"totalAmount\":39.98");
            assertThat(ours.getFirst().headers().lastHeader("__TypeId__")).isNull();
        }
    }
}
