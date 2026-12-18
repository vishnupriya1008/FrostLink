package com.frostlink.routing.engine;

import com.frostlink.journey.model.TransportMode;
import com.frostlink.routing.model.RouteState;
import com.frostlink.routing.model.TransportService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ParetoDominanceTest {

    private RouteState createState(
            String destination,
            int arrivalHour,
            long farePaise) {

        LocalDateTime departure =
                LocalDateTime.of(
                        2026, 12, 19, 10, 0
                );

        LocalDateTime arrival =
                LocalDateTime.of(
                        2026, 12, 19, arrivalHour, 0
                );

        TransportService service =
                new TransportService(
                        "TEST-" + arrivalHour + "-" + farePaise,
                        "Delhi",
                        destination,
                        TransportMode.TRAIN,
                        departure,
                        arrival,
                        farePaise
                );

        return new RouteState(
                destination,
                arrival,
                farePaise,
                List.of(service)
        );
    }

    @Test
    @DisplayName("TC05 - Earlier and cheaper state dominates")
    void superiorStateShouldDominate() {

        RouteState first =
                createState("Dehradun", 14, 50000L);

        RouteState second =
                createState("Dehradun", 15, 70000L);

        assertTrue(
                ParetoDominance.dominates(first, second)
        );

        assertFalse(
                ParetoDominance.dominates(second, first)
        );
    }

    @Test
    @DisplayName("TC06 - Faster but expensive states coexist")
    void tradeOffStatesShouldNotDominate() {

        RouteState first =
                createState("Dehradun", 14, 90000L);

        RouteState second =
                createState("Dehradun", 15, 50000L);

        assertFalse(
                ParetoDominance.dominates(first, second)
        );

        assertFalse(
                ParetoDominance.dominates(second, first)
        );
    }

    @Test
    @DisplayName("TC07 - Equivalent states are detected")
    void equivalentStatesShouldBeDetected() {

        RouteState first =
                createState("Dehradun", 14, 50000L);

        RouteState second =
                createState("Dehradun", 14, 50000L);

        assertTrue(
                ParetoDominance.equivalent(first, second)
        );

        assertFalse(
                ParetoDominance.dominates(first, second)
        );

        assertFalse(
                ParetoDominance.dominates(second, first)
        );
    }

    @Test
    @DisplayName("TC08 - Different stations cannot dominate")
    void differentStationsShouldNotDominate() {

        RouteState first =
                createState("Dehradun", 14, 50000L);

        RouteState second =
                createState("Haridwar", 15, 70000L);

        assertFalse(
                ParetoDominance.dominates(first, second)
        );

        assertFalse(
                ParetoDominance.dominates(second, first)
        );

        assertFalse(
                ParetoDominance.equivalent(first, second)
        );
    }
}