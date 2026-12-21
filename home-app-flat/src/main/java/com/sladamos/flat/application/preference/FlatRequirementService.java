package com.sladamos.flat.application.preference;

import com.sladamos.flat.application.FlatTransactional;
import com.sladamos.flat.domain.requirement.Requirement;
import com.sladamos.flat.domain.requirement.RequirementRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
@FlatTransactional
public class FlatRequirementService {

    private final RequirementRepository requirementRepository;

    public FlatRequirementService(RequirementRepository requirementRepository) {
        this.requirementRepository = requirementRepository;
    }

    @FlatTransactional(readOnly = true)
    public List<FlatRequirementView> all() {
        return requirementRepository.all().stream()
                .sorted(Comparator.comparing(Requirement::criterion))
                .map(this::viewOf)
                .toList();
    }

    public void put(Requirement requirement) {
        requirementRepository.save(requirement);
    }

    private FlatRequirementView viewOf(Requirement requirement) {
        return new FlatRequirementView(
                requirement.criterion(),
                requirement.weight(),
                requirement.required(),
                requirement.limit().orElse(null));
    }
}
