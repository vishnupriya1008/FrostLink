package com.frostlink.journey.controller;

import com.frostlink.journey.dto.JourneyRequest;
import com.frostlink.journey.dto.JourneyResponse;
import com.frostlink.journey.service.JourneyService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/journeys")
public class JourneyController {

    private final JourneyService journeyService;

    public JourneyController(JourneyService journeyService) {
        this.journeyService = journeyService;
    }

    @PostMapping("/analyze")
    public ResponseEntity<JourneyResponse> analyzeJourney(
            @Valid @RequestBody JourneyRequest request) {

        return ResponseEntity.ok(
                journeyService.analyzeJourney(request)
        );
    }
}