package com.transmilenio.delayprediction.repository;

import com.transmilenio.delayprediction.entity.VehiclePosition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VehiclePositionRepository extends JpaRepository<VehiclePosition, Long> {
}