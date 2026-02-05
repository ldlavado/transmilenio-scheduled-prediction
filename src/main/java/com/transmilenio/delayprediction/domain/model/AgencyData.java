package com.transmilenio.delayprediction.domain.model;

public record AgencyData(
        String agencyId,
        String agencyName,
        String agencyUrl,
        String agencyTimezone,
        String agencyLang,
        String agencyPhone
) {
}
