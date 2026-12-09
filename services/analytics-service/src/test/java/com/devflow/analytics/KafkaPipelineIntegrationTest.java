package com.devflow.analytics;

import com.devflow.analytics.cache.CacheNames;
import com.devflow.analytics.messaging.Topics;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import static com.devflow.analytics.TestSupport.eventually;
import static com.devflow.analytics.TestSupport.orderPlacedJson;
import static org.assertj.core.api.Assertions.assertThat;


class KafkaPipelineIntegrationTest extends AnalyticsIntegrationTestBase {

    // [CONSTANT] How long to wait for the background consumer.
    private static final Duration TIMEOUT = Duration.ofSeconds(20);

    // [METHOD] Publish raw JSON and WAIT until the broker acknowledges it.
    private void publish(String key, String json) throws Exception {
        // [METHOD CALL] [BG-THREAD ①] send(...) returns a CompletableFuture;
        //   .get(10, SECONDS) blocks THIS test thread until the broker confirms.
        kafkaTemplate.send(Topics.ORDER_PLACED, key, json).get(10, TimeUnit.SECONDS);
    }

    @Test
        // [METHOD] JSON on the topic → the listener applies it → the stats appear.
    void eventOnTopicUpdatesStats() throws Exception {
        UUID productId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        publish(orderId.toString(), orderPlacedJson(UUID.randomUUID(), orderId, productId,
                UUID.randomUUID(), "Pipeline Tool", new BigDecimal("12.50"), 2));

        // [STATIC METHOD CALL] [BG-THREAD ②] Retry until the consumer thread has done its work.
        eventually(TIMEOUT, () ->
                assertThat(productSales.findById(productId))
                        .hasValueSatisfying(s -> assertThat(s.getUnitsSold()).isEqualTo(2)));
    }

    @Test
        // [METHOD] The same event delivered TWICE through Kafka → counted once.
    void redeliveredEventIsCountedOnce() throws Exception {
        UUID productId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        String json = orderPlacedJson(UUID.randomUUID(), orderId, productId,
                UUID.randomUUID(), "Twice Tool", new BigDecimal("3.00"), 1);

        publish(orderId.toString(), json);
        publish(orderId.toString(), json);    // identical, including the eventId

        // Wait until the first one is applied...
        eventually(TIMEOUT, () -> assertThat(productSales.findById(productId)).isPresent());
        // ...then give the duplicate time to be processed (same key → same partition → right after it).
        Thread.sleep(1500);
        assertThat(productSales.findById(productId).orElseThrow().getUnitsSold()).isEqualTo(1);
    }

    @Test
        // [METHOD] Broken JSON → straight to the dead-letter topic, with the exception recorded in a header.
    void poisonPillGoesToDeadLetterTopic() throws Exception {
        String key = "poison-" + UUID.randomUUID();

        // [LOCAL VARIABLE] A consumer for the DLT, reading from the beginning.
        Properties props = new Properties();
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        try (Consumer<String, String> dltConsumer =
                     consumerFactory.createConsumer("dlt-test-" + UUID.randomUUID(), null, null, props)) {
            dltConsumer.subscribe(List.of(Topics.ORDER_PLACED_DLT));

            publish(key, "this is not json");

            // [LOCAL VARIABLE] An ARRAY of length 1: a lambda can't reassign a local variable,
            //   but it CAN change an array element. A common Java workaround.
            ConsumerRecord<String, String>[] found = new ConsumerRecord[1];
            eventually(TIMEOUT, () -> {
                for (ConsumerRecord<String, String> r : KafkaTestUtils.getRecords(dltConsumer, Duration.ofSeconds(1))) {
                    if (key.equals(r.key())) {
                        found[0] = r;
                    }
                }
                assertThat(found[0]).isNotNull();
            });

            // The original text is preserved...
            assertThat(found[0].value()).isEqualTo("this is not json");
            // ...the OUTER exception is the container's wrapper...
            String outer = new String(
                    found[0].headers().lastHeader(KafkaHeaders.DLT_EXCEPTION_FQCN).value(), StandardCharsets.UTF_8);
            assertThat(outer).endsWith("ListenerExecutionFailedException");

            // ...and the CAUSE header holds the real reason: the JSON couldn't be parsed.
            String cause = new String(
                    found[0].headers().lastHeader(KafkaHeaders.DLT_EXCEPTION_CAUSE_FQCN).value(), StandardCharsets.UTF_8);
            assertThat(cause).contains("jackson");
        }
    }

    @Test
        // [METHOD] A cached seller entry is evicted once a new sale for that seller is applied.
    void applyingAnEventEvictsTheSellersCacheEntry() throws Exception {
        UUID sellerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        // [METHOD CALL] [BG-REQUEST ④] The first call is a miss → the zeros get CACHED in Redis.
        assertThat(statsService.sellerStats(sellerId).unitsSold()).isZero();
        assertThat(cacheManager.getCache(CacheNames.SELLER_STATS).get(sellerId)).isNotNull();

        publish(orderId.toString(), orderPlacedJson(UUID.randomUUID(), orderId, UUID.randomUUID(),
                sellerId, "Cache Tool", new BigDecimal("8.00"), 3));

        // The listener applied it → [BG-THREAD ⑤] the evictor removed the entry.
        eventually(TIMEOUT, () ->
                assertThat(cacheManager.getCache(CacheNames.SELLER_STATS).get(sellerId)).isNull());

        // The next read is a miss → the FRESH numbers.
        assertThat(statsService.sellerStats(sellerId).unitsSold()).isEqualTo(3);
    }
}