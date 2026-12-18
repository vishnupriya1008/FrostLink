package com.frostlink.recovery;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class RecoveryHttpTest {
    @Value("${local.server.port}")
    int port;

    @Autowired
    JsonMapper mapper;

    private HttpRequest.Builder endpoint(String path) {
        return HttpRequest.newBuilder(URI.create(
                "http://localhost:" + port + "/api/v1/recovery/" + path));
    }

    @Test
    void networkEndpointLoadsDemoSchedule() throws Exception {
        var request = endpoint("network").GET().build();
        var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), response.body());
        var json = mapper.readTree(response.body());
        assertEquals(6, json.get("totalStations").asInt());
        assertEquals(15, json.get("totalServices").asInt());
    }

    @Test
    void searchReturnsFiveAlternativesForDemoJourney() throws Exception {
        String body = """
                {"source":"Delhi","destination":"Mussoorie",
                 "passengerArrivalTime":"2026-12-19T09:30:00",
                 "budgetRupees":1000,"minimumTransferMinutes":20,"maxLegs":4}
                """;
        var request = endpoint("search").header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
        var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), response.body());
        var json = mapper.readTree(response.body());
        assertEquals(5, json.get("alternatives").size());
        assertEquals(80000L, json.get("fastestRoute").get("totalFarePaise").asLong());
        assertEquals(40000L, json.get("cheapestRoute").get("totalFarePaise").asLong());
    }
}
