package com.sladamos.sport.infrastructure.games;

import java.util.List;

public record LolRunePageDocument(
        int primaryStyle, List<Integer> primary, int subStyle, List<Integer> sub, List<Integer> shards) {}
