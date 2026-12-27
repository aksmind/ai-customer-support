
package com.ticket.ai_customer_support.ticket.infrastructure.messaging;

import com.ticket.ai_customer_support.config.AbstractIntegrationTest;
import com.ticket.ai_customer_support.ticket.domain.TicketCategory;
import com.ticket.ai_customer_support.ticket.infrastructure.messaging.config.KafkaTopicConfig;
import com.ticket.ai_customer_support.ticket.infrastructure.messaging.event.TicketCreatedEvent;
import com.ticket.ai_customer_support.ticket.infrastructure.messaging.producer.TicketEventPublisher;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest
class TicketKafkaIntegrationTest extends AbstractIntegrationTest {

    private static final String DLT_TOPIC = "ticket-events.DLT";
    private static final String CONSUMER_GROUP = "ticket-processing-group";

    @Container
    static final KafkaContainer KAFKA =
            new KafkaContainer("apache/kafka:4.1.2");

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add(
                "spring.kafka.bootstrap-servers",
                KAFKA::getBootstrapServers
        );
    }

    @Autowired
    private TicketEventPublisher eventPublisher;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldPublishAndConsumeTicketCreatedEvent() throws Exception {

        TicketCreatedEvent event = createEvent("Payment issue");

        // Publish through the actual application producer.
        eventPublisher.publish(event).get(10, TimeUnit.SECONDS);

        // Wait until the actual Kafka consumer processes the event.
        awaitProcessedEventCount(event.eventId(), 1);

        assertThat(findProcessedEventCount(event.eventId()))
                .isEqualTo(1);
    }

    @Test
    void shouldProcessDuplicateEventOnlyOnce() throws Exception {

        TicketCreatedEvent event = createEvent("Duplicate test");

        // Publish the same event twice with the same event ID and key.
        eventPublisher.publish(event).get(10, TimeUnit.SECONDS);

        var secondResult =
                eventPublisher.publish(event).get(10, TimeUnit.SECONDS);

        // Wait until the consumer has committed the second record's offset.
        TopicPartition partition = new TopicPartition(
                secondResult.getRecordMetadata().topic(),
                secondResult.getRecordMetadata().partition()
        );

        awaitCommittedOffset(
                partition,
                secondResult.getRecordMetadata().offset() + 1
        );

        // Both deliveries should result in only one database record.
        assertThat(findProcessedEventCount(event.eventId()))
                .isEqualTo(1);
    }

    @Test
    void shouldSendFailedEventToDeadLetterTopic() throws Exception {

        TicketCreatedEvent event =
                createEvent("FAIL-Integration test failure");

        eventPublisher.publish(event).get(10, TimeUnit.SECONDS);

        // Wait until retries are exhausted and the event reaches the DLT.
        String dltMessage = awaitDltRecord(event.eventId());

        assertThat(dltMessage)
                .contains(event.eventId().toString());

        // The failed processing transaction must have rolled back.
        assertThat(findProcessedEventCount(event.eventId()))
                .isZero();
    }

    private TicketCreatedEvent createEvent(String subject) {

        return new TicketCreatedEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                subject,
                TicketCategory.PAYMENT,
                Instant.now()
        );
    }

    private int findProcessedEventCount(UUID eventId) {

        return jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM processed_events
                WHERE event_id = ?
                """,
                Integer.class,
                eventId
        );
    }

    private void awaitProcessedEventCount(
            UUID eventId,
            int expectedCount
    ) throws InterruptedException {

        long deadline = System.currentTimeMillis() + 20000;

        while (System.currentTimeMillis() < deadline) {

            if (findProcessedEventCount(eventId) == expectedCount) {
                return;
            }

            Thread.sleep(200);
        }

        throw new AssertionError(
                "Event was not processed within the expected time: " + eventId
        );
    }

    private void awaitCommittedOffset(
            TopicPartition partition,
            long expectedOffset
    ) throws Exception {

        Map<String, Object> properties = Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers()
        );

        long deadline = System.currentTimeMillis() + 20000;

        try (AdminClient adminClient = AdminClient.create(properties)) {

            while (System.currentTimeMillis() < deadline) {

                Map<TopicPartition, OffsetAndMetadata> offsets =
                        adminClient
                                .listConsumerGroupOffsets(CONSUMER_GROUP)
                                .partitionsToOffsetAndMetadata()
                                .get(5, TimeUnit.SECONDS);

                OffsetAndMetadata committed = offsets.get(partition);

                if (committed != null
                        && committed.offset() >= expectedOffset) {
                    return;
                }

                Thread.sleep(200);
            }
        }

        throw new AssertionError(
                "Consumer group did not commit the expected offset: "
                        + expectedOffset
        );
    }

    private String awaitDltRecord(UUID eventId) {

        Map<String, Object> properties = new HashMap<>();

        properties.put(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers()
        );

        properties.put(
                ConsumerConfig.GROUP_ID_CONFIG,
                "dlt-test-" + UUID.randomUUID()
        );

        properties.put(
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest"
        );

        properties.put(
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class
        );

        // Read JSON as a String; no event deserialization needed here.
        properties.put(
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG,
                StringDeserializer.class
        );

        properties.put(
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG,
                false
        );

        long deadline = System.currentTimeMillis() + 30000;

        try (KafkaConsumer<String, String> consumer =
                     new KafkaConsumer<>(properties)) {

            consumer.subscribe(List.of(DLT_TOPIC));

            while (System.currentTimeMillis() < deadline) {

                var records = consumer.poll(Duration.ofMillis(500));

                for (var record : records) {

                    if (record.value() != null
                            && record.value().contains(eventId.toString())) {

                        return record.value();
                    }
                }
            }
        }

        throw new AssertionError(
                "Failed event was not found in DLT: " + eventId
        );
    }
}
