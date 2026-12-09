package com.devflow.notification;

import com.devflow.notification.config.JwtProperties;
import com.devflow.notification.dto.SaleNotification;
import com.devflow.notification.messaging.Topics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.testcontainers.utility.TestcontainersConfiguration;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// [ANNOTATION] [BG-STARTUP ①] Start a REAL Tomcat on a random free port (WebSockets need a real server).
//   [BG-STARTUP ②] Override "latest" → "earliest" for the tests only.
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.kafka.consumer.auto-offset-reset=earliest")
@Import(TestContainersConfiguration.class)
// [CLASS]
class SaleNotificationIntegrationTest {

    // [ANNOTATION] + [FIELD] @Value reads a property. Boot sets "local.server.port" to the random port it chose.
    @Value("${local.server.port}")
    private int port;

    @Autowired private KafkaTemplate<String, String> kafkaTemplate;
    @Autowired private JwtProperties jwtProperties;

    // [FIELD]s
    private TestTokens tokens;
    private WebSocketStompClient stompClient;
    // [FIELD] Sessions opened by a test, closed afterwards.
    private final List<StompSession> sessions = new ArrayList<>();

    @BeforeEach
    void setUp() {
        tokens = new TestTokens(jwtProperties);
        // [CONSTRUCTOR CALL]s A STOMP client over a standard WebSocket.
        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        // [METHOD CALL] Turn incoming JSON bodies into SaleNotification records.
        stompClient.setMessageConverter(new JacksonJsonMessageConverter());
    }

    // [ANNOTATION] Runs after EACH test: clean up open connections.
    @AfterEach
    void tearDown() {
        sessions.forEach(StompSession::disconnect);
        sessions.clear();
    }

    // [METHOD] Connect with a token, subscribe to MY queue, and return a queue that fills up with notifications.
    private BlockingQueue<SaleNotification> connectAndSubscribe(String token) throws Exception {
        // [LOCAL VARIABLE] Headers for the STOMP CONNECT frame (like connectHeaders in index.html).
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + token);

        // [METHOD CALL] [BG-THREAD ③] connectAsync: handshake + CONNECT. .get(5, SECONDS) waits for CONNECTED.
        StompSession session = stompClient.connectAsync(
                "ws://localhost:" + port + "/ws",
                new WebSocketHttpHeaders(), connectHeaders, new StompSessionHandlerAdapter() { }
        ).get(5, TimeUnit.SECONDS);
        sessions.add(session);

        // [LOCAL VARIABLE] A thread-safe queue: the WebSocket thread ADDS to it, the test thread READS from it.
        BlockingQueue<SaleNotification> received = new LinkedBlockingQueue<>();

        // [METHOD CALL] SUBSCRIBE, with an ANONYMOUS CLASS implementing StompFrameHandler:
        //   a class with no name, defined and instantiated in one go.
        session.subscribe("/user/queue/notifications", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return SaleNotification.class;          // convert each body into this type
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.add((SaleNotification) payload);   // called for every MESSAGE frame
            }
        });

        // The simple broker sends no confirmation for SUBSCRIBE, so give the server a moment to register it.
        Thread.sleep(500);
        return received;
    }

    // [METHOD] Publish an OrderPlaced event (raw JSON, as the marketplace does) for this seller.
    private UUID publishSaleFor(UUID sellerId) throws Exception {
        UUID orderId = UUID.randomUUID();
        String json = """
                {"eventId":"%s","occurredAt":"2026-12-09T18:00:00Z","orderId":"%s","buyerId":"%s",
                 "totalAmount":29.80,
                 "items":[{"productId":"%s","productName":"Git Hooks Pro 2","sellerId":"%s","unitPrice":14.90,"quantity":2}]}
                """.formatted(UUID.randomUUID(), orderId, UUID.randomUUID(), UUID.randomUUID(), sellerId);
        kafkaTemplate.send(Topics.ORDER_PLACED, orderId.toString(), json).get(10, TimeUnit.SECONDS);
        return orderId;
    }

    @Test
        // [METHOD] The seller is connected → receives a live alert with the right content.
    void sellerReceivesLiveSaleNotification() throws Exception {
        UUID sellerId = UUID.randomUUID();
        BlockingQueue<SaleNotification> inbox = connectAndSubscribe(tokens.forUser(sellerId, "DEVELOPER"));

        UUID orderId = publishSaleFor(sellerId);

        // [LOCAL VARIABLE] [METHOD CALL] [BG-THREAD ④] poll(timeout): wait up to 15 s for the next item (null if none).
        //   Other tests' events can also arrive (we read from "earliest"), but they're for OTHER sellers,
        //   so they never reach this inbox.
        SaleNotification notification = inbox.poll(15, TimeUnit.SECONDS);

        assertThat(notification).isNotNull();
        assertThat(notification.orderId()).isEqualTo(orderId);
        assertThat(notification.message()).isEqualTo("You sold 2 × Git Hooks Pro 2");
        assertThat(notification.unitsSold()).isEqualTo(2);
        assertThat(notification.amount()).isEqualByComparingTo("29.80");
    }

    @Test
        // [METHOD] Alerts are private: another connected user gets nothing.
    void otherUsersDoNotReceiveTheAlert() throws Exception {
        UUID sellerId = UUID.randomUUID();
        BlockingQueue<SaleNotification> sellerInbox = connectAndSubscribe(tokens.forUser(sellerId, "DEVELOPER"));
        BlockingQueue<SaleNotification> otherInbox = connectAndSubscribe(tokens.forUser(UUID.randomUUID(), "VIEWER"));

        publishSaleFor(sellerId);

        assertThat(sellerInbox.poll(15, TimeUnit.SECONDS)).isNotNull();   // the seller gets it...
        assertThat(otherInbox.poll(2, TimeUnit.SECONDS)).isNull();        // ...the other user doesn't
    }

    @Test
        // [METHOD] [BG-REQUEST ⑤] A tampered token → the CONNECT is rejected and the connection never opens.
    void invalidTokenIsRejected() {
        String good = tokens.forUser(UUID.randomUUID(), "DEVELOPER");
        String tampered = good.substring(0, good.length() - 2) + "xx";

        // Any failure counts (an ERROR frame, the connection closing, or a timeout); it must NOT connect.
        assertThatThrownBy(() -> connectAndSubscribe(tampered));
    }
}