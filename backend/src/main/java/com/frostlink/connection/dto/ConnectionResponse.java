package com.frostlink.connection.dto;

import com.frostlink.connection.model.ConnectionStatus;

import java.time.LocalDateTime;

public record ConnectionResponse(

        LocalDateTime scheduledArrival,

        LocalDateTime actualArrival,

        LocalDateTime departureTime,

        LocalDateTime earliestReadyTime,

        long availableTransferMinutes,

        long effectiveMarginMinutes,

        ConnectionStatus connectionStatus,

        boolean recoveryRequired,

        String explanation

) {
}