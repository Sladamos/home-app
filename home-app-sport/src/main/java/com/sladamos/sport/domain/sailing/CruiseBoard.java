package com.sladamos.sport.domain.sailing;

import com.sladamos.sport.domain.exception.InvalidSportValueException;

public record CruiseBoard(String yacht, CrewRole role, String skipper, String crew) {

    public static final int LONGEST_NAME = 100;
    public static final int LONGEST_CREW = 500;

    public CruiseBoard {
        yacht = yacht == null ? "" : yacht.strip();
        skipper = skipper == null ? "" : skipper.strip();
        crew = crew == null ? "" : crew.strip();
        if (yacht.length() > LONGEST_NAME) {
            throw new InvalidSportValueException("sport.validation.cruiseYacht");
        }
        if (role == null) {
            throw new InvalidSportValueException("sport.validation.cruiseRole");
        }
        if (skipper.length() > LONGEST_NAME || crew.length() > LONGEST_CREW) {
            throw new InvalidSportValueException("sport.validation.cruiseCrew");
        }
    }
}
