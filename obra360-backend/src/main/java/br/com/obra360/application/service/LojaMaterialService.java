package br.com.obra360.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class LojaMaterialService {
    private final IntegrationConfig config;
    private final ObjectMapper mapper;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();

    public LojaMaterialService(IntegrationConfig config, ObjectMapper mapper) {
        this.config = config;
        this.mapper = mapper;
    }

    public String resolverCep(String cep) {
        if (!cep.matches("[0-9]{5}-?[0-9]{3}"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um CEP de oito dígitos.");
        var request = HttpRequest.newBuilder(URI.create("https://viacep.com.br/ws/" + cep.replace("-", "") + "/json/"))
            .timeout(Duration.ofSeconds(5)).GET().build();
        try {
            var response = http.send(request, BoundedHttpBody.handler());
            if (response.statusCode() != 200) throw new IOException("ViaCEP indisponível");
            var address = mapper.readTree(response.body());
            if (address.path("erro").asBoolean(false) || address.path("localidade").asText().isBlank())
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "CEP não encontrado.");
            return String.join(", ", java.util.stream.Stream.of("bairro", "localidade", "uf")
                .map(field -> address.path(field).asText()).filter(value -> !value.isBlank()).toList());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw cepUnavailable();
        } catch (IOException ex) {
            throw cepUnavailable();
        }
    }

    private ResponseStatusException cepUnavailable() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Não foi possível consultar o CEP agora.");
    }

    public List<Loja> buscar(String material, String cep) throws IOException, InterruptedException {
        if (cep == null || !cep.matches("[0-9]{5}-?[0-9]{3}"))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um CEP de oito dígitos.");
        config.require(config.has("GOOGLE_PLACES_API_KEY"), "Google Places");
        var center = geocodificar(cep.replace("-", ""));
        var body = mapper.writeValueAsString(Map.of(
            "textQuery", "loja de material de construção que vende " + material,
            "regionCode", "BR", "languageCode", "pt-BR", "pageSize", 20,
            "rankPreference", "DISTANCE",
            "locationBias", Map.of("circle", Map.of("center", Map.of(
                "latitude", center.latitude(), "longitude", center.longitude()), "radius", 50000.0))));
        var request = HttpRequest.newBuilder(URI.create("https://places.googleapis.com/v1/places:searchText"))
            .timeout(Duration.ofSeconds(8))
            .header("Content-Type", "application/json")
            .header("X-Goog-Api-Key", config.secret("GOOGLE_PLACES_API_KEY").trim())
            .header("X-Goog-FieldMask", "places.displayName,places.formattedAddress,places.googleMapsUri,places.location")
            .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        try {
            var response = http.send(request, BoundedHttpBody.handler());
            if (response.statusCode() != 200) throw unavailable();
            var result = new ArrayList<Loja>();
            for (var place : mapper.readTree(response.body()).path("places")) {
                var name = place.path("displayName").path("text").asText();
                var url = place.path("googleMapsUri").asText();
                if (!name.isBlank() && url.startsWith("https://www.google.com/maps")) {
                    var location = place.path("location");
                    if (location.hasNonNull("latitude") && location.hasNonNull("longitude")) {
                        double distance = distanceKm(center.latitude(), center.longitude(),
                            location.path("latitude").asDouble(), location.path("longitude").asDouble());
                        result.add(new Loja(name, place.path("formattedAddress").asText(), url, distance));
                    }
                }
            }
            result.sort(Comparator.comparingDouble(Loja::distanciaKm));
            return result;
        } catch (IOException ex) {
            throw unavailable();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw unavailable();
        }
    }

    private Coordinates geocodificar(String cep) throws IOException, InterruptedException {
        String address = URLEncoder.encode(cep + ", Brasil", StandardCharsets.UTF_8);
        String key = URLEncoder.encode(config.secret("GOOGLE_PLACES_API_KEY").trim(), StandardCharsets.UTF_8);
        var request = HttpRequest.newBuilder(URI.create(
                "https://maps.googleapis.com/maps/api/geocode/json?address=" + address + "&components=country:BR&key=" + key))
            .timeout(Duration.ofSeconds(8)).GET().build();
        try {
            var response = http.send(request, BoundedHttpBody.handler());
            if (response.statusCode() != 200) throw unavailable();
            var result = mapper.readTree(response.body());
            var location = result.path("results").path(0).path("geometry").path("location");
            String status = result.path("status").asText();
            if ("ZERO_RESULTS".equals(status))
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Não foi possível localizar o CEP no mapa.");
            if (!"OK".equals(status) || !location.hasNonNull("lat") || !location.hasNonNull("lng"))
                throw unavailable();
            return new Coordinates(location.path("lat").asDouble(), location.path("lng").asDouble());
        } catch (IOException ex) {
            throw unavailable();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw unavailable();
        }
    }

    private double distanceKm(double latitude1, double longitude1, double latitude2, double longitude2) {
        double dLat = Math.toRadians(latitude2 - latitude1);
        double dLon = Math.toRadians(longitude2 - longitude1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(latitude1)) * Math.cos(Math.toRadians(latitude2))
            * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private record Coordinates(double latitude, double longitude) {}

    private ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "O serviço de busca de lojas está indisponível no momento.");
    }

    public record Loja(String nome, String endereco, String mapa, double distanciaKm) {}
}
