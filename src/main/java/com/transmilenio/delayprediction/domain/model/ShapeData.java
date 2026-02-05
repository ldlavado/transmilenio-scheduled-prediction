package com.transmilenio.delayprediction.domain.model;

public record ShapeData(
        String id,
        String shapeId,
        double shapePtLat,
        double shapePtLon,
        int shapePtSequence
) {
}
