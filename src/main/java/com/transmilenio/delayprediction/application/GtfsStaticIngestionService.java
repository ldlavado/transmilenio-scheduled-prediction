package com.transmilenio.delayprediction.application;

import com.transmilenio.delayprediction.domain.model.GtfsStaticData;
import com.transmilenio.delayprediction.domain.port.GtfsStaticPersistencePort;
import com.transmilenio.delayprediction.domain.port.GtfsStaticReaderPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class GtfsStaticIngestionService implements GtfsStaticIngestionUseCase {
    private static final Logger logger = LoggerFactory.getLogger(GtfsStaticIngestionService.class);

    private final GtfsStaticReaderPort readerPort;
    private final GtfsStaticPersistencePort persistencePort;

    public GtfsStaticIngestionService(GtfsStaticReaderPort readerPort,
                                      GtfsStaticPersistencePort persistencePort) {
        this.readerPort = readerPort;
        this.persistencePort = persistencePort;
    }

    @Override
    public void ingest(String gtfsFolderPath) throws Exception {
        logger.info("Starting ingestion for folder: {}", gtfsFolderPath);
        GtfsStaticData data = readerPort.read(gtfsFolderPath);
        logger.info(
            "GTFS data loaded. Agencies: {}, Routes: {}, Stops: {}, Calendars: {}, CalendarDates: {}, Shapes: {}, Trips: {}, StopTimes: {}",
            data.agencies().size(),
            data.routes().size(),
            data.stops().size(),
            data.calendars().size(),
            data.calendarDates().size(),
            data.shapes().size(),
            data.trips().size(),
            data.stopTimes().size()
        );

        persistencePort.saveAgencies(data.agencies());
        persistencePort.saveRoutes(data.routes());
        persistencePort.saveStops(data.stops());
        persistencePort.saveCalendars(data.calendars());
        persistencePort.saveCalendarDates(data.calendarDates());
        persistencePort.saveShapes(data.shapes());
        persistencePort.saveTrips(data.trips());
        persistencePort.saveStopTimes(data.stopTimes());
    }
}
