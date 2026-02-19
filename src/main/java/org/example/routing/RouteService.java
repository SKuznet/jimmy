package org.example.routing;

import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RouteService {
    private final CountryBordersLoader loader;

    public RouteService(CountryBordersLoader loader) {
        this.loader = loader;
    }

    public List<String> route(String originCountryCode, String destinationCountryCode) {
        String originCca3 = normalizeCca3(originCountryCode);
        String destinationCca3 = normalizeCca3(destinationCountryCode);

        Map<String, Set<String>> adjacencyByCountryCode = loader.getAdjacency();

        if (!adjacencyByCountryCode.containsKey(originCca3)) {
            throw new IllegalArgumentException("Unknown country code: " + originCca3);
        }
        if (!adjacencyByCountryCode.containsKey(destinationCca3)) {
            throw new IllegalArgumentException("Unknown country code: " + destinationCca3);
        }
        if (originCca3.equals(destinationCca3)) {
            return List.of(originCca3);
        }

        try {
            return bfsShortestPath(adjacencyByCountryCode, originCca3, destinationCca3);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("No land route from " + originCca3 + " to " + destinationCca3, e);
        }
    }

    static String normalizeCca3(String cca3) {
        if (cca3 == null) {
            throw new IllegalArgumentException("cca3 is required");
        }
        String normalizedCountryCode = cca3.trim().toUpperCase();
        if (normalizedCountryCode.length() != 3) {
            throw new IllegalArgumentException("cca3 must be 3 letters");
        }
        for (int i = 0; i < 3; i++) {
            char character = normalizedCountryCode.charAt(i);
            if (character < 'A' || character > 'Z') {
                throw new IllegalArgumentException("cca3 must be 3 letters");
            }
        }
        return normalizedCountryCode;
    }

    static List<String> bfsShortestPath(
            Map<String, Set<String>> adjacencyByCountryCode,
            String originCountryCode,
            String destinationCountryCode
    ) {
        Deque<String> countryCodesToVisit = new ArrayDeque<>();
        Set<String> visitedCountryCodes = new HashSet<>();
        Map<String, String> predecessorByCountryCode = new HashMap<>();

        countryCodesToVisit.add(originCountryCode);
        visitedCountryCodes.add(originCountryCode);

        while (!countryCodesToVisit.isEmpty()) {
            String currentCountryCode = countryCodesToVisit.removeFirst();
            Set<String> neighbors = adjacencyByCountryCode.getOrDefault(currentCountryCode, Set.of());
            for (String neighborCountryCode : neighbors) {
                if (visitedCountryCodes.add(neighborCountryCode)) {
                    predecessorByCountryCode.put(neighborCountryCode, currentCountryCode);
                    if (neighborCountryCode.equals(destinationCountryCode)) {
                        return reconstruct(predecessorByCountryCode, originCountryCode, destinationCountryCode);
                    }
                    countryCodesToVisit.addLast(neighborCountryCode);
                }
            }
        }
        throw new IllegalArgumentException("No route");
    }

    private static List<String> reconstruct(
            Map<String, String> predecessorByCountryCode,
            String originCountryCode,
            String destinationCountryCode
    ) {
        List<String> countryCodePath = new ArrayList<>();
        String currentCountryCode = destinationCountryCode;
        countryCodePath.add(currentCountryCode);
        while (!currentCountryCode.equals(originCountryCode)) {
            currentCountryCode = predecessorByCountryCode.get(currentCountryCode);
            if (currentCountryCode == null) {
                break;
            }
            countryCodePath.add(currentCountryCode);
        }
        if (!countryCodePath.get(countryCodePath.size() - 1).equals(originCountryCode)) {
            throw new IllegalArgumentException("No route");
        }
        for (int i = 0, j = countryCodePath.size() - 1; i < j; i++, j--) {
            String temporary = countryCodePath.get(i);
            countryCodePath.set(i, countryCodePath.get(j));
            countryCodePath.set(j, temporary);
        }
        return List.copyOf(countryCodePath);
    }
}
