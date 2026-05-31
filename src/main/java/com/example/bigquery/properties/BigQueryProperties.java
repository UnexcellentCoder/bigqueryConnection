package com.example.bigquery.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * BigQuery configuration properties.
 * Maps to google.cloud.bigquery.* in application.yml
 *
 * Connection pool is managed internally by gRPC+HTTP2 transport — no external pool needed.
 */
@Data
@Component
@ConfigurationProperties(prefix = "google.cloud.bigquery")
public class BigQueryProperties {

    private String projectId;
    private String locationId = "US";

    // HTTP2 connection settings
    private int connectTimeoutMs = 5000;
    private int readTimeoutMs = 60000;

    // Retry settings
    private int maxRetries = 3;
    private long initialRetryDelayMs = 500;
    private long maxRetryDelayMs = 10000;
    private double retryDelayMultiplier = 2.0;
}
