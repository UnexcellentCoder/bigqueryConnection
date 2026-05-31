package com.example.bigquery.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * KMS configuration properties.
 * Maps to google.cloud.kms.* in application.yml
 */
@Data
@Component
@ConfigurationProperties(prefix = "google.cloud.kms")
public class KmsProperties {

    private String projectId;
    private String locationId;
    private String keyRingId;
    private String cryptoKeyId;
}
