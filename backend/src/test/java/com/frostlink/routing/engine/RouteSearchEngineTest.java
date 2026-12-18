package com.frostlink.routing.engine;

import com.frostlink.journey.model.TransportMode;
import com.frostlink.routing.graph.TransportGraph;
import com.frostlink.routing.model.RouteOption;
import com.frostlink.routing.model.TransportService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RouteSearchEngineTest {

    private RouteSearchEngine engine;

    private LocalDateTime passengerArrival;

    @BeforeEach
    void setUp() {

        engine = new RouteSearchEngine();

        passengerArrival =
                LocalDateTime.parse(
                        "2026-12-19T09:30:00"
                );
    }

    private TransportService service(
            String id,
            String source,
            String destination,
            String departure,
            String arrival,
            long farePaise) {

        return new TransportService(
                id,
                source,
                destination,
                id.startsWith("TR")
                        ? TransportMode.TRAIN
                        : TransportMode.BUS,
                LocalDateTime.parse(departure),
                LocalDateTime.parse(arrival),
                farePaise
        );
    }

    private List<RouteOption> search(
            List<TransportService> services,
            long budgetPaise,
            int transferMinutes,
            int maxLegs) {

        return engine.search(
                new TransportGraph(services),
                "Delhi",
                "Mussoorie",
                passengerArrival,
                budgetPaise,
                transferMinutes,
                maxLegs
        );
    }

    @Test
    @DisplayName("TC09 - Direct route should be returned")
    void shouldFindDirectRoute() {

        List<TransportService> services = List.of(

                service(
                        "BUS101", "Delhi", "Mussoorie",
                        "2026-12-19T10:00:00",
                        "2026-12-19T17:00:00",
                        80000L
                )
        );

        List<RouteOption> routes =
                search(services, 100000L, 20, 4);

        assertEquals(1, routes.size());

        RouteOption route = routes.get(0);

        assertEquals(80000L, route.totalFarePaise());

        assertEquals(
                new BigDecimal("800.00"),
                route.totalFareRupees()
        );

        assertEquals(1, route.totalLegs());

        assertEquals(0, route.totalTransfers());

        assertEquals(30, route.initialWaitingMinutes());

        assertEquals(420, route.travelDurationMinutes());

        assertEquals(450, route.totalJourneyMinutes());
    }

    @Test
    @DisplayName("TC10 - Multi-leg journey calculates correct fare")
    void shouldFindMultiLegRoute() {

        List<TransportService> services = List.of(

                service(
                        "TR101", "Delhi", "Dehradun",
                        "2026-12-19T10:00:00",
                        "2026-12-19T15:00:00",
                        60000L
                ),

                service(
                        "BUS102", "Dehradun", "Mussoorie",
                        "2026-12-19T15:30:00",
                        "2026-12-19T17:30:00",
                        20000L
                )
        );

        List<RouteOption> routes =
                search(services, 100000L, 20, 4);

        assertEquals(1, routes.size());

        RouteOption route = routes.get(0);

        assertEquals(80000L, route.totalFarePaise());

        assertEquals(2, route.totalLegs());

        assertEquals(1, route.totalTransfers());

        assertEquals(
                LocalDateTime.parse("2026-12-19T17:30:00"),
                route.arrivalTime()
        );
    }

    @Test
    @DisplayName("TC11 - Insufficient budget rejects route")
    void insufficientBudgetShouldReturnEmpty() {

        List<TransportService> services = List.of(

                service(
                        "BUS101", "Delhi", "Mussoorie",
                        "2026-12-19T10:00:00",
                        "2026-12-19T17:00:00",
                        80000L
                )
        );

        List<RouteOption> routes =
                search(services, 79999L, 20, 4);

        assertTrue(routes.isEmpty());
    }

    @Test
    @DisplayName("TC12 - Exact budget accepts route")
    void exactBudgetShouldBeAccepted() {

        List<TransportService> services = List.of(

                service(
                        "BUS101", "Delhi", "Mussoorie",
                        "2026-12-19T10:00:00",
                        "2026-12-19T17:00:00",
                        80000L
                )
        );

        List<RouteOption> routes =
                search(services, 80000L, 20, 4);

        assertEquals(1, routes.size());

        assertEquals(
                80000L,
                routes.get(0).totalFarePaise()
        );
    }

    @Test
    @DisplayName("TC13 - Missed departure is rejected")
    void shouldRejectMissedDeparture() {

        List<TransportService> services = List.of(

                service(
                        "BUS101", "Delhi", "Mussoorie",
                        "2026-12-19T09:49:00",
                        "2026-12-19T16:00:00",
                        50000L
                )
        );

        List<RouteOption> routes =
                search(services, 100000L, 20, 4);

        assertTrue(routes.isEmpty());
    }

    @Test
    @DisplayName("TC14 - Exact transfer time is accepted")
    void exactTransferTimeShouldBeAccepted() {

        List<TransportService> services = List.of(

                service(
                        "BUS101", "Delhi", "Mussoorie",
                        "2026-12-19T09:50:00",
                        "2026-12-19T16:00:00",
                        50000L
                )
        );

        List<RouteOption> routes =
                search(services, 100000L, 20, 4);

        assertEquals(1, routes.size());

        assertEquals(
                20,
                routes.get(0).initialWaitingMinutes()
        );
    }

    @Test
    @DisplayName("TC15 - Overnight recovery journey")
    void shouldHandleOvernightJourney() {

        List<TransportService> services = List.of(

                service(
                        "BUS101", "Delhi", "Mussoorie",
                        "2026-12-19T23:00:00",
                        "2026-12-20T05:00:00",
                        70000L
                )
        );

        List<RouteOption> routes =
                search(services, 100000L, 20, 4);

        assertEquals(1, routes.size());

        assertEquals(
                360,
                routes.get(0).travelDurationMinutes()
        );

        assertEquals(
                LocalDateTime.parse("2026-12-20T05:00:00"),
                routes.get(0).arrivalTime()
        );
    }

    @Test
    @DisplayName("TC16 - Maximum leg constraint")
    void shouldRespectMaximumLegs() {

        List<TransportService> services = List.of(

                service(
                        "TR101", "Delhi", "Dehradun",
                        "2026-12-19T10:00:00",
                        "2026-12-19T15:00:00",
                        60000L
                ),

                service(
                        "BUS102", "Dehradun", "Mussoorie",
                        "2026-12-19T15:30:00",
                        "2026-12-19T17:30:00",
                        20000L
                )
        );

        assertTrue(
                search(services, 100000L, 20, 1)
                        .isEmpty()
        );

        assertEquals(
                1,
                search(services, 100000L, 20, 2)
                        .size()
        );
    }

    @Test
    @DisplayName("TC17 - Disconnected destination")
    void disconnectedDestinationShouldReturnEmpty() {

        List<TransportService> services = List.of(

                service(
                        "TR101", "Delhi", "Haridwar",
                        "2026-12-19T10:00:00",
                        "2026-12-19T14:00:00",
                        30000L
                ),

                service(
                        "BUS102", "Dehradun", "Mussoorie",
                        "2026-12-19T15:00:00",
                        "2026-12-19T17:00:00",
                        20000L
                )
        );

        List<RouteOption> routes =
                search(services, 100000L, 20, 4);

        assertTrue(routes.isEmpty());
    }

    @Test
    @DisplayName("TC18 - Dominated routes are removed")
    void shouldRemoveDominatedRoutes() {

        List<TransportService> services = List.of(

                service(
                        "BUS101", "Delhi", "Mussoorie",
                        "2026-12-19T10:00:00",
                        "2026-12-19T18:00:00",
                        80000L
                ),

                service(
                        "BUS102", "Delhi", "Mussoorie",
                        "2026-12-19T10:30:00",
                        "2026-12-19T17:00:00",
                        60000L
                )
        );

        List<RouteOption> routes =
                search(services, 100000L, 20, 4);

        assertEquals(1, routes.size());

        assertEquals(
                "BUS102",
                routes.get(0)
                        .services()
                        .get(0)
                        .serviceId()
        );

        assertEquals(
                60000L,
                routes.get(0).totalFarePaise()
        );
    }

    @Test
    @DisplayName("TC19 - Cyclic graph does not add unnecessary loops")
    void shouldHandleCycles() {

        List<TransportService> services = List.of(

                service(
                        "TR101", "Delhi", "Dehradun",
                        "2026-12-19T10:00:00",
                        "2026-12-19T12:00:00",
                        20000L
                ),

                service(
                        "TR102", "Dehradun", "Delhi",
                        "2026-12-19T12:30:00",
                        "2026-12-19T14:00:00",
                        10000L
                ),

                service(
                        "BUS103", "Dehradun", "Mussoorie",
                        "2026-12-19T13:00:00",
                        "2026-12-19T15:00:00",
                        20000L
                )
        );

        List<RouteOption> routes =
                search(services, 100000L, 20, 10);

        assertEquals(1, routes.size());

        assertEquals(
                40000L,
                routes.get(0).totalFarePaise()
        );

        assertEquals(
                2,
                routes.get(0).totalLegs()
        );

        assertEquals(
                List.of("TR101", "BUS103"),
                routes.get(0)
                        .services()
                        .stream()
                        .map(TransportService::serviceId)
                        .toList()
        );
    }

    @Test
    @DisplayName("TC20 - Find four Pareto-optimal recovery routes")
    void shouldFindMultipleRecoveryAlternatives() {

        List<TransportService> services = List.of(

                service(
                        "BUS101", "Delhi", "Mussoorie",
                        "2026-12-19T10:00:00",
                        "2026-12-19T17:00:00",
                        120000L
                ),

                service(
                        "TR102", "Delhi", "Dehradun",
                        "2026-12-19T10:30:00",
                        "2026-12-19T15:00:00",
                        60000L
                ),

                service(
                        "BUS103", "Dehradun", "Mussoorie",
                        "2026-12-19T15:30:00",
                        "2026-12-19T17:30:00",
                        20000L
                ),

                service(
                        "TR104", "Delhi", "Haridwar",
                        "2026-12-19T11:00:00",
                        "2026-12-19T15:00:00",
                        35000L
                ),

                service(
                        "BUS105", "Haridwar", "Mussoorie",
                        "2026-12-19T15:45:00",
                        "2026-12-19T18:30:00",
                        25000L
                ),

                service(
                        "BUS106", "Delhi", "Mussoorie",
                        "2026-12-19T12:00:00",
                        "2026-12-19T20:00:00",
                        45000L
                ),

                service(
                        "TR107", "Delhi", "Meerut",
                        "2026-12-19T10:15:00",
                        "2026-12-19T12:00:00",
                        15000L
                ),

                service(
                        "BUS108", "Meerut", "Mussoorie",
                        "2026-12-19T12:30:00",
                        "2026-12-19T19:00:00",
                        40000L
                ),

                service(
                        "BUS109", "Delhi", "Mussoorie",
                        "2026-12-19T09:40:00",
                        "2026-12-19T16:00:00",
                        50000L
                )
        );

        List<RouteOption> routes =
                search(services, 100000L, 20, 4);

        assertEquals(4, routes.size());

        assertEquals(
                List.of(80000L, 60000L, 55000L, 45000L),
                routes.stream()
                        .map(RouteOption::totalFarePaise)
                        .toList()
        );

        assertEquals(
                List.of(
                        LocalDateTime.parse("2026-12-19T17:30:00"),
                        LocalDateTime.parse("2026-12-19T18:30:00"),
                        LocalDateTime.parse("2026-12-19T19:00:00"),
                        LocalDateTime.parse("2026-12-19T20:00:00")
                ),
                routes.stream()
                        .map(RouteOption::arrivalTime)
                        .toList()
        );

        assertEquals(
                List.of(1, 1, 1, 0),
                routes.stream()
                        .map(RouteOption::totalTransfers)
                        .toList()
        );

        assertTrue(
                routes.stream()
                        .allMatch(route ->
                                route.totalFarePaise() <= 100000L
                        )
        );

        assertTrue(
                routes.stream()
                        .flatMap(route ->
                                route.services().stream()
                        )
                        .noneMatch(service ->
                                service.serviceId().equals("BUS109")
                        )
        );
    }
}