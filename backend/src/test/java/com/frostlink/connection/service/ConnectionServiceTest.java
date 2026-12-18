package com.frostlink.connection.service;

import com.frostlink.connection.dto.ConnectionRequest;
import com.frostlink.connection.dto.ConnectionResponse;
import com.frostlink.connection.model.ConnectionStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ConnectionServiceTest {

    private ConnectionService connectionService;

    @BeforeEach
    void setUp() {
        connectionService = new ConnectionService();
    }

    private ConnectionResponse analyze(
            String arrival,
            String departure,
            int delay,
            int transfer) {

        ConnectionRequest request = new ConnectionRequest(
                LocalDateTime.parse(arrival),
                LocalDateTime.parse(departure),
                delay,
                transfer
        );

        return connectionService.analyzeConnection(request);
    }

    @Test
    @DisplayName("TC01 - Normal connection should be safe")
    void normalConnectionShouldBeSafe() {

        ConnectionResponse response = analyze(
                "2026-12-19T08:00:00",
                "2026-12-19T09:00:00",
                0,
                10
        );

        assertEquals(ConnectionStatus.SAFE,
                response.connectionStatus());

        assertEquals(50, response.effectiveMarginMinutes());

        assertFalse(response.recoveryRequired());
    }

    @Test
    @DisplayName("TC02 - Exactly 15 minutes should be safe")
    void exactlyFifteenMinutesShouldBeSafe() {

        ConnectionResponse response = analyze(
                "2026-12-19T08:00:00",
                "2026-12-19T09:00:00",
                35,
                10
        );

        assertEquals(ConnectionStatus.SAFE,
                response.connectionStatus());

        assertEquals(15, response.effectiveMarginMinutes());
    }

    @Test
    @DisplayName("TC03 - Exactly 14 minutes should be at risk")
    void fourteenMinutesShouldBeAtRisk() {

        ConnectionResponse response = analyze(
                "2026-12-19T08:00:00",
                "2026-12-19T09:00:00",
                36,
                10
        );

        assertEquals(ConnectionStatus.AT_RISK,
                response.connectionStatus());

        assertEquals(14, response.effectiveMarginMinutes());
    }

    @Test
    @DisplayName("TC04 - Five minutes should be at risk")
    void fiveMinutesShouldBeAtRisk() {

        ConnectionResponse response = analyze(
                "2026-12-19T08:00:00",
                "2026-12-19T09:00:00",
                45,
                10
        );

        assertEquals(ConnectionStatus.AT_RISK,
                response.connectionStatus());

        assertEquals(5, response.effectiveMarginMinutes());

        assertFalse(response.recoveryRequired());
    }

    @Test
    @DisplayName("TC05 - Zero margin should be at risk")
    void zeroMarginShouldBeAtRisk() {

        ConnectionResponse response = analyze(
                "2026-12-19T08:00:00",
                "2026-12-19T09:00:00",
                50,
                10
        );

        assertEquals(ConnectionStatus.AT_RISK,
                response.connectionStatus());

        assertEquals(0, response.effectiveMarginMinutes());

        assertFalse(response.recoveryRequired());
    }

    @Test
    @DisplayName("TC06 - Missed by one minute")
    void missedByOneMinute() {

        ConnectionResponse response = analyze(
                "2026-12-19T08:00:00",
                "2026-12-19T09:00:00",
                51,
                10
        );

        assertEquals(ConnectionStatus.MISSED,
                response.connectionStatus());

        assertEquals(-1, response.effectiveMarginMinutes());

        assertTrue(response.recoveryRequired());
    }

    @Test
    @DisplayName("TC07 - Severe delay requires recovery")
    void severeDelayRequiresRecovery() {

        ConnectionResponse response = analyze(
                "2026-12-19T08:00:00",
                "2026-12-19T09:00:00",
                90,
                30
        );

        assertEquals(ConnectionStatus.MISSED,
                response.connectionStatus());

        assertEquals(-60, response.effectiveMarginMinutes());

        assertEquals(-30, response.availableTransferMinutes());

        assertTrue(response.recoveryRequired());
    }

    @Test
    @DisplayName("TC08 - Midnight transition")
    void midnightTransitionShouldWork() {

        ConnectionResponse response = analyze(
                "2026-12-19T23:50:00",
                "2026-12-20T00:30:00",
                5,
                10
        );

        assertEquals(ConnectionStatus.SAFE,
                response.connectionStatus());

        assertEquals(25, response.effectiveMarginMinutes());

        assertEquals(
                LocalDateTime.parse("2026-12-20T00:05:00"),
                response.earliestReadyTime()
        );
    }

    @Test
    @DisplayName("TC09 - Year transition")
    void yearTransitionShouldWork() {

        ConnectionResponse response = analyze(
                "2026-12-31T23:30:00",
                "2027-01-01T00:30:00",
                10,
                20
        );

        assertEquals(ConnectionStatus.SAFE,
                response.connectionStatus());

        assertEquals(30, response.effectiveMarginMinutes());

        assertEquals(
                LocalDateTime.parse("2027-01-01T00:00:00"),
                response.earliestReadyTime()
        );
    }

    @Test
    @DisplayName("TC10 - Zero transfer time")
    void zeroTransferTimeShouldWork() {

        ConnectionResponse response = analyze(
                "2026-12-19T08:00:00",
                "2026-12-19T09:00:00",
                0,
                0
        );

        assertEquals(ConnectionStatus.SAFE,
                response.connectionStatus());

        assertEquals(60, response.effectiveMarginMinutes());
    }

    @Test
    @DisplayName("TC11 - One second late should be missed")
    void oneSecondLateShouldBeMissed() {

        ConnectionResponse response = analyze(
                "2026-12-19T08:00:01",
                "2026-12-19T09:00:00",
                50,
                10
        );

        assertEquals(ConnectionStatus.MISSED,
                response.connectionStatus());

        assertEquals(-1, response.effectiveMarginMinutes());

        assertTrue(response.recoveryRequired());
    }

    @Test
    @DisplayName("TC12 - Recovery flag matches connection status")
    void recoveryFlagShouldMatchStatus() {

        for (int delay = 0; delay <= 180; delay++) {

            ConnectionResponse response = analyze(
                    "2026-12-19T08:00:00",
                    "2026-12-19T09:00:00",
                    delay,
                    10
            );

            assertEquals(
                    response.connectionStatus()
                            == ConnectionStatus.MISSED,
                    response.recoveryRequired(),
                    "Recovery flag mismatch for delay " + delay
            );

            assertEquals(
                    50L - delay,
                    response.effectiveMarginMinutes()
            );

            assertNotNull(response.explanation());

            assertFalse(response.explanation().isBlank());
        }
    }
}