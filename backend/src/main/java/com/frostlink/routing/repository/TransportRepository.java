package com.frostlink.routing.repository;

import com.frostlink.routing.graph.TransportGraph;
import com.frostlink.routing.model.TransportService;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.List;

@Repository
public class TransportRepository {
    private final List<TransportService> services;
    private final TransportGraph graph;

    public TransportRepository(JsonMapper mapper) throws IOException {
        var resource = new ClassPathResource("data/transport-services.json");
        try (var input = resource.getInputStream()) {
            TransportService[] rows = mapper.readValue(input, TransportService[].class);
            if (rows == null || rows.length == 0) {
                throw new IllegalStateException("The transportation dataset is empty");
            }
            services = List.of(rows);
            graph = new TransportGraph(services);
        }
    }

    public TransportGraph getGraph() { return graph; }
    public List<TransportService> findAll() { return services; }
    public int getServiceCount() { return services.size(); }
    public int getStationCount() { return graph.stationCount(); }
}
