package com.frostlink.plan;

import com.frostlink.journey.dto.JourneyResponse;
import com.frostlink.recovery.dto.RecoveryResponse;

public record PlanResponse(Action action, JourneyResponse journey, RecoveryResponse recovery) {
    public enum Action {
        CONTINUE, MONITOR, RECOVER, NO_ROUTE, AT_DESTINATION
    }
}
