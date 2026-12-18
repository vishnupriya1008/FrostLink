package com.frostlink.recovery.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RecoveryRequest(
        @NotBlank @Size(max = 100) String source,
        @NotBlank @Size(max = 100) String destination,
        @NotNull LocalDateTime passengerArrivalTime,
        @NotNull @DecimalMin("0.00") @DecimalMax("1000000.00")
        @Digits(integer = 7, fraction = 2) BigDecimal budgetRupees,
        @NotNull @Min(0) @Max(1440) Integer minimumTransferMinutes,
        @NotNull @Min(1) @Max(10) Integer maxLegs
) {
    @AssertTrue(message = "Source and destination must differ")
    public boolean isRouteValid() {
        return source == null || destination == null
                || !source.trim().equalsIgnoreCase(destination.trim());
    }

    public long budgetPaise() {
        return budgetRupees.movePointRight(2).longValueExact();
    }
}
