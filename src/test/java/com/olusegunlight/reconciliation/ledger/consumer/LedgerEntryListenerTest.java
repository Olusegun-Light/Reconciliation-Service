package com.olusegunlight.reconciliation.ledger.consumer;

import com.olusegunlight.reconciliation.KafkaTestcontainersConfiguration;
import com.olusegunlight.reconciliation.TestcontainersConfiguration;
import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.ledger.repository.LedgerLineRepository;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.testcontainers.kafka.KafkaContainer;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=true")
@Import({TestcontainersConfiguration.class, KafkaTestcontainersConfiguration.class})
class LedgerEntryListenerTest {

    private static final String TOPIC = "ledger.entry-posted";

    @Autowired
    KafkaTemplate<String, String> kafka;

    @Autowired
    LedgerLineRepository lines;

    @Autowired
    KafkaContainer kafkaContainer;

    @Test
    void aBrokenMessageEndsUpOnTheDeadLetterTopic() {
        Map<String, Object> props = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafkaContainer.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "dlt-test",
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        try (Consumer<String, String> dlt = new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(),
                new StringDeserializer()).createConsumer()) {
            dlt.subscribe(List.of(TOPIC + "-dlt"));

            kafka.send(TOPIC, "L-4", "not json at all");

            List<ConsumerRecord<String, String>> deadLetters = new ArrayList<>();
            await().atMost(Duration.ofSeconds(20)).until(() -> {
                KafkaTestUtils.getRecords(dlt, Duration.ofSeconds(1)).forEach(deadLetters::add);
                return deadLetters.stream().anyMatch(record -> "L-4".equals(record.key()));
            });
            assertThat(deadLetters).filteredOn(record -> "L-4".equals(record.key()))
                    .singleElement()
                    .satisfies(record -> assertThat(record.value()).isEqualTo("not json at all"));
        }
    }

    @Test
    void aDepositEventBecomesALedgerLine() {
        kafka.send(TOPIC, "L-1", deposit("L-1", "FLW-L1", 250_000));

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                assertThat(lines.findByEntryId("L-1")).hasValueSatisfying(line -> {
                    assertThat(line.getFlow()).isEqualTo(Flow.IN);
                    assertThat(line.getAmountMinor()).isEqualTo(250_000);
                    assertThat(line.getReference()).isEqualTo("FLW-L1");
                }));
    }

    @Test
    void theSameEventTwiceIsRecordedOnce() {
        kafka.send(TOPIC, "L-2", deposit("L-2", "FLW-L2", 1_000));
        kafka.send(TOPIC, "L-2", deposit("L-2", "FLW-L2", 1_000));
        kafka.send(TOPIC, "L-2b", deposit("L-2b", "FLW-L2B", 1_000));

        await().atMost(Duration.ofSeconds(15)).until(() -> lines.existsByEntryId("L-2b"));
        assertThat(lines.findAll()).filteredOn(line -> line.getEntryId().equals("L-2")).hasSize(1);
    }

    @Test
    void aBrokenMessageIsSkippedAndTheNextOneStillArrives() {
        kafka.send(TOPIC, "L-3", "{ this is not json");
        kafka.send(TOPIC, "L-3", deposit("L-3", "FLW-L3", 7_000));

        await().atMost(Duration.ofSeconds(15)).until(() -> lines.existsByEntryId("L-3"));
    }

    private static String deposit(String entryId, String reference, long amountMinor) {
        return """
                {"entryId":"%s","reference":"%s","description":"Deposit","postedAt":"2026-12-27T09:00:00Z",
                 "currency":"NGN","postings":[
                   {"accountId":"asset:bank-settlement","direction":"DEBIT","amountMinor":%d},
                   {"accountId":"wallet:test","direction":"CREDIT","amountMinor":%d}]}
                """.formatted(entryId, reference, amountMinor, amountMinor);
    }
}
