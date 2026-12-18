package com.frostlink.connection.service;

import com.frostlink.connection.dto.ConnectionRequest;
import com.frostlink.connection.dto.ConnectionResponse;
import com.frostlink.connection.model.ConnectionStatus;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class ConnectionService {

    private static final int SAFE_MARGIN_MINUTES = 15;

    public ConnectionResponse analyzeConnection(
            ConnectionRequest request) {

        LocalDateTime actualArrival =
                request.scheduledArrival()
                        .plusMinutes(request.delayMinutes());

        LocalDateTime earliestReadyTime =
                actualArrival.plusMinutes(
                        request.minimumTransferMinutes());

        Duration availableTransfer =
                Duration.between(
                        actualArrival,
                        request.departureTime()
                );

        Duration effectiveMargin =
                Duration.between(
                        earliestReadyTime,
                        request.departureTime()
                );

        long availableTransferMinutes =
                Math.floorDiv(availableTransfer.getSeconds(), 60);

        long effectiveMarginMinutes =
                Math.floorDiv(effectiveMargin.getSeconds(), 60);

        ConnectionStatus status =
                determineStatus(effectiveMargin);

        boolean recoveryRequired =
                status == ConnectionStatus.MISSED;

        String explanation =
                generateExplanation(status, effectiveMarginMinutes);

        return new ConnectionResponse(
                request.scheduledArrival(),
                actualArrival,
                request.departureTime(),
                earliestReadyTime,
                availableTransferMinutes,
                effectiveMarginMinutes,
                status,
                recoveryRequired,
                explanation
        );
    }

    private ConnectionStatus determineStatus(Duration margin) {

        if (margin.isNegative()) {
            return ConnectionStatus.MISSED;
        }

        if (margin.compareTo(
                Duration.ofMinutes(SAFE_MARGIN_MINUTES)) < 0) {
            return ConnectionStatus.AT_RISK;
        }

        return ConnectionStatus.SAFE;
    }

    private String generateExplanation(
            ConnectionStatus status,
            long margin) {

        return switch (status) {

            case SAFE ->
                    "You have " + margin
                    + " minutes remaining after transfer.";

            case AT_RISK ->
                    "You have only " + margin
                    + " complete minutes remaining after transfer. "
                    + "Consider a backup connection.";

            case MISSED ->
                    "You need approximately " + Math.abs(margin)
                    + " additional minutes to make this connection. "
                    + "An alternative route is required.";
        };
    }
}