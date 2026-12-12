package br.com.obra360.infrastructure.configuration;

import br.com.obra360.application.port.out.UsageWindowStore;
import br.com.obra360.application.service.SharedUsageLimits;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
public class SharedUsageConfiguration {
    @Bean
    SharedUsageLimits sharedUsageLimits(UsageWindowStore store,
        @Value("${obra360.limits.shared-enabled:false}") boolean enabled,
        @Value("${obra360.limits.key-secret:}") String secret) {
        return new SharedUsageLimits(store, enabled, secret);
    }

    @Bean
    Cleanup sharedUsageCleanup(SharedUsageLimits limits) {
        return new Cleanup(limits);
    }

    record Cleanup(SharedUsageLimits limits) {
        @Scheduled(fixedDelay = 60000)
        public void cleanupExpired() {
            limits.cleanupExpired();
        }
    }
}
