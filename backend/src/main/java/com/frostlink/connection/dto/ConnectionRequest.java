package com.frostlink.connection.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record ConnectionRequest(

        @NotNull(message = "Scheduled arrival is required")
        LocalDateTime scheduledArrival,

        @NotNull(message = "Departure time is required")
        LocalDateTime departureTime,

        @NotNull(message = "Delay is required")
        @Min(value = 0, message = "Delay cannot be negative")
        @Max(value = 10080, message = "Delay cannot exceed seven days")
        Integer delayMinutes,

        @NotNull(message = "Transfer time is required")
        @Min(value = 0, message = "Transfer time cannot be negative")
        @Max(value = 1440, message = "Transfer time cannot exceed one day")
        Integer minimumTransferMinutes

) {
}