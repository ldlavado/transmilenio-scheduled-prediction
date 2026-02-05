package com.transmilenio.delayprediction.repository;

import com.transmilenio.delayprediction.entity.Route;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RouteRepository extends JpaRepository<Route, String> {
    List<Route> findByRouteShortName(String routeShortName);
}