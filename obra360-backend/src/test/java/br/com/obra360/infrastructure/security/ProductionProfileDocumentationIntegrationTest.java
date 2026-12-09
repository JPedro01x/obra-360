package br.com.obra360.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.profiles.active=prod",
    "spring.datasource.url=jdbc:h2:mem:production_docs;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.flyway.enabled=true",
    "spring.kafka.listener.auto-startup=false",
    "obra360.storage.directory=${java.io.tmpdir}/obra360-production-docs-${random.uuid}",
    "obra360.jwt.secret=production-docs-synthetic-key-of-at-least-32-bytes"
})
class ProductionProfileDocumentationIntegrationTest {
    @Value("${local.server.port}") int port;
    @Value("${springdoc.api-docs.enabled:true}") boolean apiDocsEnabled;
    @Value("${springdoc.swagger-ui.enabled:true}") boolean swaggerUiEnabled;

    @Test
    void apiDocumentationAndSwaggerUiAreNotExposedInProduction() throws Exception {
        assertEquals(false, apiDocsEnabled);
        assertEquals(false, swaggerUiEnabled);
        try (HttpClient client = HttpClient.newHttpClient()) {
            assertEquals(401, get(client, "/v3/api-docs"));
            assertEquals(401, get(client, "/swagger-ui.html"));
        }
    }

    private int get(HttpClient client, String path) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).GET().build();
        return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }
}

