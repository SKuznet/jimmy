package org.example.routing;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RouteServiceTest {
    @Test
    void normalizeCca3_rejectsInvalidInputs() {
        assertThatThrownBy(() -> RouteService.normalizeCca3(null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> RouteService.normalizeCca3(""))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> RouteService.normalizeCca3("AA"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> RouteService.normalizeCca3("AAAA"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> RouteService.normalizeCca3("A1A"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> RouteService.normalizeCca3("ÅÅÅ"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void route_whenOriginEqualsDestination_returnsSingletonPath() {
        CountryBordersLoader loader = new CountryBordersLoader() {
            @Override
            public Map<String, Set<String>> getAdjacency() {
                return Map.of(
                        "ITA", Set.of("FRA"),
                        "FRA", Set.of("ITA")
                );
            }
        };

        RouteService svc = new RouteService(loader);
        assertThat(svc.route("ita", "ITA")).isEqualTo(List.of("ITA"));
    }

    @Test
    void bfsShortestPath_returnsShortestPath() {
        Map<String, Set<String>> adj = Map.of(
                "AAA", Set.of("BBB", "CCC"),
                "BBB", Set.of("AAA", "DDD"),
                "CCC", Set.of("AAA", "DDD"),
                "DDD", Set.of("BBB", "CCC")
        );

        assertThat(RouteService.bfsShortestPath(adj, "AAA", "DDD")).hasSize(3);
        assertThat(RouteService.bfsShortestPath(adj, "AAA", "DDD")).startsWith("AAA").endsWith("DDD");
    }

    @Test
    void bfsShortestPath_throwsWhenNoRoute() {
        Map<String, Set<String>> adj = Map.of(
                "AAA", Set.of("BBB"),
                "BBB", Set.of("AAA"),
                "CCC", Set.of()
        );

        assertThatThrownBy(() -> RouteService.bfsShortestPath(adj, "AAA", "CCC"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
