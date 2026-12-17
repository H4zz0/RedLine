package com.redline.engagement;

import com.redline.model.entity.EngagementStatus;

import jakarta.validation.constraints.NotNull;

// Un estat que no existeix ja no arriba aqui: Jackson el rebutja i el client rep 400.
public record ChangeStatusRequest(@NotNull EngagementStatus status) {
}
