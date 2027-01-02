package com.sladamos.sport.domain.games.cs;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record LeetifyRecord(
        Optional<Integer> premier,
        Optional<Integer> faceitLevel,
        Optional<Integer> faceitElo,
        Optional<CsSkills> skills,
        List<CsMatch> matches) {

    public LeetifyRecord {
        premier = premier == null ? Optional.empty() : premier;
        faceitLevel = faceitLevel == null ? Optional.empty() : faceitLevel;
        faceitElo = faceitElo == null ? Optional.empty() : faceitElo;
        skills = skills == null ? Optional.empty() : skills;
        matches = matches == null
                ? List.of()
                : matches.stream()
                        .sorted(Comparator.comparing(CsMatch::finishedAt))
                        .toList();
    }
}
