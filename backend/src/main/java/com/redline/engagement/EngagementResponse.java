package com.redline.engagement;

import java.time.LocalDate;

import com.redline.model.entity.Engagement;

// Nomes els camps del contracte: mai retornem l'entitat sencera, que porta usuaris i hashos.
public record EngagementResponse(
        Long id,
        String clientOrganizationName,
        String auditType,
        String systems,
        String status,
        LocalDate startDate,
        LocalDate endDate) {

    public static EngagementResponse from(Engagement e) {
        return new EngagementResponse(
                e.getId(),
                e.getClientOrg().getName(),
                e.getAuditType(),
                e.getSystems(),
                e.getStatus().name(),
                e.getStartDate(),
                e.getEndDate());
    }
}
