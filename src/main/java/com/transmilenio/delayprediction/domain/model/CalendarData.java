package com.transmilenio.delayprediction.domain.model;

import java.time.LocalDate;

public record CalendarData(
        String serviceId,
        boolean monday,
        boolean tuesday,
        boolean wednesday,
        boolean thursday,
        boolean friday,
        boolean saturday,
        boolean sunday,
        LocalDate startDate,
        LocalDate endDate
) {
}
