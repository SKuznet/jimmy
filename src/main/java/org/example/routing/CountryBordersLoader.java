package org.example.routing;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class CountryBordersLoader {
    static final URI COUNTRIES_URI = URI.create("https://raw.githubusercontent.com/mledoze/countries/master/countries.json");

    private static final Logger log = LoggerFactory.getLogger(CountryBordersLoader.class);

    private final HttpClient httpClient;
    private final JsonFactory jsonFactory;

    private final AtomicReference<Map<String, Set<String>>> adjacencyRef = new AtomicReference<>();

    public CountryBordersLoader() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        this.jsonFactory = new JsonFactory();
    }

    @PostConstruct
    void warmUp() {
        try {
            getAdjacency();
        } catch (RuntimeException e) {
            log.warn("Adjacency warm-up failed; will retry on demand", e);
        }
    }

    public Map<String, Set<String>> getAdjacency() {
        Map<String, Set<String>> cached = adjacencyRef.get();
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            cached = adjacencyRef.get();
            if (cached != null) {
                return cached;
            }
            Map<String, Set<String>> loaded = loadAdjacencyFromRemote();
            adjacencyRef.set(loaded);
            return loaded;
        }
    }

    private Map<String, Set<String>> loadAdjacencyFromRemote() {
        HttpRequest req = HttpRequest.newBuilder(COUNTRIES_URI)
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();

        try {
            HttpResponse<InputStream> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofInputStream());
            if (resp.statusCode() / 100 != 2) {
                throw new IllegalStateException("Failed to download countries.json; HTTP " + resp.statusCode());
            }
            try (InputStream is = resp.body(); JsonParser p = jsonFactory.createParser(is)) {
                return parseAdjacency(p);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Failed to load countries.json", e);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load countries.json", e);
        }
    }

    private Map<String, Set<String>> parseAdjacency(JsonParser p) throws IOException {
        if (p.nextToken() != JsonToken.START_ARRAY) {
            throw new IllegalStateException("Unexpected JSON: expected array");
        }

        Map<String, Set<String>> raw = new HashMap<>();

        while (p.nextToken() != JsonToken.END_ARRAY) {
            if (p.currentToken() != JsonToken.START_OBJECT) {
                p.skipChildren();
                continue;
            }

            String cca3 = null;
            Set<String> borders = null;

            while (p.nextToken() != JsonToken.END_OBJECT) {
                if (p.currentToken() != JsonToken.FIELD_NAME) {
                    continue;
                }
                String field = p.currentName();
                JsonToken next = p.nextToken();
                if ("cca3".equals(field) && next == JsonToken.VALUE_STRING) {
                    cca3 = p.getValueAsString();
                } else if ("borders".equals(field) && next == JsonToken.START_ARRAY) {
                    borders = new HashSet<>();
                    while (p.nextToken() != JsonToken.END_ARRAY) {
                        if (p.currentToken() == JsonToken.VALUE_STRING) {
                            borders.add(p.getValueAsString());
                        } else {
                            p.skipChildren();
                        }
                    }
                } else {
                    p.skipChildren();
                }
            }

            if (cca3 != null) {
                raw.put(cca3, borders == null ? Collections.emptySet() : borders);
            }
        }

        Map<String, Set<String>> adj = new HashMap<>();
        for (Map.Entry<String, Set<String>> e : raw.entrySet()) {
            adj.computeIfAbsent(e.getKey(), k -> new HashSet<>());
            for (String b : e.getValue()) {
                adj.computeIfAbsent(e.getKey(), k -> new HashSet<>()).add(b);
                adj.computeIfAbsent(b, k -> new HashSet<>()).add(e.getKey());
            }
        }

        Map<String, Set<String>> frozen = new HashMap<>();
        for (Map.Entry<String, Set<String>> e : adj.entrySet()) {
            frozen.put(e.getKey(), Collections.unmodifiableSet(e.getValue()));
        }
        return Collections.unmodifiableMap(frozen);
    }
}
