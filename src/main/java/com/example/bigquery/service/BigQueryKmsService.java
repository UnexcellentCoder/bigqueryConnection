package com.example.bigquery.service;

import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.QueryJobConfiguration;
import com.google.cloud.bigquery.TableResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * BigQuery service with concurrent query support.
 *
 * BigQuery client uses built-in gRPC+HTTP2 multiplexed connections,
 * so concurrent queries are naturally supported without external thread pools.
 */
@Service
@Slf4j
public class BigQueryKmsService {

    private final BigQuery bigQuery;

    public BigQueryKmsService(BigQuery bigQuery) {
        this.bigQuery = bigQuery;
    }

    /**
     * Execute a single BigQuery query.
     */
    public TableResult executeQuery(String sql) {
        log.info("Executing query: {}", sql);
        QueryJobConfiguration config = QueryJobConfiguration.newBuilder(sql).build();
        return bigQuery.query(config);
    }

    /**
     * Execute multiple BigQuery queries concurrently.
     *
     * HTTP2 multiplexing handles connection reuse internally —
     * no need for external ThreadPoolExecutor.
     */
    public List<TableResult> executeQueries(List<String> sqlList) {
        List<CompletableFuture<TableResult>> futures = sqlList.stream()
                .map(sql -> CompletableFuture.supplyAsync(() -> {
                    log.info("Executing query: {}", sql);
                    QueryJobConfiguration config = QueryJobConfiguration.newBuilder(sql).build();
                    return bigQuery.query(config);
                }).exceptionally(ex -> {
                    log.error("Query failed: {}", sql, ex);
                    return null;
                }))
                .collect(Collectors.toList());

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        return futures.stream()
                .map(CompletableFuture::join)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }
}
