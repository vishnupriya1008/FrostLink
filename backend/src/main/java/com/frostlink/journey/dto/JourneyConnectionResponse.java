package com.frostlink.journey.dto;

import com.frostlink.connection.dto.ConnectionResponse;

public record JourneyConnectionResponse(

        String incomingLegId,

        String outgoingLegId,

        String transferStation,

        boolean reachable,

        ConnectionResponse analysis,

        String explanation

) {
}