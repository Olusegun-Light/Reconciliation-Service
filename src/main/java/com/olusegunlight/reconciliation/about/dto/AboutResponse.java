package com.olusegunlight.reconciliation.about.dto;

import java.time.Instant;

public record AboutResponse(String name, String version, Instant builtAt, String javaVersion) {
}
