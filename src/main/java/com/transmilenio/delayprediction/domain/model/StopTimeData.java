package com.transmilenio.delayprediction.domain.model;

import java.time.LocalTime;

public record StopTimeData(
        String id,
        String tripId,
        LocalTime arrivalTime,
        LocalTime departureTime,
        String stopId,
        int stopSequence,
        int pickupType,
        int dropOffType,
        int timepoint
) {
}
