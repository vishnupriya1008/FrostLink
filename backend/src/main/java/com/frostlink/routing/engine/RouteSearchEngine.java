package com.frostlink.routing.engine;

import com.frostlink.routing.graph.TransportGraph;
import com.frostlink.routing.model.RouteOption;
import com.frostlink.routing.model.RouteState;
import com.frostlink.routing.model.TransportService;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;

@Component
public class RouteSearchEngine {

    private static final int MAX_ALLOWED_LEGS = 10;

    private static final Comparator<RouteState> STATE_ORDER =
            Comparator.comparing(RouteState::arrivalTime)
                    .thenComparingLong(RouteState::totalFarePaise)
                    .thenComparingInt(RouteState::legCount);

    public List<RouteOption> search(

            TransportGraph graph,

            String source,

            String destination,

            LocalDateTime passengerArrivalTime,

            long budgetPaise,

            int minimumTransferMinutes,

            int maxLegs

    ) {

        validateInputs(
                graph,
                source,
                destination,
                passengerArrivalTime,
                budgetPaise,
                minimumTransferMinutes,
                maxLegs
        );

        String start = TransportGraph.normalize(source);

        String target = TransportGraph.normalize(destination);

        if (!graph.containsStation(start)
                || !graph.containsStation(target)) {

            return List.of();
        }

        PriorityQueue<RouteState> queue =
                new PriorityQueue<>(STATE_ORDER);

        Map<String, List<RouteState>> labels =
                new HashMap<>();

        RouteState initialState =
                RouteState.initial(
                        start,
                        passengerArrivalTime
                );

        queue.offer(initialState);

        labels.computeIfAbsent(
                start,
                key -> new ArrayList<>()
        ).add(initialState);

        while (!queue.isEmpty()) {

            RouteState current = queue.poll();

            String currentStation =
                    TransportGraph.normalize(
                            current.station()
                    );

            List<RouteState> currentLabels =
                    labels.get(currentStation);

            // Ignore states removed by Pareto pruning.
            if (!currentLabels.contains(current)) {
                continue;
            }

            // Completed routes need no further expansion.
            if (currentStation.equals(target)) {
                continue;
            }

            // Enforce maximum number of journey legs.
            if (current.legCount() >= maxLegs) {
                continue;
            }

            LocalDateTime earliestDeparture =
                    current.arrivalTime()
                            .plusMinutes(
                                    minimumTransferMinutes
                            );

            List<TransportService> outgoingServices =
                    graph.getOutgoingServices(
                            currentStation
                    );

            for (TransportService service : outgoingServices) {

                // Reject services the passenger cannot catch.
                if (service.departureTime()
                        .isBefore(earliestDeparture)) {

                    continue;
                }

                // Check budget before adding fares.
                long remainingBudget =
                        budgetPaise - current.totalFarePaise();

                if (service.farePaise() > remainingBudget) {
                    continue;
                }

                RouteState candidate =
                        current.extend(service);

                String nextStation =
                        TransportGraph.normalize(
                                candidate.station()
                        );

                List<RouteState> stationLabels =
                        labels.computeIfAbsent(
                                nextStation,
                                key -> new ArrayList<>()
                        );

                boolean shouldReject =
                        stationLabels.stream()
                                .anyMatch(existing ->

                                        ParetoDominance.dominates(
                                                existing,
                                                candidate
                                        )

                                        ||

                                        ParetoDominance.equivalent(
                                                existing,
                                                candidate
                                        )
                                );

                if (shouldReject) {
                    continue;
                }

                // Remove states made inferior by the candidate.
                stationLabels.removeIf(existing ->

                        ParetoDominance.dominates(
                                candidate,
                                existing
                        )
                );

                stationLabels.add(candidate);

                queue.offer(candidate);
            }
        }

        return labels.getOrDefault(target, List.of())
                .stream()
                .sorted(STATE_ORDER)
                .map(state -> RouteOption.fromState(
                        state,
                        passengerArrivalTime
                ))
                .toList();
    }

    private void validateInputs(

            TransportGraph graph,

            String source,

            String destination,

            LocalDateTime passengerArrivalTime,

            long budgetPaise,

            int minimumTransferMinutes,

            int maxLegs

    ) {

        Objects.requireNonNull(
                graph,
                "Transport graph is required"
        );

        Objects.requireNonNull(
                passengerArrivalTime,
                "Passenger arrival time is required"
        );

        if (source == null || source.isBlank()) {

            throw new IllegalArgumentException(
                    "Source is required"
            );
        }

        if (destination == null || destination.isBlank()) {

            throw new IllegalArgumentException(
                    "Destination is required"
            );
        }

        if (TransportGraph.normalize(source)
                .equals(TransportGraph.normalize(destination))) {

            throw new IllegalArgumentException(
                    "Source and destination must differ"
            );
        }

        if (budgetPaise < 0) {

            throw new IllegalArgumentException(
                    "Budget cannot be negative"
            );
        }

        if (minimumTransferMinutes < 0
                || minimumTransferMinutes > 1440) {

            throw new IllegalArgumentException(
                    "Transfer time must be between 0 and 1440 minutes"
            );
        }

        if (maxLegs < 1 || maxLegs > MAX_ALLOWED_LEGS) {

            throw new IllegalArgumentException(
                    "Maximum legs must be between 1 and 10"
            );
        }
    }
}