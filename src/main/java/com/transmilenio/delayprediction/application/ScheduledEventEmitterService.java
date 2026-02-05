package com.transmilenio.delayprediction.application;

import com.transmilenio.delayprediction.entity.Calendar;
import com.transmilenio.delayprediction.entity.CalendarDate;
import com.transmilenio.delayprediction.entity.Stop;
import com.transmilenio.delayprediction.entity.StopTime;
import com.transmilenio.delayprediction.entity.Trip;
import com.transmilenio.delayprediction.entity.VehiclePosition;
import com.transmilenio.delayprediction.repository.CalendarDateRepository;
import com.transmilenio.delayprediction.repository.CalendarRepository;
import com.transmilenio.delayprediction.repository.StopTimeRepository;
import com.transmilenio.delayprediction.repository.VehiclePositionRepository;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Emits scheduled GTFS stop times as "real-time" events for Kafka/Redis/PostgreSQL.
 * This replaces GTFS-RT ingestion when only static GTFS is available.
 */
@Service
public class ScheduledEventEmitterService {
    private static final Logger logger = LoggerFactory.getLogger(ScheduledEventEmitterService.class);
    private static final String TOPIC = "vehicle_positions";

    @Autowired
    private ReactiveRedisTemplate<String, VehiclePosition> redisTemplate;

    @Autowired
    private StopTimeRepository stopTimeRepository;

    @Autowired
    private CalendarRepository calendarRepository;

    @Autowired
    private CalendarDateRepository calendarDateRepository;

    @Autowired
    private VehiclePositionRepository vehiclePositionRepository;

    @Autowired
    private KafkaTemplate<String, VehiclePosition> kafkaTemplate;

    @Value("${schedule.window.minutes:2}")
    private int scheduleWindowMinutes;

    @Value("${schedule.timezone:America/Bogota}")
    private String scheduleTimezone;

    @Value("${schedule.reference.date:}")
    private String scheduleReferenceDate;

    @Value("${schedule.reference.time:}")
    private String scheduleReferenceTime;

    /**
     * Starts periodic schedule emission after service initialization.
     */
    @jakarta.annotation.PostConstruct
    public void startEmission() {
        Flux.interval(Duration.ofSeconds(30))
            .flatMap(i -> emitScheduledEvents())
            .subscribe(
                position -> logger.info("Emitted scheduled position for trip: {}", position.getTripId()),
                error -> logger.error("Error during scheduled emission: {}", error.getMessage(), error)
            );
        logger.info(
            "Started scheduled GTFS emission (every 30 seconds). Reference date='{}' time='{}' timezone='{}' window={}m",
            scheduleReferenceDate,
            scheduleReferenceTime,
            scheduleTimezone,
            scheduleWindowMinutes
        );
    }

    private Flux<VehiclePosition> emitScheduledEvents() {
        ZoneId zone = ZoneId.of(scheduleTimezone);
        LocalDateTime now = LocalDateTime.now(zone);
        LocalDate date = resolveScheduleDate(now.toLocalDate());
        LocalTime startTime = resolveScheduleTime(now.toLocalTime());
        LocalTime endTime = startTime.plusMinutes(scheduleWindowMinutes);

        Set<String> activeServiceIds = resolveActiveServiceIds(date);
        if (activeServiceIds.isEmpty()) {
            logger.debug("No active services for date {}", date);
            return Flux.empty();
        }

        List<StopTime> stopTimes = findStopTimesInWindow(startTime, endTime);
        logger.info(
            "Schedule emission window date={} start={} end={} activeServices={} stopTimesInWindow={}",
            date,
            startTime,
            endTime,
            activeServiceIds.size(),
            stopTimes.size()
        );
        if (stopTimes.isEmpty()) {
            return Flux.empty();
        }

        return Flux.fromIterable(stopTimes)
            .filter(stopTime -> stopTime.getArrivalTime() != null)
            .filter(stopTime -> {
                Trip trip = stopTime.getTrip();
                return trip != null && activeServiceIds.contains(trip.getServiceId());
            })
            .map(stopTime -> buildScheduledPosition(stopTime, date, startTime, endTime))
            .flatMap(this::storeInRedisPostgresAndKafka);
    }

    private List<StopTime> findStopTimesInWindow(LocalTime startTime, LocalTime endTime) {
        if (endTime.isAfter(startTime) || endTime.equals(startTime)) {
            return stopTimeRepository.findByArrivalTimeBetween(startTime, endTime);
        }

        // Handle wrap-around at midnight.
        List<StopTime> results = new ArrayList<>();
        results.addAll(stopTimeRepository.findByArrivalTimeBetween(startTime, LocalTime.MAX));
        results.addAll(stopTimeRepository.findByArrivalTimeBetween(LocalTime.MIN, endTime));
        return results;
    }

