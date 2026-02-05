package com.transmilenio.delayprediction.domain.service;

import java.time.LocalTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GtfsTimeParser {
    private static final Logger logger = LoggerFactory.getLogger(GtfsTimeParser.class);

    public LocalTime parseSeconds(int seconds) {
        if (seconds < 0) {
            return null;
        }
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        int secs = seconds % 60;
        try {
            if (hours >= 24) {
                logger.debug("GTFS time exceeds 24h, normalizing hours: {}", hours);
                hours = hours % 24;
            }
            return LocalTime.of(hours, minutes, secs);
        } catch (Exception e) {
            logger.warn("Invalid time format for seconds: {}", seconds);
            return null;
        }
    }
}
