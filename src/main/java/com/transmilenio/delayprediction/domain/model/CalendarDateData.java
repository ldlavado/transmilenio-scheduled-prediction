package com.transmilenio.delayprediction.domain.model;

import java.time.LocalDate;

public record CalendarDateData(
        String id,
        String serviceId,
        LocalDate date,
        int exceptionType
) {
}
