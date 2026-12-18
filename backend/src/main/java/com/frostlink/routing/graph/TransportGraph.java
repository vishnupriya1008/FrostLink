package com.frostlink.routing.graph;

import com.frostlink.routing.model.TransportService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class TransportGraph {

    private final Map<String, List<TransportService>> adjacencyList;

    public TransportGraph(List<TransportService> services) {

        Objects.requireNonNull(services);

        Map<String, List<TransportService>> graph =
                new HashMap<>();

        Set<String> serviceIds = new HashSet<>();

        for (TransportService service : services) {

            Objects.requireNonNull(service);

            if (!serviceIds.add(service.serviceId())) {

                throw new IllegalArgumentException(
                        "Duplicate service ID: " + service.serviceId()
                );
            }

            String source = normalize(service.source());

            String destination = normalize(service.destination());

            graph.computeIfAbsent(
                    source,
                    key -> new ArrayList<>()
            ).add(service);

            graph.computeIfAbsent(
                    destination,
                    key -> new ArrayList<>()
            );
        }

        graph.replaceAll((station, outgoingServices) -> {

            outgoingServices.sort(
                    Comparator.comparing(
                            TransportService::departureTime
                    ).thenComparing(
                            TransportService::serviceId
                    )
            );

            return List.copyOf(outgoingServices);
        });

        this.adjacencyList = Map.copyOf(graph);
    }

    public List<TransportService> getOutgoingServices(
            String station) {

        return adjacencyList.getOrDefault(
                normalize(station),
                List.of()
        );
    }

    public boolean containsStation(String station) {

        return adjacencyList.containsKey(
                normalize(station)
        );
    }

    public int stationCount() {

        return adjacencyList.size();
    }

    public int serviceCount() {

        return adjacencyList.values()
                .stream()
                .mapToInt(List::size)
                .sum();
    }

    public static String normalize(String station) {

        return Objects.requireNonNull(station)
                .trim()
                .toLowerCase(Locale.ROOT);
    }
}