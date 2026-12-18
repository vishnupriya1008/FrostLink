package com.frostlink.routing.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

public record RouteOption(

        String source,

        String destination,

        LocalDateTime departureTime,

        LocalDateTime arrivalTime,

        long totalFarePaise,

        BigDecimal totalFareRupees,

        long travelDurationMinutes,

        long initialWaitingMinutes,

        long totalJourneyMinutes,

        int totalLegs,

        int totalTransfers,

        List<TransportService> services

) {

    public RouteOption {
        services = List.copyOf(services);
    }

    public static RouteOption fromState(
            RouteState state,
            LocalDateTime passengerArrivalTime) {

        if (state.path().isEmpty()) {

            throw new IllegalArgumentException(
                    "A completed route must contain services"
            );
        }

        List<TransportService> path = state.path();

        TransportService first = path.get(0);

        TransportService last =
                path.get(path.size() - 1);

        long travelDuration = Duration.between(
                first.departureTime(),
                last.arrivalTime()
        ).toMinutes();

        long waitingTime = Duration.between(
                passengerArrivalTime,
                first.departureTime()
        ).toMinutes();

        long totalDuration = Duration.between(
                passengerArrivalTime,
                last.arrivalTime()
        ).toMinutes();

        BigDecimal fareRupees =
                BigDecimal.valueOf(
                        state.totalFarePaise(),
                        2
                );

        return new RouteOption(
                first.source(),
                last.destination(),
                first.departureTime(),
                last.arrivalTime(),
                state.totalFarePaise(),
                fareRupees,
                travelDuration,
                waitingTime,
                totalDuration,
                state.legCount(),
                state.transferCount(),
                path
        );
    }
}