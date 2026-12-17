package br.com.obra360.infrastructure.integration.config;

import br.com.obra360.application.port.out.IntegrationSettingsPort;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class EnvironmentIntegrationSettingsAdapter implements IntegrationSettingsPort {
    private final Environment environment;

    @Override public String get(String name) { return environment.getProperty(name, "").trim(); }
    @Override public String secret(String name) { return environment.getProperty(name, ""); }
    @Override public String get(String name, String fallback) { String value = get(name); return value.isEmpty() ? fallback : value; }
    @Override public boolean has(String... names) { for (String name : names) if (get(name).isEmpty()) return false; return true; }
    @Override public boolean enabled(String name) { return "true".equalsIgnoreCase(get(name)); }

    @Override
    public URI endpoint(String address) {
        URI uri = URI.create(address);
        String host = uri.getHost();
        boolean local = host != null && Set.of("localhost", "127.0.0.1", "::1").contains(host);
        if (host == null || uri.getUserInfo() != null ||
            (!"https".equalsIgnoreCase(uri.getScheme()) && !(local && "http".equalsIgnoreCase(uri.getScheme()))))
            throw new IllegalArgumentException("Endpoint precisa usar HTTPS (HTTP apenas no loopback local).");
        return uri;
    }
}
