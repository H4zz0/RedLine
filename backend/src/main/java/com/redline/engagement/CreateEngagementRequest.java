package com.redline.engagement;

import java.time.LocalDate;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Nomes el que el client pot decidir. L'organitzacio, qui el crea i l'estat inicial els posa el servidor.
public record CreateEngagementRequest(
        @NotBlank @Size(max = 60) String auditType,
        @NotBlank @Size(max = 500) String systems,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate) {

    @AssertTrue
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }
}
