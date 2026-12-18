package com.frostlink.plan;

import com.frostlink.journey.dto.JourneyRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record PlanRequest(
        @NotNull @Valid JourneyRequest journey,
        @NotNull @DecimalMin("0") @DecimalMax("1000000.00")
        @Digits(integer = 7, fraction = 2) BigDecimal budgetRupees,
        @NotNull @Min(1) @Max(10) Integer maxLegs
) {}
