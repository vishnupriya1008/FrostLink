package com.frostlink.routing.repository;

import com.frostlink.journey.service.JourneyService;
import com.frostlink.plan.PlanRequest;
import com.frostlink.plan.PlanResponse;
import com.frostlink.plan.PlanService;
import com.frostlink.recovery.service.RecoveryService;
import com.frostlink.routing.engine.RouteSearchEngine;
import com.frostlink.routing.model.TransportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import software.amazon.awssdk.core.exception.SdkClientException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = "frostlink.dynamodb.enabled=false")
class TransportRepositoryFallbackTest {
    @Autowired JsonMapper mapper;
    @Autowired JourneyService journeys;
    @Autowired RouteSearchEngine engine;
    @Autowired TransportRepository local;

    // JUnit creates a fresh reader for each test. No real AWS calls are needed.
    private final DynamoDbTimetableReader reader = mock(DynamoDbTimetableReader.class);

    private TransportRepository start(boolean enabled) throws IOException {
        return new TransportRepository(mapper, reader, enabled);
    }

    private TransportRepository fallback() throws IOException {
        var repository = start(true);
        assertEquals("LOCAL_JSON_FALLBACK", repository.getStorageSource());
        assertEquals(15, repository.getServiceCount());
        assertEquals(6, repository.getStationCount());
        assertEquals(local.findAll(), repository.findAll());
        return repository;
    }

    @Test
    void disabledModeNeverContactsCloud() throws IOException {
        var repository = start(false);
        assertEquals("LOCAL_JSON", repository.getStorageSource());
        assertEquals(15, repository.getServiceCount());
        verifyNoInteractions(reader);
    }

    @Test
    void validCloudDataWinsAndIsReadOnlyOnce() throws IOException {
        // One service deliberately distinguishes this snapshot from the local 15.
        var service = local.findAll().get(0);
        when(reader.load()).thenReturn(new TransportService[]{service});
        var repository = start(true);
        assertEquals("AMAZON_DYNAMODB", repository.getStorageSource());
        assertEquals(List.of(service), repository.findAll());
        assertEquals(2, repository.getStationCount());
        assertSame(repository.getGraph(), repository.getGraph());
        verify(reader, times(1)).load();
    }

    @Test
    void missingTimetableUsesLocalData() throws IOException {
        when(reader.load()).thenThrow(new IllegalStateException("Timetable does not exist"));
        fallback();
        verify(reader).load();
    }

    @Test
    void sdkFailureUsesLocalData() throws IOException {
        when(reader.load()).thenThrow(SdkClientException.create("Simulated transport failure"));
        fallback();
    }

    @Test
    void inconsistentServiceCountUsesLocalData() throws IOException {
        // The real reader validates the metadata before returning rows.
        when(reader.load()).thenThrow(new IllegalStateException("Timetable service count mismatch"));
        fallback();
    }

    @Test
    void emptySnapshotUsesLocalData() throws IOException {
        when(reader.load()).thenReturn(new TransportService[0]);
        fallback();
    }

    @Test
    void nullEntryRejectsEntireSnapshot() throws IOException {
        when(reader.load()).thenReturn(new TransportService[]{local.findAll().get(0), null});
        fallback();
    }

    @Test
    void duplicateServiceIdsRejectEntireSnapshot() throws IOException {
        var service = local.findAll().get(0);
        when(reader.load()).thenReturn(new TransportService[]{service, service});
        fallback();
    }

    @Test void onTime() throws IOException {
        comparePlans(0, 0, 1000, PlanResponse.Action.CONTINUE, 0);
    }

    @Test void tightTransfer() throws IOException {
        comparePlans(35, 0, 1000, PlanResponse.Action.MONITOR, 0);
    }

    @Test void delhiFog() throws IOException {
        comparePlans(90, 0, 1000, PlanResponse.Action.RECOVER, 5);
    }

    @Test void haridwarDelay() throws IOException {
        comparePlans(0, 60, 1000, PlanResponse.Action.RECOVER, 1);
    }

    @Test void lowBudget() throws IOException {
        comparePlans(90, 0, 300, PlanResponse.Action.NO_ROUTE, 0);
    }

    private void comparePlans(int first, int second, int budget,
                              PlanResponse.Action action, int routeCount) throws IOException {
        when(reader.load()).thenReturn(local.findAll().toArray(TransportService[]::new))
                .thenThrow(new IllegalStateException("Missing timetable"));
        var cloud = start(true);
        assertEquals("AMAZON_DYNAMODB", cloud.getStorageSource());
        var backup = fallback();

        var request = scenario(first, second, budget);
        var expected = plan(cloud, request);
        var actual = plan(backup, scenario(first, second, budget));
        assertEquals(action, expected.action());
        assertEquals(action, actual.action());
        assertEquals(mapper.writeValueAsString(expected.journey()), mapper.writeValueAsString(actual.journey()));
        if (action == PlanResponse.Action.CONTINUE || action == PlanResponse.Action.MONITOR) {
            assertNull(expected.recovery());
            assertNull(actual.recovery());
        } else {
            var a = expected.recovery();
            var b = actual.recovery();
            assertNotNull(a);
            assertNotNull(b);
            assertEquals(routeCount, a.alternatives().size());
            assertEquals(routeCount, b.alternatives().size());
            // Search durations vary, so compare the decisions and complete routes.
            assertEquals(mapper.writeValueAsString(a.alternatives()), mapper.writeValueAsString(b.alternatives()));
            assertEquals(a.potentialSavingsRupees(), b.potentialSavingsRupees());
            if (first == 90 && budget == 1000) {
                assertEquals(80000L, b.fastestRoute().totalFarePaise());
                assertEquals(40000L, b.cheapestRoute().totalFarePaise());
            }
        }
        verify(reader, times(2)).load();
    }

    private PlanResponse plan(TransportRepository repository, PlanRequest request) {
        var recovery = new RecoveryService(repository, engine);
        return new PlanService(journeys, recovery).plan(request);
    }

    @SuppressWarnings("unchecked")
    private PlanRequest scenario(int first, int second, int budget) throws IOException {
        try (var input = new ClassPathResource("plan-demo.json").getInputStream()) {
            Map<?, ?> body = mapper.readValue(input, Map.class);
            var journey = (Map<?, ?>) body.get("journey");
            var legs = (List<Map<String, Object>>) journey.get("legs");
            legs.get(0).put("delayMinutes", first);
            legs.get(1).put("delayMinutes", second);
            return mapper.convertValue(Map.of("journey", journey,
                    "budgetRupees", budget, "maxLegs", 4), PlanRequest.class);
        }
    }
}
