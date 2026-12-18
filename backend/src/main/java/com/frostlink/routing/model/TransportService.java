package com.frostlink.routing.model;

import com.frostlink.journey.model.TransportMode;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

public record TransportService(

        String serviceId,

        String source,

        String destination,

        TransportMode transportMode,

        LocalDateTime departureTime,

        LocalDateTime arrivalTime,

        long farePaise

) {

    public TransportService {

        Objects.requireNonNull(serviceId, "Service ID is required");
        Objects.requireNonNull(source, "Source is required");
        Objects.requireNonNull(destination, "Destination is required");
        Objects.requireNonNull(transportMode, "Transport mode is required");
        Objects.requireNonNull(departureTime, "Departure time is required");
        Objects.requireNonNull(arrivalTime, "Arrival time is required");

        serviceId = serviceId.trim();
        source = source.trim();
        destination = destination.trim();

        if (serviceId.isBlank()
                || source.isBlank()
                || destination.isBlank()) {

            throw new IllegalArgumentException(
                    "Service ID and stations cannot be blank"
            );
        }

        if (source.equalsIgnoreCase(destination)) {

            throw new IllegalArgumentException(
                    "Source and destination must differ"
            );
        }

        if (!arrivalTime.isAfter(departureTime)) {

            throw new IllegalArgumentException(
                    "Arrival must be after departure"
            );
        }

        if (farePaise < 0) {

            throw new IllegalArgumentException(
                    "Fare cannot be negative"
            );
        }
    }

    public long durationMinutes() {

        return Duration.between(
                departureTime,
                arrivalTime
        ).toMinutes();
    }
}