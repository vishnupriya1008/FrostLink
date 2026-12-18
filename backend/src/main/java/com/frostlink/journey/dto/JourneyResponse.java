package com.frostlink.journey.dto;

import com.frostlink.journey.model.JourneyStatus;

import java.util.List;

public record JourneyResponse(

        String source,

        String destination,

        int totalLegs,

        int totalConnections,

        int safeConnections,

        int atRiskConnections,

        int missedConnections,

        int unreachableConnections,

        JourneyStatus journeyStatus,

        boolean recoveryRequired,

        String firstDisruptionStation,

        List<String> affectedLegIds,

        List<JourneyConnectionResponse> connections

) {
}