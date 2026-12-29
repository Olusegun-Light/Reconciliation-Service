package com.olusegunlight.reconciliation.dashboard.controller;

import com.olusegunlight.reconciliation.dashboard.dto.DashboardResponse;
import com.olusegunlight.reconciliation.dashboard.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DashboardController {

    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/api/v1/dashboard")
    DashboardResponse dashboard() {
        return dashboard.snapshot();
    }
}
