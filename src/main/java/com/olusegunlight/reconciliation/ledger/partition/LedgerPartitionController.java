package com.olusegunlight.reconciliation.ledger.partition;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/ledger-partitions")
public class LedgerPartitionController {

    private final LedgerPartitionMaintenance maintenance;

    public LedgerPartitionController(LedgerPartitionMaintenance maintenance) {
        this.maintenance = maintenance;
    }

    @GetMapping
    List<LedgerPartition> list() {
        return maintenance.partitions();
    }

    @PostMapping("/{month}/detach")
    LedgerPartition detach(@PathVariable YearMonth month) {
        return maintenance.detach(month);
    }
}
