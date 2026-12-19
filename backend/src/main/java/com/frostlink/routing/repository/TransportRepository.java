package com.frostlink.routing.repository;

import com.frostlink.routing.graph.TransportGraph;
import com.frostlink.routing.model.TransportService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Repository;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Repository
public class TransportRepository {

    private static final Logger log =
            LoggerFactory.getLogger(TransportRepository.class);

    private final List<TransportService> services;
    private final TransportGraph graph;
    private final String storageSource;

    public TransportRepository(
            JsonMapper mapper,
            DynamoDbTimetableReader cloudReader,

            @Value("${frostlink.dynamodb.enabled:false}")
            boolean cloudEnabled

    ) throws IOException {

        LoadedNetwork network = null;
        String source = "LOCAL_JSON";

        if (cloudEnabled) {

            try {

                network = buildNetwork(cloudReader.load());

                source = "AMAZON_DYNAMODB";

                log.info("Cloud timetable loaded successfully");

            } catch (RuntimeException exception) {

                log.warn(
                        "Cloud timetable unavailable ({}). "
                                + "Loading local timetable.",
                        exception.getClass().getSimpleName()
                );

                source = "LOCAL_JSON_FALLBACK";
            }
        }

        if (network == null) {

            var resource = new ClassPathResource(
                    "data/transport-services.json"
            );

            try (var input = resource.getInputStream()) {

                TransportService[] rows = mapper.readValue(
                        input,
                        TransportService[].class
                );

                network = buildNetwork(rows);
            }
        }

        this.services = network.services();
        this.graph = network.graph();
        this.storageSource = source;

        log.info(
                "FrostLink network ready. Source={}, Services={}, Stations={}",
                storageSource,
                services.size(),
                graph.stationCount()
        );
    }

    private static LoadedNetwork buildNetwork(
            TransportService[] rows
    ) {

        if (rows == null || rows.length == 0) {
            throw new IllegalStateException(
                    "The transportation dataset is empty"
            );
        }

        Set<String> serviceIds = new HashSet<>();

        for (TransportService service : rows) {

            if (service == null
                    || !serviceIds.add(service.serviceId())) {

                throw new IllegalStateException(
                        "Invalid or duplicate transport service"
                );
            }
        }

        List<TransportService> services = List.of(rows);

        return new LoadedNetwork(
                services,
                new TransportGraph(services)
        );
    }

    private record LoadedNetwork(
            List<TransportService> services,
            TransportGraph graph
    ) {
    }

    public TransportGraph getGraph() {
        return graph;
    }

    public List<TransportService> findAll() {
        return services;
    }

    public int getServiceCount() {
        return services.size();
    }

    public int getStationCount() {
        return graph.stationCount();
    }

    public String getStorageSource() {
        return storageSource;
    }
}