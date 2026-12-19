package com.frostlink.routing.repository;

import com.frostlink.routing.model.TransportService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.Map;

@Component
public class DynamoDbTimetableReader {

    private final JsonMapper mapper;
    private final String region;
    private final String tableName;
    private final String timetableId;

    public DynamoDbTimetableReader(
            JsonMapper mapper,

            @Value("${frostlink.dynamodb.region}")
            String region,

            @Value("${frostlink.dynamodb.table}")
            String tableName,

            @Value("${frostlink.dynamodb.timetable-id}")
            String timetableId
    ) {
        this.mapper = mapper;
        this.region = region;
        this.tableName = tableName;
        this.timetableId = timetableId;
    }

    public TransportService[] load() {

        try (DynamoDbClient client = DynamoDbClient.builder()
                .region(Region.of(region))
                .overrideConfiguration(config -> config
                        .apiCallTimeout(Duration.ofSeconds(10))
                        .apiCallAttemptTimeout(Duration.ofSeconds(4)))
                .build()) {

            Map<String, AttributeValue> key = Map.of(
                    "id",
                    AttributeValue.fromS(timetableId)
            );

            var response = client.getItem(request -> request
                    .tableName(tableName)
                    .key(key)
                    .consistentRead(true)
            );

            var item = response.item();

            if (item.isEmpty()) {
                throw new IllegalStateException(
                        "Timetable does not exist"
                );
            }

            AttributeValue timetable = item.get("timetable");
            AttributeValue count = item.get("serviceCount");

            if (timetable == null
                    || timetable.s() == null
                    || timetable.s().isBlank()) {

                throw new IllegalStateException(
                        "Missing or empty timetable"
                );
            }

            if (count == null || count.n() == null) {
                throw new IllegalStateException(
                        "Missing service count"
                );
            }

            TransportService[] services = mapper.readValue(
                    timetable.s(),
                    TransportService[].class
            );

            int expectedCount = Integer.parseInt(count.n());

            if (services == null
                    || services.length == 0
                    || services.length != expectedCount) {

                throw new IllegalStateException(
                        "Timetable service count mismatch"
                );
            }

            return services;
        }
    }
}