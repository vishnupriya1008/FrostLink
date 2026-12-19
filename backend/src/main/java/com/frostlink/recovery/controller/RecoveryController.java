package com.frostlink.recovery.controller;

import com.frostlink.recovery.dto.RecoveryRequest;
import com.frostlink.recovery.dto.RecoveryResponse;
import com.frostlink.recovery.service.RecoveryService;
import com.frostlink.routing.repository.TransportRepository;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/recovery")
public class RecoveryController {
    private final RecoveryService service;
    private final TransportRepository repository;

    public RecoveryController(RecoveryService service, TransportRepository repository) {
        this.service = service;
        this.repository = repository;
    }

    @GetMapping("/network")
public Map<String, Object> networkSummary() {

    return Map.of(
            "totalStations", repository.getStationCount(),
            "totalServices", repository.getServiceCount(),
            "dataSource", RecoveryService.DATA_SOURCE,
            "storageSource", repository.getStorageSource(),
            "currency", "INR",
            "timezone", "Asia/Kolkata"
    );
}

    @PostMapping("/search")
    public RecoveryResponse searchRoutes(@Valid @RequestBody RecoveryRequest request) {
        return service.recoverJourney(request);
    }
}
