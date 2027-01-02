package com.sladamos.sport.domain.games.lol;

public record LolProStep(LolProStepKind kind, LolProServer server, String target) {

    public LolProStep {
        target = target == null ? "" : target;
    }
}
