package com.frostlink.routing.engine;

import com.frostlink.routing.graph.TransportGraph;
import com.frostlink.routing.model.RouteState;

public final class ParetoDominance {

    private ParetoDominance() {
    }

    public static boolean dominates(
            RouteState first,
            RouteState second) {

        if (!sameStation(first, second)) {
            return false;
        }

        boolean noLater =
                !first.arrivalTime()
                        .isAfter(second.arrivalTime());

        boolean noMoreExpensive =
                first.totalFarePaise()
                        <= second.totalFarePaise();

        boolean noMoreLegs =
                first.legCount()
                        <= second.legCount();

        boolean strictlyBetter =

                first.arrivalTime()
                        .isBefore(second.arrivalTime())

                || first.totalFarePaise()
                        < second.totalFarePaise()

                || first.legCount()
                        < second.legCount();

        return noLater
                && noMoreExpensive
                && noMoreLegs
                && strictlyBetter;
    }

    public static boolean equivalent(
            RouteState first,
            RouteState second) {

        return sameStation(first, second)

                && first.arrivalTime()
                        .equals(second.arrivalTime())

                && first.totalFarePaise()
                        == second.totalFarePaise()

                && first.legCount()
                        == second.legCount();
    }

    private static boolean sameStation(
            RouteState first,
            RouteState second) {

        return TransportGraph.normalize(first.station())
                .equals(
                        TransportGraph.normalize(
                                second.station()
                        )
                );
    }
}