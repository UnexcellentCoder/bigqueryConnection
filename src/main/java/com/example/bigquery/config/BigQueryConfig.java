package com.example.bigquery.config;

import com.example.bigquery.properties.BigQueryProperties;
import com.example.bigquery.properties.KmsProperties;
import com.google.api.gax.retrying.RetrySettings;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.BigQueryOptions;
import com.google.cloud.http.HttpTransportOptions;
import com.google.cloud.kms.v1.CryptoKeyName;
import com.google.cloud.kms.v1.DecryptResponse;
import com.google.cloud.kms.v1.KeyManagementServiceClient;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import com.google.protobuf.ByteString;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;

/**
 * BigQuery client configuration.
 *
 * Uses Google Cloud KMS to decrypt service account credentials,
 * then builds a BigQuery client with built-in gRPC+HTTP2 connection pool.
 *
 * No external connection pool (HikariCP/Druid) needed —
 * BigQueryOptions handles transport-level pooling natively.
 */
@Configuration
public class BigQueryConfig {

    @Value("${google.cloud.credentials.encrypted-file-path}")
    private String encryptedFilePath;

    @Bean
    public KeyManagementServiceClient kmsClient() throws IOException {
        return KeyManagementServiceClient.create();
    }

    @Bean
    public BigQuery bigQuery(KeyManagementServiceClient kmsClient,
                             KmsProperties kmsProps,
                             BigQueryProperties bqProps) throws IOException {
        // 1. Read encrypted SA key from GCS
        byte[] encryptedBytes = readFromGcs(encryptedFilePath);

        // 2. Decrypt with KMS
        CryptoKeyName keyName = CryptoKeyName.of(
                kmsProps.getProjectId(),
                kmsProps.getLocationId(),
                kmsProps.getKeyRingId(),
                kmsProps.getCryptoKeyId()
        );
        DecryptResponse response = kmsClient.decrypt(
                keyName, ByteString.copyFrom(encryptedBytes)
        );
        byte[] decryptedKey = response.getPlaintext().toByteArray();

        // 3. Build credentials
        ServiceAccountCredentials credentials = ServiceAccountCredentials
                .fromStream(new ByteArrayInputStream(decryptedKey));

        // 4. Retry settings
        RetrySettings retrySettings = RetrySettings.newBuilder()
                .setMaxAttempts(bqProps.getMaxRetries())
                .setInitialRetryDelay(Duration.ofMillis(bqProps.getInitialRetryDelayMs()))
                .setMaxRetryDelay(Duration.ofMillis(bqProps.getMaxRetryDelayMs()))
                .setRetryDelayMultiplier(bqProps.getRetryDelayMultiplier())
                .build();

        // 5. HTTP2 transport options (connection pool + timeout)
        HttpTransportOptions transportOptions = HttpTransportOptions.newBuilder()
                .setConnectTimeout(bqProps.getConnectTimeoutMs())
                .setReadTimeout(bqProps.getReadTimeoutMs())
                .build();

        // 6. Build BigQuery client — gRPC+HTTP2 connection pool is built-in
        return BigQueryOptions.newBuilder()
                .setProjectId(bqProps.getProjectId())
                .setLocation(bqProps.getLocationId())
                .setCredentials(credentials)
                .setRetrySettings(retrySettings)
                .setTransportOptions(transportOptions)
                .build()
                .getService();
    }

    /**
     * Read file bytes from Google Cloud Storage.
     */
    private byte[] readFromGcs(String gcsPath) throws IOException {
        Storage storage = StorageOptions.getDefaultInstance().getService();
        BlobId blobId = BlobId.fromGsUtilUri(gcsPath);
        return storage.readAllBytes(blobId);
    }
}
