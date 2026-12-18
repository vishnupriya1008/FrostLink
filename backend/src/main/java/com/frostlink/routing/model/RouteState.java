package com.frostlink.routing.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record RouteState(

        String station,

        LocalDateTime arrivalTime,

        long totalFarePaise,

        List<TransportService> path

) {

    public RouteState {

        Objects.requireNonNull(station);
        Objects.requireNonNull(arrivalTime);
        Objects.requireNonNull(path);

        if (totalFarePaise < 0) {
            throw new IllegalArgumentException(
                    "Total fare cannot be negative"
            );
        }

        path = List.copyOf(path);
    }

    public static RouteState initial(
            String source,
            LocalDateTime arrivalTime) {

        return new RouteState(
                source,
                arrivalTime,
                0L,
                List.of()
        );
    }

    public int legCount() {
        return path.size();
    }

    public int transferCount() {
        return Math.max(0, path.size() - 1);
    }

    public RouteState extend(TransportService service) {

        Objects.requireNonNull(service);

        if (!station.trim().equalsIgnoreCase(
                service.source().trim())) {

            throw new IllegalArgumentException(
                    "Service does not start at current station"
            );
        }

        if (service.departureTime().isBefore(arrivalTime)) {

            throw new IllegalArgumentException(
                    "Service departs before arrival"
            );
        }

        List<TransportService> updatedPath =
                new ArrayList<>(path);

        updatedPath.add(service);

        return new RouteState(
                service.destination(),
                service.arrivalTime(),
                Math.addExact(
                        totalFarePaise,
                        service.farePaise()
                ),
                updatedPath
        );
    }
}