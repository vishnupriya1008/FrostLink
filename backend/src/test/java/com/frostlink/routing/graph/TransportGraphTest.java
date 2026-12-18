package com.frostlink.routing.graph;

import com.frostlink.journey.model.TransportMode;
import com.frostlink.routing.model.TransportService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TransportGraphTest {

    private TransportGraph graph;

    private TransportService service1;
    private TransportService service2;

    @BeforeEach
    void setUp() {

        service1 = new TransportService(
                "TR101",
                "Delhi",
                "Dehradun",
                TransportMode.TRAIN,
                LocalDateTime.parse("2026-12-19T10:00:00"),
                LocalDateTime.parse("2026-12-19T15:00:00"),
                60000L
        );

        service2 = new TransportService(
                "BUS101",
                "Dehradun",
                "Mussoorie",
                TransportMode.BUS,
                LocalDateTime.parse("2026-12-19T15:30:00"),
                LocalDateTime.parse("2026-12-19T17:30:00"),
                20000L
        );

        graph = new TransportGraph(
                List.of(service1, service2)
        );
    }

    @Test
    @DisplayName("TC01 - Graph construction")
    void shouldConstructGraphCorrectly() {

        assertEquals(3, graph.stationCount());

        assertEquals(2, graph.serviceCount());

        assertTrue(graph.containsStation("Delhi"));

        assertTrue(graph.containsStation("Dehradun"));

        assertTrue(graph.containsStation("Mussoorie"));

        assertEquals(
                1,
                graph.getOutgoingServices("Delhi").size()
        );

        assertTrue(
                graph.getOutgoingServices("Mussoorie").isEmpty()
        );
    }

    @Test
    @DisplayName("TC02 - Case-insensitive station lookup")
    void shouldNormalizeStationNames() {

        assertEquals(
                graph.getOutgoingServices("Delhi"),
                graph.getOutgoingServices("DELHI")
        );

        assertEquals(
                graph.getOutgoingServices("Delhi"),
                graph.getOutgoingServices("  delhi  ")
        );

        assertTrue(graph.containsStation("DEHRADUN"));
    }

    @Test
    @DisplayName("TC03 - Unknown station returns empty list")
    void unknownStationShouldReturnEmptyList() {

        assertFalse(graph.containsStation("Mumbai"));

        assertTrue(
                graph.getOutgoingServices("Mumbai").isEmpty()
        );
    }

    @Test
    @DisplayName("TC04 - Duplicate service IDs are rejected")
    void duplicateServiceIdShouldBeRejected() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> new TransportGraph(
                                List.of(service1, service1)
                        )
                );

        assertTrue(
                exception.getMessage()
                        .contains("Duplicate service ID")
        );
    }
}