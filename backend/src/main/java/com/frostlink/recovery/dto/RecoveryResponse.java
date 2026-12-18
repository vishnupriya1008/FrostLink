package com.frostlink.recovery.dto;

import com.frostlink.routing.model.RouteOption;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record RecoveryResponse(
        String source,
        String destination,
        LocalDateTime passengerArrivalTime,
        BigDecimal budgetRupees,
        boolean recoveryAvailable,
        int totalFeasibleRoutes,
        RouteOption fastestRoute,
        RouteOption cheapestRoute,
        RouteOption fewestTransfersRoute,
        BigDecimal potentialSavingsRupees,
        long searchTimeMicros,
        String recommendation,
        String dataSource,
        List<RouteOption> alternatives
) {
    public RecoveryResponse {
        alternatives = List.copyOf(alternatives);
    }
}
