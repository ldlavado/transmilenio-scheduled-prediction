package com.transmilenio.delayprediction.domain.model;

public record RouteData(
        String routeId,
        String agencyId,
        String routeShortName,
        String routeLongName,
        String routeDesc,
        int routeType,
        String routeColor,
        String routeTextColor
) {
}
