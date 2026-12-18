package com.frostlink.journey.service;

import com.frostlink.connection.dto.ConnectionRequest;
import com.frostlink.connection.dto.ConnectionResponse;
import com.frostlink.connection.service.ConnectionService;

import com.frostlink.journey.dto.JourneyConnectionResponse;
import com.frostlink.journey.dto.JourneyRequest;
import com.frostlink.journey.dto.JourneyResponse;

import com.frostlink.journey.model.JourneyLeg;
import com.frostlink.journey.model.JourneyStatus;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class JourneyService {

    private final ConnectionService connectionService;

    public JourneyService(ConnectionService connectionService) {
        this.connectionService = connectionService;
    }

    public JourneyResponse analyzeJourney(JourneyRequest request) {

        List<JourneyLeg> legs = request.legs();

        List<JourneyConnectionResponse> connections =
                new ArrayList<>();

        List<String> affectedLegIds = new ArrayList<>();

        int safe = 0;
        int atRisk = 0;
        int missed = 0;
        int unreachable = 0;

        boolean disrupted = false;

        String firstDisruptionStation = null;

        for (int i = 0; i < legs.size() - 1; i++) {

            JourneyLeg current = legs.get(i);
            JourneyLeg next = legs.get(i + 1);

            if (disrupted) {

                unreachable++;

                affectedLegIds.add(next.legId());

                connections.add(
                        new JourneyConnectionResponse(
                                current.legId(),
                                next.legId(),
                                current.destination(),
                                false,
                                null,
                                "Unreachable due to an earlier missed connection."
                        )
                );

                continue;
            }

            ConnectionRequest connectionRequest =
                    new ConnectionRequest(
                            current.scheduledArrival(),
                            next.actualDeparture(),
                            current.delayMinutes(),
                            request.minimumTransferMinutes()
                    );

            ConnectionResponse result =
                    connectionService.analyzeConnection(
                            connectionRequest
                    );

            switch (result.connectionStatus()) {

                case SAFE -> safe++;

                case AT_RISK -> atRisk++;

                case MISSED -> {

                    missed++;

                    disrupted = true;

                    firstDisruptionStation =
                            current.destination();

                    affectedLegIds.add(next.legId());
                }
            }

            connections.add(
                    new JourneyConnectionResponse(
                            current.legId(),
                            next.legId(),
                            current.destination(),
                            true,
                            result,
                            result.explanation()
                    )
            );
        }

        JourneyStatus journeyStatus;

        if (disrupted) {
            journeyStatus = JourneyStatus.DISRUPTED;
        } else if (atRisk > 0) {
            journeyStatus = JourneyStatus.AT_RISK;
        } else {
            journeyStatus = JourneyStatus.SAFE;
        }

        return new JourneyResponse(
                legs.get(0).source(),
                legs.get(legs.size() - 1).destination(),
                legs.size(),
                legs.size() - 1,
                safe,
                atRisk,
                missed,
                unreachable,
                journeyStatus,
                disrupted,
                firstDisruptionStation,
                List.copyOf(affectedLegIds),
                List.copyOf(connections)
        );
    }
}