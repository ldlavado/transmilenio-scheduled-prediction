package com.transmilenio.delayprediction.adapter.out.gtfs;

import com.transmilenio.delayprediction.domain.model.AgencyData;
import com.transmilenio.delayprediction.domain.model.CalendarData;
import com.transmilenio.delayprediction.domain.model.CalendarDateData;
import com.transmilenio.delayprediction.domain.model.GtfsStaticData;
import com.transmilenio.delayprediction.domain.model.RouteData;
import com.transmilenio.delayprediction.domain.model.ShapeData;
import com.transmilenio.delayprediction.domain.model.StopData;
import com.transmilenio.delayprediction.domain.model.StopTimeData;
import com.transmilenio.delayprediction.domain.model.TripData;
import com.transmilenio.delayprediction.domain.port.GtfsStaticReaderPort;
import com.transmilenio.delayprediction.domain.service.GtfsTimeParser;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.onebusaway.gtfs.impl.GtfsRelationalDaoImpl;
import org.onebusaway.gtfs.model.ServiceCalendar;
import org.onebusaway.gtfs.model.ServiceCalendarDate;
import org.onebusaway.gtfs.serialization.GtfsReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class OneBusAwayGtfsStaticReader implements GtfsStaticReaderPort {
    private static final Logger logger = LoggerFactory.getLogger(OneBusAwayGtfsStaticReader.class);

    private final GtfsTimeParser timeParser = new GtfsTimeParser();

    @Override
    public GtfsStaticData read(String gtfsFolderPath) throws Exception {
        File gtfsDir = new File(gtfsFolderPath);
        if (!gtfsDir.exists() || !gtfsDir.isDirectory()) {
            logger.error("Invalid GTFS directory: {}", gtfsFolderPath);
            throw new IllegalArgumentException("Invalid GTFS directory: " + gtfsFolderPath);
        }

        GtfsReader reader = new GtfsReader();
        reader.setEntityStore(new GtfsRelationalDaoImpl());
        reader.setInputLocation(gtfsDir);
        logger.info("Reading GTFS files from: {}", gtfsFolderPath);
        reader.run();

        GtfsRelationalDaoImpl dao = (GtfsRelationalDaoImpl) reader.getEntityStore();

        List<AgencyData> agencies = new ArrayList<>();
        dao.getAllAgencies().forEach(gtfsAgency ->
            agencies.add(new AgencyData(
                gtfsAgency.getId(),
                gtfsAgency.getName(),
                gtfsAgency.getUrl(),
                gtfsAgency.getTimezone(),
                gtfsAgency.getLang(),
                gtfsAgency.getPhone()
            ))
        );

        List<RouteData> routes = new ArrayList<>();
        dao.getAllRoutes().forEach(gtfsRoute ->
            routes.add(new RouteData(
                gtfsRoute.getId().getId(),
                gtfsRoute.getAgency().getId(),
                gtfsRoute.getShortName(),
                gtfsRoute.getLongName(),
                gtfsRoute.getDesc(),
                gtfsRoute.getType(),
                gtfsRoute.getColor(),
                gtfsRoute.getTextColor()
            ))
        );

        List<StopData> stops = new ArrayList<>();
        dao.getAllStops().forEach(gtfsStop ->
            stops.add(new StopData(
                gtfsStop.getId().getId(),
                gtfsStop.getName(),
                gtfsStop.getDesc(),
                gtfsStop.getLat(),
                gtfsStop.getLon(),
                gtfsStop.getZoneId(),
                gtfsStop.getUrl(),
                gtfsStop.getLocationType(),
                gtfsStop.getParentStation()
            ))
        );

        List<CalendarData> calendars = new ArrayList<>();
        for (ServiceCalendar gtfsCalendar : dao.getAllCalendars()) {
            calendars.add(new CalendarData(
                gtfsCalendar.getServiceId().getId(),
                gtfsCalendar.getMonday() == 1,
                gtfsCalendar.getTuesday() == 1,
                gtfsCalendar.getWednesday() == 1,
                gtfsCalendar.getThursday() == 1,
                gtfsCalendar.getFriday() == 1,
                gtfsCalendar.getSaturday() == 1,
                gtfsCalendar.getSunday() == 1,
                parseDate(gtfsCalendar),
                parseEndDate(gtfsCalendar)
            ));
        }

        List<CalendarDateData> calendarDates = new ArrayList<>();
        for (ServiceCalendarDate gtfsCalendarDate : dao.getAllCalendarDates()) {
            String dateString = gtfsCalendarDate.getDate().getYear()
                    + String.format("%02d", gtfsCalendarDate.getDate().getMonth())
                    + String.format("%02d", gtfsCalendarDate.getDate().getDay());
            calendarDates.add(new CalendarDateData(
                gtfsCalendarDate.getServiceId().getId() + "_" + dateString,
                gtfsCalendarDate.getServiceId().getId(),
                LocalDate.parse(dateString, DateTimeFormatter.BASIC_ISO_DATE),
                gtfsCalendarDate.getExceptionType()
            ));
        }

        List<ShapeData> shapes = new ArrayList<>();
        dao.getAllShapePoints().forEach(gtfsShape ->
            shapes.add(new ShapeData(
                gtfsShape.getShapeId().getId() + "_" + gtfsShape.getSequence(),
                gtfsShape.getShapeId().getId(),
                gtfsShape.getLat(),
                gtfsShape.getLon(),
                gtfsShape.getSequence()
            ))
        );

        List<TripData> trips = new ArrayList<>();
        dao.getAllTrips().forEach(gtfsTrip -> {
            Integer directionId = null;
            if (gtfsTrip.getDirectionId() != null) {
                try {
                    directionId = Integer.parseInt(gtfsTrip.getDirectionId());
                } catch (NumberFormatException ex) {
                    logger.warn("Invalid direction_id for trip {}: {}", gtfsTrip.getId().getId(), gtfsTrip.getDirectionId());
                }
            }
            trips.add(new TripData(
                gtfsTrip.getId().getId(),
                gtfsTrip.getRoute().getId().getId(),
                gtfsTrip.getServiceId().getId(),
                gtfsTrip.getTripHeadsign(),
                directionId,
                gtfsTrip.getBlockId(),
                gtfsTrip.getShapeId() != null ? gtfsTrip.getShapeId().getId() : null
            ));
        });

        List<StopTimeData> stopTimes = new ArrayList<>();
        dao.getAllStopTimes().forEach(gtfsStopTime ->
            stopTimes.add(new StopTimeData(
                gtfsStopTime.getTrip().getId().getId() + "_" + gtfsStopTime.getStopSequence(),
                gtfsStopTime.getTrip().getId().getId(),
                timeParser.parseSeconds(gtfsStopTime.getArrivalTime()),
                timeParser.parseSeconds(gtfsStopTime.getDepartureTime()),
                gtfsStopTime.getStop().getId().getId(),
                gtfsStopTime.getStopSequence(),
                gtfsStopTime.getPickupType(),
                gtfsStopTime.getDropOffType(),
                gtfsStopTime.getTimepoint()
            ))
        );

        return new GtfsStaticData(
            agencies,
            routes,
            stops,
            calendars,
            calendarDates,
            shapes,
            trips,
            stopTimes
        );
    }

    private LocalDate parseDate(ServiceCalendar gtfsCalendar) {
        String dateString = gtfsCalendar.getStartDate().getYear()
                + String.format("%02d", gtfsCalendar.getStartDate().getMonth())
                + String.format("%02d", gtfsCalendar.getStartDate().getDay());
        return LocalDate.parse(dateString, DateTimeFormatter.BASIC_ISO_DATE);
    }

    private LocalDate parseEndDate(ServiceCalendar gtfsCalendar) {
        String dateString = gtfsCalendar.getEndDate().getYear()
                + String.format("%02d", gtfsCalendar.getEndDate().getMonth())
                + String.format("%02d", gtfsCalendar.getEndDate().getDay());
        return LocalDate.parse(dateString, DateTimeFormatter.BASIC_ISO_DATE);
    }
}
