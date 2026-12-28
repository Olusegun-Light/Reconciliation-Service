package com.olusegunlight.reconciliation.statement.batch;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

@ConfigurationProperties(prefix = "recon.imports")
public record ImportProperties(Path inbox, int chunkSize) {

    public ImportProperties {
        if (chunkSize < 1) {
            throw new IllegalArgumentException("recon.imports.chunk-size must be at least 1");
        }
    }
}
