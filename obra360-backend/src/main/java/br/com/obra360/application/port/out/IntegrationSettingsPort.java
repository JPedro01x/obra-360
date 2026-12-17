package br.com.obra360.application.port.out;

import java.net.URI;

public interface IntegrationSettingsPort {
    String get(String name);
    String secret(String name);
    String get(String name, String fallback);
    boolean has(String... names);
    boolean enabled(String name);
    URI endpoint(String address);
}
