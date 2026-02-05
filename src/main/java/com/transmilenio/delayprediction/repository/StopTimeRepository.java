package com.transmilenio.delayprediction.repository;

import com.transmilenio.delayprediction.entity.StopTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalTime;
import java.util.List;

/**
 * Repository for StopTime entities.
 */
@Repository
public interface StopTimeRepository extends JpaRepository<StopTime, String> {
    List<StopTime> findByTripTripIdOrderByStopSequence(String tripId);
    StopTime findByTripTripIdAndStopStopIdAndStopSequence(String tripId, String stopId, int stopSequence);
    List<StopTime> findByArrivalTimeBetween(LocalTime startTime, LocalTime endTime);
}
