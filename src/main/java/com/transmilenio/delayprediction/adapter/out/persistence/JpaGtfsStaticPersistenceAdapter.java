package com.transmilenio.delayprediction.adapter.out.persistence;

import com.transmilenio.delayprediction.domain.model.AgencyData;
import com.transmilenio.delayprediction.domain.model.CalendarData;
import com.transmilenio.delayprediction.domain.model.CalendarDateData;
import com.transmilenio.delayprediction.domain.model.RouteData;
import com.transmilenio.delayprediction.domain.model.ShapeData;
import com.transmilenio.delayprediction.domain.model.StopData;
import com.transmilenio.delayprediction.domain.model.StopTimeData;
import com.transmilenio.delayprediction.domain.model.TripData;
import com.transmilenio.delayprediction.domain.port.GtfsStaticPersistencePort;
import com.transmilenio.delayprediction.entity.Agency;
import com.transmilenio.delayprediction.entity.Calendar;
import com.transmilenio.delayprediction.entity.CalendarDate;
import com.transmilenio.delayprediction.entity.Route;
import com.transmilenio.delayprediction.entity.Shape;
import com.transmilenio.delayprediction.entity.Stop;
import com.transmilenio.delayprediction.entity.StopTime;
import com.transmilenio.delayprediction.entity.Trip;
import com.transmilenio.delayprediction.repository.AgencyRepository;
import com.transmilenio.delayprediction.repository.CalendarDateRepository;
import com.transmilenio.delayprediction.repository.CalendarRepository;
import com.transmilenio.delayprediction.repository.RouteRepository;
import com.transmilenio.delayprediction.repository.ShapeRepository;
import com.transmilenio.delayprediction.repository.StopRepository;
import com.transmilenio.delayprediction.repository.StopTimeRepository;
import com.transmilenio.delayprediction.repository.TripRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class JpaGtfsStaticPersistenceAdapter implements GtfsStaticPersistencePort {
    private static final Logger logger = LoggerFactory.getLogger(JpaGtfsStaticPersistenceAdapter.class);
    private static final int DEFAULT_BATCH_SIZE = 1000;

    private final AgencyRepository agencyRepository;
    private final CalendarRepository calendarRepository;
    private final CalendarDateRepository calendarDateRepository;
    private final RouteRepository routeRepository;
    private final ShapeRepository shapeRepository;
    private final StopRepository stopRepository;
    private final StopTimeRepository stopTimeRepository;
    private final TripRepository tripRepository;

    public JpaGtfsStaticPersistenceAdapter(AgencyRepository agencyRepository,
                                           CalendarRepository calendarRepository,
                                           CalendarDateRepository calendarDateRepository,
                                           RouteRepository routeRepository,
                                           ShapeRepository shapeRepository,
                                           StopRepository stopRepository,
                                           StopTimeRepository stopTimeRepository,
                                           TripRepository tripRepository) {
        this.agencyRepository = agencyRepository;
        this.calendarRepository = calendarRepository;
        this.calendarDateRepository = calendarDateRepository;
        this.routeRepository = routeRepository;
        this.shapeRepository = shapeRepository;
        this.stopRepository = stopRepository;
        this.stopTimeRepository = stopTimeRepository;
        this.tripRepository = tripRepository;
    }

    @Override
    @Transactional
    public void saveAgencies(List<AgencyData> agencies) {
        List<Agency> entities = agencies.stream().map(data -> {
            Agency entity = new Agency();
            entity.setAgencyId(data.agencyId());
            entity.setAgencyName(data.agencyName());
            entity.setAgencyUrl(data.agencyUrl());
            entity.setAgencyTimezone(data.agencyTimezone());
            entity.setAgencyLang(data.agencyLang());
            entity.setAgencyPhone(data.agencyPhone());
            return entity;
        }).toList();
        saveInBatches(entities, agencyRepository::saveAll, "agencies");
    }

    @Override
    @Transactional
    public void saveRoutes(List<RouteData> routes) {
        List<Route> entities = routes.stream().map(data -> {
            Route entity = new Route();
            entity.setRouteId(data.routeId());
            entity.setAgencyId(data.agencyId());
            entity.setRouteShortName(data.routeShortName());
            entity.setRouteLongName(data.routeLongName());
            entity.setRouteDesc(data.routeDesc());
            entity.setRouteType(data.routeType());
            entity.setRouteColor(data.routeColor());
            entity.setRouteTextColor(data.routeTextColor());
            return entity;
        }).toList();
        saveInBatches(entities, routeRepository::saveAll, "routes");
    }

    @Override
    @Transactional
    public void saveStops(List<StopData> stops) {
        List<Stop> entities = stops.stream().map(data -> {
            Stop entity = new Stop();
            entity.setStopId(data.stopId());
            entity.setStopName(data.stopName());
            entity.setStopDesc(data.stopDesc());
            entity.setStopLat(data.stopLat());
            entity.setStopLon(data.stopLon());
            entity.setZoneId(data.zoneId());
            entity.setStopUrl(data.stopUrl());
            entity.setLocationType(data.locationType());
            entity.setParentStation(data.parentStation());
            return entity;
        }).toList();
        saveInBatches(entities, stopRepository::saveAll, "stops");
    }

    @Override
    @Transactional
    public void saveCalendars(List<CalendarData> calendars) {
        List<Calendar> entities = calendars.stream().map(data -> {
            Calendar entity = new Calendar();
            entity.setServiceId(data.serviceId());
            entity.setMonday(data.monday());
            entity.setTuesday(data.tuesday());
            entity.setWednesday(data.wednesday());
            entity.setThursday(data.thursday());
            entity.setFriday(data.friday());
            entity.setSaturday(data.saturday());
            entity.setSunday(data.sunday());
            entity.setStartDate(data.startDate());
            entity.setEndDate(data.endDate());
            return entity;
        }).toList();
        saveInBatches(entities, calendarRepository::saveAll, "calendars");
    }

    @Override
    @Transactional
    public void saveCalendarDates(List<CalendarDateData> calendarDates) {
        List<CalendarDate> entities = calendarDates.stream().map(data -> {
            CalendarDate entity = new CalendarDate();
            entity.setId(data.id());
            entity.setServiceId(data.serviceId());
            entity.setDate(data.date());
            entity.setExceptionType(data.exceptionType());
            return entity;
        }).toList();
        saveInBatches(entities, calendarDateRepository::saveAll, "calendarDates");
    }

    @Override
    @Transactional
    public void saveShapes(List<ShapeData> shapes) {
        List<Shape> entities = shapes.stream().map(data -> {
            Shape entity = new Shape();
            entity.setId(data.id());
            entity.setShapeId(data.shapeId());
            entity.setShapePtLat(data.shapePtLat());
            entity.setShapePtLon(data.shapePtLon());
            entity.setShapePtSequence(data.shapePtSequence());
            return entity;
        }).toList();
        saveInBatches(entities, shapeRepository::saveAll, "shapes");
    }

    @Override
    @Transactional
    public void saveTrips(List<TripData> trips) {
        List<Trip> entities = trips.stream().map(data -> {
            Trip entity = new Trip();
            entity.setTripId(data.tripId());
            entity.setRoute(routeRepository.findById(data.routeId()).orElse(null));
            entity.setServiceId(data.serviceId());
            entity.setTripHeadsign(data.tripHeadsign());
            if (data.directionId() != null) {
                entity.setDirectionId(data.directionId());
            } else {
                entity.setDirectionId(0);
            }
            entity.setBlockId(data.blockId());
            entity.setShapeId(data.shapeId());
            return entity;
        }).toList();
        saveInBatches(entities, tripRepository::saveAll, "trips");
    }

    @Override
    @Transactional
    public void saveStopTimes(List<StopTimeData> stopTimes) {
        List<StopTime> entities = stopTimes.stream().map(data -> {
            StopTime entity = new StopTime();
            entity.setId(data.id());
            entity.setTrip(tripRepository.findById(data.tripId()).orElse(null));
            entity.setArrivalTime(data.arrivalTime());
            entity.setDepartureTime(data.departureTime());
            entity.setStop(stopRepository.findById(data.stopId()).orElse(null));
            entity.setStopSequence(data.stopSequence());
            entity.setPickupType(data.pickupType());
            entity.setDropOffType(data.dropOffType());
            entity.setTimepoint(data.timepoint());
            return entity;
        }).toList();
        saveInBatches(entities, stopTimeRepository::saveAll, "stopTimes");
    }

    private <T> void saveInBatches(List<T> entities,
                                   java.util.function.Function<List<T>, List<T>> saveAllFn,
                                   String label) {
        if (entities.isEmpty()) {
            logger.info("No {} to persist.", label);
            return;
        }
        int total = entities.size();
        int batchSize = DEFAULT_BATCH_SIZE;
        int batches = (int) Math.ceil((double) total / batchSize);
        for (int i = 0; i < total; i += batchSize) {
            int end = Math.min(i + batchSize, total);
            saveAllFn.apply(entities.subList(i, end));
            logger.info("Saved {} batch {}/{} ({} records)", label, (i / batchSize) + 1, batches, end - i);
        }
        logger.info("Completed persisting {} ({} records)", label, total);
    }
}
