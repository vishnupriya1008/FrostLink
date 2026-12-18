package com.frostlink.journey.model;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record JourneyLeg(

        @NotBlank(message = "Leg ID is required")
        @Size(max = 50)
        String legId,

        @NotBlank(message = "Service ID is required")
        @Size(max = 50)
        String serviceId,

        @NotBlank(message = "Source is required")
        @Size(max = 100)
        String source,

        @NotBlank(message = "Destination is required")
        @Size(max = 100)
        String destination,

        @NotNull(message = "Transport mode is required")
        TransportMode transportMode,

        @NotNull(message = "Departure time is required")
        LocalDateTime scheduledDeparture,

        @NotNull(message = "Arrival time is required")
        LocalDateTime scheduledArrival,

        @NotNull(message = "Delay is required")
        @Min(value = 0, message = "Delay cannot be negative")
        @Max(value = 10080, message = "Delay exceeds seven days")
        Integer delayMinutes

) {

    @AssertTrue(message = "Arrival must be after departure")
    public boolean isScheduleValid() {

        if (scheduledDeparture == null
                || scheduledArrival == null) {
            return true;
        }

        return scheduledArrival.isAfter(scheduledDeparture);
    }

    @AssertTrue(message = "Source and destination must differ")
    public boolean isRouteValid() {

        if (source == null || destination == null) {
            return true;
        }

        return !source.trim()
                .equalsIgnoreCase(destination.trim());
    }

    public LocalDateTime actualArrival() {

        return scheduledArrival.plusMinutes(delayMinutes);
    }

    public LocalDateTime actualDeparture() {

        return scheduledDeparture.plusMinutes(delayMinutes);
    }
}