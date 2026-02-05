package com.transmilenio.delayprediction.domain.model;

public record TripData(
        String tripId,
        String routeId,
        String serviceId,
        String tripHeadsign,
        Integer directionId,
        String blockId,
        String shapeId
) {
}
