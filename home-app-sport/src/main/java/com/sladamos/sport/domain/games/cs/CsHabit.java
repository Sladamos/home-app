package com.sladamos.sport.domain.games.cs;

public enum CsHabit {
    UTILITY_ON_DEATH(true, 0, 600),
    REFRAGS(false, 0, 100),
    COUNTER_STRAFING(false, 0, 100),
    CROSSHAIR_PLACEMENT(true, 0, 20),
    TEAMFLASHES(true, 0, 1),
    REACTION_TIME(true, 0, 1000),
    HEADSHOT_ACCURACY(false, 0, 100),
    SPRAY_ACCURACY(false, 0, 100),
    SPOTTED_ACCURACY(false, 0, 100),
    ENEMY_FLASHES(false, 0, 5);

    private final boolean lowerIsBetter;
    private final double lowest;
    private final double highest;

    CsHabit(boolean lowerIsBetter, double lowest, double highest) {
        this.lowerIsBetter = lowerIsBetter;
        this.lowest = lowest;
        this.highest = highest;
    }

    public boolean lowerIsBetter() {
        return lowerIsBetter;
    }

    public double lowest() {
        return lowest;
    }

    public double highest() {
        return highest;
    }

    public double better(double difference) {
        return lowerIsBetter ? -difference : difference;
    }
}
