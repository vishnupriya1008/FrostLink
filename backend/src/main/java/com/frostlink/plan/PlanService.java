package com.frostlink.plan;

import com.frostlink.journey.model.JourneyStatus;
import com.frostlink.journey.service.JourneyService;
import com.frostlink.recovery.dto.RecoveryRequest;
import com.frostlink.recovery.service.RecoveryService;
import com.frostlink.routing.graph.TransportGraph;
import org.springframework.stereotype.Service;
import static com.frostlink.plan.PlanResponse.Action.*;

@Service
public class PlanService {
    private final JourneyService journeys;
    private final RecoveryService recovery;

    public PlanService(JourneyService journeys, RecoveryService recovery) {
        this.journeys = journeys;
        this.recovery = recovery;
    }

    public PlanResponse plan(PlanRequest request) {
        var input = request.journey();
        var journey = journeys.analyzeJourney(input);
        if (!journey.recoveryRequired()) {
            var action = journey.journeyStatus() == JourneyStatus.AT_RISK ? MONITOR : CONTINUE;
            return new PlanResponse(action, journey, null);
        }

        // Downstream unreachable transfers have no analysis. Only a missed
        // connection with a real incoming arrival can start a recovery.
        var missed = journey.connections().stream()
                .filter(c -> c.reachable() && c.analysis() != null && c.analysis().recoveryRequired())
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing disruption details"));

        String station = missed.transferStation();
        if (TransportGraph.normalize(station).equals(TransportGraph.normalize(journey.destination()))) {
            return new PlanResponse(AT_DESTINATION, journey, null);
        }

        // The engine adds the transfer allowance once. Passing earliestReadyTime
        // here would double-count it and incorrectly exclude eligible services.
        var search = new RecoveryRequest(station, journey.destination(),
                missed.analysis().actualArrival(), request.budgetRupees(),
                input.minimumTransferMinutes(), request.maxLegs());
        var options = recovery.recoverJourney(search);
        return new PlanResponse(options.recoveryAvailable() ? RECOVER : NO_ROUTE, journey, options);
    }
}
