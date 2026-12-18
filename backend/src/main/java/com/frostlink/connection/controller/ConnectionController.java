package com.frostlink.connection.controller;

import com.frostlink.connection.dto.ConnectionRequest;
import com.frostlink.connection.dto.ConnectionResponse;
import com.frostlink.connection.service.ConnectionService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/connections")
public class ConnectionController {

    private final ConnectionService connectionService;

    public ConnectionController(
            ConnectionService connectionService) {

        this.connectionService = connectionService;
    }

    @PostMapping("/analyze")
    public ResponseEntity<ConnectionResponse> analyzeConnection(
            @Valid @RequestBody ConnectionRequest request) {

        ConnectionResponse response =
                connectionService.analyzeConnection(request);

        return ResponseEntity.ok(response);
    }
}