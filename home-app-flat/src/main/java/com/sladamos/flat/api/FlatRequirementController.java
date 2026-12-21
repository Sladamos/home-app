package com.sladamos.flat.api;

import com.sladamos.flat.api.request.PutFlatRequirementRequest;
import com.sladamos.flat.application.preference.FlatRequirementService;
import com.sladamos.flat.application.preference.FlatRequirementView;
import com.sladamos.flat.domain.requirement.Criterion;
import com.sladamos.flat.domain.requirement.Requirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/flat/requirements", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Flat requirements")
public class FlatRequirementController {

    private final FlatRequirementService flatRequirementService;
    private final FlatPreferencesRequestMapper flatPreferencesRequestMapper;

    public FlatRequirementController(
            FlatRequirementService flatRequirementService, FlatPreferencesRequestMapper flatPreferencesRequestMapper) {
        this.flatRequirementService = flatRequirementService;
        this.flatPreferencesRequestMapper = flatPreferencesRequestMapper;
    }

    @GetMapping
    public List<FlatRequirementView> flatRequirements() {
        return flatRequirementService.all();
    }

    @PutMapping("/{criterion}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void putFlatRequirement(
            @PathVariable Criterion criterion, @RequestBody PutFlatRequirementRequest request) {
        Requirement requirement = flatPreferencesRequestMapper.requirement(criterion, request);
        flatRequirementService.put(requirement);
    }
}
