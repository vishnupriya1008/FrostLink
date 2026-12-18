package com.frostlink.journey.dto;

import com.frostlink.journey.model.JourneyLeg;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record JourneyRequest(

        @NotNull(message = "Journey legs are required")
        @Size(
                min = 2,
                max = 20,
                message = "Journey must contain 2 to 20 legs"
        )
        List<@NotNull @Valid JourneyLeg> legs,

        @NotNull(message = "Minimum transfer time is required")
        @Min(value = 0, message = "Transfer time cannot be negative")
        @Max(value = 1440, message = "Transfer time exceeds one day")
        Integer minimumTransferMinutes

) {

    @AssertTrue(message = "Journey legs must be connected")
    public boolean isConnected() {

        if (legs == null) {
            return true;
        }

        for (int i = 0; i < legs.size() - 1; i++) {

            JourneyLeg current = legs.get(i);
            JourneyLeg next = legs.get(i + 1);

            if (current == null || next == null
                    || current.destination() == null
                    || next.source() == null) {
                continue;
            }

            if (!current.destination().trim()
                    .equalsIgnoreCase(next.source().trim())) {
                return false;
            }
        }

        return true;
    }

    @AssertTrue(message = "Leg IDs must be unique")
    public boolean isLegIdUnique() {

        if (legs == null) {
            return true;
        }

        Set<String> ids = new HashSet<>();

        for (JourneyLeg leg : legs) {

            if (leg == null || leg.legId() == null) {
                continue;
            }

            if (!ids.add(leg.legId().trim())) {
                return false;
            }
        }

        return true;
    }

    @AssertTrue(message = "Journey schedule is out of order")
    public boolean isChronological() {

        if (legs == null) {
            return true;
        }

        for (int i = 0; i < legs.size() - 1; i++) {

            JourneyLeg current = legs.get(i);
            JourneyLeg next = legs.get(i + 1);

            if (current == null || next == null
                    || current.scheduledArrival() == null
                    || next.scheduledDeparture() == null) {
                continue;
            }

            if (next.scheduledDeparture()
                    .isBefore(current.scheduledArrival())) {
                return false;
            }
        }

        return true;
    }
}