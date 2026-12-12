package br.com.obra360.application.service;

import br.com.obra360.application.port.out.UsageWindowStore;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

public class SharedUsageLimits {
    private final UsageWindowStore store;
    private final boolean enabled;
    private final byte[] secret;

    public SharedUsageLimits(UsageWindowStore store, boolean enabled, String secret) {
        this.store = store;
        this.enabled = enabled;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        if (enabled && this.secret.length < 32) {
            throw new IllegalArgumentException("Shared limits require a key-secret of at least 32 bytes.");
        }
    }

    public boolean enabled() {
        return enabled;
    }

    public boolean allow(String scope, String identity, int limit) {
        return allow(scope, identity, limit, System.currentTimeMillis());
    }

    boolean allow(String scope, String identity, int limit, long now) {
        if (limit < 1 || identity == null) throw new IllegalArgumentException("Invalid request limit.");
        String key = digest(scope + "\u0000" + identity);
        long window = Math.floorDiv(now, 60000) * 60000;
        return store.reserve(key, window, limit);
    }

    public void cleanupExpired() {
        if (enabled) cleanupExpired(System.currentTimeMillis());
    }

    void cleanupExpired(long now) {
        store.cleanupExpired(now);
    }
    private String digest(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.length == 0 ? new byte[32] : secret, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException("HMAC unavailable", ex);
        }
    }
}