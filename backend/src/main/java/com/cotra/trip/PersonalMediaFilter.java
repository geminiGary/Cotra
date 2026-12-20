package com.cotra.trip;

import java.time.LocalDate;

public record PersonalMediaFilter(
        Integer tripId,
        Integer visitId,
        Integer locationId,
        Integer regionId,
        LocalDate startDate,
        LocalDate endDate,
        boolean tripOnly) {

    public boolean hasVisitFilter() {
        return visitId != null || locationId != null || regionId != null
                || startDate != null || endDate != null;
    }
}
