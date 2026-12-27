package com.olusegunlight.reconciliation.ledger.consumer;

import com.olusegunlight.reconciliation.KafkaTestcontainersConfiguration;
import com.olusegunlight.reconciliation.TestcontainersConfiguration;
import com.olusegunlight.reconciliation.domain.Flow;
import com.olusegunlight.reconciliation.ledger.repository.LedgerLineRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.Duration;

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
