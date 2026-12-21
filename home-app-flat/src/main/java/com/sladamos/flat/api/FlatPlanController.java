package com.sladamos.flat.api;

import com.sladamos.flat.api.request.PutFlatPlanRequest;
import com.sladamos.flat.application.plan.FlatPlanService;
import com.sladamos.flat.application.plan.FlatPlanView;
import com.sladamos.flat.domain.exception.InvalidFlatValueException;
import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.plan.FlatPlan;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/flat/flats/{id}/plan", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Flat plans")
public class FlatPlanController {

    private final FlatPlanService flatPlanService;

    public FlatPlanController(FlatPlanService flatPlanService) {
        this.flatPlanService = flatPlanService;
    }

    @GetMapping
    public FlatPlanView flatPlan(@PathVariable UUID id) {
        return flatPlanService.planOf(new FlatId(id));
    }

    @PutMapping
    @ApiResponse(responseCode = "200", description = "Plan replaced; the answer carries its next revision")
    @ApiResponse(responseCode = "422", description = "Somebody changed the plan since the sent revision")
    public FlatPlanView putFlatPlan(@PathVariable UUID id, @RequestBody PutFlatPlanRequest request) {
        if (request.layout() == null) {
            throw new InvalidFlatValueException("flat.validation.plan");
        }
        FlatPlan plan = new FlatPlan(new FlatId(id), request.revision(), request.layout());
        return flatPlanService.put(plan);
    }
}
