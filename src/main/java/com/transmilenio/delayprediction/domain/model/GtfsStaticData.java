package com.transmilenio.delayprediction.domain.model;

import java.util.List;

public record GtfsStaticData(
        List<AgencyData> agencies,
        List<RouteData> routes,
        List<StopData> stops,
        List<CalendarData> calendars,
        List<CalendarDateData> calendarDates,
        List<ShapeData> shapes,
        List<TripData> trips,
        List<StopTimeData> stopTimes
) {
}
