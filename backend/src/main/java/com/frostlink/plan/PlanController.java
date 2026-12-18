package com.frostlink.plan;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/journeys")
public class PlanController {
    private final PlanService plans;

    public PlanController(PlanService plans) {
        this.plans = plans;
    }

    @PostMapping("/plan")
    public PlanResponse plan(@Valid @RequestBody PlanRequest request) {
        return plans.plan(request);
    }
}
