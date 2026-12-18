package com.frostlink.plan;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.net.URI;
import java.net.http.*;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PlanHttpTest {
    @Value("${local.server.port}")
    int port;

    @Autowired
    JsonMapper mapper;

    private JsonNode runPlan(int firstDelay, int secondDelay, int budget, int expected) throws Exception {
        try (var stream = new ClassPathResource("plan-demo.json").getInputStream()) {
            Map<?, ?> body = mapper.readValue(stream, Map.class);
            var journey = (Map<?, ?>) body.get("journey");
            var legs = (java.util.List<?>) journey.get("legs");
            setDelay(legs.get(0), firstDelay);
            setDelay(legs.get(1), secondDelay);
            String json = mapper.writeValueAsString(Map.of(
                    "journey", journey, "budgetRupees", budget, "maxLegs", 4));
            var request = HttpRequest.newBuilder(URI.create(
                    "http://localhost:" + port + "/api/v1/journeys/plan"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json)).build();
            var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(expected, response.statusCode(), response.body());
            return mapper.readTree(response.body());
        }
    }

    @SuppressWarnings("unchecked")
    private void setDelay(Object leg, int delay) {
        ((Map<String,Object>) leg).put("delayMinutes", delay);
    }

    @Test void safeJourneyContinues() throws Exception {
        assertEquals("CONTINUE", runPlan(0,0,1000,200).get("action").asString());
    }

    @Test void tightTransferTriggersMonitoring() throws Exception {
        assertEquals("MONITOR", runPlan(35,0,1000,200).get("action").asString());
    }

    @Test void delhiRecoveryUsesTransferAllowanceOnce() throws Exception {
        var result = runPlan(90,0,1000,200);
        assertEquals("RECOVER", result.get("action").asString());
        var options = result.get("recovery");
        assertEquals("Delhi", options.get("source").asString());
        assertEquals(5, options.get("alternatives").size());
        assertEquals(60, options.get("fastestRoute").get("initialWaitingMinutes").asInt());
    }

    @Test void secondMissStartsAtHaridwar() throws Exception {
        var result = runPlan(0,60,1000,200);
        assertEquals("Haridwar", result.get("recovery").get("source").asString());
        assertEquals(25000, result.get("recovery").get("fastestRoute").get("totalFarePaise").asInt());
    }

    @Test void unaffordableJourneyReturnsNoRoute() throws Exception {
        assertEquals("NO_ROUTE", runPlan(90,0,300,200).get("action").asString());
    }

    @Test void nestedValidationRejectsNegativeDelays() throws Exception {
        runPlan(-1,0,1000,400);
    }
}
