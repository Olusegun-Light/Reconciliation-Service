package com.olusegunlight.reconciliation.ledger.consumer;

import com.olusegunlight.reconciliation.ledger.config.LedgerFeedProperties;
import com.olusegunlight.reconciliation.ledger.event.LedgerEntryPosted;
import com.olusegunlight.reconciliation.ledger.event.SettlementMovement;
import com.olusegunlight.reconciliation.ledger.service.LedgerLineRecorder;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class LedgerEntryListener {

    private final LedgerLineRecorder recorder;
    private final LedgerFeedProperties properties;
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    public LedgerEntryListener(LedgerLineRecorder recorder, LedgerFeedProperties properties) {
        this.recorder = recorder;
        this.properties = properties;
    }

    @KafkaListener(topics = "${recon.ledger.topic}")
    public void onEntryPosted(String payload) {
        LedgerEntryPosted event = jsonMapper.readValue(payload, LedgerEntryPosted.class);
        SettlementMovement.from(event, properties.settlementAccount(), properties.zone()).ifPresent(recorder::record);
    }
}
