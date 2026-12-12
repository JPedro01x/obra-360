package br.com.obra360.infrastructure.persistence.adapter;

import br.com.obra360.application.port.out.UsageWindowStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

/** Short independent transactions retain counters when a business operation rolls back. */
@Repository
public class JdbcUsageWindowStore implements UsageWindowStore {
    private static final Logger LOG = LoggerFactory.getLogger(JdbcUsageWindowStore.class);
    private static final int STRIPES = 64;
    private static final int MAX_BUCKETS_PER_STRIPE = 2048;
    private static final long RETENTION_MILLIS = 120_000;

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactions;

    public JdbcUsageWindowStore(JdbcTemplate jdbc, PlatformTransactionManager manager) {
        this.jdbc = jdbc;
        transactions = new TransactionTemplate(manager);
        transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        transactions.setTimeout(5);
    }

    @Override
    public boolean reserve(String key, long window, int limit) {
        int stripe = Integer.parseInt(key.substring(0, 2), 16) % STRIPES;
        try {
            return Boolean.TRUE.equals(transactions.execute(status -> {
                lockStripe(stripe);
                deleteExpired(stripe, window - RETENTION_MILLIS);
                var rows = jdbc.query("select starts_at,hits from usage_window where bucket_key=?",
                    (rs, row) -> new Bucket(rs.getLong(1), rs.getInt(2)), key);
                if (rows.isEmpty()) {
                    int size = jdbc.queryForObject("select count(*) from usage_window where stripe=?", Integer.class, stripe);
                    if (size >= MAX_BUCKETS_PER_STRIPE) return false;
                    jdbc.update("insert into usage_window(bucket_key,stripe,starts_at,hits) values(?,?,?,1)", key, stripe, window);
                    return true;
                }
                var bucket = rows.getFirst();
                if (bucket.startsAt() < window) {
                    jdbc.update("update usage_window set starts_at=?,hits=1 where bucket_key=?", window, key);
                    return true;
                }
                if (bucket.hits() >= limit) return false;
                jdbc.update("update usage_window set hits=hits+1 where bucket_key=?", key);
                return true;
            }));
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Controle de uso temporariamente indisponível.");
        }
    }

    @Override
    public void cleanupExpired(long now) {
        for (int stripe = 0; stripe < STRIPES; stripe++) {
            int bucket = stripe;
            try {
                transactions.executeWithoutResult(status -> {
                    lockStripe(bucket);
                    deleteExpired(bucket, now - RETENTION_MILLIS);
                });
            } catch (RuntimeException ex) {
                LOG.warn("Shared usage cleanup unavailable; request admission remains fail closed.");
                return;
            }
        }
    }

    private void lockStripe(int stripe) {
        jdbc.queryForObject("select id from usage_mutex where id=? for update", Integer.class, stripe);
    }

    private void deleteExpired(int stripe, long before) {
        var keys = jdbc.query(
            "select bucket_key from usage_window where stripe=? and starts_at<? order by starts_at,bucket_key limit 128",
            (rs, row) -> new Object[]{rs.getString(1)}, stripe, before);
        if (!keys.isEmpty()) jdbc.batchUpdate("delete from usage_window where bucket_key=?", keys);
    }

    private record Bucket(long startsAt, int hits) {}
}
