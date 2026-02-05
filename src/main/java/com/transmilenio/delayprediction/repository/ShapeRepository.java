package com.transmilenio.delayprediction.repository;

import com.transmilenio.delayprediction.entity.Shape;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ShapeRepository extends JpaRepository<Shape, String> {
    List<Shape> findByShapeIdOrderByShapePtSequence(String shapeId);
}