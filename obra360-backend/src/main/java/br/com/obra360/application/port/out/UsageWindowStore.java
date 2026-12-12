package br.com.obra360.application.port.out;

public interface UsageWindowStore {
    boolean reserve(String key, long window, int limit);
    void cleanupExpired(long now);
}