    private VehiclePosition buildScheduledPosition(StopTime stopTime, LocalDate date, LocalTime startTime, LocalTime endTime) {
        Trip trip = stopTime.getTrip();
        Stop stop = stopTime.getStop();

        LocalDate scheduledDate = date;
        if (endTime.isBefore(startTime) && !stopTime.getArrivalTime().isAfter(startTime)) {
            scheduledDate = date.plusDays(1);
        }

        LocalDateTime scheduledTimestamp = LocalDateTime.of(scheduledDate, stopTime.getArrivalTime());

        VehiclePosition position = new VehiclePosition();
        position.setVehicleId(trip.getTripId());
        position.setTripId(trip.getTripId());
        position.setRouteId(trip.getRoute() != null ? trip.getRoute().getRouteId() : null);
        position.setStopId(stop != null ? stop.getStopId() : null);
        position.setLatitude(stop != null ? stop.getStopLat() : 0.0);
        position.setLongitude(stop != null ? stop.getStopLon() : 0.0);
        position.setTimestamp(scheduledTimestamp);
        position.setDelay(0);
        return position;
    }

    private Set<String> resolveActiveServiceIds(LocalDate date) {
        Set<String> activeServiceIds = new HashSet<>();
        DayOfWeek day = date.getDayOfWeek();

        List<Calendar> calendars = calendarRepository.findByStartDateLessThanEqualAndEndDateGreaterThanEqual(date, date);
        for (Calendar calendar : calendars) {
            if (isCalendarActive(calendar, day)) {
                activeServiceIds.add(calendar.getServiceId());
            }
        }

        List<CalendarDate> exceptions = calendarDateRepository.findByDate(date);
        for (CalendarDate exception : exceptions) {
            if (exception.getExceptionType() == 1) {
                activeServiceIds.add(exception.getServiceId());
            } else if (exception.getExceptionType() == 2) {
                activeServiceIds.remove(exception.getServiceId());
            }
        }

        if (activeServiceIds.isEmpty()) {
            logger.warn("No active service IDs found for date {}. Check GTFS calendar range or schedule reference date.", date);
        }
        return activeServiceIds;
    }

    private boolean isCalendarActive(Calendar calendar, DayOfWeek day) {
        return switch (day) {
            case MONDAY -> calendar.isMonday();
            case TUESDAY -> calendar.isTuesday();
            case WEDNESDAY -> calendar.isWednesday();
            case THURSDAY -> calendar.isThursday();
            case FRIDAY -> calendar.isFriday();
            case SATURDAY -> calendar.isSaturday();
            case SUNDAY -> calendar.isSunday();
        };
    }

    private LocalDate resolveScheduleDate(LocalDate fallbackDate) {
        if (scheduleReferenceDate == null || scheduleReferenceDate.isBlank()) {
            return fallbackDate;
        }
        try {
            return LocalDate.parse(scheduleReferenceDate);
        } catch (Exception e) {
            logger.warn("Invalid schedule reference date '{}', using current date {}", scheduleReferenceDate, fallbackDate);
            return fallbackDate;
        }
    }

    private LocalTime resolveScheduleTime(LocalTime fallbackTime) {
        if (scheduleReferenceTime == null || scheduleReferenceTime.isBlank()) {
            return fallbackTime;
        }
        try {
            return LocalTime.parse(scheduleReferenceTime);
        } catch (Exception e) {
            logger.warn("Invalid schedule reference time '{}', using current time {}", scheduleReferenceTime, fallbackTime);
            return fallbackTime;
        }
    }

    /**
     * Stores VehiclePosition in Redis with a 5-minute TTL, PostgreSQL, and Kafka.
     */
    private Mono<VehiclePosition> storeInRedisPostgresAndKafka(VehiclePosition position) {
        String key = "vehicle_position:" + position.getVehicleId();
        return redisTemplate.opsForValue()
            .set(key, position, Duration.ofMinutes(5))
            .then(Mono.fromCallable(() -> vehiclePositionRepository.save(position)))
            .doOnSuccess(p -> kafkaTemplate.send(TOPIC, position.getVehicleId(), position))
            .thenReturn(position)
            .doOnSuccess(p -> logger.info("Stored scheduled event in Redis/PostgreSQL/Kafka: key={}", key))
            .doOnError(error -> logger.error("Error storing scheduled event for key {}: {}", key, error.getMessage()));
    }
}
