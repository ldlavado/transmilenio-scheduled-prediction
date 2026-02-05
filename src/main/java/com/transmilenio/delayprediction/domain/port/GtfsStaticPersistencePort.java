package com.transmilenio.delayprediction.domain.port;

import com.transmilenio.delayprediction.domain.model.AgencyData;
import com.transmilenio.delayprediction.domain.model.CalendarData;
import com.transmilenio.delayprediction.domain.model.CalendarDateData;
import com.transmilenio.delayprediction.domain.model.RouteData;
import com.transmilenio.delayprediction.domain.model.ShapeData;
import com.transmilenio.delayprediction.domain.model.StopData;
import com.transmilenio.delayprediction.domain.model.StopTimeData;
import com.transmilenio.delayprediction.domain.model.TripData;
import java.util.List;

public interface GtfsStaticPersistencePort {
    void saveAgencies(List<AgencyData> agencies);

    void saveRoutes(List<RouteData> routes);

    void saveStops(List<StopData> stops);

    void saveCalendars(List<CalendarData> calendars);

    void saveCalendarDates(List<CalendarDateData> calendarDates);

    void saveShapes(List<ShapeData> shapes);

    void saveTrips(List<TripData> trips);

    void saveStopTimes(List<StopTimeData> stopTimes);
}
