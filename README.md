# BigQuery Connection

Spring Boot project demonstrating Google Cloud BigQuery client with KMS-encrypted service account credentials.

## Architecture

- **KMS** decrypts the service account key stored on GCP
- **BigQueryOptions** configures the native gRPC+HTTP2 connection pool (no HikariCP/Druid needed)
- **HTTP2 multiplexing** handles concurrent queries natively

## Configuration

Edit `src/main/resources/application.yml`:

```yaml
google:
  cloud:
    kms:
      project-id: your-gcp-project-id
      location-id: us-central1
      key-ring-id: your-key-ring
      crypto-key-id: your-crypto-key
    bigquery:
      project-id: your-gcp-project-id
      location-id: US
      connect-timeout-ms: 5000
      read-timeout-ms: 60000
      max-retries: 3
      initial-retry-delay-ms: 500
      max-retry-delay-ms: 10000
      retry-delay-multiplier: 2.0
    credentials:
      encrypted-file-path: gs://your-bucket/encrypted-sa-key.json.enc
```

## Key Classes

| Class | Description |
|-------|-------------|
| `BigQueryConfig` | Builds KMS client, decrypts SA key, creates BigQuery client with transport options |
| `KmsProperties` | KMS config bindings (`google.cloud.kms.*`) |
| `BigQueryProperties` | BigQuery config bindings (`google.cloud.bigquery.*`) |
| `BigQueryKmsService` | Service with single and concurrent query execution |

## Build & Run

```bash
mvn clean package
java -jar target/bigquery-connection-1.0.0.jar
```

## Dependencies

| Artifact | Version |
|----------|---------|
| Spring Boot | 3.3.0 |
| google-cloud-kms | 2.50.0 |
| google-cloud-bigquery | 2.44.1 |
| google-cloud-storage | 2.40.1 |
| google-auth-library-oauth2-http | 1.33.1 |
