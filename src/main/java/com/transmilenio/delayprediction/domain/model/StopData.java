package com.transmilenio.delayprediction.domain.model;

public record StopData(
        String stopId,
        String stopName,
        String stopDesc,
        double stopLat,
        double stopLon,
        String zoneId,
        String stopUrl,
        int locationType,
        String parentStation
) {
}
