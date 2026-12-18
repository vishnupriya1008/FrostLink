package com.frostlink.recovery.service;

import com.frostlink.recovery.dto.RecoveryRequest;
import com.frostlink.recovery.dto.RecoveryResponse;
import com.frostlink.routing.engine.RouteSearchEngine;
import com.frostlink.routing.model.RouteOption;
import com.frostlink.routing.repository.TransportRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

@Service
public class RecoveryService {
    public static final String DATA_SOURCE = "SIMULATED_TIMETABLE";
    private final TransportRepository repository;
    private final RouteSearchEngine engine;

    public RecoveryService(TransportRepository repository, RouteSearchEngine engine) {
        this.repository = repository;
        this.engine = engine;
    }

    public RecoveryResponse recoverJourney(RecoveryRequest request) {
        var graph = repository.getGraph();
        String source = request.source().trim();
        String destination = request.destination().trim();
        long budget = request.budgetPaise();
        long start = System.nanoTime();
        var routes = engine.search(graph, source, destination, request.passengerArrivalTime(),
                budget, request.minimumTransferMinutes(), request.maxLegs());
        long micros = (System.nanoTime() - start) / 1000;

        if (routes.isEmpty()) {
            String reason = "No eligible route was found. Check the date, budget and leg limit.";
            if (!graph.containsStation(source)) {
                reason = "The source station is unavailable in the timetable.";
            } else if (!graph.containsStation(destination)) {
                reason = "The destination is unavailable in the timetable.";
            }
            return new RecoveryResponse(source, destination, request.passengerArrivalTime(),
                    request.budgetRupees(), false, 0, null, null, null, BigDecimal.ZERO,
                    micros, reason, DATA_SOURCE, List.of());
        }

        var earliest = Comparator.comparing(RouteOption::arrivalTime);
        var lowestFare = Comparator.comparingLong(RouteOption::totalFarePaise);
        var leastChanges = Comparator.comparingInt(RouteOption::totalTransfers);
        var fastest = routes.stream().min(earliest.thenComparing(lowestFare)
                .thenComparing(leastChanges)).orElseThrow();
        var cheapest = routes.stream().min(lowestFare.thenComparing(earliest)
                .thenComparing(leastChanges)).orElseThrow();
        var fewest = routes.stream().min(leastChanges.thenComparing(earliest)
                .thenComparing(lowestFare)).orElseThrow();

        var savings = fastest.totalFareRupees().subtract(cheapest.totalFareRupees());
        long extra = cheapest.totalJourneyMinutes() - fastest.totalJourneyMinutes();
        String summary = "The fastest option arrives at " + fastest.arrivalTime()
                + " for INR " + fastest.totalFareRupees() + ". ";
        summary += savings.signum() == 0
                ? "It also has the lowest fare."
                : "The cheapest option saves INR " + savings + " and takes "
                    + extra / 60 + " h " + extra % 60 + " min longer.";

        // The search returns only non-dominated options.
        return new RecoveryResponse(source, destination, request.passengerArrivalTime(),
                request.budgetRupees(), true, routes.size(), fastest, cheapest, fewest,
                savings, micros, summary, DATA_SOURCE, routes);
    }
}
