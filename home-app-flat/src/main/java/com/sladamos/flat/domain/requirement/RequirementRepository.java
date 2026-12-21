package com.sladamos.flat.domain.requirement;

import java.util.List;

public interface RequirementRepository {

    List<Requirement> all();

    void save(Requirement requirement);
}
